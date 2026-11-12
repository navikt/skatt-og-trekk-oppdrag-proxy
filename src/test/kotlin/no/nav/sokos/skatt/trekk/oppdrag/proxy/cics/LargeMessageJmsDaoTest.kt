package no.nav.sokos.skatt.trekk.oppdrag.proxy.cics

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import jakarta.jms.ConnectionFactory
import jakarta.jms.JMSConsumer
import jakarta.jms.JMSContext
import jakarta.jms.JMSProducer
import jakarta.jms.Message
import jakarta.jms.Queue
import jakarta.jms.TextMessage

import no.nav.sokos.skatt.trekk.oppdrag.proxy.config.PropertiesConfig.MqProperties

internal class LargeMessageJmsDaoTest :
    FunSpec({
        val properties =
            MqProperties(
                host = "mq.invalid",
                queueManager = "QM",
                channel = "CHANNEL",
                username = "test",
                password = "",
                requestQueue = "REQUESTQ",
                replyQueue = "REPLYQ",
                requestQueueManager = "REQUESTQM",
                replyQueueManager = "REPLYQM",
                receiveTimeoutMs = 1234,
                timeToLiveMs = 5678,
            )

        test("sender TextMessage med TTL, returnerer JMS-ID og lukker context") {
            val factory = mockk<ConnectionFactory>()
            val context = mockk<JMSContext>(relaxed = true)
            val producer = mockk<JMSProducer>()
            val requestQueue = mockk<Queue>()
            val request = mockk<TextMessage>()
            every { factory.createContext("test", "", JMSContext.AUTO_ACKNOWLEDGE) } returns context
            every { context.createTextMessage("REQUEST") } returns request
            every { context.createProducer() } returns producer
            every { producer.setTimeToLive(5678) } returns producer
            every { producer.send(requestQueue, request) } returns producer
            every { request.jmsMessageID } returns "ID:" + "A".repeat(48)
            val dao = LargeMessageJmsDao(factory, properties, requestQueue, mockk())

            dao.send("REQUEST") shouldBe "ID:" + "A".repeat(48)

            verify(exactly = 1) { producer.send(requestQueue, request) }
            verify(exactly = 1) { context.close() }
        }

        test("mottar riktig svar med message-ID-selektor og begrenset ventetid") {
            val factory = mockk<ConnectionFactory>()
            val context = mockk<JMSContext>(relaxed = true)
            val consumer = mockk<JMSConsumer>(relaxed = true)
            val replyQueue = mockk<Queue>()
            val reply = mockk<TextMessage>()
            val id = "ID:" + "B".repeat(48)
            every { factory.createContext("test", "", JMSContext.AUTO_ACKNOWLEDGE) } returns context
            every { context.createConsumer(replyQueue, "JMSMessageID='$id'") } returns consumer
            every { consumer.receive(1234) } returns reply
            every { reply.text } returns "RESPONSE"
            val dao = LargeMessageJmsDao(factory, properties, mockk(), replyQueue)

            dao.receive(id) shouldBe "RESPONSE"

            verify(exactly = 1) { consumer.close() }
            verify(exactly = 1) { context.close() }
        }

        listOf<Message?>(null, mockk<Message>()).forEachIndexed { index, reply ->
            test("avviser timeout eller feil meldingstype ($index) og frigjor ressursene") {
                val factory = mockk<ConnectionFactory>()
                val context = mockk<JMSContext>(relaxed = true)
                val consumer = mockk<JMSConsumer>(relaxed = true)
                every { factory.createContext(any(), any(), any()) } returns context
                every { context.createConsumer(any(), any<String>()) } returns consumer
                every { consumer.receive(1234) } returns reply
                val dao = LargeMessageJmsDao(factory, properties, mockk(), mockk())

                shouldThrow<CicsTransportException> { dao.receive("ID:" + "A".repeat(48)) }

                verify(exactly = 1) { consumer.close() }
                verify(exactly = 1) { context.close() }
            }
        }

        test("avviser ugyldige message-ID-er for selektoren uten aa opprette forbindelse") {
            val factory = mockk<ConnectionFactory>()
            val dao = LargeMessageJmsDao(factory, properties, mockk(), mockk())
            listOf("", "A".repeat(51), "ID:" + "'".repeat(48), "ID:" + "G".repeat(48)).forEach { id ->
                shouldThrow<IllegalArgumentException> { dao.receive(id) }
            }
            verify(exactly = 0) { factory.createContext(any(), any(), any()) }
            shouldThrow<IllegalArgumentException> { MqMessageId.fromHeader("G".repeat(48)) }
        }
    })

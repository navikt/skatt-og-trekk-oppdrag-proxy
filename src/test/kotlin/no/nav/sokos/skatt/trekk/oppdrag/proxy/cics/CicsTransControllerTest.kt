package no.nav.sokos.skatt.trekk.oppdrag.proxy.cics

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.charset.CharacterCodingException

import com.ibm.jakarta.connector2.cics.ECIInteractionSpec
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import jakarta.resource.ResourceException
import jakarta.resource.cci.Connection
import jakarta.resource.cci.ConnectionFactory
import jakarta.resource.cci.Interaction

internal class CicsTransControllerTest :
    FunSpec({
        listOf(9999, 10000).forEach { size ->
            listOf(false, true).forEach { mqReply ->
                test("ruter foresporsel med $size tegn og MQ-svar=$mqReply") {
                    val cics = mockk<CicsGateway>()
                    val mq = mockk<LargeMessageGateway>()
                    val message = "A".repeat(size)
                    val requestId = "A".repeat(48)
                    val replyId = "B".repeat(48)
                    every { mq.send(message) } returns "ID:$requestId"
                    every { mq.receive("ID:$replyId") } returns "SVAR"
                    val header =
                        "K231BWEB" + (if (mqReply) "J" else "N") +
                            "REPLYQM".padEnd(48) + "REPLYQ".padEnd(48) + (if (mqReply) replyId else " ".repeat(48)) +
                            "N" + "REQUESTQM".padEnd(48) + "REQUESTQ".padEnd(48) + " ".repeat(48)
                    every { cics.execute("K231CCTG", any()) } returns header + if (mqReply) "" else "SVAR"
                    val controller = CicsTransController(cics, mq, testRoutingHeader())

                    controller.execute(message) shouldBe "SVAR"

                    val expectedHeader =
                        "K231BWEBN" + "REPLYQM".padEnd(48) + "REPLYQ".padEnd(48) + " ".repeat(48) +
                            (if (size >= 10000) "J" else "N") +
                            "REQUESTQM".padEnd(48) + "REQUESTQ".padEnd(48) +
                            (if (size >= 10000) requestId else " ".repeat(48))
                    verify(exactly = 1) { cics.execute("K231CCTG", expectedHeader + if (size >= 10000) "" else message) }
                    verify(exactly = if (size >= 10000) 1 else 0) { mq.send(any()) }
                    verify(exactly = if (mqReply) 1 else 0) { mq.receive(any()) }
                }
            }
        }

        test("avviser korte dispatcher-svar og ugyldige MQ-flagg") {
            val cics = mockk<CicsGateway>()
            val controller = CicsTransController(cics, mockk(), testRoutingHeader())
            every { cics.execute(any(), any()) } returns "kort"
            shouldThrow<CicsTransportException> { controller.execute("A") }
            every { cics.execute(any(), any()) } returns "K231BWEBX" + " ".repeat(289)
            shouldThrow<CicsTransportException> { controller.execute("A") }
        }

        test("bruker Cp277 og videreformidler skrivefeil i stedet for aa miste data") {
            val output = ByteArrayOutputStream()
            JavaStringRecord("ABC123").write(output)
            output.toByteArray().map { it.toInt() and 255 } shouldBe listOf(193, 194, 195, 241, 242, 243)
            val original = "ÆØÅæøå"
            val decoded = JavaStringRecord()
            decoded.read(ByteArrayInputStream(JavaStringRecord.encode(original)))
            decoded.value shouldBe original
            shouldThrow<CharacterCodingException> { JavaStringRecord.encode("ikke representerbar: \uD83D\uDE00") }
            shouldThrow<java.io.IOException> {
                JavaStringRecord("A").write(
                    object : java.io.OutputStream() {
                        override fun write(value: Int): Unit = throw java.io.IOException("write failed")
                    },
                )
            }
        }

        test("CTG bruker commarea og timeout, og lukker begge ressursene") {
            val factory = mockk<ConnectionFactory>()
            val connection = mockk<Connection>(relaxed = true)
            val interaction = mockk<Interaction>(relaxed = true)
            every { factory.connection } returns connection
            every { connection.createInteraction() } returns interaction
            every { interaction.execute(any(), any(), any()) } answers {
                val specification = firstArg<ECIInteractionSpec>()
                specification.functionName shouldBe "K231CCTG"
                specification.commareaLength shouldBe 32_000
                specification.executeTimeout shouldBe 12
                secondArg<JavaStringRecord>().value shouldBe "REQUEST"
                thirdArg<JavaStringRecord>().value = "RESPONSE"
                true
            }

            CicsDao(factory, 12).execute("K231CCTG", "REQUEST") shouldBe "RESPONSE"

            verify(exactly = 1) { interaction.close() }
            verify(exactly = 1) { connection.close() }
        }

        test("lukker forbindelsen hvis opprettelse av interaction feiler") {
            val factory = mockk<ConnectionFactory>()
            val connection = mockk<Connection>(relaxed = true)
            val failure = ResourceException("create failed")
            every { factory.connection } returns connection
            every { connection.createInteraction() } throws failure

            shouldThrow<ResourceException> { CicsDao(factory, 12).execute("K231CCTG", "REQUEST") } shouldBe failure
            verify(exactly = 1) { connection.close() }
        }

        test("beholder opprinnelig CTG-feil selv om lukking ogsaa feiler") {
            val factory = mockk<ConnectionFactory>()
            val connection = mockk<Connection>(relaxed = true)
            val interaction = mockk<Interaction>(relaxed = true)
            val failure = ResourceException("execute failed")
            every { factory.connection } returns connection
            every { connection.createInteraction() } returns interaction
            every { interaction.execute(any(), any(), any()) } throws failure
            every { interaction.close() } throws ResourceException("interaction close failed")
            every { connection.close() } throws ResourceException("connection close failed")

            val error = shouldThrow<ResourceException> { CicsDao(factory, 12).execute("K231CCTG", "REQUEST") }
            error shouldBe failure
            error.suppressed.size shouldBe 2
            verify(exactly = 1) { connection.close() }
        }
    })

internal fun testRoutingHeader(): MessageHeader =
    MessageHeader(
        requestQueueManager = "REQUESTQM",
        requestQueueName = "REQUESTQ",
        replyQueueManager = "REPLYQM",
        replyQueueName = "REPLYQ",
    )

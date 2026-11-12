package no.nav.sokos.skatt.trekk.oppdrag.proxy.cics

import com.ibm.mq.jakarta.jms.MQQueue
import com.ibm.mq.jakarta.jms.MQQueueConnectionFactory
import com.ibm.msg.client.jakarta.wmq.WMQConstants
import jakarta.jms.ConnectionFactory
import jakarta.jms.JMSContext
import jakarta.jms.Queue
import jakarta.jms.TextMessage

import no.nav.sokos.skatt.trekk.oppdrag.proxy.config.PropertiesConfig.MqProperties

interface LargeMessageGateway {
    fun send(message: String): String

    fun receive(messageId: String): String
}

class LargeMessageJmsDao(
    private val connectionFactory: ConnectionFactory,
    private val properties: MqProperties,
    private val requestQueue: Queue,
    private val replyQueue: Queue,
) : LargeMessageGateway {
    override fun send(message: String): String =
        connectionFactory.createContext(properties.username, properties.password, JMSContext.AUTO_ACKNOWLEDGE).use { context ->
            val request = context.createTextMessage(message)
            context.createProducer().setTimeToLive(properties.timeToLiveMs).send(requestQueue, request)
            requireNotNull(request.jmsMessageID) { "MQ did not assign a message ID" }.also(MqMessageId::toHeader)
        }

    override fun receive(messageId: String): String {
        MqMessageId.toHeader(messageId)
        return connectionFactory.createContext(properties.username, properties.password, JMSContext.AUTO_ACKNOWLEDGE).use { context ->
            context.createConsumer(replyQueue, "JMSMessageID='$messageId'").use { consumer ->
                val message = consumer.receive(properties.receiveTimeoutMs) ?: throw CicsTransportException("Timed out waiting for CICS MQ reply")
                if (message !is TextMessage) throw CicsTransportException("CICS MQ reply is not a text message")
                requireNotNull(message.text) { "Empty CICS MQ reply" }
            }
        }
    }

    companion object {
        fun create(properties: MqProperties): LargeMessageJmsDao {
            require(
                listOf(properties.host, properties.queueManager, properties.channel, properties.requestQueue, properties.replyQueue).all(String::isNotBlank),
            ) { "MQ connection is not configured" }
            val factory =
                MQQueueConnectionFactory().apply {
                    hostName = properties.host
                    port = properties.port
                    queueManager = properties.queueManager
                    channel = properties.channel
                    transportType = WMQConstants.WMQ_CM_CLIENT
                }
            val request = MQQueue(properties.requestQueue).apply { targetClient = WMQConstants.WMQ_CLIENT_NONJMS_MQ }
            return LargeMessageJmsDao(factory, properties, request, MQQueue(properties.replyQueue))
        }
    }
}

object MqMessageId {
    private val jmsPattern = Regex("ID:[0-9a-fA-F]{48}")
    private val headerPattern = Regex("[0-9a-fA-F]{48}")

    fun toHeader(messageId: String): String {
        require(jmsPattern.matches(messageId)) { "Invalid JMS message ID" }
        return messageId.drop(3)
    }

    fun fromHeader(messageId: String): String {
        require(headerPattern.matches(messageId)) { "Invalid MQMD message ID" }
        return "ID:$messageId"
    }
}

class CicsTransportException(
    message: String,
) : RuntimeException(message)

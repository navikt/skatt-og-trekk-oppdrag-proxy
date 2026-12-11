package no.nav.sokos.skatt.trekk.oppdrag.proxy.cics

import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.copybook.CopyBookMapper
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.copybook.Picture

data class MessageHeader(
    @Picture(index = 0, length = 8) val tjeneste: String? = "K231BWEB",
    @Picture(index = 1, length = 1) val replyUseMq: String? = "N",
    @Picture(index = 2, length = 48) val replyQueueManager: String? = null,
    @Picture(index = 3, length = 48) val replyQueueName: String? = null,
    @Picture(index = 4, length = 48) val replyQueueMessageId: String? = null,
    @Picture(index = 5, length = 1) val requestUseMq: String? = "N",
    @Picture(index = 6, length = 48) val requestQueueManager: String? = null,
    @Picture(index = 7, length = 48) val requestQueueName: String? = null,
    @Picture(index = 8, length = 48) val requestQueueMessageId: String? = null,
)

class CicsTransController(
    private val cics: CicsGateway,
    private val mq: LargeMessageGateway,
    private val requestHeader: MessageHeader,
    private val mapper: CopyBookMapper = CopyBookMapper(),
) {
    init {
        require(
            listOf(
                requestHeader.requestQueueManager,
                requestHeader.requestQueueName,
                requestHeader.replyQueueManager,
                requestHeader.replyQueueName,
            ).all { !it.isNullOrBlank() },
        ) { "CICS MQ routing is not configured" }
        mapper.serialize(requestHeader)
    }

    fun execute(message: String): String {
        val bytes = JavaStringRecord.encode(message)
        val largeRequest = bytes.size >= LARGE_MESSAGE_THRESHOLD
        val header =
            requestHeader.copy(
                tjeneste = "K231BWEB",
                replyUseMq = "N",
                replyQueueMessageId = null,
                requestUseMq = if (largeRequest) "J" else "N",
                requestQueueMessageId = if (largeRequest) MqMessageId.toHeader(mq.send(message)) else null,
            )
        val response = cics.execute("K231CCTG", mapper.serialize(header) + if (largeRequest) "" else message)
        if (response.length < HEADER_LENGTH) throw CicsTransportException("Truncated CICS dispatcher header")
        val responseHeader = mapper.deserialize(MessageHeader::class, response.substring(0, HEADER_LENGTH))
        return when (responseHeader.replyUseMq) {
            "J" -> mq.receive(MqMessageId.fromHeader(requireNotNull(responseHeader.replyQueueMessageId) { "Missing MQ reply ID" }))
            "N" -> response.substring(HEADER_LENGTH)
            else -> throw CicsTransportException("Invalid CICS MQ reply flag")
        }
    }

    companion object {
        const val HEADER_LENGTH = 298
        const val LARGE_MESSAGE_THRESHOLD = 10_000
    }
}

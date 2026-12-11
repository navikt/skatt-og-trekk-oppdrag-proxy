package no.nav.sokos.skatt.trekk.oppdrag.proxy.cics

import java.time.Clock
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

import kotlin.reflect.KClass
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.copybook.CopyBookMapper
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.CicsRequest
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.CicsResponse
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M760Request
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M761Response
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M770Request
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M771Response
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M780Request
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M781Response
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M782Request
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M783Response
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M785Request
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M786Response
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M792Request
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M793Response
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M810Request
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M811Response
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M841InnRequest
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M841Response
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M870Request
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M871Response
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K469MMEL
import no.nav.sokos.skatt.trekk.oppdrag.proxy.config.PropertiesConfig

class SkattOgTrekkCicsClientService(
    private val controller: CicsTransController,
    private val mapper: CopyBookMapper = CopyBookMapper(),
    private val clock: Clock = Clock.systemDefaultZone(),
) {
    constructor() : this(createController())

    suspend fun sokSkattOgTrekk(request: K231M760Request): K231M761Response = execute(request, "760", K231M761Response::class)

    suspend fun hentTrekkdetaljer(request: K231M770Request): K231M771Response = execute(request, "770", K231M771Response::class)

    suspend fun hentVedtak(request: K231M780Request): K231M781Response = execute(request, "780", K231M781Response::class)

    suspend fun oppdaterVedtak(request: K231M782Request): K231M783Response {
        require(request.trekkvedtak.none { it.aksjonsKode == "NY" && it.kodeTrekktype != "FRIS" && it.fagomraader.isEmpty() }) {
            "Nye trekkvedtak utenom FRIS krever minst ett fagomraade"
        }
        return execute(request, "782", K231M783Response::class)
    }

    suspend fun hentMaksbelop(request: K231M785Request): K231M786Response = execute(request, "785", K231M786Response::class)

    suspend fun behandleNegativeTrekk(request: K231M792Request): K231M793Response = execute(request, "792", K231M793Response::class)

    suspend fun hentForpliktelser(request: K231M810Request): K231M811Response = execute(request, "810", K231M811Response::class)

    suspend fun hentEffektuerteTrekk(request: K231M870Request): K231M871Response = execute(request, "870", K231M871Response::class)

    suspend fun kvitterTrekkhendelse(request: K231M841InnRequest): K231M841Response = execute(request, "841", K231M841Response::class)

    private suspend fun <T : CicsResponse> execute(
        request: CicsRequest,
        recordId: String,
        responseType: KClass<T>,
    ): T =
        withContext(Dispatchers.IO) {
            require(!request.header.brukerid.isNullOrBlank()) { "CICS request requires brukerid" }
            val serialized = mapper.serialize(request)
            require(serialized.substring(41, 44) == recordId) { "Unexpected CICS request record ID" }
            val now = LocalDateTime.now(clock)
            val header =
                request.header.copy(
                    kodeAksjon = request.header.kodeAksjon ?: "TREKK",
                    kilde = request.header.kilde ?: "INFO",
                    lengde = serialized.length,
                    dato = request.header.dato ?: now.format(DateTimeFormatter.BASIC_ISO_DATE),
                    tid = request.header.tid ?: now.format(DateTimeFormatter.ofPattern("HHmmss")),
                )
            val response = controller.execute(mapper.serialize(header) + serialized.substring(41))
            if (response.length < 269) throw CicsTransportException("Truncated CICS response")
            val status = mapper.deserialize(K469MMEL::class, response.substring(41, 269))
            if (status.kodeMelding.isNullOrBlank()) throw CicsTransportException("Missing CICS response status")
            if (status.alvorlighetsgrad !in setOf("00", "04") && status.kodeMelding != "B760008W") {
                throw CicsBusinessException(status)
            }
            mapper.deserialize(responseType, response)
        }

    companion object {
        private fun createController(): CicsTransController {
            val mq = PropertiesConfig.mqProperties
            return CicsTransController(
                CicsDao.create(PropertiesConfig.cicsProperties),
                LargeMessageJmsDao.create(mq),
                MessageHeader(
                    requestQueueManager = mq.requestQueueManager,
                    requestQueueName = mq.requestQueue,
                    replyQueueManager = mq.replyQueueManager,
                    replyQueueName = mq.replyQueue,
                ),
            )
        }
    }
}

class CicsBusinessException(
    val tilbakemelding: K469MMEL,
) : RuntimeException("Oppdrag rejected CICS request")

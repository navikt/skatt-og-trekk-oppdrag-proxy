package no.nav.sokos.skatt.trekk.oppdrag.proxy.api

import io.ktor.server.plugins.BadRequestException
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.post
import io.ktor.server.routing.route

import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.SkattOgTrekkCicsClientService
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.copybook.CopyBookMapper
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.CicsRequest
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M760Request
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M770Request
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M780Request
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M782Request
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M785Request
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M792Request
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M810Request
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M841InnRequest
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M870Request

const val API_BASE_PATH = "/api/v1"

fun Route.cicsApi(service: () -> SkattOgTrekkCicsClientService) {
    route("$API_BASE_PATH/cics") {
        cicsPost("skatt-og-trekk/sok") { request: K231M760Request -> service().sokSkattOgTrekk(request) }
        cicsPost("trekkdetaljer") { request: K231M770Request -> service().hentTrekkdetaljer(request) }
        cicsPost("vedtak/hent") { request: K231M780Request -> service().hentVedtak(request) }
        cicsPost("vedtak/oppdater") { request: K231M782Request -> service().oppdaterVedtak(request) }
        cicsPost("maksbelop") { request: K231M785Request -> service().hentMaksbelop(request) }
        cicsPost("negative-trekk/behandle") { request: K231M792Request -> service().behandleNegativeTrekk(request) }
        cicsPost("forpliktelser") { request: K231M810Request -> service().hentForpliktelser(request) }
        cicsPost("effektuerte-trekk") { request: K231M870Request -> service().hentEffektuerteTrekk(request) }
        cicsPost("trekkhendelser/kvitter") { request: K231M841InnRequest -> service().kvitterTrekkhendelse(request) }
    }
}

private inline fun <reified Request : CicsRequest, reified Response : Any> Route.cicsPost(
    path: String,
    crossinline execute: suspend (Request) -> Response,
) {
    post(path) {
        val request = call.receive<Request>()
        require(!request.header.brukerid.isNullOrBlank()) { "CICS request requires brukerid" }
        try {
            CopyBookMapper().serialize(request)
        } catch (_: ArithmeticException) {
            throw BadRequestException("Invalid decimal scale")
        }
        call.respond(execute(request))
    }
}

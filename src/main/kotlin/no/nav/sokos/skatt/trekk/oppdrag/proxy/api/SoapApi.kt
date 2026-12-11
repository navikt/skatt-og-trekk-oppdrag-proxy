package no.nav.sokos.skatt.trekk.oppdrag.proxy.api

import io.ktor.http.ContentType
import io.ktor.server.plugins.UnsupportedMediaTypeException
import io.ktor.server.request.contentType
import io.ktor.server.request.receiveText
import io.ktor.server.response.respondText
import io.ktor.server.routing.Route
import io.ktor.server.routing.post
import io.ktor.server.routing.route

import no.nav.okonomi.skatteopplysningv110.Skatteopplysning
import no.nav.okonomi.skatteopplysningv110.SkatteopplysningsParametere
import no.nav.okonomi.skatteopplysningv200.LagreEtterbetalingTidligereAarRequest
import no.nav.okonomi.skatteopplysningv200.OmregnSkattRequest
import no.nav.okonomi.skatteopplysningv200.OppdaterSkattetrekkvedtakRequest
import no.nav.okonomi.skatteopplysningv200.PingRequest
import no.nav.sokos.skatt.trekk.oppdrag.proxy.soap.SkatteopplysningV110ClientService
import no.nav.sokos.skatt.trekk.oppdrag.proxy.soap.SkatteopplysningV200ClientService

fun Route.soapApi(
    v110: () -> SkatteopplysningV110ClientService,
    v200: () -> SkatteopplysningV200ClientService,
) {
    val xml110 = SoapXml("110")
    val xml200 = SoapXml("200")
    route("$API_BASE_PATH/soap/v110") {
        xmlPost<SkatteopplysningsParametere, _>("skatteopplysninger/hent", xml110, "hentSkatteopplysningRequest", "hentSkatteopplysningResponse") {
            v110().hentSkatteopplysning(it)
        }
        xmlPost<Skatteopplysning, _>("skatteopplysninger/lagre", xml110, "lagreSkatteopplysningRequest", "lagreSkatteopplysningResponse") {
            v110().lagreSkatteopplysning(it)
        }
    }
    route("$API_BASE_PATH/soap/v200") {
        xmlPost<String, _>("skattevedtak/hent", xml200, "debitor", "hentSkattevedtakResponse") {
            require(it.matches(Regex("[0-9]{11}"))) { "Debitor must contain 11 digits" }
            v200().hentSkattevedtak(it)
        }
        xmlPost<String, _>("skattevedtak/historikk", xml200, "debitor", "hentSkattevedtakResponse") {
            require(it.matches(Regex("[0-9]{11}"))) { "Debitor must contain 11 digits" }
            v200().hentHistoriskeSkattevedtak(it)
        }
        xmlPost<OppdaterSkattetrekkvedtakRequest, _>("skattetrekkvedtak/oppdater", xml200, "oppdaterSkattetrekkvedtakRequest", "tilbakemelding") {
            v200().oppdatereSkattetrekkvedtak(it)
        }
        xmlPost<LagreEtterbetalingTidligereAarRequest, _>("etterbetalinger/lagre", xml200, "lagreEtterbetalingTidligereAarRequest", "tilbakemelding") {
            v200().lagreEtterbetalingTidligereAar(it)
        }
        xmlPost<OmregnSkattRequest, _>("skatt/omregn", xml200, "omregnSkattRequest", "tilbakemelding") {
            v200().omregnSkatt(it)
        }
        xmlPost<PingRequest, _>("ping", xml200, "ping", "pingResponse") {
            v200().ping(it)
        }
    }
}

private inline fun <reified Request : Any, reified Response : Any> Route.xmlPost(
    path: String,
    xml: SoapXml,
    requestName: String,
    responseName: String,
    crossinline execute: suspend (Request) -> Response,
) {
    post(path) {
        if (!call.request.contentType().match(ContentType.Application.Xml)) throw UnsupportedMediaTypeException(ContentType.Application.Xml)
        val request = xml.decode(call.receiveText(), requestName, Request::class.java)
        call.respondText(xml.encode(execute(request), responseName, Response::class.java), ContentType.Application.Xml)
    }
}

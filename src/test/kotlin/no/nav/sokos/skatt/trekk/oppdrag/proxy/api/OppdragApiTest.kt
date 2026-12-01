package no.nav.sokos.skatt.trekk.oppdrag.proxy.api

import java.math.BigDecimal
import java.time.LocalDate

import kotlinx.serialization.encodeToString

import com.atlassian.oai.validator.restassured.OpenApiValidationFilter
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import io.ktor.http.HttpStatusCode
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.routing.routing
import io.mockk.clearMocks
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.restassured.RestAssured.given
import jakarta.xml.ws.WebServiceException

import no.nav.okonomi.skatteopplysningv110.Melding
import no.nav.okonomi.skatteopplysningv110.Skatteopplysning
import no.nav.okonomi.skatteopplysningv200.HentSkattevedtakResponse
import no.nav.okonomi.skatteopplysningv200.PingResponse
import no.nav.okonomi.skatteopplysningv200.Tilbakemelding
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.CicsBusinessException
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.SkattOgTrekkCicsClientService
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M740
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M760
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
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231MHEA
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K469MMEL
import no.nav.sokos.skatt.trekk.oppdrag.proxy.config.commonConfig
import no.nav.sokos.skatt.trekk.oppdrag.proxy.config.jsonConfig
import no.nav.sokos.skatt.trekk.oppdrag.proxy.soap.SkatteopplysningV110ClientService
import no.nav.sokos.skatt.trekk.oppdrag.proxy.soap.SkatteopplysningV200ClientService

internal class OppdragApiTest :
    FunSpec({
        val cics = mockk<SkattOgTrekkCicsClientService>()
        val v110 = mockk<SkatteopplysningV110ClientService>()
        val v200 = mockk<SkatteopplysningV200ClientService>()
        val server =
            embeddedServer(Netty, port = 0) {
                commonConfig()
                routing {
                    cicsApi { cics }
                    soapApi({ v110 }, { v200 })
                }
            }
        var port = 0
        val validation = OpenApiValidationFilter("openapi/skatt-og-trekk-oppdrag-proxy-v1-swagger.yaml")
        val header = K231MHEA(brukerid = "TEST")

        beforeSpec {
            server.start()
            port =
                server.engine
                    .resolvedConnectors()
                    .first()
                    .port
        }
        afterSpec { server.stop(0, 0) }
        beforeTest { clearMocks(cics, v110, v200) }

        fun post(
            path: String,
            body: String,
            contentType: String = "application/json",
            status: Int = 200,
        ): String {
            val request = given().port(port).contentType(contentType).body(body)
            if (status == 200) request.filter(validation)
            return request
                .post("$API_BASE_PATH/$path")
                .then()
                .statusCode(status)
                .extract()
                .asString()
        }

        val cases =
            listOf(
                cicsCase("skatt-og-trekk/sok", K231M760Request(header, K231M760(debitorOffnr = "00000000000")), K231M761Response()) { cics.sokSkattOgTrekk(it) },
                cicsCase("trekkdetaljer", K231M770Request(header), K231M771Response()) { cics.hentTrekkdetaljer(it) },
                cicsCase("vedtak/hent", K231M780Request(header), K231M781Response()) { cics.hentVedtak(it) },
                cicsCase("vedtak/oppdater", K231M782Request(header), K231M783Response()) { cics.oppdaterVedtak(it) },
                cicsCase("maksbelop", K231M785Request(header), K231M786Response()) { cics.hentMaksbelop(it) },
                cicsCase("negative-trekk/behandle", K231M792Request(header), K231M793Response()) { cics.behandleNegativeTrekk(it) },
                cicsCase("forpliktelser", K231M810Request(header), K231M811Response()) { cics.hentForpliktelser(it) },
                cicsCase("effektuerte-trekk", K231M870Request(header), K231M871Response()) { cics.hentEffektuerteTrekk(it) },
                cicsCase("trekkhendelser/kvitter", K231M841InnRequest(header), K231M841Response()) { cics.kvitterTrekkhendelse(it) },
            )
        cases.forEach { case ->
            test("CICS ${case.path} sender riktig request og serialiserer svaret") {
                case.stub()
                jsonConfig.parseToJsonElement(post("cics/${case.path}", case.body)) shouldBe
                    jsonConfig.parseToJsonElement(case.response)
                case.verify()
            }
        }

        test("CICS bevarer presise belop og ISO-datoer i begge retninger") {
            val request = K231M782Request(header, maksBelop = listOf(K231M740(belopMaxNumeric = BigDecimal("123456789.01"), datoRegistrert = LocalDate.parse("2026-01-02"))))
            val response = K231M783Response(maksBelop = request.maksBelop)
            coEvery { cics.oppdaterVedtak(request) } returns response
            val result = post("cics/vedtak/oppdater", jsonConfig.encodeToString(request))
            jsonConfig.decodeFromString<K231M783Response>(result) shouldBe response
            coVerify(exactly = 1) { cics.oppdaterVedtak(request) }
        }

        listOf("""{}""", """{"header":{"brukerid":"FOR-LANG-ID"}}""", """{"header":{"brukerid":"TEST"},"k231M760":{"id":"760","antall":"ugyldig"}}""").forEachIndexed { index, body ->
            test("ugyldig CICS-request $index avvises for klienten kalles") {
                post("cics/skatt-og-trekk/sok", body, status = 400)
                coVerify(exactly = 0) { cics.sokSkattOgTrekk(any()) }
            }
        }

        test("CICS forretningsfeil returnerer 422 uten sensitiv melding") {
            coEvery { cics.hentVedtak(any()) } throws CicsBusinessException(K469MMEL(beskrMelding = "sensitiv-detalj"))
            post("cics/vedtak/hent", jsonConfig.encodeToString(K231M780Request(header)), status = 422) shouldNotContain "sensitiv-detalj"
        }

        test("SOAP v110 hent deserialiserer XML og returnerer XML") {
            coEvery { v110.hentSkatteopplysning(any()) } returns Skatteopplysning().apply { isSlaaAvAutomatiskValgAvDel = true }
            val result =
                post(
                    "soap/v110/skatteopplysninger/hent",
                    xml("110", "hentSkatteopplysningRequest", "<debitorOffNr>00000000000</debitorOffNr><historikk>true</historikk>"),
                    "application/xml",
                )
            result shouldContain "<slaaAvAutomatiskValgAvDel>true</slaaAvAutomatiskValgAvDel>"
            coVerify(exactly = 1) { v110.hentSkatteopplysning(match { it.debitorOffNr == "00000000000" && it.isHistorikk }) }
        }

        test("SOAP v110 lagre sender skatteopplysning til lagreklienten") {
            coEvery { v110.lagreSkatteopplysning(any()) } returns Melding().apply { kode = "OK" }
            post(
                "soap/v110/skatteopplysninger/lagre",
                xml(
                    "110",
                    "lagreSkatteopplysningRequest",
                    "<slaaAvAutomatiskValgAvDel>true</slaaAvAutomatiskValgAvDel><returmelding><kode>OK</kode><alvorlighetsgrad>00</alvorlighetsgrad><beskrivelse>OK</beskrivelse></returmelding>",
                ),
                "application/xml",
            ) shouldContain
                "<kode>OK</kode>"
            coVerify(exactly = 1) { v110.lagreSkatteopplysning(match { it.isSlaaAvAutomatiskValgAvDel }) }
        }

        listOf(false, true).forEach { historical ->
            test("SOAP v200 henter skattevedtak med historikk=$historical") {
                coEvery { v200.hentSkattevedtak(any()) } returns HentSkattevedtakResponse()
                coEvery { v200.hentHistoriskeSkattevedtak(any()) } returns HentSkattevedtakResponse()
                post(
                    "soap/v200/skattevedtak/${if (historical) "historikk" else "hent"}",
                    xml("200", "debitor", "00000000000"),
                    "application/xml",
                ) shouldContain "hentSkattevedtakResponse"
                coVerify(exactly = if (historical) 0 else 1) { v200.hentSkattevedtak("00000000000") }
                coVerify(exactly = if (historical) 1 else 0) { v200.hentHistoriskeSkattevedtak("00000000000") }
            }
        }

        test("SOAP v200 oppdaterer skattetrekkvedtak") {
            coEvery { v200.oppdatereSkattetrekkvedtak(any()) } returns Tilbakemelding().apply { returKode = "00" }
            post(
                "soap/v200/skattetrekkvedtak/oppdater",
                xml(
                    "200",
                    "oppdaterSkattetrekkvedtakRequest",
                    "<t1Trekkvedtak><kodeTrekktype>SKAT</kodeTrekktype><tiltakssone>false</tiltakssone><kilde>TEST</kilde><tilleggsopplysning/><kodeTrekkstatus>AKT</kodeTrekkstatus><brukerOverstyr>false</brukerOverstyr></t1Trekkvedtak><offnr>00000000000</offnr><brukerId>TEST</brukerId><antallIBruk>0</antallIBruk><trekkvedtakAngitt>N</trekkvedtakAngitt>",
                ),
                "application/xml",
            ) shouldContain
                "<returKode>00</returKode>"
            coVerify(exactly = 1) { v200.oppdatereSkattetrekkvedtak(match { it.offnr == "00000000000" && it.t1Trekkvedtak.kodeTrekktype == "SKAT" }) }
        }

        test("SOAP v200 lagrer etterbetaling") {
            coEvery { v200.lagreEtterbetalingTidligereAar(any()) } returns Tilbakemelding().apply { returKode = "00" }
            post(
                "soap/v200/etterbetalinger/lagre",
                xml(
                    "200",
                    "lagreEtterbetalingTidligereAarRequest",
                    "<etterbetalingSkattevedtak><trekkvedtakId>42</trekkvedtakId><kodeFaggruppe>PEN</kodeFaggruppe><aarTrekkperFom>2024</aarTrekkperFom><aarTrekkperTom>2025</aarTrekkperTom><typeSatsEtterbet>PROS</typeSatsEtterbet><sats>12.50</sats><feilreg>false</feilreg><brukerId>TEST</brukerId><tidspktReg>2026-01-02-12.00.00.000000</tidspktReg></etterbetalingSkattevedtak>",
                ),
                "application/xml",
            ) shouldContain
                "<returKode>00</returKode>"
            coVerify(exactly = 1) { v200.lagreEtterbetalingTidligereAar(match { it.etterbetalingSkattevedtak.sats == BigDecimal("12.50") }) }
        }

        test("SOAP v200 omregner skatt med dato og bruker") {
            coEvery { v200.omregnSkatt(any()) } returns Tilbakemelding().apply { returKode = "00" }
            post(
                "soap/v200/skatt/omregn",
                xml(
                    "200",
                    "omregnSkattRequest",
                    "<trekkvedtakId>42</trekkvedtakId><datoFom>2026-01-02</datoFom><brukerId>TEST</brukerId>",
                ),
                "application/xml",
            ) shouldContain "<returKode>00</returKode>"
            coVerify(exactly = 1) { v200.omregnSkatt(match { it.trekkvedtakId == 42L && it.datoFom.toXMLFormat() == "2026-01-02" && it.brukerId == "TEST" }) }
        }

        test("SOAP v200 ping kaller ping-operasjonen") {
            coEvery { v200.ping(any()) } returns PingResponse()
            post("soap/v200/ping", xml("200", "ping", ""), "application/xml") shouldContain "pingResponse"
            coVerify(exactly = 1) { v200.ping(any()) }
        }

        listOf(
            "<broken",
            xml("200", "omregnSkattRequest", "<trekkvedtakId>42</trekkvedtakId>"),
            xml("110", "omregnSkattRequest", ""),
            """<!DOCTYPE request [<!ENTITY xxe SYSTEM "file:///must-not-be-read">]>""" + xml("200", "omregnSkattRequest", "&xxe;"),
        ).forEachIndexed { index, body ->
            test("ugyldig eller usikker SOAP XML $index avvises uten tjenestekall") {
                post("soap/v200/skatt/omregn", body, "application/xml", 400)
                coVerify(exactly = 0) { v200.omregnSkatt(any()) }
            }
        }

        test("SOAP krever application/xml") {
            post("soap/v200/ping", "{}", status = 415)
            coVerify(exactly = 0) { v200.ping(any()) }
        }

        test("SOAP-feil gir 502 uten sensitiv melding og uten gjentatt kall") {
            coEvery { v200.ping(any()) } throws WebServiceException("sensitiv-detalj")
            post("soap/v200/ping", xml("200", "ping", ""), "application/xml", HttpStatusCode.BadGateway.value) shouldNotContain "sensitiv-detalj"
            coVerify(exactly = 1) { v200.ping(any()) }
        }
    })

private data class CicsCase(
    val path: String,
    val body: String,
    val response: String,
    val stub: () -> Unit,
    val verify: () -> Unit,
)

private inline fun <reified Request : Any, reified Response : Any> cicsCase(
    path: String,
    request: Request,
    response: Response,
    crossinline execute: suspend (Request) -> Response,
): CicsCase =
    CicsCase(
        path,
        jsonConfig.encodeToString(request),
        jsonConfig.encodeToString(response),
        { coEvery { execute(request) } returns response },
        { coVerify(exactly = 1) { execute(request) } },
    )

private fun xml(
    version: String,
    root: String,
    body: String,
): String = """<ns:$root xmlns:ns="http://okonomi.nav.no/Skatteopplysningv$version/">$body</ns:$root>"""

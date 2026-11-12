package no.nav.sokos.skatt.trekk.oppdrag.proxy.cics

import java.math.BigDecimal
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify

import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.CicsResponse
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M760
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M760Request
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M761Response
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M770
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M770Request
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M771Response
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M780
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M780Request
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M781Response
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M782Request
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M783Response
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M785Request
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M786Response
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M792
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M792Request
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M810
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M810Request
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M811Response
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M841
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M841InnRequest
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M841Response
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M870
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M870Request
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M871Response
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231MHEA
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.SearchMaksBelop
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.Trekkvedtak

internal class SkattOgTrekkCicsClientServiceTest :
    FunSpec({
        val header = K231MHEA(brukerid = "ZTEST")
        val from = LocalDate.of(2026, 1, 1)
        val to = LocalDate.of(2026, 1, 31)
        val paging = "J" + n(42, 10) + a(null, 11)
        val requestCases =
            listOf(
                OperationCase(
                    "K231M760",
                    "76000000" + a("00000000000", 11) + a(null, 24) + a(null, 4) + a("TEST", 4) + a(null, 21) + "NN" + n(0, 10),
                    paging + "76100001" +
                        n(42, 10) + a("00000000000", 11) + a(null, 30) + a(null, 11) + a(null, 11) +
                        a(null, 30) + a(null, 4) + a(null, 20) + a(null, 8) + a(null, 8) +
                        a(null, 4) + a(null, 20) + a(null, 30) + a(null, 4) + a(null, 20) +
                        n(12345, 11) + a(null, 11) + a(null, 11) + a(null, 13) + a(null, 11) + "N",
                    {
                        it.sokSkattOgTrekk(
                            K231M760Request(header, K231M760(debitorOffnr = "00000000000", kodeTrekktype = "TEST", visEndringer = "N", avsluttede = "N")),
                        )
                    },
                    {
                        val result = it as K231M761Response
                        result.paging.flere shouldBe "J"
                        result.paging.sisteId shouldBe n(42, 10)
                        result.searchResultVO
                            ?.k231M761Coll
                            ?.single()
                            ?.trekkvedtakId shouldBe 42L
                        result.searchResultVO
                            ?.k231M761Coll
                            ?.single()
                            ?.sats shouldBe BigDecimal("123.45")
                    },
                ),
                OperationCase(
                    "K231M770",
                    "77000001" + n(42, 10) + "20260101202601311234",
                    "77100001" +
                        a("00000000000", 11) + a(null, 11) + a(null, 2) + a(null, 30) + a(null, 4) +
                        a(null, 40) + "2026010120260131" + a(null, 4) + "20260102" +
                        a(null, 8) + a(null, 20) + n(42, 9) + a("0000000012345", 13) +
                        "1234" + a(null, 4) + n(1, 2) + "N",
                    { it.hentTrekkdetaljer(K231M770Request(header, K231M770(trekkvedtakId = 42, datoPostertFom = from, datoPostertTom = to, behandlTknr = "1234"))) },
                    {
                        val row = (it as K231M771Response).searchResultVO?.k231M771Coll?.single()
                        row?.bilagsnrUr shouldBe 42
                        row?.belopTrukket shouldBe "0000000012345"
                        row?.datoTrekkperTom shouldBe to
                    },
                ),
                OperationCase(
                    "HENTVEDTAK",
                    "78000001" + n(42, 10) + a(null, 11 + 11 + 2 + 11 + 4 + 8 + 30) + "N" + a(null, 61),
                    "",
                    { it.hentVedtak(K231M780Request(header, K231M780(trekkvedtakId = 42, visEndringer = "N"))) },
                    { (it as K231M781Response).trekkvedtak shouldBe emptyList() },
                ),
                OperationCase(
                    "OPPDATERVEDTAK",
                    "78200001999",
                    n(42, 10),
                    { it.oppdaterVedtak(K231M782Request(header)) },
                    { (it as K231M783Response).dummy.trekkvedtakId shouldBe 42L },
                ),
                OperationCase(
                    "HENTMAKSBELOP",
                    "78500001" + "00000000000" + "N",
                    "740" + "00000000000" + n(123456, 11) + "MND " + "N" + a("ZTEST", 8) + "20260101" + "N",
                    { it.hentMaksbelop(K231M785Request(header, SearchMaksBelop(debitorOffnr = "00000000000", visEndringer = "N"))) },
                    { (it as K231M786Response).k231m740VOs.single().belopMaxNumeric shouldBe BigDecimal("1234.56") },
                ),
                OperationCase(
                    "K231M792",
                    "79200001" + n(42, 10) + "12342026010120260131",
                    "",
                    { it.behandleNegativeTrekk(K231M792Request(header, K231M792(trekkvedtakId = 42, behandlendeEnhet = "1234", trukketFom = from, trukketTom = to))) },
                ),
                OperationCase(
                    "K231M810",
                    "81000001" + "00000000000" + a(null, 4) + "JNA" + n(24, 10) + a(null, 11 + 24 + 100 + 11),
                    paging + "81100001" + forpliktelseRow(50),
                    { it.hentForpliktelser(K231M810Request(header, K231M810(kreditorOffNr = "00000000000", visDetaljer = "J", sortering = "N", presentasjon = "A", hentFraNr = 24))) },
                    {
                        val row = (it as K231M811Response).k231M811s.single()
                        row.belop shouldBe BigDecimal("1234.56")
                        row.trukketDato shouldBe from
                        row.klassifikasjon shouldBe "KODE"
                    },
                ),
                OperationCase(
                    "K231M870",
                    "87000001" + "00000000000" + a(null, 4) + "JNA" + n(24, 10) + a(null, 11 + 16 + 40 + 11 + 10),
                    paging + "87100001" + forpliktelseRow(20) + a("OPPGJOR", 10) + "VENT20260102",
                    { it.hentEffektuerteTrekk(K231M870Request(header, K231M870(kreditorOffNr = "00000000000", visDetaljer = "J", sortering = "N", presentasjon = "A", hentFraNr = 24))) },
                    {
                        val row = (it as K231M871Response).k231M871Coll.single()
                        row.oppgjorsId shouldBe "OPPGJOR"
                        row.kodeVenteStatusDato shouldBe LocalDate.of(2026, 1, 2)
                    },
                ),
                OperationCase(
                    "K231M841Inn",
                    "84100001" + n(42, 10) + a(null, 11 + 30 + 11 + 30 + 4 + 20 + 8 + 8 + 4 + 20 + 12 + 4 + 20 + 8 + 1) + "J",
                    paging + "84100001" +
                        a("42", 10) + a(null, 11 + 30 + 11 + 30 + 4 + 20 + 8 + 8 + 4 + 20) +
                        n(123456, 12) + "TYPE" + a(null, 20) + "20260102NJ",
                    { it.kvitterTrekkhendelse(K231M841InnRequest(header, K231M841(trekkvedtakId = 42, kvittertNaa = "J"))) },
                    {
                        val row = (it as K231M841Response).trekkhendelser.single()
                        row.trekkvedtakId shouldBe "42"
                        row.belopSaldotrekk shouldBe BigDecimal("1234.56")
                        row.kvittertNaa shouldBe "J"
                    },
                ),
            )

        requestCases.forEach { case ->
            test("${case.name} mapper foresporsel og svar etter den gamle fastlengdekontrakten") {
                val cics = mockk<CicsGateway>()
                every { cics.execute("K231CCTG", any()) } returns dispatcherReply(commonReply() + case.response)
                val client = testClient(cics)

                val response = case.call(client)
                response.tilbakemelding.kodeMelding shouldBe "OK"
                case.check(response)

                val expectedRequest = requestHeader(41 + case.request.length) + case.request
                verify(exactly = 1) { cics.execute("K231CCTG", match { it.substring(298) == expectedRequest }) }
            }
        }

        test("leser kort feilsvar for detaljoperasjoner uten aa forsoke manglende dataposter") {
            val cics = mockk<CicsGateway>()
            every { cics.execute(any(), any()) } returns dispatcherReply(commonReply("B780001I", "08"))
            val client = testClient(cics)

            val error = shouldThrow<CicsBusinessException> { client.hentVedtak(K231M780Request(header)) }
            error.tilbakemelding.kodeMelding shouldBe "B780001I"
            error.tilbakemelding.alvorlighetsgrad shouldBe "08"
        }

        test("beholder advarsler og paging uten aa starte ekstra kall") {
            val cics = mockk<CicsGateway>()
            every { cics.execute(any(), any()) } returns dispatcherReply(commonReply("B760008W", "08") + paging)
            val response = testClient(cics).sokSkattOgTrekk(K231M760Request(header))
            response.paging.flere shouldBe "J"
            response.tilbakemelding.kodeMelding shouldBe "B760008W"
            verify(exactly = 1) { cics.execute(any(), any()) }
        }

        test("validerer fagomraade for nye trekk, med unntak for FRIS") {
            val cics = mockk<CicsGateway>()
            val client = testClient(cics)
            shouldThrow<IllegalArgumentException> {
                client.oppdaterVedtak(K231M782Request(header, trekkvedtak = listOf(Trekkvedtak(aksjonsKode = "NY", kodeTrekktype = "TEST"))))
            }
            verify(exactly = 0) { cics.execute(any(), any()) }

            every { cics.execute(any(), any()) } returns dispatcherReply(commonReply() + n(42, 10))
            client.oppdaterVedtak(K231M782Request(header, trekkvedtak = listOf(Trekkvedtak(aksjonsKode = "NY", kodeTrekktype = "FRIS")))).dummy.trekkvedtakId shouldBe 42L
        }

        test("avviser manglende bruker og foretar aldri retry etter transportfeil ved oppdatering") {
            val cics = mockk<CicsGateway>()
            val client = testClient(cics)
            shouldThrow<IllegalArgumentException> { client.behandleNegativeTrekk(K231M792Request()) }
            verify(exactly = 0) { cics.execute(any(), any()) }
            every { cics.execute(any(), any()) } throws CicsTransportException("transport failed")
            shouldThrow<CicsTransportException> { client.behandleNegativeTrekk(K231M792Request(header)) }
            verify(exactly = 1) { cics.execute(any(), any()) }
        }
    })

private data class OperationCase(
    val name: String,
    val request: String,
    val response: String,
    val call: suspend (SkattOgTrekkCicsClientService) -> CicsResponse,
    val check: (CicsResponse) -> Unit = {},
)

internal fun a(
    value: String?,
    length: Int,
): String = (value ?: "").padEnd(length)

internal fun n(
    value: Int,
    length: Int,
): String = value.toString().padStart(length, '0')

internal fun requestHeader(length: Int): String = "TREKK   INFOZTEST   " + n(length, 7) + "20260102030405"

internal fun commonReply(
    code: String = "OK",
    severity: String = "00",
): String = requestHeader(269) + a("OPPDRAG", 8) + a(code, 8) + severity + a(null, 75 + 4 + 5 + 80 + 4 + 4 + 8 + 30)

private fun dispatcherReply(message: String): String = "K231BWEBN" + " ".repeat(289) + message

private fun forpliktelseRow(classificationLength: Int): String =
    "1234" + a("TESTENHET", 25) + a(null, 11 + 25 + 11 + 25) + "000001234,56" +
        "20260101" + a("42", 9) + a("24", 9) + "20260102" + a(null, 11) +
        "2026010120260131" + "J" + a("KODE", classificationLength)

private fun testClient(cics: CicsGateway): SkattOgTrekkCicsClientService =
    SkattOgTrekkCicsClientService(
        CicsTransController(cics, mockk(), testRoutingHeader()),
        clock = Clock.fixed(Instant.parse("2026-01-02T03:04:05Z"), ZoneOffset.UTC),
    )

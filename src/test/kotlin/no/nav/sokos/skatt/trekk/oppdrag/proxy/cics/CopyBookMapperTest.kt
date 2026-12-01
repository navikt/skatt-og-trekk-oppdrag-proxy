package no.nav.sokos.skatt.trekk.oppdrag.proxy.cics

import java.math.BigDecimal
import java.time.LocalDate

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotContain

import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.copybook.CopyBookException
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.copybook.CopyBookMapper
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.Fagomraade
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M740
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M781Response
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M782Request
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M811Response
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.OmregSkattDate
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.Periode
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.Trekkvedtak

internal class CopyBookMapperTest :
    FunSpec({
        val mapper = CopyBookMapper()

        test("skriver 715, nestede 720/725/730 og 740 med riktige bredder, avsluttet med 999") {
            val request =
                K231M782Request(
                    omregSkattDateVO = OmregSkattDate(trekkvedtakId = 42, datoReberegnesFom = LocalDate.of(2026, 1, 1)),
                    trekkvedtak =
                        listOf(
                            Trekkvedtak(
                                trekkvedtakId = 42,
                                kodeTrekktype = "TEST",
                                perioder =
                                    listOf(
                                        Periode(periodeFom = LocalDate.of(2026, 1, 1), sats = BigDecimal("123.45")),
                                        Periode(periodeFom = LocalDate.of(2026, 2, 1), sats = BigDecimal("-12.34")),
                                    ),
                                fagomraader = listOf(Fagomraade(kodeFagomraade = "TEST")),
                            ),
                        ),
                    maksBelop = listOf(K231M740(belopMaxNumeric = BigDecimal("1000.00"))),
                )
            val parent =
                "720" + a(null, 4) + n(42, 10) + n(0, 4) + a(null, 11 + 30 + 35 + 11 + 2 + 11 + 30) +
                    "TEST" + a(null, 20 + 8 + 8 + 4 + 20 + 30 + 26 + 2 + 4 + 20) +
                    n(0, 11) + n(0, 11) + a(null, 8 + 11 + 13 + 8 + 8 + 1) +
                    n(0, 11) + a(null, 1 + 26 + 1 + 11 + 50)
            val first = "72520260101" + n(0, 4) + a(null, 8) + n(12345, 11) + a(null, 1 + 8 + 8 + 1 + 1 + 1)
            val second = "72520260201" + n(0, 4) + a(null, 8) + "-0000001234" + a(null, 1 + 8 + 8 + 1 + 1 + 1)
            val fag = "730" + n(0, 10) + a(null, 4) + a("TEST", 8) + a(null, 20 + 1 + 8 + 8 + 1)
            val maks = "740" + a(null, 11) + n(100000, 11) + a(null, 4 + 1 + 8 + 8 + 1)
            val records = parent + first + second + fag + maks

            mapper.serialize(request).substring(41) shouldBe "78200001715" + n(42, 10) + "20260101" + records + "999"

            val parsed = mapper.deserialize(K231M781Response::class, commonReply() + records + "999" + "\u0000".repeat(10))
            parsed.trekkvedtak
                .single()
                .perioder
                .map { it.sats } shouldBe listOf(BigDecimal("123.45"), BigDecimal("-12.34"))
            parsed.trekkvedtak
                .single()
                .fagomraader
                .single()
                .kodeFagomraade shouldBe "TEST"
            parsed.maksBelop.single().belopMaxNumeric shouldBe BigDecimal("1000.00")
        }

        test("avviser overflyt og avrunding som ellers ville endret belopet") {
            shouldThrow<IllegalArgumentException> { mapper.serialize(K231M740(debitorOffnr = "0".repeat(12))) }
            shouldThrow<IllegalArgumentException> { mapper.serialize(K231M740(belopMaxNumeric = BigDecimal("1234567890.12"))) }
            shouldThrow<ArithmeticException> { mapper.serialize(K231M740(belopMaxNumeric = BigDecimal("1.234"))) }
        }

        test("avviser trunkerte poster, ukjente poster og urimelige radtellere") {
            shouldThrow<CopyBookException> { mapper.deserialize(K231M781Response::class, commonReply() + "720") }
            shouldThrow<CopyBookException> { mapper.deserialize(K231M781Response::class, commonReply() + "XYZ") }
            shouldThrow<CopyBookException> {
                mapper.deserialize(K231M811Response::class, commonReply() + "N" + a(null, 21) + "81199999")
            }
        }

        test("feilmeldinger inneholder feltnavn, ikke innholdet i ugyldige tall eller datoer") {
            val numericError =
                shouldThrow<CopyBookException> {
                    mapper.deserialize(K231M740::class, "740" + a(null, 11) + "DO_NOT_LOG!" + "!" + a(null, 22))
                }
            numericError.message.orEmpty() shouldNotContain "DO_NOT_LOG"
            val dateError =
                shouldThrow<CopyBookException> {
                    mapper.deserialize(OmregSkattDate::class, "715" + n(42, 10) + "20261399")
                }
            dateError.message.orEmpty() shouldNotContain "20261399"
        }
    })

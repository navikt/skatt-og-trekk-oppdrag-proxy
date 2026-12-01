@file:UseSerializers(LocalDateSerializer::class, BigDecimalSerializer::class)

package no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model

import java.math.BigDecimal
import java.time.LocalDate

import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers

import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.copybook.CopyBook
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.copybook.CopyBookRecords
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.copybook.Picture

// Feltrekkefolge og bredder fra nav-oppdrag sine frmapper-kontrakter.
interface CicsRequest {
    val header: K231MHEA
}

interface CicsResponse {
    val header: K231MHEA
    val tilbakemelding: K469MMEL
}

@Serializable
data class CollectionHeader(
    @Picture(index = 0, length = 3) val id: String? = null,
    @Picture(index = 1, length = 5, numeric = true) val sizeOf: Int? = 0,
)

@Serializable
data class K231MHEA(
    @Picture(index = 0, length = 8) val kodeAksjon: String? = "TREKK",
    @Picture(index = 1, length = 4) val kilde: String? = null,
    @Picture(index = 2, length = 8) val brukerid: String? = null,
    @Picture(index = 3, length = 7, numeric = true) val lengde: Int? = 183,
    @Picture(index = 4, length = 8) val dato: String? = null,
    @Picture(index = 5, length = 6) val tid: String? = null,
)

@Serializable
data class K231M760(
    @Picture(index = 0, length = 3) val id: String? = "760",
    @Picture(index = 1, length = 5, numeric = true) val antall: Int? = 0,
    @Picture(index = 2, length = 11) val debitorOffnr: String? = null,
    @Picture(index = 3, length = 11) val kreditorOffnr: String? = null,
    @Picture(index = 4, length = 2) val kreditorAvdnr: String? = null,
    @Picture(index = 5, length = 11) val kreditorIdTss: String? = null,
    @Picture(index = 6, length = 4) val kodeTrekkgruppe: String? = null,
    @Picture(index = 7, length = 4) val kodeTrekktype: String? = null,
    @Picture(index = 8, length = 13) val ansvarligEnhet: String? = null,
    @Picture(index = 9, length = 8) val kodeFagomraade: String? = null,
    @Picture(index = 10, length = 1) val visEndringer: String? = null,
    @Picture(index = 11, length = 1) val avsluttede: String? = null,
    @Picture(index = 12, length = 10, numeric = true) val sTrekkvedtakId: Long? = null,
)

@Serializable
data class K231M760Request(
    @CopyBook(index = 0) override val header: K231MHEA = K231MHEA(),
    @CopyBook(index = 1) val k231M760: K231M760 = K231M760(),
) : CicsRequest

@Serializable
data class K469MMEL(
    @Picture(index = 0, length = 8) val systemId: String? = null,
    @Picture(index = 1, length = 8) val kodeMelding: String? = null,
    @Picture(index = 2, length = 2) val alvorlighetsgrad: String? = null,
    @Picture(index = 3, length = 75) val beskrMelding: String? = null,
    @Picture(index = 4, length = 4) val sqlKode: String? = null,
    @Picture(index = 5, length = 5) val sqlState: String? = null,
    @Picture(index = 6, length = 80) val sqlMelding: String? = null,
    @Picture(index = 7, length = 4) val mqCompletionCode: String? = null,
    @Picture(index = 8, length = 4) val mqReasonCode: String? = null,
    @Picture(index = 9, length = 8) val programId: String? = null,
    @Picture(index = 10, length = 30) val sectionNavn: String? = null,
)

@Serializable
data class K231M5SI(
    @Picture(index = 0, length = 1) val flere: String? = null,
    @Picture(index = 1, length = 10) val sisteId: String? = null,
    @Picture(index = 2, length = 11) val sisteId11x: String? = null,
)

@Serializable
data class K231M761(
    @Picture(index = 0, length = 10, numeric = true) val trekkvedtakId: Long? = null,
    @Picture(index = 1, length = 11) val debitorOffnr: String? = null,
    @Picture(index = 2, length = 30) val debitorNavn: String? = null,
    @Picture(index = 3, length = 11) val kreditorOffnr: String? = null,
    @Picture(index = 4, length = 11) val kreditorIdTss: String? = null,
    @Picture(index = 5, length = 30) val kreditorNavn: String? = null,
    @Picture(index = 6, length = 4) val kodeTrekktype: String? = null,
    @Picture(index = 7, length = 20) val tekstTrekktype: String? = null,
    @Picture(index = 8, length = 8) val datoTrekkperFom: LocalDate? = null,
    @Picture(index = 9, length = 8) val datoTrekkperTom: LocalDate? = null,
    @Picture(index = 10, length = 4) val kodeTrekkstatus: String? = null,
    @Picture(index = 11, length = 20) val tekstTrekkstatus: String? = null,
    @Picture(index = 12, length = 30) val kreditorsRef: String? = null,
    @Picture(index = 13, length = 4) val kodeTrekkalt: String? = null,
    @Picture(index = 14, length = 20) val tekstTrekkalt: String? = null,
    @Picture(index = 15, length = 11, decimalScale = 2) val sats: BigDecimal? = null,
    @Picture(index = 16, length = 11, decimalScale = 2) val belopSaldotrekk: BigDecimal? = null,
    @Picture(index = 17, length = 11, decimalScale = 2) val belopTrukket: BigDecimal? = null,
    @Picture(index = 18, length = 13) val ansvarligEnhet: String? = null,
    @Picture(index = 19, length = 11, decimalScale = 2) val belopTrukketAbetal: BigDecimal? = null,
    @Picture(index = 20, length = 1) val abetal: String? = null,
)

@Serializable
data class K231M761Result(
    @CopyBook(index = 0) val k231M761CollHeader: CollectionHeader = CollectionHeader(),
    @CopyBookRecords(index = 1, type = K231M761::class, count = "k231M761CollHeader.sizeOf") val k231M761Coll: List<K231M761> = emptyList(),
)

@Serializable
data class K231M761Response(
    @CopyBook(index = 0) override val header: K231MHEA = K231MHEA(),
    @CopyBook(index = 1) override val tilbakemelding: K469MMEL = K469MMEL(),
    @CopyBook(index = 2) val paging: K231M5SI = K231M5SI(),
    @CopyBook(index = 3, optionalPrefix = "761") val searchResultVO: K231M761Result? = null,
) : CicsResponse

@Serializable
data class K231M770(
    @Picture(index = 0, length = 3) val id: String? = "770",
    @Picture(index = 1, length = 5, numeric = true) val antall: Int? = 1,
    @Picture(index = 2, length = 10, numeric = true) val trekkvedtakId: Long? = null,
    @Picture(index = 3, length = 8) val datoPostertFom: LocalDate? = null,
    @Picture(index = 4, length = 8) val datoPostertTom: LocalDate? = null,
    @Picture(index = 5, length = 4) val behandlTknr: String? = null,
)

@Serializable
data class K231M770Request(
    @CopyBook(index = 0) override val header: K231MHEA = K231MHEA(),
    @CopyBook(index = 1) val k231M770: K231M770 = K231M770(),
) : CicsRequest

@Serializable
data class K231M771(
    @Picture(index = 0, length = 11) val debitorOffnr: String? = null,
    @Picture(index = 1, length = 11) val kreditorOffnr: String? = null,
    @Picture(index = 2, length = 2) val kreditorAvdnr: String? = null,
    @Picture(index = 3, length = 30) val kreditorNavn: String? = null,
    @Picture(index = 4, length = 4) val kodeTrekktype: String? = null,
    @Picture(index = 5, length = 40) val tekstTrekktype: String? = null,
    @Picture(index = 6, length = 8) val datoTrekkperFom: LocalDate? = null,
    @Picture(index = 7, length = 8) val datoTrekkperTom: LocalDate? = null,
    @Picture(index = 8, length = 4) val kodeTrekkstatus: String? = null,
    @Picture(index = 9, length = 8) val datoTrukket: LocalDate? = null,
    @Picture(index = 10, length = 8) val kodeFagomraade: String? = null,
    @Picture(index = 11, length = 20) val tekstFagomraade: String? = null,
    @Picture(index = 12, length = 9, numeric = true) val bilagsnrUr: Int? = null,
    @Picture(index = 13, length = 13) val belopTrukket: String? = null,
    @Picture(index = 14, length = 4) val behandlTknr: String? = null,
    @Picture(index = 15, length = 4) val bostedTknr: String? = null,
    @Picture(index = 16, length = 2, numeric = true) val kodeStatusUr: Int? = null,
    @Picture(index = 17, length = 1) val abetal: String? = null,
)

@Serializable
data class K231M771Result(
    @CopyBook(index = 0) val k231M771CollHeader: CollectionHeader = CollectionHeader(),
    @CopyBookRecords(index = 1, type = K231M771::class, count = "k231M771CollHeader.sizeOf") val k231M771Coll: List<K231M771> = emptyList(),
)

@Serializable
data class K231M771Response(
    @CopyBook(index = 0) override val header: K231MHEA = K231MHEA(),
    @CopyBook(index = 1) override val tilbakemelding: K469MMEL = K469MMEL(),
    @CopyBook(index = 2, optionalPrefix = "771") val searchResultVO: K231M771Result? = null,
) : CicsResponse

@Serializable
data class K231M780(
    @Picture(index = 0, length = 3) val id: String? = "780",
    @Picture(index = 1, length = 5, numeric = true) val antall: Int? = 1,
    @Picture(index = 2, length = 10, numeric = true) val trekkvedtakId: Long? = null,
    @Picture(index = 3, length = 11) val debitorOffnr: String? = null,
    @Picture(index = 4, length = 11) val kreditorOffnr: String? = null,
    @Picture(index = 5, length = 2) val kreditorAvdnr: String? = null,
    @Picture(index = 6, length = 11) val kreditorIdTss: String? = null,
    @Picture(index = 7, length = 4) val kodeTrekktype: String? = null,
    @Picture(index = 8, length = 8) val datoTrekkperFom: LocalDate? = null,
    @Picture(index = 9, length = 30) val kreditorsRef: String? = null,
    @Picture(index = 10, length = 1) val visEndringer: String? = null,
    @Picture(index = 11, length = 11) val orgNrNamsmann: String? = null,
    @Picture(index = 12, length = 50) val navnNamsmann: String? = null,
)

@Serializable
data class K231M780Request(
    @CopyBook(index = 0) override val header: K231MHEA = K231MHEA(),
    @CopyBook(index = 1) val k231M780: K231M780 = K231M780(),
) : CicsRequest

@Serializable
data class K231M710(
    @Picture(index = 0, length = 3) val id: String? = "710",
    @Picture(index = 1, length = 10, numeric = true) val trekkvedtakId: Long? = null,
    @Picture(index = 2, length = 11) val debitorOffnr: String? = null,
    @Picture(index = 3, length = 30) val debitorNavn: String? = null,
    @Picture(index = 4, length = 4) val kodeTrekktype: String? = null,
    @Picture(index = 5, length = 20) val tekstTrekktype: String? = null,
    @Picture(index = 6, length = 8) val datoTrekkperFom: LocalDate? = null,
    @Picture(index = 7, length = 8) val datoTrekkperTom: LocalDate? = null,
    @Picture(index = 8, length = 4) val kodeTrekkstatus: String? = null,
    @Picture(index = 9, length = 20) val tekstTrekkstatus: String? = null,
    @Picture(index = 10, length = 4) val skattekommnr: String? = null,
    @Picture(index = 11, length = 30) val skattekommnavn: String? = null,
    @Picture(index = 12, length = 4) val tabellnr: String? = null,
    @Picture(index = 13, length = 3, numeric = true) val prosentsats: String? = null,
    @Picture(index = 14, length = 8) val datoFrikortFom: LocalDate? = null,
    @Picture(index = 15, length = 8) val datoFrikortTom: LocalDate? = null,
    @Picture(index = 16, length = 11) val kildeOffnr: String? = null,
    @Picture(index = 17, length = 30) val kildeNavn: String? = null,
    @Picture(index = 18, length = 8) val brukerid: String? = null,
    @Picture(index = 19, length = 8) val datoRegistrert: LocalDate? = null,
    @Picture(index = 20, length = 1) val historikk: String? = null,
    @Picture(index = 21, length = 8) val tabellIFaggruppe: String? = null,
    @Picture(index = 22, length = 20) val tekstIFaggruppe: String? = null,
    @Picture(index = 23, length = 1) val reberegn: String? = null,
)

@Serializable
data class Periode(
    @Picture(index = 0, length = 3) val id: String? = "725",
    @Picture(index = 1, length = 8) val periodeFom: LocalDate? = null,
    @Picture(index = 2, length = 4, numeric = true) val lopenr: Long? = null,
    @Picture(index = 3, length = 8) val periodeTom: LocalDate? = null,
    @Picture(index = 4, length = 11, numeric = true, decimalScale = 2) val sats: BigDecimal? = null,
    @Picture(index = 5, length = 1) val feilreg: String? = null,
    @Picture(index = 6, length = 8) val brukerid: String? = null,
    @Picture(index = 7, length = 8) val registrert: LocalDate? = null,
    @Picture(index = 8, length = 1) val historikk: String? = null,
    @Picture(index = 9, length = 1) val abetal: String? = null,
    @Picture(index = 10, length = 1) val endringTrekkalt: String? = null,
)

@Serializable
data class Fagomraade(
    @Picture(index = 0, length = 3) val id: String? = "730",
    @Picture(index = 1, length = 10, numeric = true) val trekkvedtakId: Long? = null,
    @Picture(index = 2, length = 4) val kodeTrekkgruppe: String? = null,
    @Picture(index = 3, length = 8) val kodeFagomraade: String? = null,
    @Picture(index = 4, length = 20) val tekstFagomraade: String? = null,
    @Picture(index = 5, length = 1) val feilreg: String? = null,
    @Picture(index = 6, length = 8) val brukerid: String? = null,
    @Picture(index = 7, length = 8) val datoRegistrert: LocalDate? = null,
    @Picture(index = 8, length = 1) val historikk: String? = null,
)

@Serializable
data class Trekkvedtak(
    @Picture(index = 0, length = 3) val id: String? = "720",
    @Picture(index = 1, length = 4) val aksjonsKode: String? = null,
    @Picture(index = 2, length = 10, numeric = true) val trekkvedtakId: Long? = null,
    @Picture(index = 3, length = 4, numeric = true) val lopenr: Long? = null,
    @Picture(index = 4, length = 11) val debitorOffnr: String? = null,
    @Picture(index = 5, length = 30) val debitorNavn: String? = null,
    @Picture(index = 6, length = 35) val kreditorTrekkId: String? = null,
    @Picture(index = 7, length = 11) val kreditorOffnr: String? = null,
    @Picture(index = 8, length = 2) val kreditorAvdnr: String? = null,
    @Picture(index = 9, length = 11) val kreditorIdTss: String? = null,
    @Picture(index = 10, length = 30) val kreditorNavn: String? = null,
    @Picture(index = 11, length = 4) val kodeTrekktype: String? = null,
    @Picture(index = 12, length = 20) val tekstTrekktype: String? = null,
    @Picture(index = 13, length = 8) val gyldigTom: LocalDate? = null,
    @Picture(index = 14, length = 8) val prioritetFom: LocalDate? = null,
    @Picture(index = 15, length = 4) val kodeTrekkstatus: String? = null,
    @Picture(index = 16, length = 20) val tekstTrekkstatus: String? = null,
    @Picture(index = 17, length = 30) val kreditorsRef: String? = null,
    @Picture(index = 18, length = 26) val kreditorsKid: String? = null,
    @Picture(index = 19, length = 2) val prioritet: String? = null,
    @Picture(index = 20, length = 4) val kodeTrekkalt: String? = null,
    @Picture(index = 21, length = 20) val tekstTrekkalt: String? = null,
    @Picture(index = 22, length = 11, numeric = true, decimalScale = 2) val belopSaldo: BigDecimal? = null,
    @Picture(index = 23, length = 11, numeric = true, decimalScale = 2) val belopTrukket: BigDecimal? = null,
    @Picture(index = 24, length = 8) val datoOppfolging: LocalDate? = null,
    @Picture(index = 25, length = 11) val kilde: String? = null,
    @Picture(index = 26, length = 13) val ansvarligEnhet: String? = null,
    @Picture(index = 27, length = 8) val brukerid: String? = null,
    @Picture(index = 28, length = 8) val registrert: LocalDate? = null,
    @Picture(index = 29, length = 1) val historikk: String? = null,
    @Picture(index = 30, length = 11, numeric = true, decimalScale = 2) val belopTrukketAbetal: BigDecimal? = null,
    @Picture(index = 31, length = 1) val abetal: String? = null,
    @Picture(index = 32, length = 26) val tidspktReg: String? = null,
    @Picture(index = 33, length = 1) val endringTrekkalt: String? = null,
    @Picture(index = 34, length = 11) val orgNrNamsmann: String? = null,
    @Picture(index = 35, length = 50) val navnNamsmann: String? = null,
    @CopyBookRecords(index = 36, type = Periode::class, prefix = "725") val perioder: List<Periode> = emptyList(),
    @CopyBookRecords(index = 37, type = Fagomraade::class, prefix = "730") val fagomraader: List<Fagomraade> = emptyList(),
)

@Serializable
data class K231M740(
    @Picture(index = 0, length = 3) val id: String? = "740",
    @Picture(index = 1, length = 11) val debitorOffnr: String? = null,
    @Picture(index = 2, length = 11, numeric = true, decimalScale = 2) val belopMaxNumeric: BigDecimal? = null,
    @Picture(index = 3, length = 4) val kodePeriode: String? = null,
    @Picture(index = 4, length = 1) val feilreg: String? = null,
    @Picture(index = 5, length = 8) val brukerid: String? = null,
    @Picture(index = 6, length = 8) val datoRegistrert: LocalDate? = null,
    @Picture(index = 7, length = 1) val historikk: String? = null,
)

@Serializable
data class K231M781Response(
    @CopyBook(index = 0) override val header: K231MHEA = K231MHEA(),
    @CopyBook(index = 1) override val tilbakemelding: K469MMEL = K469MMEL(),
    @CopyBookRecords(index = 2, type = K231M710::class, prefix = "710") val skattevedtak: List<K231M710> = emptyList(),
    @CopyBookRecords(index = 3, type = Trekkvedtak::class, prefix = "720") val trekkvedtak: List<Trekkvedtak> = emptyList(),
    @CopyBookRecords(index = 4, type = K231M740::class, prefix = "740") val maksBelop: List<K231M740> = emptyList(),
) : CicsResponse

@Serializable
data class K231M5ID(
    @Picture(index = 0, length = 3) val id: String? = "782",
    @Picture(index = 1, length = 5, numeric = true) val antall: String? = "00001",
)

@Serializable
data class OmregSkattDate(
    @Picture(index = 0, length = 3) val id: String? = "715",
    @Picture(index = 1, length = 10, numeric = true) val trekkvedtakId: Long? = null,
    @Picture(index = 2, length = 8) val datoReberegnesFom: LocalDate? = null,
)

@Serializable
data class Postering(
    @Picture(index = 0, length = 3) val id: String? = "443",
    @Picture(index = 1, length = 20) val klasseKode: String? = null,
    @Picture(index = 2, length = 11, numeric = true, decimalScale = 2) val opprinneligUtbetaltBelop: BigDecimal? = null,
    @Picture(index = 3, length = 11, numeric = true, decimalScale = 2) val nyttBeregnetBelop: BigDecimal? = null,
    @Picture(index = 4, length = 11, numeric = true, decimalScale = 2) val tilbakekrevesBelop: BigDecimal? = null,
    @Picture(index = 5, length = 11, numeric = true, decimalScale = 2) val uinnkrevdBelop: BigDecimal? = null,
    @Picture(index = 6, length = 20) val resultatKode: String? = null,
    @Picture(index = 7, length = 20) val aarsakKode: String? = null,
    @Picture(index = 8, length = 20) val skyldKode: String? = null,
)

@Serializable
data class Tilbakekrevingsperiode(
    @Picture(index = 0, length = 3) val id: String? = "442",
    @Picture(index = 1, length = 8) val periodeFom: LocalDate? = null,
    @Picture(index = 2, length = 8) val periodeTom: LocalDate? = null,
    @CopyBookRecords(index = 3, type = Postering::class, prefix = "443") val posteringer: List<Postering> = emptyList(),
)

@Serializable
data class TilbakekrevingsVedtak(
    @Picture(index = 0, length = 3) val id: String? = "441",
    @Picture(index = 1, length = 1) val kodeAksjon: String? = null,
    @Picture(index = 2, length = 10, numeric = true) val vedtakId: Long? = null,
    @Picture(index = 3, length = 8) val vedtakFagsystem: LocalDate? = null,
    @Picture(index = 4, length = 20) val kodeHjemmel: String? = null,
    @Picture(index = 5, length = 1) val renterBeregnes: String? = null,
    @Picture(index = 6, length = 13) val ansvarligEnhet: String? = null,
    @Picture(index = 7, length = 26) val kontrollfelt: String? = null,
    @Picture(index = 8, length = 8) val brukerid: String? = null,
    @CopyBookRecords(index = 9, type = Tilbakekrevingsperiode::class, prefix = "442") val perioder: List<Tilbakekrevingsperiode> = emptyList(),
)

@Serializable
data class TilbakekrevingsvedtaksId(
    @Picture(index = 0, length = 3) val id: String? = "446",
    @Picture(index = 1, length = 1) val kodeAksjon: String? = null,
    @Picture(index = 2, length = 10, numeric = true) val vedtakId: Long? = null,
    @Picture(index = 3, length = 8) val brukerid: String? = null,
)

@Serializable
data class Filler(
    @Picture(index = 0, length = 3) val filler: String? = "999",
)

@Serializable
data class K231M782Request(
    @CopyBook(index = 0) override val header: K231MHEA = K231MHEA(),
    @CopyBook(index = 1) val k231m5idvo: K231M5ID = K231M5ID(),
    @CopyBook(index = 2, optionalPrefix = "715") val omregSkattDateVO: OmregSkattDate? = null,
    @CopyBookRecords(index = 3, type = K231M710::class, prefix = "710") val skattevedtak: List<K231M710> = emptyList(),
    @CopyBookRecords(index = 4, type = Trekkvedtak::class, prefix = "720") val trekkvedtak: List<Trekkvedtak> = emptyList(),
    @CopyBookRecords(index = 5, type = K231M740::class, prefix = "740") val maksBelop: List<K231M740> = emptyList(),
    @CopyBook(index = 6, optionalPrefix = "441") val tilbakekrevingsVedtakVO: TilbakekrevingsVedtak? = null,
    @CopyBookRecords(index = 7, type = TilbakekrevingsvedtaksId::class, prefix = "446") val helperColl: List<TilbakekrevingsvedtaksId> = emptyList(),
    @CopyBookRecords(index = 8, type = Filler::class, prefix = "999") val fillerColl: List<Filler> = listOf(Filler()),
) : CicsRequest

@Serializable
data class K231M799(
    @Picture(index = 0, length = 10, numeric = true) val trekkvedtakId: Long? = null,
)

@Serializable
data class K231M783Response(
    @CopyBook(index = 0) override val header: K231MHEA = K231MHEA(),
    @CopyBook(index = 1) override val tilbakemelding: K469MMEL = K469MMEL(),
    @CopyBook(index = 2) val dummy: K231M799 = K231M799(),
    @CopyBookRecords(index = 3, type = K231M710::class, prefix = "710") val skattevedtak: List<K231M710> = emptyList(),
    @CopyBookRecords(index = 4, type = Trekkvedtak::class, prefix = "720") val trekkvedtak: List<Trekkvedtak> = emptyList(),
    @CopyBookRecords(index = 5, type = K231M740::class, prefix = "740") val maksBelop: List<K231M740> = emptyList(),
) : CicsResponse

@Serializable
data class SearchMaksBelop(
    @Picture(index = 0, length = 3) val id: String? = "785",
    @Picture(index = 1, length = 5, numeric = true) val antall: Int? = 1,
    @Picture(index = 2, length = 11) val debitorOffnr: String? = null,
    @Picture(index = 3, length = 1) val visEndringer: String? = null,
)

@Serializable
data class K231M785Request(
    @CopyBook(index = 0) override val header: K231MHEA = K231MHEA(),
    @CopyBook(index = 1) val searchMaksBelopVO: SearchMaksBelop = SearchMaksBelop(),
) : CicsRequest

@Serializable
data class K231M786Response(
    @CopyBook(index = 0) override val header: K231MHEA = K231MHEA(),
    @CopyBook(index = 1) override val tilbakemelding: K469MMEL = K469MMEL(),
    @CopyBookRecords(index = 2, type = K231M740::class, prefix = "740") val k231m740VOs: List<K231M740> = emptyList(),
) : CicsResponse

@Serializable
data class K231M792(
    @Picture(index = 0, length = 3) val id: String? = "792",
    @Picture(index = 1, length = 5, numeric = true) val antall: Int? = 1,
    @Picture(index = 2, length = 10, numeric = true) val trekkvedtakId: Long? = null,
    @Picture(index = 3, length = 4) val behandlendeEnhet: String? = null,
    @Picture(index = 4, length = 8) val trukketFom: LocalDate? = null,
    @Picture(index = 5, length = 8) val trukketTom: LocalDate? = null,
)

@Serializable
data class K231M792Request(
    @CopyBook(index = 0) override val header: K231MHEA = K231MHEA(),
    @CopyBook(index = 1) val k231M792: K231M792 = K231M792(),
) : CicsRequest

@Serializable
data class K231M793Response(
    @CopyBook(index = 0) override val header: K231MHEA = K231MHEA(),
    @CopyBook(index = 1) override val tilbakemelding: K469MMEL = K469MMEL(),
) : CicsResponse

@Serializable
data class K231M810(
    @Picture(index = 0, length = 3) val id: String? = "810",
    @Picture(index = 1, length = 5, numeric = true) val antall: Int? = 1,
    @Picture(index = 2, length = 11) val kreditorOffNr: String? = null,
    @Picture(index = 3, length = 4) val enhetBehandlet: String? = null,
    @Picture(index = 4, length = 1) val visDetaljer: String? = null,
    @Picture(index = 5, length = 1) val sortering: String? = null,
    @Picture(index = 6, length = 1) val presentasjon: String? = null,
    @Picture(index = 7, length = 10, numeric = true) val hentFraNr: Int? = null,
    @Picture(index = 8, length = 11) val kreditorIdTss: String? = null,
    @Picture(index = 9, length = 8) val datoTrukketFom: LocalDate? = null,
    @Picture(index = 10, length = 8) val datoTrukketTom: LocalDate? = null,
    @Picture(index = 11, length = 8) val datoStatus: LocalDate? = null,
    @Picture(index = 12, length = 50) val klassifikasjonFra: String? = null,
    @Picture(index = 13, length = 50) val klassifikasjonTil: String? = null,
    @Picture(index = 14, length = 11) val debitorOffNr: String? = null,
)

@Serializable
data class K231M810Request(
    @CopyBook(index = 0) override val header: K231MHEA = K231MHEA(),
    @CopyBook(index = 1) val k231M810: K231M810 = K231M810(),
) : CicsRequest

@Serializable
data class K231M811(
    @Picture(index = 0, length = 4) val enhetBehandlet: String? = null,
    @Picture(index = 1, length = 25) val enhetNavn: String? = null,
    @Picture(index = 2, length = 11) val kreditorOffNr: String? = null,
    @Picture(index = 3, length = 25) val kreditorNavn: String? = null,
    @Picture(index = 4, length = 11) val debitorOffNr: String? = null,
    @Picture(index = 5, length = 25) val debitorNavn: String? = null,
    @Picture(index = 6, length = 12, decimalScale = 2) val belop: BigDecimal? = null,
    @Picture(index = 7, length = 8) val trukketDato: LocalDate? = null,
    @Picture(index = 8, length = 9) val trekkVedtakId: String? = null,
    @Picture(index = 9, length = 9) val oppdragsId: String? = null,
    @Picture(index = 10, length = 8) val effektuertDato: LocalDate? = null,
    @Picture(index = 11, length = 11) val kreditorIdTss: String? = null,
    @Picture(index = 12, length = 8) val ytelseFom: LocalDate? = null,
    @Picture(index = 13, length = 8) val ytelseTom: LocalDate? = null,
    @Picture(index = 14, length = 1) val resultatSet: String? = null,
    @Picture(index = 15, length = 50) val klassifikasjon: String? = null,
)

@Serializable
data class K231M811Response(
    @CopyBook(index = 0) override val header: K231MHEA = K231MHEA(),
    @CopyBook(index = 1) override val tilbakemelding: K469MMEL = K469MMEL(),
    @CopyBook(index = 2) val paging: K231M5SI = K231M5SI(),
    @CopyBook(index = 3) val k231M811sHeader: CollectionHeader = CollectionHeader(),
    @CopyBookRecords(index = 4, type = K231M811::class, count = "k231M811sHeader.sizeOf") val k231M811s: List<K231M811> = emptyList(),
) : CicsResponse

@Serializable
data class K231M870(
    @Picture(index = 0, length = 3) val id: String? = "870",
    @Picture(index = 1, length = 5, numeric = true) val antall: Int? = 1,
    @Picture(index = 2, length = 11) val kreditorOffNr: String? = null,
    @Picture(index = 3, length = 4) val enhetBehandlet: String? = null,
    @Picture(index = 4, length = 1) val visDetaljer: String? = null,
    @Picture(index = 5, length = 1) val sortering: String? = null,
    @Picture(index = 6, length = 1) val presentasjon: String? = null,
    @Picture(index = 7, length = 10, numeric = true) val hentFraNr: Int? = null,
    @Picture(index = 8, length = 11) val kreditorIdTss: String? = null,
    @Picture(index = 9, length = 8) val datoEffektuertFom: LocalDate? = null,
    @Picture(index = 10, length = 8) val datoEffektuertTom: LocalDate? = null,
    @Picture(index = 11, length = 20) val klassifikasjonFra: String? = null,
    @Picture(index = 12, length = 20) val klassifikasjonTil: String? = null,
    @Picture(index = 13, length = 11) val debitorOffNr: String? = null,
    @Picture(index = 14, length = 10) val oppgjorsId: String? = null,
)

@Serializable
data class K231M870Request(
    @CopyBook(index = 0) override val header: K231MHEA = K231MHEA(),
    @CopyBook(index = 1) val k231M870: K231M870 = K231M870(),
) : CicsRequest

@Serializable
data class K231M871(
    @Picture(index = 0, length = 4) val enhetBehandlet: String? = null,
    @Picture(index = 1, length = 25) val enhetNavn: String? = null,
    @Picture(index = 2, length = 11) val kreditorOffNr: String? = null,
    @Picture(index = 3, length = 25) val kreditorNavn: String? = null,
    @Picture(index = 4, length = 11) val debitorOffNr: String? = null,
    @Picture(index = 5, length = 25) val debitorNavn: String? = null,
    @Picture(index = 6, length = 12, decimalScale = 2) val belop: BigDecimal? = null,
    @Picture(index = 7, length = 8) val trukketDato: LocalDate? = null,
    @Picture(index = 8, length = 9) val trekkVedtakId: String? = null,
    @Picture(index = 9, length = 9) val oppdragsId: String? = null,
    @Picture(index = 10, length = 8) val effektuertDato: LocalDate? = null,
    @Picture(index = 11, length = 11) val kreditorIdTss: String? = null,
    @Picture(index = 12, length = 8) val ytelseFom: LocalDate? = null,
    @Picture(index = 13, length = 8) val ytelseTom: LocalDate? = null,
    @Picture(index = 14, length = 1) val resultatSet: String? = null,
    @Picture(index = 15, length = 20) val klassifikasjon: String? = null,
    @Picture(index = 16, length = 10) val oppgjorsId: String? = null,
    @Picture(index = 17, length = 4) val kodeVenteStatus: String? = null,
    @Picture(index = 18, length = 8) val kodeVenteStatusDato: LocalDate? = null,
)

@Serializable
data class K231M871Response(
    @CopyBook(index = 0) override val header: K231MHEA = K231MHEA(),
    @CopyBook(index = 1) override val tilbakemelding: K469MMEL = K469MMEL(),
    @CopyBook(index = 2) val paging: K231M5SI = K231M5SI(),
    @CopyBook(index = 3) val k231M871CollHeader: CollectionHeader = CollectionHeader(),
    @CopyBookRecords(index = 4, type = K231M871::class, count = "k231M871CollHeader.sizeOf") val k231M871Coll: List<K231M871> = emptyList(),
) : CicsResponse

@Serializable
data class K231M841(
    @Picture(index = 0, length = 3) val id: String? = "841",
    @Picture(index = 1, length = 5, numeric = true) val antall: Int? = 1,
    @Picture(index = 2, length = 10, numeric = true) val trekkvedtakId: Long? = null,
    @Picture(index = 3, length = 11) val debitorOffnr: String? = null,
    @Picture(index = 4, length = 30) val debitorNavn: String? = null,
    @Picture(index = 5, length = 11) val kreditorOffnr: String? = null,
    @Picture(index = 6, length = 30) val kreditorNavn: String? = null,
    @Picture(index = 7, length = 4) val kodeTrekktype: String? = null,
    @Picture(index = 8, length = 20) val tekstTrekktype: String? = null,
    @Picture(index = 9, length = 8) val datoTrekkperiodeFom: LocalDate? = null,
    @Picture(index = 10, length = 8) val datoTrekkperiodeTom: LocalDate? = null,
    @Picture(index = 11, length = 4) val kodeTrekkstatus: String? = null,
    @Picture(index = 12, length = 20) val tekstTrekkstatus: String? = null,
    @Picture(index = 13, length = 12, decimalScale = 2) val belopSaldotrekk: BigDecimal? = null,
    @Picture(index = 14, length = 4) val typeHendelse: String? = null,
    @Picture(index = 15, length = 20) val tekstHendelse: String? = null,
    @Picture(index = 16, length = 8) val datoHendelse: LocalDate? = null,
    @Picture(index = 17, length = 1) val kvittert: String? = null,
    @Picture(index = 18, length = 1) val kvittertNaa: String? = null,
)

@Serializable
data class K231M841InnRequest(
    @CopyBook(index = 0) override val header: K231MHEA = K231MHEA(),
    @CopyBook(index = 1) val k231M841VO: K231M841 = K231M841(),
) : CicsRequest

@Serializable
data class Trekkhendelse(
    @Picture(index = 0, length = 10) val trekkvedtakId: String? = null,
    @Picture(index = 1, length = 11) val debitorOffnr: String? = null,
    @Picture(index = 2, length = 30) val debitorNavn: String? = null,
    @Picture(index = 3, length = 11) val kreditorOffnr: String? = null,
    @Picture(index = 4, length = 30) val kreditorNavn: String? = null,
    @Picture(index = 5, length = 4) val kodeTrekktype: String? = null,
    @Picture(index = 6, length = 20) val tekstTrekktype: String? = null,
    @Picture(index = 7, length = 8) val datoTrekkperiodeFom: LocalDate? = null,
    @Picture(index = 8, length = 8) val datoTrekkperiodeTom: LocalDate? = null,
    @Picture(index = 9, length = 4) val kodeTrekkstatus: String? = null,
    @Picture(index = 10, length = 20) val tekstTrekkstatus: String? = null,
    @Picture(index = 11, length = 12, decimalScale = 2) val belopSaldotrekk: BigDecimal? = null,
    @Picture(index = 12, length = 4) val typeHendelse: String? = null,
    @Picture(index = 13, length = 20) val tekstHendelse: String? = null,
    @Picture(index = 14, length = 8) val datoHendelse: LocalDate? = null,
    @Picture(index = 15, length = 1) val kvittert: String? = null,
    @Picture(index = 16, length = 1) val kvittertNaa: String? = null,
)

@Serializable
data class K231M841Response(
    @CopyBook(index = 0) override val header: K231MHEA = K231MHEA(),
    @CopyBook(index = 1) override val tilbakemelding: K469MMEL = K469MMEL(),
    @CopyBook(index = 2) val paging: K231M5SI = K231M5SI(),
    @CopyBook(index = 3) val trekkhendelserHeader: CollectionHeader = CollectionHeader(),
    @CopyBookRecords(index = 4, type = Trekkhendelse::class, count = "trekkhendelserHeader.sizeOf") val trekkhendelser: List<Trekkhendelse> = emptyList(),
) : CicsResponse

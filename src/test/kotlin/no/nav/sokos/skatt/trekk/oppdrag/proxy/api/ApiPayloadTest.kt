package no.nav.sokos.skatt.trekk.oppdrag.proxy.api

import java.math.BigDecimal
import java.nio.file.Files
import java.nio.file.Path
import java.time.LocalDate

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString

import com.atlassian.oai.validator.OpenApiInteractionValidator
import com.atlassian.oai.validator.model.SimpleRequest
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.ktor.server.plugins.BadRequestException

import no.nav.okonomi.skatteopplysningv110.Skatteopplysning
import no.nav.okonomi.skatteopplysningv110.SkatteopplysningsParametere
import no.nav.okonomi.skatteopplysningv200.LagreEtterbetalingTidligereAarRequest
import no.nav.okonomi.skatteopplysningv200.OmregnSkattRequest
import no.nav.okonomi.skatteopplysningv200.OppdaterSkattetrekkvedtakRequest
import no.nav.okonomi.skatteopplysningv200.PingRequest
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.copybook.CopyBookMapper
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.CicsRequest
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M740
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M760Request
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M770Request
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M780Request
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M782Request
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M785Request
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M792Request
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M810Request
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M841InnRequest
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.model.K231M870Request
import no.nav.sokos.skatt.trekk.oppdrag.proxy.config.jsonConfig

internal class ApiPayloadTest :
    FunSpec({
        val collection = Path.of("bruno")
        val validator = OpenApiInteractionValidator.createForSpecificationUrl("openapi/skatt-og-trekk-oppdrag-proxy-v1-swagger.yaml").build()
        val variables =
            Regex("(?m)^  ([a-zA-Z][a-zA-Z0-9]*): (.*)$")
                .findAll(Files.readString(collection.resolve("environments/Local.bru")))
                .associate { it.groupValues[1] to it.groupValues[2] }
        val files =
            Files.walk(collection).use { paths ->
                paths.filter { it.toString().endsWith(".bru") }.sorted().toList()
            }
        val cicsSerializers: Map<String, KSerializer<out CicsRequest>> =
            mapOf(
                "760" to K231M760Request.serializer(),
                "770" to K231M770Request.serializer(),
                "780" to K231M780Request.serializer(),
                "782" to K231M782Request.serializer(),
                "785" to K231M785Request.serializer(),
                "792" to K231M792Request.serializer(),
                "810" to K231M810Request.serializer(),
                "841" to K231M841InnRequest.serializer(),
                "870" to K231M870Request.serializer(),
            )
        val xml110 = SoapXml("110")
        val xml200 = SoapXml("200")
        val xmlTypes =
            mapOf(
                "hentSkatteopplysningRequest" to SkatteopplysningsParametere::class.java,
                "lagreSkatteopplysningRequest" to Skatteopplysning::class.java,
                "debitor" to String::class.java,
                "oppdaterSkattetrekkvedtakRequest" to OppdaterSkattetrekkvedtakRequest::class.java,
                "lagreEtterbetalingTidligereAarRequest" to LagreEtterbetalingTidligereAarRequest::class.java,
                "omregnSkattRequest" to OmregnSkattRequest::class.java,
                "ping" to PingRequest::class.java,
            )
        files.forEach { file ->
            val text = Files.readString(file)
            val match = Regex("(?s)body:(json|xml) \\{\\n(.*?)\\n}").find(text) ?: return@forEach
            val body =
                Regex("\\{\\{([a-zA-Z][a-zA-Z0-9]*)}}").replace(match.groupValues[2]) {
                    requireNotNull(variables[it.groupValues[1]]) { "Missing sample variable" }
                }
            test("Bruno ${collection.relativize(file)} kan leses av proxyens kontrakt") {
                val path = requireNotNull(Regex("url: \\{\\{baseUrl}}([^\\n]+)").find(text)).groupValues[1]
                val validation =
                    validator.validateRequest(
                        SimpleRequest.Builder
                            .post(path)
                            .withContentType(if (match.groupValues[1] == "json") "application/json" else "application/xml")
                            .withBody(body)
                            .build(),
                    )
                withClue(validation) { validation.hasErrors() shouldBe false }
                if (match.groupValues[1] == "json") {
                    val id = file.fileName.toString().substringBefore(" ")
                    val request = jsonConfig.decodeFromString(requireNotNull(cicsSerializers[id]), body)
                    request.header.brukerid shouldBe "TEST"
                    CopyBookMapper().serialize(request).substring(41, 44) shouldBe id
                } else {
                    val root = requireNotNull(Regex("<ns:([a-zA-Z0-9]+)").find(body)).groupValues[1]
                    val xml = if ("Skatteopplysningv110/" in body) xml110 else xml200
                    val value = xml.decode(body, root, requireNotNull(xmlTypes[root]))
                    xml.encode(value, root, value.javaClass) shouldContain root
                }
            }
        }

        test("JSON bevarer presise desimalbelop og datoer uten tidssone") {
            val request =
                K231M782Request(
                    maksBelop = listOf(K231M740(belopMaxNumeric = BigDecimal("123456789.01"), datoRegistrert = LocalDate.parse("2026-01-02"))),
                )
            val body = jsonConfig.encodeToString(request)
            body shouldContain "\"123456789.01\""
            body shouldContain "\"2026-01-02\""
            jsonConfig.decodeFromString<K231M782Request>(body) shouldBe request
        }

        listOf(
            """{"maksBelop":[{"datoRegistrert":"2026-02-31"}]}""",
            """{"maksBelop":[{"belopMaxNumeric":"NaN"}]}""",
        ).forEachIndexed { index, body ->
            test("JSON avviser ugyldig dato eller belop $index") {
                shouldThrow<SerializationException> {
                    jsonConfig.decodeFromString<K231M782Request>(body)
                }
            }
        }

        listOf(
            "<broken",
            """<ns:omregnSkattRequest xmlns:ns="http://okonomi.nav.no/Skatteopplysningv200/"><trekkvedtakId>42</trekkvedtakId></ns:omregnSkattRequest>""",
            """<ns:omregnSkattRequest xmlns:ns="http://okonomi.nav.no/Skatteopplysningv110/"/>""",
            """<!DOCTYPE request [<!ENTITY xxe SYSTEM "file:///must-not-be-read">]><ns:omregnSkattRequest xmlns:ns="http://okonomi.nav.no/Skatteopplysningv200/">&xxe;</ns:omregnSkattRequest>""",
        ).forEachIndexed { index, body ->
            test("SOAP XML avviser ugyldig skjema eller eksterne entiteter $index") {
                shouldThrow<BadRequestException> {
                    xml200.decode(body, "omregnSkattRequest", OmregnSkattRequest::class.java)
                }
            }
        }
    })

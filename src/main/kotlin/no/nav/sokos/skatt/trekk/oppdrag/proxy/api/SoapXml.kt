package no.nav.sokos.skatt.trekk.oppdrag.proxy.api

import java.io.StringReader
import java.io.StringWriter
import javax.xml.XMLConstants
import javax.xml.namespace.QName
import javax.xml.parsers.DocumentBuilderFactory
import javax.xml.parsers.SAXParserFactory
import javax.xml.transform.dom.DOMSource
import javax.xml.transform.sax.SAXSource
import javax.xml.validation.Schema
import javax.xml.validation.SchemaFactory

import io.ktor.server.plugins.BadRequestException
import jakarta.xml.bind.JAXBContext
import jakarta.xml.bind.JAXBElement
import jakarta.xml.bind.JAXBException
import org.w3c.dom.Element
import org.xml.sax.InputSource
import org.xml.sax.SAXException

internal class SoapXml(
    private val version: String,
) {
    private val namespace = "http://okonomi.nav.no/Skatteopplysningv$version/"
    private val context by lazy { JAXBContext.newInstance("no.nav.okonomi.skatteopplysningv$version") }
    private val schema by lazy { requestSchema() }

    fun <T> decode(
        text: String,
        name: String,
        type: Class<T>,
    ): T {
        val factory =
            SAXParserFactory.newInstance().apply {
                isNamespaceAware = true
                setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true)
                setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
                setFeature("http://xml.org/sax/features/external-general-entities", false)
                setFeature("http://xml.org/sax/features/external-parameter-entities", false)
            }
        try {
            val source = SAXSource(factory.newSAXParser().xmlReader, InputSource(StringReader(text)))
            val element = context.createUnmarshaller().apply { schema = this@SoapXml.schema }.unmarshal(source, type)
            if (element.name != QName(namespace, name)) throw BadRequestException("Unexpected XML root element")
            return element.value
        } catch (_: JAXBException) {
            throw BadRequestException("Invalid XML request; see the WSDL schema")
        } catch (_: SAXException) {
            throw BadRequestException("Invalid XML request")
        }
    }

    fun <T> encode(
        value: T,
        name: String,
        type: Class<T>,
    ): String =
        StringWriter()
            .also {
                context.createMarshaller().marshal(JAXBElement(QName(namespace, name), type, value), it)
            }.toString()

    private fun requestSchema(): Schema {
        val factory =
            DocumentBuilderFactory.newInstance().apply {
                isNamespaceAware = true
                setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
                setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "")
                setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "")
            }
        val document =
            requireNotNull(javaClass.getResourceAsStream("/wsdl/Skatteopplysningv$version.wsdl")).use {
                factory.newDocumentBuilder().parse(it)
            }
        val schema = document.getElementsByTagNameNS(XMLConstants.W3C_XML_SCHEMA_NS_URI, "schema").item(0) as Element
        schema.setAttributeNS(XMLConstants.XMLNS_ATTRIBUTE_NS_URI, "xmlns:tns", namespace)
        val elements =
            if (version == "110") {
                mapOf("hentSkatteopplysningRequest" to "SkatteopplysningsParametere", "lagreSkatteopplysningRequest" to "Skatteopplysning")
            } else {
                mapOf(
                    "debitor" to "Debitor",
                    "ping" to "PingRequest",
                    "oppdaterSkattetrekkvedtakRequest" to "OppdaterSkattetrekkvedtakRequest",
                    "lagreEtterbetalingTidligereAarRequest" to "LagreEtterbetalingTidligereAarRequest",
                    "omregnSkattRequest" to "OmregnSkattRequest",
                )
            }
        elements.forEach { (name, type) ->
            schema.appendChild(
                document.createElementNS(XMLConstants.W3C_XML_SCHEMA_NS_URI, "xs:element").apply {
                    setAttribute("name", name)
                    setAttribute("type", "tns:$type")
                },
            )
        }
        return SchemaFactory
            .newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI)
            .apply {
                setProperty(XMLConstants.ACCESS_EXTERNAL_DTD, "")
                setProperty(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "")
            }.newSchema(DOMSource(schema))
    }
}

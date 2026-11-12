package no.nav.sokos.skatt.trekk.oppdrag.proxy.cics

import java.io.InputStream
import java.io.OutputStream
import java.nio.CharBuffer
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction

import jakarta.resource.cci.Record
import jakarta.resource.cci.Streamable

class JavaStringRecord(
    var value: String = "",
) : Record,
    Streamable {
    private var name = "JavaStringRecord"
    private var description = "Cp277 CICS commarea"

    override fun getRecordName(): String = name

    override fun setRecordName(recordName: String) {
        name = recordName
    }

    override fun getRecordShortDescription(): String = description

    override fun setRecordShortDescription(recordShortDescription: String) {
        description = recordShortDescription
    }

    public override fun clone(): JavaStringRecord = JavaStringRecord(value)

    override fun read(input: InputStream) {
        value = String(input.readBytes(), CHARSET)
    }

    override fun write(output: OutputStream) {
        output.write(encode(value))
    }

    companion object {
        val CHARSET: Charset = Charset.forName("Cp277")

        fun encode(value: String): ByteArray {
            val encoded =
                CHARSET
                    .newEncoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .encode(CharBuffer.wrap(value))
            return ByteArray(encoded.remaining()).also(encoded::get)
        }
    }
}

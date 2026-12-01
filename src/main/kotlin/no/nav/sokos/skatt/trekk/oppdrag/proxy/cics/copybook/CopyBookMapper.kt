package no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.copybook

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.concurrent.atomic.AtomicInteger

import kotlin.reflect.KClass
import kotlin.reflect.KProperty1
import kotlin.reflect.full.findAnnotation
import kotlin.reflect.full.memberProperties
import kotlin.reflect.full.primaryConstructor

class CopyBookMapper {
    fun serialize(value: Any): String =
        properties(value::class).joinToString("") { property ->
            val field = property.getter.call(value)
            property.findAnnotation<Picture>()?.let { return@joinToString format(field, it, property.name) }
            if (property.findAnnotation<CopyBook>() != null) {
                field?.let(::serialize) ?: ""
            } else {
                (field as List<*>).joinToString("") { serialize(requireNotNull(it)) }
            }
        }

    fun <T : Any> deserialize(
        type: KClass<T>,
        message: String,
    ): T {
        val offset = AtomicInteger()
        val result = parse(type, message, offset)
        val remaining = message.substring(offset.get()).trim(' ', '\u0000')
        if (remaining.isNotEmpty() && remaining != "999") {
            throw CopyBookException("Unexpected copybook data at offset ${offset.get()}")
        }
        return result
    }

    private fun <T : Any> parse(
        type: KClass<T>,
        message: String,
        offset: AtomicInteger,
    ): T {
        val constructor = requireNotNull(type.primaryConstructor)
        val values = mutableMapOf<String, Any?>()
        properties(type).forEach { property ->
            val picture = property.findAnnotation<Picture>()
            val copy = property.findAnnotation<CopyBook>()
            val records = property.findAnnotation<CopyBookRecords>()
            values[property.name] =
                when {
                    picture != null -> {
                        val start = offset.getAndAdd(picture.length)
                        if (start + picture.length > message.length) {
                            throw CopyBookException("Truncated copybook field ${property.name} at offset $start")
                        }
                        val raw = message.substring(start, start + picture.length).trim(' ', '\u0000')
                        parseValue(property.returnType.classifier as KClass<*>, raw, picture, property.name)
                    }
                    copy != null -> {
                        if (copy.optionalPrefix.isNotEmpty() && !message.startsWith(copy.optionalPrefix, offset.get())) {
                            null
                        } else {
                            parse(property.returnType.classifier as KClass<*>, message, offset)
                        }
                    }
                    records != null -> {
                        if (records.count.isNotEmpty()) {
                            val count =
                                records.count.split('.').fold(values as Any?) { current, part ->
                                    if (current is Map<*, *>) {
                                        current[part]
                                    } else {
                                        current?.let { obj ->
                                            obj::class
                                                .memberProperties
                                                .single { it.name == part }
                                                .getter
                                                .call(obj)
                                        }
                                    }
                                } as? Int ?: throw CopyBookException("Missing record count ${records.count}")
                            if (count < 0 || count > message.length - offset.get()) {
                                throw CopyBookException("Invalid record count ${records.count}")
                            }
                            List(count) { parse(records.type, message, offset) }
                        } else {
                            buildList {
                                while (message.startsWith(records.prefix, offset.get())) {
                                    val start = offset.get()
                                    add(parse(records.type, message, offset))
                                    check(offset.get() > start) { "Empty copybook record" }
                                }
                            }
                        }
                    }
                    else -> throw CopyBookException("Missing copybook annotation on ${property.name}")
                }
        }
        return constructor.callBy(constructor.parameters.associateWith { values[it.name] })
    }

    private fun parseValue(
        type: KClass<*>,
        raw: String,
        picture: Picture,
        field: String,
    ): Any? {
        if (raw.isEmpty()) return null
        return try {
            when (type) {
                String::class -> raw
                Int::class -> raw.toInt()
                Long::class -> raw.toLong()
                BigDecimal::class ->
                    if (',' in raw || '.' in raw) {
                        raw.replace(',', '.').toBigDecimal()
                    } else {
                        raw.toBigDecimal().movePointLeft(picture.decimalScale)
                    }
                LocalDate::class -> if (raw == "00000000") null else LocalDate.parse(raw, DateTimeFormatter.BASIC_ISO_DATE)
                else -> throw CopyBookException("Unsupported copybook type for $field")
            }
        } catch (_: IllegalArgumentException) {
            throw CopyBookException("Invalid copybook field $field")
        } catch (_: java.time.format.DateTimeParseException) {
            throw CopyBookException("Invalid copybook date $field")
        }
    }

    private fun format(
        value: Any?,
        picture: Picture,
        field: String,
    ): String {
        val raw =
            when (value) {
                null -> ""
                is BigDecimal -> value.setScale(picture.decimalScale, RoundingMode.UNNECESSARY).unscaledValue().toString()
                is LocalDate -> value.format(DateTimeFormatter.BASIC_ISO_DATE)
                else -> value.toString()
            }
        require(raw.length <= picture.length) { "Copybook field $field exceeds ${picture.length} characters" }
        return if (picture.numeric || value is BigDecimal) {
            if (raw.startsWith('-')) {
                "-" + raw.drop(1).padStart(picture.length - 1, '0')
            } else {
                raw.padStart(picture.length, '0')
            }
        } else {
            raw.padEnd(picture.length, ' ')
        }
    }

    private fun properties(type: KClass<*>): List<KProperty1<out Any, *>> =
        type.memberProperties
            .map { property ->
                val indexes =
                    listOfNotNull(
                        property.findAnnotation<Picture>()?.index,
                        property.findAnnotation<CopyBook>()?.index,
                        property.findAnnotation<CopyBookRecords>()?.index,
                    )
                require(indexes.size == 1) { "Expected one copybook annotation on ${property.name}" }
                property to indexes.single()
            }.sortedBy { it.second }
            .also { fields -> require(fields.map { it.second } == fields.indices.toList()) { "Nonsequential copybook indexes" } }
            .map { it.first }
}

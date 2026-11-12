package no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.copybook

import kotlin.reflect.KClass

@Target(AnnotationTarget.PROPERTY)
@Retention(AnnotationRetention.RUNTIME)
annotation class Picture(
    val index: Int,
    val length: Int,
    val numeric: Boolean = false,
    val decimalScale: Int = 0,
)

@Target(AnnotationTarget.PROPERTY)
@Retention(AnnotationRetention.RUNTIME)
annotation class CopyBook(
    val index: Int,
    val optionalPrefix: String = "",
)

@Target(AnnotationTarget.PROPERTY)
@Retention(AnnotationRetention.RUNTIME)
annotation class CopyBookRecords(
    val index: Int,
    val type: KClass<*>,
    val count: String = "",
    val prefix: String = "",
)

class CopyBookException(
    message: String,
) : RuntimeException(message)

package no.nav.sokos.skatt.trekk.oppdrag.proxy.config

import kotlinx.serialization.Serializable

import com.typesafe.config.ConfigFactory
import io.ktor.server.config.ApplicationConfig
import io.ktor.server.config.HoconApplicationConfig
import io.ktor.server.config.getAs
import io.ktor.server.config.withFallback

private const val APPLICATION_CONF = "application"
private const val AZUREAD_CONF = "azureAd"

object PropertiesConfig {
    lateinit var config: ApplicationConfig
        private set

    fun load(applicationConfig: ApplicationConfig) {
        if (!::config.isInitialized) {
            config = applicationConfig
        }
    }

    val applicationProperties by lazy {
        config.property(APPLICATION_CONF).getAs<ApplicationProperties>()
    }

    val azureAdProperties by lazy {
        config.property(AZUREAD_CONF).getAs<AzureAdProperties>()
    }

    val soapProperties by lazy {
        config.property("soap").getAs<SoapProperties>()
    }

    val cicsProperties by lazy {
        config.property("cics").getAs<CicsProperties>()
    }

    val mqProperties by lazy {
        config.property("mq").getAs<MqProperties>()
    }

    @Serializable
    data class ApplicationProperties(
        val profile: Profile,
        val appName: String,
        val namespace: String,
    ) {
        val isLocal = profile == Profile.LOCAL
        val isTest = profile == Profile.TEST
        val isProd = profile == Profile.PROD
    }

    @Serializable
    data class AzureAdProperties(
        val clientId: String,
        val wellKnownUrl: String,
    )

    @Serializable
    data class SoapProperties(
        val skatteopplysningV110HentEndpointUrl: String,
        val skatteopplysningV110LagreEndpointUrl: String,
        val skatteopplysningV200EndpointUrl: String,
        val connectionTimeoutMs: Long = 10_000,
        val receiveTimeoutMs: Long = 60_000,
    ) {
        init {
            require(connectionTimeoutMs > 0) { "connectionTimeoutMs must be positive" }
            require(receiveTimeoutMs > 0) { "receiveTimeoutMs must be positive" }
        }
    }

    @Serializable
    data class CicsProperties(
        val serverName: String,
        val connectionUrl: String,
        val port: Int = 2006,
        val timeoutSeconds: Int = 60,
    ) {
        init {
            require(port in 1..65535) { "Invalid CICS port" }
            require(timeoutSeconds > 0) { "CICS timeout must be positive" }
        }
    }

    @Serializable
    data class MqProperties(
        val host: String,
        val queueManager: String,
        val channel: String,
        val username: String,
        val password: String,
        val requestQueue: String,
        val replyQueue: String,
        val requestQueueManager: String,
        val replyQueueManager: String,
        val port: Int = 1414,
        val receiveTimeoutMs: Long = 60_000,
        val timeToLiveMs: Long = 60_000,
    ) {
        init {
            require(port in 1..65535) { "Invalid MQ port" }
            require(receiveTimeoutMs > 0 && timeToLiveMs > 0) { "MQ timeouts must be positive" }
        }
    }
}

fun ApplicationConfig.loadEnv(): ApplicationConfig {
    val hoconConfig = HoconApplicationConfig(ConfigFactory.load())
    val environmentName = System.getenv("NAIS_CLUSTER_NAME") ?: System.getProperty("NAIS_CLUSTER_NAME")
    val environment = environmentName?.lowercase()?.substringBefore("-") ?: "local"

    val environmentConfig = ApplicationConfig("application-$environment.conf")
    return environmentConfig overriding this overriding hoconConfig
}

infix fun ApplicationConfig.overriding(other: ApplicationConfig): ApplicationConfig = this.withFallback(other)

enum class Profile {
    LOCAL,
    TEST,
    DEV,
    PROD,
}

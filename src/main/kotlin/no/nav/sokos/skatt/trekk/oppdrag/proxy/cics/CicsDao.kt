package no.nav.sokos.skatt.trekk.oppdrag.proxy.cics

import com.ibm.jakarta.connector2.cics.CICSConnectionFactory
import com.ibm.jakarta.connector2.cics.ECIInteractionSpec
import com.ibm.jakarta.connector2.cics.ECIManagedConnectionFactory
import jakarta.resource.cci.ConnectionFactory
import jakarta.resource.cci.InteractionSpec

import no.nav.sokos.skatt.trekk.oppdrag.proxy.config.PropertiesConfig.CicsProperties

fun interface CicsGateway {
    fun execute(
        program: String,
        message: String,
    ): String
}

class CicsDao(
    private val connectionFactory: ConnectionFactory,
    private val timeoutSeconds: Int,
) : CicsGateway {
    override fun execute(
        program: String,
        message: String,
    ): String {
        require(JavaStringRecord.encode(message).size <= COMMAREA_LENGTH) { "CICS request exceeds commarea" }
        val connection = connectionFactory.connection
        AutoCloseable { connection.close() }.use {
            val interaction = connection.createInteraction()
            AutoCloseable { interaction.close() }.use {
                val specification =
                    ECIInteractionSpec(InteractionSpec.SYNC_SEND_RECEIVE, program).apply {
                        commareaLength = COMMAREA_LENGTH
                        executeTimeout = timeoutSeconds
                    }
                val output = JavaStringRecord()
                check(interaction.execute(specification, JavaStringRecord(message), output)) { "CICS returned no response" }
                return output.value
            }
        }
    }

    companion object {
        private const val COMMAREA_LENGTH = 32_000

        fun create(properties: CicsProperties): CicsDao {
            require(properties.serverName.isNotBlank() && properties.connectionUrl.isNotBlank()) { "CICS connection is not configured" }
            val factory =
                ECIManagedConnectionFactory().apply {
                    serverName = properties.serverName
                    connectionURL = properties.connectionUrl
                    portNumber = properties.port.toString()
                }
            return CicsDao(factory.createConnectionFactory() as CICSConnectionFactory, properties.timeoutSeconds)
        }
    }
}

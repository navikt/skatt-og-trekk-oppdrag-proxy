package no.nav.sokos.skatt.trekk.oppdrag.proxy.config

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.ktor.server.config.ApplicationConfig
import io.ktor.server.config.getAs

import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.CicsDao
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.LargeMessageJmsDao

internal class CicsConfigTest :
    FunSpec({
        test("leser CICS og MQ fra HOCON uten aa koble til eksterne tjenester") {
            val config = ApplicationConfig("application-test.conf")
            val cics = config.property("cics").getAs<PropertiesConfig.CicsProperties>()
            val mq = config.property("mq").getAs<PropertiesConfig.MqProperties>()

            cics.port shouldBe 2006
            mq.port shouldBe 1414
            shouldThrow<IllegalArgumentException> { CicsDao.create(cics.copy(serverName = "", connectionUrl = "")) }
            shouldThrow<IllegalArgumentException> { LargeMessageJmsDao.create(mq.copy(host = "")) }
            shouldThrow<IllegalArgumentException> { cics.copy(timeoutSeconds = 0) }
            shouldThrow<IllegalArgumentException> { cics.copy(port = 65536) }
            shouldThrow<IllegalArgumentException> { mq.copy(receiveTimeoutMs = 0) }
            shouldThrow<IllegalArgumentException> { mq.copy(timeToLiveMs = 0) }
        }
    })

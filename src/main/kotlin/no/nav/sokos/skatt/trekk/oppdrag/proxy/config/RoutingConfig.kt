package no.nav.sokos.skatt.trekk.oppdrag.proxy.config

import io.ktor.server.application.Application
import io.ktor.server.auth.authenticate
import io.ktor.server.routing.routing

import no.nav.sokos.skatt.trekk.oppdrag.proxy.api.cicsApi
import no.nav.sokos.skatt.trekk.oppdrag.proxy.api.soapApi
import no.nav.sokos.skatt.trekk.oppdrag.proxy.cics.SkattOgTrekkCicsClientService
import no.nav.sokos.skatt.trekk.oppdrag.proxy.soap.SkatteopplysningV110ClientService
import no.nav.sokos.skatt.trekk.oppdrag.proxy.soap.SkatteopplysningV200ClientService

fun Application.routingConfig(applicationState: ApplicationState) {
    val cics by lazy { SkattOgTrekkCicsClientService() }
    val v110 by lazy { SkatteopplysningV110ClientService() }
    val v200 by lazy { SkatteopplysningV200ClientService() }
    routing {
        internalNaisRoutes(applicationState)
        authenticate(AUTHENTICATION_NAME) {
            cicsApi { cics }
            soapApi({ v110 }, { v200 })
        }
    }
}

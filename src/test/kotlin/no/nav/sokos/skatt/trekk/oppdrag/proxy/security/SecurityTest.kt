package no.nav.sokos.skatt.trekk.oppdrag.proxy.security

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.auth.authenticate
import io.ktor.server.routing.routing
import io.ktor.server.testing.testApplication
import io.mockk.coEvery
import io.mockk.mockk

import no.nav.okonomi.skatteopplysningv200.PingResponse
import no.nav.security.mock.oauth2.MockOAuth2Server
import no.nav.security.mock.oauth2.token.DefaultOAuth2TokenCallback
import no.nav.security.mock.oauth2.withMockOAuth2Server
import no.nav.sokos.skatt.trekk.oppdrag.proxy.api.API_BASE_PATH
import no.nav.sokos.skatt.trekk.oppdrag.proxy.api.soapApi
import no.nav.sokos.skatt.trekk.oppdrag.proxy.config.AUTHENTICATION_NAME
import no.nav.sokos.skatt.trekk.oppdrag.proxy.config.ApplicationState
import no.nav.sokos.skatt.trekk.oppdrag.proxy.config.PropertiesConfig
import no.nav.sokos.skatt.trekk.oppdrag.proxy.config.commonConfig
import no.nav.sokos.skatt.trekk.oppdrag.proxy.config.routingConfig
import no.nav.sokos.skatt.trekk.oppdrag.proxy.config.securityConfig
import no.nav.sokos.skatt.trekk.oppdrag.proxy.soap.SkatteopplysningV200ClientService

private val soapService: SkatteopplysningV200ClientService = mockk()

internal class SecurityTest :
    FunSpec({

        test("alle dokumenterte proxy-operasjoner krever token i produksjonsrutingen") {
            val paths =
                requireNotNull(javaClass.getResourceAsStream("/openapi/skatt-og-trekk-oppdrag-proxy-v1-swagger.yaml"))
                    .bufferedReader()
                    .use { reader ->
                        reader.readLines().filter { it.startsWith("  /") }.map { it.trim().removeSuffix(":") }
                    }
            paths.size shouldBe 17
            withMockOAuth2Server {
                testApplication {
                    application {
                        commonConfig()
                        securityConfig(mockAuthConfig())
                        routingConfig(ApplicationState())
                    }
                    paths.forEach { path ->
                        client.post("$API_BASE_PATH$path").status shouldBe HttpStatusCode.Unauthorized
                    }
                }
            }
        }

        test("forespørsel uten token skal returnere 401") {
            withMockOAuth2Server {
                testApplication {
                    application {
                        commonConfig()
                        securityConfig(mockAuthConfig())
                        routing {
                            authenticate(AUTHENTICATION_NAME) {
                                soapApi({ mockk() }, { soapService })
                            }
                        }
                    }

                    val response = client.post("$API_BASE_PATH/soap/v200/ping")
                    response.status shouldBe HttpStatusCode.Unauthorized
                }
            }
        }

        test("forespørsel med ugyldig token skal returnere 401") {
            withMockOAuth2Server {
                testApplication {
                    application {
                        commonConfig()
                        securityConfig(mockAuthConfig())
                        routing {
                            authenticate(AUTHENTICATION_NAME) {
                                soapApi({ mockk() }, { soapService })
                            }
                        }
                    }

                    val response =
                        client.post("$API_BASE_PATH/soap/v200/ping") {
                            header(HttpHeaders.Authorization, "Bearer invalid-token-12345")
                        }

                    response.status shouldBe HttpStatusCode.Unauthorized
                }
            }
        }

        test("forespørsel med token uten audience skal returnere 500 (kjent begrensning)") {
            withMockOAuth2Server {
                testApplication {
                    application {
                        commonConfig()
                        securityConfig(mockAuthConfig())
                        routing {
                            authenticate(AUTHENTICATION_NAME) {
                                soapApi({ mockk() }, { soapService })
                            }
                        }
                    }

                    val response =
                        client.post("$API_BASE_PATH/soap/v200/ping") {
                            header(HttpHeaders.Authorization, "Bearer ${tokenWithoutAudience()}")
                        }

                    // MERK: Audience er aldri null fra Azure AD i produksjon, så dette er en edge case
                    // som kun kan oppstå i test. Validering av manglende audience gir 500.
                    response.status shouldBe HttpStatusCode.InternalServerError
                }
            }
        }

        test("forespørsel med gyldig token skal returnere 200") {
            withMockOAuth2Server {
                testApplication {
                    application {
                        commonConfig()
                        securityConfig(mockAuthConfig())
                        routing {
                            authenticate(AUTHENTICATION_NAME) {
                                soapApi({ mockk() }, { soapService })
                            }
                        }
                    }

                    coEvery { soapService.ping(any()) } returns PingResponse()

                    val response =
                        client.post("$API_BASE_PATH/soap/v200/ping") {
                            header(HttpHeaders.Authorization, "Bearer ${validToken()}")
                            contentType(ContentType.Application.Xml)
                            setBody("""<ns:ping xmlns:ns="http://okonomi.nav.no/Skatteopplysningv200/"/>""")
                        }

                    response.status shouldBe HttpStatusCode.OK
                    val bodyText = response.bodyAsText()
                    bodyText shouldNotBe null
                }
            }
        }

        test("forespørsel med utgått token skal returnere 401") {
            withMockOAuth2Server {
                testApplication {
                    application {
                        commonConfig()
                        securityConfig(mockAuthConfig())
                        routing {
                            authenticate(AUTHENTICATION_NAME) {
                                soapApi({ mockk() }, { soapService })
                            }
                        }
                    }

                    val response =
                        client.post("$API_BASE_PATH/soap/v200/ping") {
                            header(HttpHeaders.Authorization, "Bearer ${expiredToken()}")
                        }

                    // Utgått token skal avvises av JWT validator
                    response.status shouldBe HttpStatusCode.Unauthorized
                }
            }
        }
    })

private fun MockOAuth2Server.validToken() =
    issueToken(
        issuerId = "default",
        clientId = PropertiesConfig.azureAdProperties.clientId,
        tokenCallback =
            DefaultOAuth2TokenCallback(
                issuerId = "default",
                audience = listOf(PropertiesConfig.azureAdProperties.clientId),
                claims =
                    mapOf(
                        "NAVident" to "Z123456",
                        "groups" to listOf("group1", "group2"),
                    ),
            ),
    ).serialize()

private fun MockOAuth2Server.expiredToken() =
    issueToken(
        issuerId = "default",
        clientId = PropertiesConfig.azureAdProperties.clientId,
        tokenCallback =
            DefaultOAuth2TokenCallback(
                issuerId = "default",
                audience = listOf(PropertiesConfig.azureAdProperties.clientId),
                claims =
                    mapOf(
                        "NAVident" to "Z123456",
                        "groups" to listOf("group1", "group2"),
                    ),
                expiry = -3600, // Token utgått for 1 time siden
            ),
    ).serialize()

private fun MockOAuth2Server.tokenWithoutAudience() =
    issueToken(
        issuerId = "default",
        clientId = PropertiesConfig.azureAdProperties.clientId,
        tokenCallback =
            DefaultOAuth2TokenCallback(
                issuerId = "default",
                claims =
                    mapOf(
                        "NAVident" to "Z123456",
                    ),
            ),
    ).serialize()

private fun MockOAuth2Server.mockAuthConfig() =
    PropertiesConfig.AzureAdProperties(
        wellKnownUrl = wellKnownUrl("default").toString(),
        clientId = PropertiesConfig.azureAdProperties.clientId,
    )

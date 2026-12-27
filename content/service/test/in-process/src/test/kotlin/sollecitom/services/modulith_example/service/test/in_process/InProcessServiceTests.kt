package sollecitom.services.modulith_example.service.test.in_process

import org.http4k.client.ApacheAsyncClient
import sollecitom.libs.swissknife.configuration.domain.Environment
import sollecitom.libs.swissknife.configuration.domain.EnvironmentKey
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.api.TestInstance.Lifecycle.PER_CLASS
import sollecitom.libs.pillar.acme.conventions.Conventions
import sollecitom.libs.pillar.acme.conventions.ExampleConventions
import sollecitom.libs.swissknife.core.domain.identity.factory.invoke
import sollecitom.libs.swissknife.core.domain.lifecycle.startBlocking
import sollecitom.libs.swissknife.core.domain.lifecycle.stopBlocking
import sollecitom.libs.swissknife.core.test.utils.testProvider
import sollecitom.libs.swissknife.core.utils.Generators
import sollecitom.libs.swissknife.pulsar.test.utils.newPulsarContainer
import sollecitom.libs.swissknife.web.api.test.utils.withResponseTimeout
import sollecitom.libs.swissknife.web.service.domain.WebService
import sollecitom.services.modulith_example.configuration.ServiceProperties
import sollecitom.services.modulith_example.service.starter.modulithExample
import sollecitom.services.modulith_example.service.test.specification.ServiceTestSpecification
import kotlin.time.Duration.Companion.seconds

@TestInstance(PER_CLASS)
class InProcessServiceTests : ServiceTestSpecification, Generators by Generators.testProvider, Conventions by ExampleConventions {


    //    override val openTelemetryCollector = GrafanaOpenTelemetryStack.newContainer()
    override val pulsar = newPulsarContainer()

    //    override val postgres = PostgresDockerContainer()
    private val httpServerProperties = mapOf(EnvironmentKey.servicePort to "0", EnvironmentKey.healthPort to "0")

    //    override val postgresConnectionOptions by lazy { postgres.connectionOptions() }
//    private val openTelemetryProperties by lazy {
//        mapOf(
//            ServiceProperties.openTelemetryEndpointUrl to openTelemetryCollector.otlpGrpcUrl
//        )
//    }
//    private val postgresProperties by lazy {
//        mapOf(
//            ServiceProperties.postgresConnectionURI to postgresConnectionOptions.schemeLessURI.toString(),
//            ServiceProperties.postgresUsername to postgresConnectionOptions.user.value,
//            ServiceProperties.postgresPassword to postgresConnectionOptions.password.value
//        )
//    }
    private val pulsarProperties by lazy {
        mapOf(
            ServiceProperties.pulsar.brokerUrl to pulsar.pulsarBrokerUrl
        )
    }
    private val serviceInstanceProperties = mapOf(
        EnvironmentKey.instanceNodeName to newId().stringValue,
        EnvironmentKey.instanceGroupName to "modulith-example-service"
    )
    private val environment by lazy { Environment.from(httpServerProperties + pulsarProperties + serviceInstanceProperties) }
    override val service by lazy { WebService.modulithExample(environment) }
    override val httpClient = ApacheAsyncClient.withResponseTimeout(20.seconds)

    @BeforeAll
    fun beforeAll() {
        specificationBeforeAll()
        service.startBlocking()
    }

    @AfterAll
    fun afterAll() {
        service.stopBlocking()
        specificationAfterAll()
    }
}
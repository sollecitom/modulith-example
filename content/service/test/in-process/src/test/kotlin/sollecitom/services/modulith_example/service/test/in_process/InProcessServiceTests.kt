package sollecitom.services.modulith_example.service.test.in_process

import org.http4k.client.ApacheAsyncClient
import sollecitom.libs.swissknife.configuration.domain.Environment
import sollecitom.libs.swissknife.configuration.domain.EnvironmentKey
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import assertk.assertThat
import assertk.assertions.isEqualTo
import org.http4k.core.Method.POST
import org.http4k.core.Request
import org.http4k.core.Status
import sollecitom.libs.pillar.web.api.utils.api.withInvocationContext
import sollecitom.libs.swissknife.correlation.core.test.utils.testWithInvocationContext
import sollecitom.libs.swissknife.http4k.utils.body
import sollecitom.libs.swissknife.http4k.utils.invoke
import sollecitom.libs.swissknife.web.api.test.utils.httpURLWithPath
import sollecitom.services.modulith_example.modules.payment_command_endpoint.adapters.driving.http.endpoint.serde.argument.jsonSerde
import sollecitom.services.modulith_example.modules.payment_command_endpoint.application.model.send_payment.SendPayment
import sollecitom.services.modulith_example.shared.account.domain.model.event.SendPaymentCommand
import sollecitom.services.modulith_example.shared.account.domain.test.utils.create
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
import kotlin.time.Duration.Companion.milliseconds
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
    private val environment by lazy { environmentWith() }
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

    @Test
    fun `sending a payment whose processing takes longer than the configured processing timeout`() = testWithInvocationContext(timeout = timeout) {

        // Another instance of the service, so its producers are named apart from the shared one's.
        val impatient = WebService.modulithExample(environmentWith(EnvironmentKey.instanceNodeName.name to newId().stringValue, "modules.payment_command_endpoint.processing.timeout" to SHORTER_THAN_PROCESSING.toString()))
        impatient.start()
        val payload = SendPayment.Arguments.jsonSerde.serialize(SendPayment.Arguments(SendPaymentCommand.create()))
        val request = Request(POST, impatient.httpURLWithPath("commands/send-payment/v1")).body(payload).withInvocationContext()

        val response = try {
            httpClient(request)
        } finally {
            impatient.stop()
        }

        assertThat(response.status).isEqualTo(Status.INTERNAL_SERVER_ERROR)
    }

    private fun environmentWith(vararg settings: Pair<String, String>) = Environment.from(*((httpServerProperties + pulsarProperties + serviceInstanceProperties).map { (key, value) -> key.name to value } + settings).toTypedArray())

    private companion object {
        // Well below the time the payment command endpoint's stubbed processing takes.
        val SHORTER_THAN_PROCESSING = 100.milliseconds
    }
}
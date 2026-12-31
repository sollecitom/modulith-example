package sollecitom.services.modulith_example.service.test.in_process

import org.http4k.client.ApacheAsyncClient
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import assertk.assertThat
import assertk.assertions.isEqualTo
import org.http4k.core.Method.POST
import org.http4k.core.Request
import org.http4k.core.Status
import sollecitom.libs.pillar.web.api.utils.api.withInvocationContext
import kotlinx.coroutines.withTimeout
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
import sollecitom.libs.swissknife.configuration.domain.Environment
import sollecitom.libs.swissknife.core.domain.lifecycle.stopBlocking
import sollecitom.libs.swissknife.core.test.utils.lifecycle.RecordingProcessHalter
import sollecitom.libs.swissknife.core.test.utils.testProvider
import sollecitom.libs.swissknife.core.utils.Generators
import sollecitom.libs.swissknife.pulsar.test.utils.newPulsarContainer
import sollecitom.libs.swissknife.web.api.test.utils.withResponseTimeout
import sollecitom.libs.swissknife.web.service.domain.WebService
import sollecitom.services.modulith_example.service.starter.modulithExample
import sollecitom.services.modulith_example.service.test.specification.ServiceTestSpecification
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@TestInstance(PER_CLASS)
class InProcessServiceTests : ServiceTestSpecification, Generators by Generators.testProvider, Conventions by ExampleConventions {


    //    override val openTelemetryCollector = GrafanaOpenTelemetryStack.newContainer()
    override val pulsar = newPulsarContainer()

    //    override val postgres = PostgresDockerContainer()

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
    private val environment by lazy { serviceEnvironment(brokerUrl = pulsar.pulsarBrokerUrl) }
    // Stands in for the process's halter, so a fatal failure in any test is recorded and fails it, instead of exiting the test JVM.
    private val halter = RecordingProcessHalter()
    override val service by lazy { WebService.modulithExample(environment, halter) }
    override val httpClient = ApacheAsyncClient.withResponseTimeout(20.seconds)

    @BeforeAll
    suspend fun beforeAll() {
        specificationBeforeAll()
        service.start()
    }

    @AfterEach
    fun nothingHalted() = halter.assertNoHalts()

    // A halt can come while the service stops, after the last test's check, so the halter is checked once more once everything has stopped.
    @AfterAll
    fun afterAll() {
        service.stopBlocking()
        specificationAfterAll()
        halter.assertNoHalts()
    }

    @Test
    suspend fun `sending a payment whose processing takes longer than the configured processing timeout`(): Unit = withTimeout(timeout) {

        testWithInvocationContext {
            // Another instance of the service, in a group of its own, so it never shares the shared instance's producer names or messages.
            val environment = serviceEnvironment(brokerUrl = pulsar.pulsarBrokerUrl, groupName = "modulith-example-service-with-a-short-processing-timeout", "modules.payment_command_endpoint.processing.timeout" to SHORTER_THAN_PROCESSING.toString())
            val payload = SendPayment.Arguments.jsonSerde.serialize(SendPayment.Arguments(SendPaymentCommand.create()))

            val response = withStartedService(environment) { impatient -> httpClient(Request(POST, impatient.httpURLWithPath("commands/send-payment/v1")).body(payload).withInvocationContext()) }

            assertThat(response.status).isEqualTo(Status.INTERNAL_SERVER_ERROR)
        }
    }

    private suspend fun <RESULT> withStartedService(environment: Environment, action: suspend (WebService) -> RESULT): RESULT {

        val started = WebService.modulithExample(environment, halter)
        return try {
            started.start()
            action(started)
        } finally {
            started.stop()
        }
    }

    private companion object {
        // Well below the time the payment command endpoint's stubbed processing takes.
        val SHORTER_THAN_PROCESSING = 100.milliseconds
    }
}
package sollecitom.services.modulith_example.modules.payment_command_endpoint.module.implementation

import kotlinx.coroutines.delay
import org.apache.pulsar.client.api.PulsarClient
import sollecitom.libs.swissknife.configuration.domain.ConfigurationProblems
import sollecitom.libs.swissknife.configuration.domain.Environment
import sollecitom.libs.swissknife.configuration.domain.EnvironmentKey
import sollecitom.libs.swissknife.configuration.domain.UnknownKeys
import sollecitom.libs.swissknife.configuration.domain.durationsInWholeMilliseconds
import sollecitom.libs.swissknife.core.domain.locale.WithDefaultLocale
import sollecitom.libs.swissknife.core.domain.text.Name
import sollecitom.libs.swissknife.core.utils.Generators
import sollecitom.libs.swissknife.messaging.domain.message.properties.MessagePropertyNames
import sollecitom.libs.swissknife.messaging.domain.message.publisher.MessagePublisher
import sollecitom.libs.swissknife.service.domain.ModuleHost
import sollecitom.libs.swissknife.service.domain.ServiceInfo
import sollecitom.libs.swissknife.service.domain.ServiceModule
import sollecitom.libs.swissknife.service.domain.withModuleName
import sollecitom.libs.swissknife.service.http.domain.ServiceModuleWithHttpDrivingAdapter
import sollecitom.libs.swissknife.web.api.utils.api.HttpApiDefinition
import sollecitom.services.modulith_example.modules.payment_command_endpoint.adapters.driven.nats.StubbedSendPaymentProcessingResultSubscriber
import sollecitom.services.modulith_example.modules.payment_command_endpoint.adapters.driving.http.endpoint.SendPaymentCommandEndpoint
import sollecitom.services.modulith_example.modules.payment_command_endpoint.application.model.Application
import sollecitom.services.modulith_example.modules.payment_command_endpoint.application.model.create
import sollecitom.services.modulith_example.modules.payment_command_endpoint.domain.model.PaymentProcessingResult.ProcessedSuccessfully
import sollecitom.services.modulith_example.modules.payment_command_endpoint.domain.model.SendPaymentProcessingResultSubscriber
import sollecitom.services.modulith_example.shared.account.messaging.adapters.accountEvent
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

private class PaymentCommandEndpointModule(pulsarClient: PulsarClient, service: ServiceInfo, environment: Environment, defaultLocaleSettings: WithDefaultLocale, generators: Generators, messagePropertyNames: MessagePropertyNames, httpApiDefinition: HttpApiDefinition) : ServiceModuleWithHttpDrivingAdapter, WithDefaultLocale by defaultLocaleSettings, Generators by generators, MessagePropertyNames by messagePropertyNames, HttpApiDefinition by httpApiDefinition {

    override val name get() = moduleName
    private val instanceInfo = service.withModuleName(moduleName)
    private val accountEventPublisher = MessagePublisher.accountEvent(pulsarClient, instanceInfo)
    private val sendPaymentProcessingResultSubscriber: SendPaymentProcessingResultSubscriber = StubbedSendPaymentProcessingResultSubscriber {
        delay(2.seconds)
        ProcessedSuccessfully
    }
    private val application = Application.create(publisher = accountEventPublisher, commandOutcomeSubscriber = sendPaymentProcessingResultSubscriber)
    override val httpEndpoints = setOf(
        SendPaymentCommandEndpoint(application, processingTimeout = processingTimeoutIn(environment)),
    )

    override suspend fun start() = accountEventPublisher.start()

    override suspend fun stop() {
        accountEventPublisher.stop()
        sendPaymentProcessingResultSubscriber.stop()
    }

    companion object {

        private val moduleName = Name("payment-command-endpoint")
        private const val ROOT = "modules.payment_command_endpoint"

        /** How long a send-payment request waits for its payment to be processed before it fails, `10s` unless set, from `1ms` to `Int.MAX_VALUE` milliseconds, so a request never waits for ever. */
        private val processingTimeout = EnvironmentKey.duration().defaulted("$ROOT.processing.timeout", 10.seconds)

        /** The processing timeout [environment] sets, refusing one out of range and any key under the module's root that names none of its settings. */
        private fun processingTimeoutIn(environment: Environment): Duration {

            val problems = ConfigurationProblems()
            val timeout = problems.within(processingTimeout, environment, accepted = durationsInWholeMilliseconds)
            problems.addUnknownKeys(environment, root = ROOT, settings = setOf(processingTimeout), unknownKeys = UnknownKeys.Refuse)
            problems.reportAndRefuseIfAny()
            return timeout!!
        }
    }
}

/**
 * The module receiving send-payment commands over HTTP, publishing them through [pulsarClient] and answering with their outcome, as part of the [service] instance.
 * It reads from [environment] how long a request waits for its payment to be processed, and extends [ModuleHost] so it's offered only where a service declares its modules.
 */
context(service: ServiceInfo, withLocale: WithDefaultLocale, generator: Generators, propertyNames: MessagePropertyNames, definition: HttpApiDefinition)
fun ModuleHost.paymentCommandEndpoint(pulsarClient: PulsarClient, environment: Environment): ServiceModule = PaymentCommandEndpointModule(pulsarClient, service, environment, withLocale, generator, propertyNames, definition)
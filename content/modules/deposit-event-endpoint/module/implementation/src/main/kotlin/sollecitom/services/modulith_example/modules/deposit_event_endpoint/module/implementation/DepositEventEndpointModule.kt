package sollecitom.services.modulith_example.modules.deposit_event_endpoint.module.implementation

import org.apache.pulsar.client.api.PulsarClient
import sollecitom.libs.swissknife.configuration.domain.Environment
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
import sollecitom.services.modulith_example.modules.deposit_event_endpoint.adapters.driving.http.endpoint.DepositEventEndpoint
import sollecitom.services.modulith_example.modules.deposit_event_endpoint.application.model.Application
import sollecitom.services.modulith_example.modules.deposit_event_endpoint.application.model.create
import sollecitom.services.modulith_example.shared.account.messaging.adapters.accountEvent

private class DepositEventEndpointModule(pulsarClient: PulsarClient, service: ServiceInfo, defaultLocaleSettings: WithDefaultLocale, generators: Generators, messagePropertyNames: MessagePropertyNames, httpApiDefinition: HttpApiDefinition) : ServiceModuleWithHttpDrivingAdapter, WithDefaultLocale by defaultLocaleSettings, Generators by generators, MessagePropertyNames by messagePropertyNames, HttpApiDefinition by httpApiDefinition {

    override val name get() = moduleName
    private val instanceInfo = service.withModuleName(moduleName)
    private val accountEventPublisher = MessagePublisher.accountEvent(pulsarClient, instanceInfo)
    private val application = Application.create(publisher = accountEventPublisher)
    override val httpEndpoints = setOf(
        DepositEventEndpoint(application),
    )

    override suspend fun start() = accountEventPublisher.start()

    override suspend fun stop() = accountEventPublisher.stop()

    companion object {

        private val moduleName = "deposit-event-endpoint".let(::Name)
    }
}

/**
 * The module receiving deposit events over HTTP and publishing them through [pulsarClient], as part of the [service] instance.
 * It extends [ModuleHost] so it's offered only where a service declares its modules, and takes [environment] because a module may read its configuration from there.
 */
context(service: ServiceInfo, withLocale: WithDefaultLocale, generator: Generators, propertyNames: MessagePropertyNames, definition: HttpApiDefinition)
fun ModuleHost.depositEventEndpoint(pulsarClient: PulsarClient, environment: Environment): ServiceModule = DepositEventEndpointModule(pulsarClient, service, withLocale, generator, propertyNames, definition)
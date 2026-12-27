package sollecitom.services.modulith_example.modules.account_event_processor.module.implementation

import org.apache.pulsar.client.api.PulsarClient
import sollecitom.libs.swissknife.configuration.domain.Environment
import sollecitom.libs.pillar.messaging.implementation.event.processing.withMessageConnector
import sollecitom.libs.swissknife.core.domain.lifecycle.ProcessHalter
import sollecitom.libs.swissknife.core.domain.locale.WithDefaultLocale
import sollecitom.libs.swissknife.core.domain.text.Name
import sollecitom.libs.swissknife.core.utils.Generators
import sollecitom.libs.swissknife.ddd.domain.EventProcessor
import sollecitom.libs.swissknife.messaging.domain.message.connector.MessageConnector
import sollecitom.libs.swissknife.messaging.domain.message.properties.MessagePropertyNames
import sollecitom.libs.swissknife.service.domain.ModuleHost
import sollecitom.libs.swissknife.service.domain.ServiceInfo
import sollecitom.libs.swissknife.service.domain.ServiceModule
import sollecitom.libs.swissknife.service.domain.fromEnvironment
import sollecitom.services.modulith_example.modules.account_event_processor.application.model.Application
import sollecitom.services.modulith_example.modules.account_event_processor.application.model.create
import sollecitom.services.modulith_example.shared.account.messaging.adapters.accountEvents

private class AccountEventProcessorModule(pulsarClient: PulsarClient, serviceInfo: ServiceInfo, environment: Environment, defaultLocaleSettings: WithDefaultLocale, generators: Generators, messagePropertyNames: MessagePropertyNames) : ServiceModule, WithDefaultLocale by defaultLocaleSettings, Generators by generators, MessagePropertyNames by messagePropertyNames {

    override val name get() = moduleName
    private val instanceInfo = serviceInfo.withModuleName(moduleName)
    private val accountEvents = MessageConnector.accountEvents(pulsarClient, instanceInfo)
    private val application = Application.create(publisher = accountEvents)
    private val processor = EventProcessor.withMessageConnector(connector = accountEvents, handler = application, onFatalFailure = ProcessHalter.fromEnvironment(environment)::halt, propertyNames = this)

    override suspend fun start() {
        accountEvents.start()
        processor.start()
    }

    override suspend fun stop() {
        processor.stop()
        accountEvents.stop()
    }

    companion object {

        private val moduleName = "account-event-processor".let(::Name)
    }
}

context(withLocale: WithDefaultLocale, generator: Generators, propertyNames: MessagePropertyNames)
fun ModuleHost.accountEventProcessor(pulsarClient: PulsarClient, serviceInfo: ServiceInfo, environment: Environment): ServiceModule = AccountEventProcessorModule(pulsarClient, serviceInfo, environment, withLocale, generator, propertyNames)
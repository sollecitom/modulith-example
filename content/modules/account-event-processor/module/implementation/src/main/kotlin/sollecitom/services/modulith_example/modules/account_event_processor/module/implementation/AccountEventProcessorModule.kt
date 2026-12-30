package sollecitom.services.modulith_example.modules.account_event_processor.module.implementation

import org.apache.pulsar.client.api.v5.PulsarClient
import sollecitom.libs.swissknife.configuration.domain.Environment
import sollecitom.libs.pillar.messaging.implementation.event.processing.withMessageConnector
import sollecitom.libs.swissknife.core.domain.lifecycle.ProcessHalter
import sollecitom.libs.swissknife.core.domain.locale.WithDefaultLocale
import sollecitom.libs.swissknife.core.domain.text.Name
import sollecitom.libs.swissknife.core.utils.Generators
import sollecitom.libs.swissknife.ddd.domain.EventProcessor
import sollecitom.libs.swissknife.messaging.domain.message.connector.MessageConnector
import sollecitom.libs.swissknife.messaging.domain.message.properties.MessagePropertyNames
import sollecitom.libs.swissknife.pulsar.messaging.adapter.PulsarStreamConsumerOptions
import sollecitom.libs.swissknife.service.domain.ModuleHost
import sollecitom.libs.swissknife.service.domain.ServiceInfo
import sollecitom.libs.swissknife.service.domain.ServiceModule
import sollecitom.libs.swissknife.service.domain.withModuleName
import sollecitom.services.modulith_example.modules.account_event_processor.application.model.Application
import sollecitom.services.modulith_example.modules.account_event_processor.application.model.create
import sollecitom.services.modulith_example.shared.account.messaging.adapters.accountEvents

private class AccountEventProcessorModule(pulsarClient: PulsarClient, consumerOptions: PulsarStreamConsumerOptions, service: ServiceInfo, environment: Environment, halter: ProcessHalter, defaultLocaleSettings: WithDefaultLocale, generators: Generators, messagePropertyNames: MessagePropertyNames) : ServiceModule, WithDefaultLocale by defaultLocaleSettings, Generators by generators, MessagePropertyNames by messagePropertyNames {

    override val name get() = moduleName
    private val instanceInfo = service.withModuleName(moduleName)
    private val accountEvents = MessageConnector.accountEvents(pulsarClient, instanceInfo, consumerOptions)
    override val readinessChecks = setOf(accountEvents)
    private val application = Application.create(publisher = accountEvents)
    private val processor = EventProcessor.withMessageConnector(connector = accountEvents, handler = application, environment = environment, onFatalFailure = { failure -> halter.halt(failure, circumstances = "processing account events") }, propertyNames = this)

    override suspend fun start() {
        accountEvents.start()
        processor.start()
    }

    override suspend fun stop() {
        processor.stop()
        accountEvents.stop()
    }

    companion object {

        private val moduleName = Name("account-event-processor")
    }
}

/**
 * The module processing the account events it consumes through [pulsarClient], with [consumerOptions], and publishing their outcomes, as part of the [service] instance. It hands a fatal failure to [halter], the process's one halter, and offers its consumer as one of its readiness checks.
 * It extends [ModuleHost] so it's offered only where a service declares its modules.
 */
context(service: ServiceInfo, withLocale: WithDefaultLocale, generator: Generators, propertyNames: MessagePropertyNames)
fun ModuleHost.accountEventProcessor(pulsarClient: PulsarClient, consumerOptions: PulsarStreamConsumerOptions, environment: Environment, halter: ProcessHalter): ServiceModule = AccountEventProcessorModule(pulsarClient, consumerOptions, service, environment, halter, withLocale, generator, propertyNames)
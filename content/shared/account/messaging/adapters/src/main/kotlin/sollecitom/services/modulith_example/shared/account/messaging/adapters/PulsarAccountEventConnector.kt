package sollecitom.services.modulith_example.shared.account.messaging.adapters

import org.apache.pulsar.client.api.v5.ProducerBuilder
import org.apache.pulsar.client.api.v5.PulsarClient
import org.apache.pulsar.client.api.v5.StreamConsumerBuilder
import org.apache.pulsar.client.api.v5.schema.GenericRecord
import sollecitom.libs.swissknife.core.domain.identity.InstanceInfo
import sollecitom.libs.swissknife.core.utils.Generators
import sollecitom.libs.swissknife.messaging.domain.message.connector.MessageConnector
import sollecitom.libs.swissknife.messaging.domain.message.publisher.MessagePublisher
import sollecitom.libs.swissknife.messaging.domain.message.source.MessageSource
import sollecitom.libs.swissknife.pulsar.messaging.adapter.PulsarStreamConsumerOptions
import sollecitom.libs.swissknife.readiness.domain.ReadinessAware
import sollecitom.libs.swissknife.pulsar.messaging.adapter.configuration.defaultConsumerCustomization
import sollecitom.libs.swissknife.pulsar.messaging.adapter.configuration.defaultProducerCustomization
import sollecitom.services.modulith_example.shared.account.domain.model.event.AccountEvent

private class PulsarAccountEventConnector(
    private val source: AccountEventSource,
    private val publisher: MessagePublisher<AccountEvent>
) : AccountEventConnector, MessageSource<AccountEvent> by source, ReadinessAware by source, MessagePublisher<AccountEvent> by publisher {

    constructor(
        pulsar: PulsarClient,
        instanceInfo: InstanceInfo,
        options: PulsarStreamConsumerOptions,
        customizeConsumer: StreamConsumerBuilder<GenericRecord>.() -> StreamConsumerBuilder<GenericRecord>,
        customizeProducer: ProducerBuilder<AccountEvent>.() -> ProducerBuilder<AccountEvent>,
        generators: Generators
    ) : this(
        source = MessageSource.accountEvents(pulsar, instanceInfo, options, customizeConsumer),
        publisher = with(generators) { MessagePublisher.accountEvent(pulsar, instanceInfo, customizeProducer) }
    )

    override suspend fun start() {
        publisher.start()
        source.start()
    }

    override suspend fun stop() {
        source.stop()
        publisher.stop()
    }
}

/** The account events [instanceInfo] consumes, with [options], usually the service's `eventConsumerOptions(environment)`, and publishes. */
context(generator: Generators)
fun MessageConnector.Companion.accountEvents(
    pulsar: PulsarClient,
    instanceInfo: InstanceInfo,
    options: PulsarStreamConsumerOptions,
    customizeConsumer: StreamConsumerBuilder<GenericRecord>.() -> StreamConsumerBuilder<GenericRecord> = { defaultConsumerCustomization() },
    customizeProducer: ProducerBuilder<AccountEvent>.() -> ProducerBuilder<AccountEvent> = { defaultProducerCustomization() }
): AccountEventConnector = PulsarAccountEventConnector(pulsar, instanceInfo, options, customizeConsumer, customizeProducer, generator)
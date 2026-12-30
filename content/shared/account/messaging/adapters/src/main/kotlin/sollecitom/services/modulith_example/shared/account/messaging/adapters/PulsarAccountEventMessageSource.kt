package sollecitom.services.modulith_example.shared.account.messaging.adapters

import org.apache.pulsar.client.api.v5.PulsarClient
import org.apache.pulsar.client.api.v5.StreamConsumerBuilder
import org.apache.pulsar.client.api.v5.schema.GenericRecord
import sollecitom.libs.pillar.messaging.pulsar.avro.newMessageConsumer
import sollecitom.libs.swissknife.core.domain.identity.InstanceInfo
import sollecitom.libs.swissknife.messaging.domain.message.consumer.messages
import sollecitom.libs.swissknife.messaging.domain.message.source.MessageSource
import sollecitom.libs.swissknife.pulsar.messaging.adapter.PulsarStreamConsumerOptions
import sollecitom.libs.swissknife.pulsar.messaging.adapter.configuration.defaultConsumerCustomization
import sollecitom.libs.swissknife.readiness.domain.ReadinessAware
import sollecitom.services.modulith_example.shared.account.messaing.converter.accountEvents
import sollecitom.services.modulith_example.shared.messaging.topics.ModulithExampleEventTopics

private class PulsarAccountEventMessageSource(pulsar: PulsarClient, instanceInfo: InstanceInfo, options: PulsarStreamConsumerOptions, customizeConsumer: StreamConsumerBuilder<GenericRecord>.() -> StreamConsumerBuilder<GenericRecord>) : AccountEventSource {

    private val messageConsumer = pulsar.newMessageConsumer(topicAndSerde = ModulithExampleEventTopics.accountEvents, instanceInfo = instanceInfo, options = options, customize = customizeConsumer)

    override val messages get() = messageConsumer.messages

    override val readinessCheckName get() = messageConsumer.readinessCheckName

    override val readinessCheck get() = messageConsumer.readinessCheck

    override suspend fun start() = messageConsumer.start()

    override suspend fun stop() = messageConsumer.stop()
}

/** The account events [instanceInfo] consumes, with [options], usually the service's `eventConsumerOptions(environment)`. */
fun MessageSource.Companion.accountEvents(pulsar: PulsarClient, instanceInfo: InstanceInfo, options: PulsarStreamConsumerOptions, customizeConsumer: StreamConsumerBuilder<GenericRecord>.() -> StreamConsumerBuilder<GenericRecord> = { defaultConsumerCustomization() }): AccountEventSource = PulsarAccountEventMessageSource(pulsar, instanceInfo, options, customizeConsumer)

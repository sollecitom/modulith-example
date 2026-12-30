package sollecitom.services.modulith_example.service.test.specification

import org.apache.pulsar.client.admin.PulsarAdmin
import org.testcontainers.pulsar.PulsarContainer
import sollecitom.libs.pillar.acme.conventions.Conventions
import sollecitom.libs.swissknife.core.utils.Generators
import sollecitom.libs.swissknife.messaging.domain.topic.Topic
import sollecitom.libs.swissknife.pulsar.test.utils.admin
import sollecitom.libs.swissknife.pulsar.test.utils.ensureTopicExistsWithSchema
import sollecitom.libs.swissknife.web.api.test.utils.MonitoringEndpointsTestSpecification
import sollecitom.libs.swissknife.web.api.test.utils.PrometheusMetricsEndpointTestSpecification
import sollecitom.libs.swissknife.web.api.utils.api.HttpApiDefinition
import sollecitom.libs.swissknife.web.openapi.test.utils.OpenApiHttpEndpointTestSpecification
import sollecitom.services.modulith_example.shared.account.serialization.avro.event.accountEvent
import sollecitom.services.modulith_example.shared.serialization.avro.ModulithExampleEventAvroSerdes
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

interface ServiceTestSpecification : Generators, MonitoringEndpointsTestSpecification, PrometheusMetricsEndpointTestSpecification, OpenApiHttpEndpointTestSpecification, Conventions, HttpApiDefinition, ModulesTestSpecification {

    //    val openTelemetryCollector: LgtmStackContainer
    override val timeout: Duration get() = 30.seconds
    override val accountEventsTopic get() = Topic.parse("topic://acme/banking/account-events")

    fun specificationBeforeAll() {
//        openTelemetryCollector.start()
        pulsar.start()
        pulsar.initializeTopicsAndSchemata()
    }

    fun specificationAfterAll() {
        pulsar.stop()
//        openTelemetryCollector.stop()
    }

    private fun PulsarContainer.initializeTopicsAndSchemata() = admin().initializeTopicsAndSchemata()

    private fun PulsarAdmin.initializeTopicsAndSchemata() = use {
        it.ensureTopicExistsWithSchema(topic = accountEventsTopic, schema = ModulithExampleEventAvroSerdes.accountEvent.schema, segmentsCount = INITIAL_SEGMENTS)
    }
}

// As many segments as the v4 topics had partitions, so an instance holds as many as it did.
private const val INITIAL_SEGMENTS = 10

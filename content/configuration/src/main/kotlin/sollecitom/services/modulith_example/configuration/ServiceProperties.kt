package sollecitom.services.modulith_example.configuration

import sollecitom.libs.swissknife.configuration.domain.EnvironmentKey
import sollecitom.libs.swissknife.pulsar.domain.PulsarClientConfiguration

object ServiceProperties {

    val servicePort get() = EnvironmentKey.servicePort
    val healthPort get() = EnvironmentKey.healthPort

    val instanceNodeName get() = EnvironmentKey.instanceNodeName
    val instanceGroupName get() = EnvironmentKey.instanceGroupName

    val pulsar = PulsarClientConfiguration(root = "pulsar")

    val openTelemetryEndpointUrl = EnvironmentKey.javaURI().required("opentelemetry.endpoint.url")
}

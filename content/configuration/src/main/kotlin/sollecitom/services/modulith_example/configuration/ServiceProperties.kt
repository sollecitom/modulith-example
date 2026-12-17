package sollecitom.services.modulith_example.configuration

import sollecitom.libs.swissknife.configuration.domain.EnvironmentKey

object ServiceProperties {

    val servicePort get() = EnvironmentKey.servicePort
    val healthPort get() = EnvironmentKey.healthPort

    val instanceNodeName get() = EnvironmentKey.instanceNodeName
    val instanceGroupName get() = EnvironmentKey.instanceGroupName
    const val pulsarConfigurationRoot = "pulsar.configuration"
    val pulsarBrokerUrl = EnvironmentKey.javaURI().required("pulsar.broker.url")

    val openTelemetryEndpointUrl = EnvironmentKey.javaURI().required("opentelemetry.endpoint.url")
}
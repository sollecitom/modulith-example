package sollecitom.services.modulith_example.service.test.in_process

import sollecitom.libs.swissknife.configuration.domain.Environment
import sollecitom.libs.swissknife.configuration.domain.EnvironmentKey
import sollecitom.libs.swissknife.core.domain.identity.factory.invoke
import sollecitom.libs.swissknife.core.utils.UniqueIdGenerator
import sollecitom.services.modulith_example.configuration.ServiceProperties

/** The environment of a new instance of the service in the group [groupName], with its broker at [brokerUrl], random ports and [settings] on top. */
context(ids: UniqueIdGenerator)
fun serviceEnvironment(brokerUrl: String, groupName: String = "modulith-example-service", vararg settings: Pair<String, String>) = Environment.from(
    EnvironmentKey.servicePort.name to "0",
    EnvironmentKey.healthPort.name to "0",
    EnvironmentKey.instanceNodeName.name to ids.newId().stringValue,
    EnvironmentKey.instanceGroupName.name to groupName,
    ServiceProperties.pulsar.brokerUrl.name to brokerUrl,
    *settings
)

plugins {
    id("sollecitom.kotlin-shared-adapter-conventions")
}

dependencies {
    implementation(projects.sharedMessagingTopics)
    api(libs.swissknife.core.domain)
    api(libs.swissknife.core.utils)
    api(libs.swissknife.correlation.core.domain)
    api(libs.swissknife.messaging.domain)
    api(libs.swissknife.pulsar.utils)
    api(libs.swissknife.pulsar.messaging.adapter)
    api(libs.swissknife.readiness.domain)
    api(projects.sharedAccountDomainModel)

    implementation(projects.sharedAccountMessagingConverter)
    implementation(projects.sharedAccountSerializationAvro)
    implementation(libs.pillar.messaging.pulsar.avro)
    implementation(libs.pillar.messaging.conventions)
    implementation(libs.pillar.correlation.logging.utils)
    implementation(libs.swissknife.logger.core)
    implementation(projects.sharedSerializationAvro)
}
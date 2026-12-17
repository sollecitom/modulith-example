plugins {
    id("sollecitom.kotlin-wiring-conventions")
}

dependencies {
    implementation(projects.sharedAccountMessagingAdapters)
    api(libs.swissknife.configuration.domain)
    api(libs.swissknife.core.utils)
    api(libs.swissknife.messaging.domain)
    implementation(libs.pillar.messaging.implementation)
    implementation(libs.swissknife.ddd.domain)
    api(libs.swissknife.service.domain)
    api(libs.swissknife.pulsar.utils)

    implementation(projects.modulesAccountEventProcessorAdaptersDrivingPulsar)
    implementation(projects.modulesAccountEventProcessorAdaptersDrivenPulsar)
    implementation(projects.modulesAccountEventProcessorApplicationModel)
    implementation(libs.swissknife.logger.core)
    implementation(libs.pillar.messaging.domain)

    implementation(libs.swissknife.kotlin.extensions)
}
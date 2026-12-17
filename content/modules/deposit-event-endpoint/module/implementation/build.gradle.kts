plugins {
    id("sollecitom.kotlin-wiring-conventions")
}

dependencies {
    implementation(projects.modulesDepositEventEndpointApplicationModel)
    implementation(projects.sharedAccountMessagingAdapters)
    api(libs.swissknife.configuration.domain)
    api(libs.swissknife.core.utils)
    api(libs.swissknife.messaging.domain)
    api(libs.swissknife.service.http.domain)
    api(libs.swissknife.web.api.utils)
    api(libs.swissknife.service.domain)
    api(libs.swissknife.pulsar.utils)

    implementation(projects.modulesDepositEventEndpointAdaptersDrivingHttpEndpoint)
    implementation(projects.modulesDepositEventEndpointAdaptersDrivenPulsar)
    implementation(libs.swissknife.logger.core)

    implementation(libs.swissknife.kotlin.extensions)
}
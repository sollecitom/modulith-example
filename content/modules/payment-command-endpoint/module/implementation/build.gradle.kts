plugins {
    id("sollecitom.kotlin-wiring-conventions")
}

dependencies {
    implementation(projects.modulesPaymentCommandEndpointApplicationModel)
    implementation(projects.sharedAccountMessagingAdapters)
    api(libs.swissknife.configuration.domain)
    api(libs.swissknife.core.utils)
    api(libs.swissknife.messaging.domain)
    implementation(projects.modulesPaymentCommandEndpointDomainModel)
    api(libs.swissknife.service.http.domain)
    api(libs.swissknife.web.api.utils)
    api(libs.swissknife.service.domain)
    api(libs.swissknife.pulsar.utils)

    implementation(projects.modulesPaymentCommandEndpointAdaptersDrivingHttpEndpoint)
    implementation(projects.modulesPaymentCommandEndpointAdaptersDrivenPulsar)
    implementation(projects.modulesPaymentCommandEndpointAdaptersDrivenNats)
    implementation(libs.swissknife.logger.core)

    implementation(libs.swissknife.kotlin.extensions)
}
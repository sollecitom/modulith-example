plugins {
    id("sollecitom.kotlin-test-support-conventions")
}

dependencies {
    testImplementation(libs.pillar.acme.conventions)
    testImplementation(libs.swissknife.configuration.domain)
    testImplementation(projects.serviceStarter)
    testImplementation(projects.configuration)
    testImplementation(projects.serviceTestSpecification)
    testImplementation(libs.swissknife.core.test.utils)
    testImplementation(libs.pillar.acme.business.domain)
    testImplementation(libs.pillar.messaging.conventions)
    testImplementation(projects.modulesPaymentCommandEndpointAdaptersDrivingHttpEndpoint)
    testImplementation(libs.swissknife.kotlin.failure.policy)
}

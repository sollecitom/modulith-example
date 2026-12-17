plugins {
    id("sollecitom.kotlin-library-conventions")
}

dependencies {
    api(projects.modulesPaymentCommandEndpointDomainModel)
    api(libs.swissknife.correlation.core.domain)
    api(libs.swissknife.service.domain)
    api(libs.swissknife.messaging.domain)

    implementation(libs.swissknife.logger.core)
}
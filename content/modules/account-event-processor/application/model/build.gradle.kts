plugins {
    id("sollecitom.kotlin-library-conventions")
}

dependencies {
    api(projects.modulesAccountEventProcessorDomainModel)
    api(libs.swissknife.correlation.core.domain)
    api(libs.swissknife.service.domain)
    api(projects.sharedAccountDomainModel)
    api(libs.swissknife.messaging.domain)
    api(libs.pillar.messaging.domain)

    implementation(libs.swissknife.logger.core)
}
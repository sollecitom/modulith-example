plugins {
    id("sollecitom.kotlin-application-conventions")
}

dependencies {
    api(libs.swissknife.ddd.domain)
    api(libs.swissknife.core.utils)
    api(libs.swissknife.correlation.core.domain)
    api(projects.sharedAccountDomainModel)
    api(libs.swissknife.messaging.domain)
    api(libs.pillar.messaging.domain)
}
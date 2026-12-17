plugins {
    id("sollecitom.kotlin-application-conventions")
}

dependencies {
    api(libs.swissknife.core.utils)
    api(projects.sharedAccountDomainModel)
    api(libs.swissknife.ddd.domain)
    api(libs.swissknife.core.domain)
    api(libs.kotlinx.coroutines.core)
    api(projects.modulesPaymentCommandEndpointDomainModel)
    api(libs.swissknife.correlation.core.domain)
    api(libs.swissknife.messaging.domain)
}
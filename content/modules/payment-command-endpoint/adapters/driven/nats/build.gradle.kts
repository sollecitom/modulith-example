plugins {
    id("sollecitom.kotlin-adapter-conventions")
}

dependencies {
    api(projects.sharedAccountDomainModel)
    api(libs.kotlinx.coroutines.core)
    api(projects.sharedNatsAdapter)
    api(projects.modulesPaymentCommandEndpointDomainModel)

    testImplementation(projects.sharedAccountDomainTestUtils)
    testImplementation(libs.swissknife.core.test.utils)
    testImplementation(libs.swissknife.kotlin.failure.policy)
}

plugins {
    id("sollecitom.kotlin-library-conventions")
}

dependencies {
    api(projects.sharedNatsAdapter)
    api(projects.modulesPaymentCommandEndpointDomainModel)

    testImplementation(projects.sharedAccountDomainTestUtils)
    testImplementation(libs.swissknife.core.test.utils)
}

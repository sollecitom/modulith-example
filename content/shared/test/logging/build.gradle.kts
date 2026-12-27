plugins {
    id("sollecitom.kotlin-test-support-conventions")
}

dependencies {
    implementation(libs.swissknife.logging.standard.configuration)
    implementation(libs.junit.platform.launcher)
}

plugins {
    id("sollecitom.kotlin-shared-adapter-conventions")
}

dependencies {
    api(libs.pillar.messaging.avro)
    api(libs.swissknife.ddd.domain)
    api(projects.sharedAccountDomainModel)
    api(projects.sharedAccountSerializationAvro)
    api(projects.sharedMessagingTopics)
    api(libs.swissknife.messaging.domain)

    implementation(projects.sharedSerializationAvro)
    implementation(libs.pillar.messaging.conventions)
}
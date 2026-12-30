package sollecitom.services.modulith_example.service.starter

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import sollecitom.libs.swissknife.configuration.http4k.StandardEnvironment
import sollecitom.libs.swissknife.core.domain.lifecycle.ProcessHalter
import sollecitom.libs.swissknife.core.domain.lifecycle.stopOnJvmShutdown
import sollecitom.libs.swissknife.kotlin.extensions.concurrency.VirtualThreads
import sollecitom.libs.swissknife.logging.standard.configuration.configureLogging
import sollecitom.libs.swissknife.service.domain.fromEnvironment
import sollecitom.libs.swissknife.web.service.domain.WebService

fun main() = runBlocking(context = Dispatchers.VirtualThreads) { // no suspend coroutineScope {} or it won't work with Docker
    val environment = StandardEnvironment()
    configureLogging(environment)
    val halter = ProcessHalter.fromEnvironment(environment) // the process's one halter, passed to everything that can halt
    val service = WebService.modulithExample(environment, halter).stopOnJvmShutdown()
    service.start()
}
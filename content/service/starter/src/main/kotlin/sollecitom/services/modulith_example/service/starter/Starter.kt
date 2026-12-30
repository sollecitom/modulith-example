package sollecitom.services.modulith_example.service.starter

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import sollecitom.libs.swissknife.configuration.http4k.StandardEnvironment
import sollecitom.libs.swissknife.core.domain.lifecycle.ProcessHalter
import sollecitom.libs.swissknife.core.domain.lifecycle.stopOnJvmShutdown
import sollecitom.libs.swissknife.kotlin.failure.policy.suspendCatchingEverything
import sollecitom.libs.swissknife.kotlin.extensions.concurrency.VirtualThreads
import sollecitom.libs.swissknife.logging.standard.configuration.configureLogging
import sollecitom.libs.swissknife.service.domain.fromEnvironment
import sollecitom.libs.swissknife.web.service.domain.WebService

fun main(): Unit = runBlocking(context = Dispatchers.VirtualThreads) { // no suspend coroutineScope {} or it won't work with Docker
    val environment = StandardEnvironment()
    configureLogging(environment)
    val halter = ProcessHalter.fromEnvironment(environment) // the process's one halter, passed to everything that can halt
    val service = WebService.modulithExample(environment, halter).stopOnJvmShutdown()
    // A start that fails, such as on a consumer's missing topic found once the modules have started, halts the process, so nothing it started runs on without the service.
    suspendCatchingEverything { service.start() }.onFailure { failure -> halter.halt(failure, circumstances = "starting the service") }
}
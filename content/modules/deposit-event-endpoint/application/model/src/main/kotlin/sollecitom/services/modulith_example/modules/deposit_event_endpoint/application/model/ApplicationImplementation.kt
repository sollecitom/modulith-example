package sollecitom.services.modulith_example.modules.deposit_event_endpoint.application.model

import sollecitom.libs.swissknife.core.utils.Generators
import sollecitom.libs.swissknife.correlation.core.domain.context.InvocationContext
import sollecitom.libs.swissknife.messaging.domain.message.properties.MessagePropertyNames
import sollecitom.libs.swissknife.messaging.domain.message.publisher.MessagePublisher
import sollecitom.services.modulith_example.modules.deposit_event_endpoint.application.model.publish_deposit_event.PublishDepositEvent
import sollecitom.services.modulith_example.modules.deposit_event_endpoint.application.model.result.ApplicationResult
import sollecitom.services.modulith_example.shared.account.domain.model.event.AccountEvent

private class ApplicationImplementation(private val publisher: MessagePublisher<AccountEvent>, generators: Generators, messagePropertyNames: MessagePropertyNames) : Application, MessagePropertyNames by messagePropertyNames, Generators by generators {

    context(invocationContext: InvocationContext<*>)
    override suspend fun publishDepositEvent(arguments: PublishDepositEvent.Arguments): ApplicationResult {

        publisher.publish(arguments.event)
        return ApplicationResult.Successful
    }
}

fun Application.Companion.create(publisher: MessagePublisher<AccountEvent>, generators: Generators, messagePropertyNames: MessagePropertyNames): Application = ApplicationImplementation(publisher = publisher, generators = generators, messagePropertyNames = messagePropertyNames)

context(generator: Generators, propertyNames: MessagePropertyNames)
fun Application.Companion.create(publisher: MessagePublisher<AccountEvent>): Application = ApplicationImplementation(publisher, generator, propertyNames)
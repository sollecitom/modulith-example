package sollecitom.services.modulith_example.modules.payment_command_endpoint.application.model

import kotlinx.coroutines.Deferred
import kotlin.time.Instant
import sollecitom.libs.swissknife.core.domain.identity.Id
import sollecitom.libs.swissknife.core.domain.identity.factory.invoke
import sollecitom.libs.swissknife.core.utils.Generators
import sollecitom.libs.swissknife.correlation.core.domain.context.InvocationContext
import sollecitom.libs.swissknife.ddd.domain.Event
import sollecitom.libs.swissknife.ddd.domain.asEvent
import sollecitom.libs.swissknife.messaging.domain.message.properties.MessagePropertyNames
import sollecitom.libs.swissknife.messaging.domain.message.publisher.MessagePublisher
import sollecitom.services.modulith_example.modules.payment_command_endpoint.application.model.result.ApplicationResult
import sollecitom.services.modulith_example.modules.payment_command_endpoint.application.model.result.ApplicationResult.Failed.CannotTargetSourceAccount
import sollecitom.services.modulith_example.modules.payment_command_endpoint.application.model.send_payment.SendPayment
import sollecitom.services.modulith_example.modules.payment_command_endpoint.domain.model.PaymentProcessingResult
import sollecitom.services.modulith_example.modules.payment_command_endpoint.domain.model.SendPaymentProcessingResultSubscriber
import sollecitom.services.modulith_example.shared.account.domain.model.event.AccountEvent
import sollecitom.services.modulith_example.shared.account.domain.model.event.SendPaymentCommand

private class ApplicationImplementation(private val publisher: MessagePublisher<AccountEvent>, commandOutcomeSubscriber: SendPaymentProcessingResultSubscriber, generators: Generators, messagePropertyNames: MessagePropertyNames) : Application, SendPaymentProcessingResultSubscriber by commandOutcomeSubscriber, MessagePropertyNames by messagePropertyNames, Generators by generators {

    context(invocationContext: InvocationContext<*>)
    override suspend fun sendPayment(arguments: SendPayment.Arguments): ApplicationResult {

        val command = try {
            SendPaymentCommand(arguments.sourceAccount, arguments.amount, arguments.targetAccount)
        } catch (_: SendPaymentCommand.CannotTargetSourceAccountException) {
            return CannotTargetSourceAccount
        }
        val event = command.asEvent()
        val processingResult = event.processingResult()
        publisher.publish(event)
        return processingResult.asApplicationResult()
    }

    private fun Deferred<PaymentProcessingResult>.asApplicationResult(): ApplicationResult = ApplicationResult.Successful(this)

    context(invocationContext: InvocationContext<*>)
    private fun SendPaymentCommand.asEvent(id: Id = newId(), timestamp: Instant = clock.now()) = asEvent(Event.Metadata(id = id, timestamp = timestamp, context = Event.Context(invocation = invocationContext)))
}

fun Application.Companion.create(publisher: MessagePublisher<AccountEvent>, commandOutcomeSubscriber: SendPaymentProcessingResultSubscriber, generators: Generators, messagePropertyNames: MessagePropertyNames): Application = ApplicationImplementation(publisher = publisher, commandOutcomeSubscriber = commandOutcomeSubscriber, generators = generators, messagePropertyNames = messagePropertyNames)

context(generator: Generators, propertyNames: MessagePropertyNames)
fun Application.Companion.create(publisher: MessagePublisher<AccountEvent>, commandOutcomeSubscriber: SendPaymentProcessingResultSubscriber): Application = ApplicationImplementation(publisher, commandOutcomeSubscriber, generator, propertyNames)
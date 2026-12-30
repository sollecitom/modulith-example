package sollecitom.services.modulith_example.shared.account.messaging.adapters

import sollecitom.libs.swissknife.messaging.domain.message.connector.MessageConnector
import sollecitom.libs.swissknife.messaging.domain.message.source.MessageSource
import sollecitom.libs.swissknife.readiness.domain.ReadinessAware
import sollecitom.services.modulith_example.shared.account.domain.model.event.AccountEvent

/** The account events a module consumes, through a consumer the service adds to its readiness checks: it fails readiness only for what no retry fixes. */
interface AccountEventSource : MessageSource<AccountEvent>, ReadinessAware

/** The account events a module consumes and publishes; its consumer is [ReadinessAware], as an [AccountEventSource]'s is. */
interface AccountEventConnector : MessageConnector<AccountEvent>, ReadinessAware

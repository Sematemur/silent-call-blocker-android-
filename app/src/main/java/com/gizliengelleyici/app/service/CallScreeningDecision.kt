package com.gizliengelleyici.app.service

enum class CallScreeningDecision {
    BLOCK_SILENTLY,
    ALLOW
}

fun evaluateCall(
    isIncoming: Boolean,
    incomingNumber: String?,
    isBlocked: (String?) -> Boolean
): CallScreeningDecision {
    if (!isIncoming || incomingNumber.isNullOrBlank()) {
        return CallScreeningDecision.ALLOW
    }
    return if (isBlocked(incomingNumber)) {
        CallScreeningDecision.BLOCK_SILENTLY
    } else {
        CallScreeningDecision.ALLOW
    }
}

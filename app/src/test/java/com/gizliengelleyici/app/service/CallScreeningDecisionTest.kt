package com.gizliengelleyici.app.service

import org.junit.Assert.assertEquals
import org.junit.Test

class CallScreeningDecisionTest {
    @Test
    fun `blocks silently only when call is incoming and number is in blocklist`() {
        val blocked = { num: String? -> num == "05321112233" }
        assertEquals(
            CallScreeningDecision.BLOCK_SILENTLY,
            evaluateCall(isIncoming = true, incomingNumber = "05321112233", isBlocked = blocked)
        )
        assertEquals(
            CallScreeningDecision.ALLOW,
            evaluateCall(isIncoming = false, incomingNumber = "05321112233", isBlocked = blocked)
        )
        assertEquals(
            CallScreeningDecision.ALLOW,
            evaluateCall(isIncoming = true, incomingNumber = null, isBlocked = blocked)
        )
        assertEquals(
            CallScreeningDecision.ALLOW,
            evaluateCall(isIncoming = true, incomingNumber = "05329999999", isBlocked = blocked)
        )
    }
}

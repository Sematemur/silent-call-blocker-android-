package com.gizliengelleyici.app.service

import android.telecom.Call
import android.telecom.CallScreeningService
import com.gizliengelleyici.app.data.BlocklistRepository
import com.gizliengelleyici.app.data.SharedPreferencesKeyValueStore

/**
 * Intercepts incoming calls via Android's CallScreeningService role and silently
 * rejects blocked numbers without writing to the call log or showing notifications.
 */
class SilentCallScreeningService : CallScreeningService() {
    override fun onScreenCall(callDetails: Call.Details) {
        val repository = BlocklistRepository(SharedPreferencesKeyValueStore(this))
        val isIncoming = callDetails.callDirection == Call.Details.DIRECTION_INCOMING
        val incomingNumber = callDetails.handle?.schemeSpecificPart

        val decision = evaluateCall(isIncoming, incomingNumber, repository::isBlocked)
        val response = when (decision) {
            CallScreeningDecision.BLOCK_SILENTLY -> CallResponse.Builder()
                .setDisallowCall(true)
                .setRejectCall(true)
                .setSkipCallLog(true)
                .setSkipNotification(true)
                .build()

            CallScreeningDecision.ALLOW -> CallResponse.Builder().build()
        }

        respondToCall(callDetails, response)

        if (decision == CallScreeningDecision.BLOCK_SILENTLY) {
            // Samsung One UI may still write a blocked call entry despite setSkipCallLog(true).
            CallLogCleanupJobService.schedule(this)
        }
    }
}

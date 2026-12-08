package com.gizliengelleyici.app.data

import android.content.ContentResolver
import android.provider.CallLog
import com.gizliengelleyici.app.domain.PhoneNumberNormalizer

object CallLogMatcher {
    fun findMatchingCallIds(
        entries: List<Pair<Long, String?>>,
        targetRaw: String
    ): List<Long> {
        val normalizedTarget = PhoneNumberNormalizer.normalize(targetRaw)
        if (normalizedTarget.isEmpty()) return emptyList()
        val targetSet = setOf(normalizedTarget)
        return entries
            .filter { (_, number) -> PhoneNumberNormalizer.matches(number, targetSet) }
            .map { (id, _) -> id }
    }
}

class CallLogCleaner(private val contentResolver: ContentResolver) {
    /**
     * Deletes all past CallLog entries matching [targetRaw] and returns how many were removed.
     */
    fun deletePastCalls(targetRaw: String): Int {
        val entries = mutableListOf<Pair<Long, String?>>()
        val projection = arrayOf(CallLog.Calls._ID, CallLog.Calls.NUMBER)
        contentResolver.query(
            CallLog.Calls.CONTENT_URI,
            projection,
            null,
            null,
            null
        )?.use { cursor ->
            val idIdx = cursor.getColumnIndexOrThrow(CallLog.Calls._ID)
            val numIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.NUMBER)
            while (cursor.moveToNext()) {
                entries += cursor.getLong(idIdx) to cursor.getString(numIdx)
            }
        }

        val idsToDelete = CallLogMatcher.findMatchingCallIds(entries, targetRaw)
        var deletedCount = 0
        for (id in idsToDelete) {
            deletedCount += contentResolver.delete(
                CallLog.Calls.CONTENT_URI,
                "${CallLog.Calls._ID} = ?",
                arrayOf(id.toString())
            )
        }
        return deletedCount
    }
}

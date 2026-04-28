package com.example.smsanalyser

import android.content.ContentResolver
import android.provider.Telephony
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SmsRepository(
    private val contentResolver: ContentResolver,
    private val parser: SmsTransactionParser = SmsTransactionParser()
) {
    /** Returns all individual parsed bank transactions, newest first. */
    suspend fun loadTransactions(): List<ParsedTransaction> = withContext(Dispatchers.IO) {
        val uri = Telephony.Sms.Inbox.CONTENT_URI
        val projection = arrayOf(Telephony.Sms.ADDRESS, Telephony.Sms.BODY, Telephony.Sms.DATE)
        val transactions = mutableListOf<ParsedTransaction>()

        contentResolver.query(uri, projection, null, null, "${Telephony.Sms.DATE} DESC")?.use { cursor ->
            val addressIndex = cursor.getColumnIndex(Telephony.Sms.ADDRESS)
            val bodyIndex    = cursor.getColumnIndex(Telephony.Sms.BODY)
            val dateIndex    = cursor.getColumnIndex(Telephony.Sms.DATE)

            while (cursor.moveToNext()) {
                val address = cursor.getString(addressIndex)
                val body    = cursor.getString(bodyIndex) ?: continue
                val date    = cursor.getLong(dateIndex)
                val parsed  = parser.parse(address, body, date) ?: continue
                transactions.add(parsed)
            }
        }

        // Sort: newest month first, then newest date within month
        transactions.sortedByDescending { it.dateMillis }
    }
}

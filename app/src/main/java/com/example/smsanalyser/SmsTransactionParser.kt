package com.example.smsanalyser

import java.time.Instant
import java.time.ZoneId
import java.time.YearMonth
import java.util.Locale

class SmsTransactionParser {
    private val amountRegex = Regex("""(?:PKR|Rs\.?|Rs)\s*([0-9]+(?:[.,][0-9]{1,2})?)""", RegexOption.IGNORE_CASE)
    private val bankRegex = Regex("""(?:from|by|at)\s+([A-Za-z][A-Za-z0-9 ]{1,24})""", RegexOption.IGNORE_CASE)

    fun parse(address: String?, body: String, dateMillis: Long): ParsedTransaction? {
        val text = body.lowercase(Locale.ROOT)
        if (!looksLikeTransaction(text)) return null

        val amount = extractAmount(body) ?: return null
        val type = when {
            text.contains("credited") || text.contains("credit") || text.contains("received") -> TransactionType.CREDIT
            text.contains("debited") || text.contains("debit") || text.contains("spent") || text.contains("withdrawn") -> TransactionType.DEBIT
            else -> return null
        }

        val bank = extractBank(address, body)
        val month = Instant.ofEpochMilli(dateMillis).atZone(ZoneId.systemDefault()).let { YearMonth.from(it) }
        return ParsedTransaction(bank = bank, type = type, amountPkr = amount, month = month, dateMillis = dateMillis)
    }

    private fun looksLikeTransaction(text: String): Boolean {
        val hasMoneyTerm = text.contains("pkr") || text.contains("rs")
        val hasAccountTerm = text.contains("a/c") || text.contains("account") || text.contains("card")
        return hasMoneyTerm && hasAccountTerm
    }

    private fun extractAmount(body: String): Double? {
        val match = amountRegex.find(body) ?: return null
        val normalized = match.groupValues[1].replace(",", "")
        return normalized.toDoubleOrNull()
    }

    private fun extractBank(address: String?, body: String): String {
        bankRegex.find(body)?.groupValues?.getOrNull(1)?.trim()?.let { return it }
        if (!address.isNullOrBlank()) return address.uppercase(Locale.ROOT)
        return "Unknown Bank"
    }
}

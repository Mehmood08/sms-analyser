package com.example.smsanalyser

import java.time.YearMonth

// ─── Raw transaction with exact date ───────────────────────────────────────
data class ParsedTransaction(
    val bank: String,
    val type: TransactionType,
    val amountPkr: Double,
    val month: YearMonth,
    val dateMillis: Long          // <-- exact timestamp added
)

enum class TransactionType {
    CREDIT,
    DEBIT
}

// ─── List items shown in the RecyclerView ──────────────────────────────────
sealed class SummaryItem {

    /** One individual SMS transaction */
    data class TransactionRow(
        val bank: String,
        val type: TransactionType,
        val amountPkr: Double,
        val dateMillis: Long
    ) : SummaryItem()

    /** Sub-total per bank inside a month */
    data class BankTotalRow(
        val bank: String,
        val totalCredits: Double,
        val totalDebits: Double
    ) : SummaryItem()

    /** Grand total for the whole month */
    data class MonthlyTotalRow(
        val month: YearMonth,
        val totalCredits: Double,
        val totalDebits: Double
    ) : SummaryItem()
}

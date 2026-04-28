package com.example.smsanalyser

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.YearMonth

data class SummaryUiState(
    val loading: Boolean = false,
    val items: List<SummaryItem> = emptyList(),
    val error: String? = null
)

class TransactionSummaryViewModel(
    private val repository: SmsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SummaryUiState())
    val uiState: StateFlow<SummaryUiState> = _uiState.asStateFlow()

    fun loadSummaries() {
        viewModelScope.launch {
            _uiState.value = SummaryUiState(loading = true)
            runCatching { repository.loadTransactions() }
                .onSuccess { transactions ->
                    _uiState.value = SummaryUiState(
                        loading = false,
                        items = buildSummaryItems(transactions)
                    )
                }
                .onFailure { throwable ->
                    _uiState.value = SummaryUiState(
                        loading = false,
                        error = throwable.message ?: "Unable to load SMS"
                    )
                }
        }
    }

    /**
     * Builds a flat list:
     *   [Month header implied by context]
     *   TransactionRow … TransactionRow   ← per bank
     *   BankTotalRow                      ← sub-total per bank
     *   … (repeat for each bank) …
     *   MonthlyTotalRow                   ← grand total for the month
     */
    private fun buildSummaryItems(transactions: List<ParsedTransaction>): List<SummaryItem> {
        val result = mutableListOf<SummaryItem>()

        // Group by month (descending), then by bank
        val byMonth: Map<YearMonth, List<ParsedTransaction>> = transactions
            .groupBy { it.month }
            .toSortedMap(compareByDescending { it })

        for ((month, monthTxns) in byMonth) {
            var monthCredits = 0.0
            var monthDebits  = 0.0

            // Group by bank within each month
            val byBank = monthTxns
                .groupBy { it.bank }
                .toSortedMap()

            for ((bank, bankTxns) in byBank) {
                var bankCredits = 0.0
                var bankDebits  = 0.0

                // Individual transaction rows (newest first)
                bankTxns
                    .sortedByDescending { it.dateMillis }
                    .forEach { txn ->
                        result.add(
                            SummaryItem.TransactionRow(
                                bank       = txn.bank,
                                type       = txn.type,
                                amountPkr  = txn.amountPkr,
                                dateMillis = txn.dateMillis
                            )
                        )
                        if (txn.type == TransactionType.CREDIT) bankCredits += txn.amountPkr
                        else                                     bankDebits  += txn.amountPkr
                    }

                // Bank sub-total row
                result.add(
                    SummaryItem.BankTotalRow(
                        bank          = bank,
                        totalCredits  = bankCredits,
                        totalDebits   = bankDebits
                    )
                )

                monthCredits += bankCredits
                monthDebits  += bankDebits
            }

            // Monthly grand total row
            result.add(
                SummaryItem.MonthlyTotalRow(
                    month        = month,
                    totalCredits = monthCredits,
                    totalDebits  = monthDebits
                )
            )
        }

        return result
    }
}

class TransactionSummaryViewModelFactory(
    private val repository: SmsRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(TransactionSummaryViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return TransactionSummaryViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

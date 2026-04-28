package com.example.smsanalyser

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

class SummaryAdapter : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private val items = mutableListOf<SummaryItem>()

    // Formatters
    private val dateFormatter  = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH)
    private val monthFormatter = DateTimeFormatter.ofPattern("MMMM yyyy",   Locale.ENGLISH)
    private val pkrFormat: NumberFormat = NumberFormat.getNumberInstance(Locale.ENGLISH).apply {
        maximumFractionDigits = 0
        minimumFractionDigits = 0
    }

    fun submitList(newItems: List<SummaryItem>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    // ── View type constants ──────────────────────────────────────────────────
    companion object {
        private const val TYPE_TRANSACTION   = 0
        private const val TYPE_BANK_TOTAL    = 1
        private const val TYPE_MONTHLY_TOTAL = 2
    }

    override fun getItemViewType(position: Int) = when (items[position]) {
        is SummaryItem.TransactionRow  -> TYPE_TRANSACTION
        is SummaryItem.BankTotalRow    -> TYPE_BANK_TOTAL
        is SummaryItem.MonthlyTotalRow -> TYPE_MONTHLY_TOTAL
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            TYPE_TRANSACTION   -> TransactionVH(inflater.inflate(R.layout.item_transaction,   parent, false))
            TYPE_BANK_TOTAL    -> BankTotalVH  (inflater.inflate(R.layout.item_bank_total,    parent, false))
            TYPE_MONTHLY_TOTAL -> MonthTotalVH (inflater.inflate(R.layout.item_month_total,   parent, false))
            else               -> throw IllegalArgumentException("Unknown view type $viewType")
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val item = items[position]) {
            is SummaryItem.TransactionRow  -> (holder as TransactionVH).bind(item)
            is SummaryItem.BankTotalRow    -> (holder as BankTotalVH).bind(item)
            is SummaryItem.MonthlyTotalRow -> (holder as MonthTotalVH).bind(item)
        }
    }

    override fun getItemCount() = items.size

    // ── ViewHolders ──────────────────────────────────────────────────────────

    inner class TransactionVH(view: View) : RecyclerView.ViewHolder(view) {
        private val dateView   : TextView = view.findViewById(R.id.txn_date)
        private val bankView   : TextView = view.findViewById(R.id.txn_bank)
        private val typeView   : TextView = view.findViewById(R.id.txn_type)
        private val amountView : TextView = view.findViewById(R.id.txn_amount)

        fun bind(item: SummaryItem.TransactionRow) {
            val localDate = Instant.ofEpochMilli(item.dateMillis)
                .atZone(ZoneId.systemDefault()).toLocalDate()

            dateView.text   = dateFormatter.format(localDate)
            bankView.text   = item.bank

            val isCredit = item.type == TransactionType.CREDIT
            typeView.text   = if (isCredit) "Credit" else "Debit"

            val amountStr   = "PKR ${pkrFormat.format(item.amountPkr)}"
            amountView.text = amountStr
            amountView.setTextColor(if (isCredit) Color.parseColor("#2E7D32") else Color.parseColor("#C62828"))
        }
    }

    inner class BankTotalVH(view: View) : RecyclerView.ViewHolder(view) {
        private val labelView   : TextView = view.findViewById(R.id.bank_total_label)
        private val creditsView : TextView = view.findViewById(R.id.bank_total_credits)
        private val debitsView  : TextView = view.findViewById(R.id.bank_total_debits)

        fun bind(item: SummaryItem.BankTotalRow) {
            labelView.text   = "Total — ${item.bank}"
            creditsView.text = "Credits: PKR ${pkrFormat.format(item.totalCredits)}"
            debitsView.text  = "Debits:  PKR ${pkrFormat.format(item.totalDebits)}"
        }
    }

    inner class MonthTotalVH(view: View) : RecyclerView.ViewHolder(view) {
        private val labelView   : TextView = view.findViewById(R.id.month_total_label)
        private val creditsView : TextView = view.findViewById(R.id.month_total_credits)
        private val debitsView  : TextView = view.findViewById(R.id.month_total_debits)

        fun bind(item: SummaryItem.MonthlyTotalRow) {
            labelView.text   = "Monthly Total — ${monthFormatter.format(item.month)}"
            creditsView.text = "PKR ${pkrFormat.format(item.totalCredits)}"
            debitsView.text  = "PKR ${pkrFormat.format(item.totalDebits)}"
        }
    }
}

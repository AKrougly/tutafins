package com.example.tutafins.ui.means

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.tutafins.data.db.AccountEntity
import com.example.tutafins.data.db.TransactionEntity
import com.example.tutafins.databinding.ItemTransactionBinding
import java.math.BigDecimal

class TransactionsAdapter(
    private val getAccountById: (Long) -> AccountEntity? = { null },
    private val onItemClick: ((TransactionEntity) -> Unit)? = null
) : ListAdapter<TransactionEntity, TransactionsAdapter.TransactionViewHolder>(TransactionDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TransactionViewHolder {
        val binding = ItemTransactionBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return TransactionViewHolder(binding, getAccountById, onItemClick)
    }

    override fun onBindViewHolder(holder: TransactionViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class TransactionViewHolder(
        private val binding: ItemTransactionBinding,
        private val getAccountById: (Long) -> AccountEntity?,
        private val onItemClick: ((TransactionEntity) -> Unit)?
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(transaction: TransactionEntity) {
            val dateParts = transaction.date.split(" ")
            if (dateParts.size >= 2) {
                binding.textTransactionDate.text = dateParts[0]
                binding.textTransactionTime.text = dateParts[1]
                binding.textTransactionTime.visibility = View.VISIBLE
            } else {
                binding.textTransactionDate.text = transaction.date
                binding.textTransactionTime.visibility = View.GONE
            }

            val account = getAccountById(transaction.accountId)
            val cardColor = try {
                if (account != null) Color.parseColor(account.color) else Color.parseColor("#1E88E5")
            } catch (_: Exception) {
                Color.parseColor("#1E88E5")
            }
            binding.cardIconBadge.setCardBackgroundColor(cardColor)

            val rawTitle = transaction.title
            if (rawTitle.contains(" — ")) {
                val productWhat = rawTitle.substringBefore(" — ")
                val placeWhere = rawTitle.substringAfter(" — ")
                binding.textTransactionTitle.text = productWhat
                binding.textTransactionDesc.text = placeWhere
                binding.textTransactionDesc.visibility = View.VISIBLE
            } else {
                binding.textTransactionTitle.text = rawTitle
                if (transaction.description.isNotBlank()) {
                    binding.textTransactionDesc.text = transaction.description
                    binding.textTransactionDesc.visibility = View.VISIBLE
                } else {
                    binding.textTransactionDesc.visibility = View.GONE
                }
            }

            if (transaction.amount >= BigDecimal.ZERO) {
                binding.textTransactionAmount.text = "+ ${formatCurrencyAmount(transaction.amount, transaction.currency)}"
                binding.textTransactionAmount.setTextColor(Color.parseColor("#2E7D32"))
            } else {
                val positiveAmount = transaction.amount.abs()
                binding.textTransactionAmount.text = "- ${formatCurrencyAmount(positiveAmount, transaction.currency)}"
                binding.textTransactionAmount.setTextColor(Color.parseColor("#C62828"))
            }

            binding.root.setOnClickListener {
                onItemClick?.invoke(transaction)
            }
        }
    }

    class TransactionDiffCallback : DiffUtil.ItemCallback<TransactionEntity>() {
        override fun areItemsTheSame(oldItem: TransactionEntity, newItem: TransactionEntity): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: TransactionEntity, newItem: TransactionEntity): Boolean {
            return oldItem == newItem
        }
    }
}

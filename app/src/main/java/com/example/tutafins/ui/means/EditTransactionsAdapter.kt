package com.example.tutafins.ui.means

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.tutafins.data.db.TransactionEntity
import com.example.tutafins.databinding.ItemEditTransactionBinding
import java.math.BigDecimal

class EditTransactionsAdapter(
    private val onDeleteClicked: (TransactionEntity) -> Unit
) : ListAdapter<TransactionEntity, EditTransactionsAdapter.EditViewHolder>(TransactionDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): EditViewHolder {
        val binding = ItemEditTransactionBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return EditViewHolder(binding, onDeleteClicked)
    }

    override fun onBindViewHolder(holder: EditViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class EditViewHolder(
        private val binding: ItemEditTransactionBinding,
        private val onDeleteClicked: (TransactionEntity) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(transaction: TransactionEntity) {
            binding.textEditTxTitle.text = transaction.title

            val formattedAmount = if (transaction.amount >= BigDecimal.ZERO) {
                "+ ${formatCurrencyAmount(transaction.amount, transaction.currency)}"
            } else {
                "- ${formatCurrencyAmount(transaction.amount.abs(), transaction.currency)}"
            }

            binding.textEditTxDetails.text = "${transaction.date} • $formattedAmount"

            binding.buttonDeleteTx.setOnClickListener {
                onDeleteClicked(transaction)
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

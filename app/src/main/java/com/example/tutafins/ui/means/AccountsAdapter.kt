package com.example.tutafins.ui.means

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.tutafins.R
import com.example.tutafins.data.db.AccountEntity
import com.example.tutafins.databinding.ItemAccountCardBinding
import com.example.tutafins.databinding.ItemAddCardBinding
import java.text.NumberFormat
import java.util.Locale

fun formatCurrencyAmount(amount: java.math.BigDecimal, currency: String): String {
    val formatter = NumberFormat.getNumberInstance(Locale.Builder().setLanguage("ru").setRegion("RU").build()).apply {
        minimumFractionDigits = 0
        maximumFractionDigits = 2
    }
    val formattedNumber = formatter.format(amount)
    return when (currency) {
        "BYN" -> "$formattedNumber BYN"
        "USD" -> "$ $formattedNumber"
        "EUR" -> "€ $formattedNumber"
        "RUB" -> "$formattedNumber ₽"
        else -> "$formattedNumber ₽"
    }
}

class AccountsAdapter(
    private val onAccountSelected: (AccountEntity) -> Unit,
    private val onAddClicked: () -> Unit
) : ListAdapter<AccountEntity, RecyclerView.ViewHolder>(AccountDiffCallback()) {

    private var selectedAccountId: Long? = null

    companion object {
        private const val TYPE_ACCOUNT = 0
        private const val TYPE_ADD = 1
    }

    fun setSelectedAccount(account: AccountEntity?) {
        val previousId = selectedAccountId
        selectedAccountId = account?.id
        if (previousId != selectedAccountId) {
            notifyDataSetChanged()
        }
    }

    override fun getItemViewType(position: Int): Int {
        return if (position < currentList.size) TYPE_ACCOUNT else TYPE_ADD
    }

    override fun getItemCount(): Int {
        return currentList.size + 1
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == TYPE_ACCOUNT) {
            val binding = ItemAccountCardBinding.inflate(inflater, parent, false)
            AccountViewHolder(binding)
        } else {
            val binding = ItemAddCardBinding.inflate(inflater, parent, false)
            AddViewHolder(binding)
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (holder is AccountViewHolder) {
            val account = getItem(position)
            holder.bind(account, account.id == selectedAccountId)
        } else if (holder is AddViewHolder) {
            holder.bind()
        }
    }

    inner class AccountViewHolder(private val binding: ItemAccountCardBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(account: AccountEntity, isSelected: Boolean) {
            binding.textBankName.text = account.bankName
            binding.textAccountName.text = account.name

            val formattedNumber = if (account.isNumberMasked) {
                val cleanNumber = account.number.replace(" ", "")
                if (cleanNumber.length >= 4) {
                    "•••• " + cleanNumber.takeLast(4)
                } else {
                    account.number
                }
            } else {
                account.number
            }
            binding.textAccountDetails.text = String.format("%s • %s", formattedNumber, account.expiryDate)

            val balanceText = if (account.isBalanceHidden) {
                "••••••"
            } else {
                formatCurrencyAmount(account.currentBalance, account.currency)
            }
            binding.textAccountBalance.text = balanceText

            val iconRes = if (account.type == "WALLET") R.drawable.ic_wallet else R.drawable.ic_bank_card
            binding.imageAccountType.setImageResource(iconRes)

            val cardColor = try {
                Color.parseColor(account.color)
            } catch (_: Exception) {
                Color.parseColor("#1E88E5")
            }
            binding.cardRoot.setCardBackgroundColor(cardColor)

            if (isSelected) {
                binding.cardRoot.strokeColor = Color.parseColor("#FFC107")
                binding.cardRoot.strokeWidth = 10
                binding.cardRoot.cardElevation = 16f
                binding.cardCheckBadge.visibility = View.VISIBLE
            } else {
                binding.cardRoot.strokeColor = Color.TRANSPARENT
                binding.cardRoot.strokeWidth = 0
                binding.cardRoot.cardElevation = 2f
                binding.cardCheckBadge.visibility = View.GONE
            }

            binding.root.setOnClickListener {
                onAccountSelected(account)
            }
        }
    }

    inner class AddViewHolder(private val binding: ItemAddCardBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind() {
            binding.root.setOnClickListener {
                onAddClicked()
            }
        }
    }

    class AccountDiffCallback : DiffUtil.ItemCallback<AccountEntity>() {
        override fun areItemsTheSame(oldItem: AccountEntity, newItem: AccountEntity): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: AccountEntity, newItem: AccountEntity): Boolean {
            return oldItem == newItem
        }
    }
}

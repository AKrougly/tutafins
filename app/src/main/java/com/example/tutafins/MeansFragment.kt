package com.example.tutafins

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.tutafins.data.db.AccountEntity
import com.example.tutafins.data.db.TransactionEntity
import com.example.tutafins.databinding.DialogDeductBinding
import com.example.tutafins.databinding.DialogDepositBinding
import com.example.tutafins.databinding.DialogEditSingleTransactionBinding
import com.example.tutafins.databinding.DialogEditTransactionsBinding
import com.example.tutafins.databinding.DialogPayBinding
import com.example.tutafins.databinding.DialogTransferBinding
import com.example.tutafins.databinding.FragmentMeansBinding
import com.example.tutafins.ui.means.AccountsAdapter
import com.example.tutafins.ui.means.CatalogWhatAdapter
import com.example.tutafins.ui.means.CatalogWhereAdapter
import com.example.tutafins.ui.means.DepositResult
import com.example.tutafins.ui.means.MeansViewModel
import com.example.tutafins.ui.means.MeansViewModelFactory
import com.example.tutafins.ui.means.TransactionsAdapter
import com.example.tutafins.ui.means.TransferResult
import com.example.tutafins.ui.means.formatCurrencyAmount
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch
import java.math.BigDecimal

class MeansFragment : Fragment() {

    private var _binding: FragmentMeansBinding? = null
    private val binding get() = _binding!!

    private val viewModel: MeansViewModel by activityViewModels {
        MeansViewModelFactory((requireActivity().application as TutaFinsApplication).repository)
    }

    private lateinit var transactionsAdapter: TransactionsAdapter
    private var currentAccounts: List<AccountEntity> = emptyList()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMeansBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupButtons()
        setupTransactionsTable()
        observeViewModel()
    }

    private fun setupButtons() {
        binding.buttonOpenDepositDialog.setOnClickListener {
            val account = viewModel.selectedAccount.value ?: currentAccounts.firstOrNull()
            if (account != null) {
                showDepositDialog(account)
            } else {
                Toast.makeText(requireContext(), getString(R.string.select_account_warning), Toast.LENGTH_SHORT).show()
            }
        }

        binding.buttonOpenTransferDialog.setOnClickListener {
            val account = viewModel.selectedAccount.value ?: currentAccounts.firstOrNull()
            if (account != null && currentAccounts.size > 1) {
                showTransferDialog(account, currentAccounts)
            } else if (currentAccounts.size <= 1) {
                Toast.makeText(requireContext(), "Добавьте еще хотя бы одну карту для перевода", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(requireContext(), getString(R.string.select_account_warning), Toast.LENGTH_SHORT).show()
            }
        }

        binding.buttonEditTransactions.setOnClickListener {
            showEditTransactionsDialog()
        }
    }

    private fun setupTransactionsTable() {
        transactionsAdapter = TransactionsAdapter(
            getAccountById = { accountId ->
                currentAccounts.firstOrNull { it.id == accountId }
            }
        )
        binding.recyclerTransactions.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = transactionsAdapter
        }
    }

    private fun updateTransactionsList() {
        val allTx = viewModel.transactions.value.orEmpty()
        val showAll = viewModel.isAllTransactionsShown.value ?: true
        val selectedId = viewModel.selectedAccount.value?.id

        val filteredList = if (showAll || selectedId == null) {
            allTx.filter { it.amount >= BigDecimal.ZERO }
        } else {
            allTx.filter { it.accountId == selectedId && it.amount >= BigDecimal.ZERO }
        }
        transactionsAdapter.submitList(filteredList)
    }

    private fun observeViewModel() {
        viewModel.accounts.observe(viewLifecycleOwner) { list ->
            currentAccounts = list
            updateTransactionsList()
        }

        viewModel.transactions.observe(viewLifecycleOwner) { _ ->
            updateTransactionsList()
        }

        viewModel.selectedAccount.observe(viewLifecycleOwner) { _ ->
            updateTransactionsList()
        }

        viewModel.isAllTransactionsShown.observe(viewLifecycleOwner) { _ ->
            updateTransactionsList()
        }

        viewModel.depositEvent.observe(viewLifecycleOwner) { result ->
            result?.let {
                when (it) {
                    is DepositResult.Success -> {
                        val amountText = formatCurrencyAmount(it.amount, "RUB")
                        val message = "Зачислено +$amountText на счет \"${it.accountName}\""
                        Snackbar.make(binding.root, message, Snackbar.LENGTH_LONG).show()
                    }
                    is DepositResult.InvalidAmount -> {
                        Toast.makeText(requireContext(), getString(R.string.enter_valid_amount), Toast.LENGTH_SHORT).show()
                    }
                    is DepositResult.NoAccountSelected -> {
                        Toast.makeText(requireContext(), getString(R.string.select_account_warning), Toast.LENGTH_SHORT).show()
                    }
                }
                viewModel.clearDepositEvent()
            }
        }

        viewModel.transferEvent.observe(viewLifecycleOwner) { result ->
            result?.let {
                when (it) {
                    is TransferResult.Success -> {
                        val amountText = formatCurrencyAmount(it.amount, "RUB")
                        val message = getString(R.string.transfer_success, amountText, it.fromName, it.toName)
                        Snackbar.make(binding.root, message, Snackbar.LENGTH_LONG).show()
                    }
                    is TransferResult.InvalidAmount -> {
                        Toast.makeText(requireContext(), getString(R.string.enter_valid_amount), Toast.LENGTH_SHORT).show()
                    }
                    is TransferResult.SameAccount -> {
                        Toast.makeText(requireContext(), getString(R.string.same_account_warning), Toast.LENGTH_SHORT).show()
                    }
                    is TransferResult.InsufficientBalance -> {
                        Toast.makeText(requireContext(), getString(R.string.insufficient_balance_warning), Toast.LENGTH_SHORT).show()
                    }
                }
                viewModel.clearTransferEvent()
            }
        }
    }

    private fun showDepositDialog(targetAccount: AccountEntity, transactionToEdit: TransactionEntity? = null) {
        val dialogBinding = DialogDepositBinding.inflate(layoutInflater)

        val cardColor = try {
            Color.parseColor(targetAccount.color)
        } catch (_: Exception) {
            Color.parseColor("#1E88E5")
        }
        dialogBinding.cardDepositPreview.setCardBackgroundColor(cardColor)
        dialogBinding.textCardBank.text = targetAccount.bankName
        dialogBinding.textCardName.text = targetAccount.name
        dialogBinding.textCardBalance.text = "Баланс: ${formatCurrencyAmount(targetAccount.currentBalance, targetAccount.currency)}"

        if (transactionToEdit != null) {
            dialogBinding.editDepositAmount.setText(transactionToEdit.amount.abs().toPlainString())
            dialogBinding.editDepositDesc.setText(transactionToEdit.description)

            when (transactionToEdit.title) {
                getString(R.string.income_advance) -> dialogBinding.radioAdvance.isChecked = true
                getString(R.string.income_pension) -> dialogBinding.radioPension.isChecked = true
                getString(R.string.income_loan) -> dialogBinding.radioLoan.isChecked = true
                else -> dialogBinding.radioSalary.isChecked = true
            }
        }

        val btnText = if (transactionToEdit != null) R.string.dialog_save else R.string.action_deposit_tab

        MaterialAlertDialogBuilder(requireContext())
            .setView(dialogBinding.root)
            .setPositiveButton(btnText) { _, _ ->
                val amountStr = dialogBinding.editDepositAmount.text?.toString().orEmpty()
                val description = dialogBinding.editDepositDesc.text?.toString().orEmpty()
                val incomeType = when (dialogBinding.radioGroupDepositType.checkedRadioButtonId) {
                    R.id.radio_advance -> getString(R.string.income_advance)
                    R.id.radio_pension -> getString(R.string.income_pension)
                    R.id.radio_loan -> getString(R.string.income_loan)
                    else -> getString(R.string.income_salary)
                }

                viewModel.depositAccount(targetAccount, amountStr, incomeType, description, transactionToEdit)
            }
            .setNegativeButton(R.string.dialog_cancel, null)
            .show()
    }

    private fun showTransferDialog(
        debitAccount: AccountEntity,
        allAccounts: List<AccountEntity>,
        existingDebitTx: TransactionEntity? = null,
        existingCreditTx: TransactionEntity? = null
    ) {
        val dialogBinding = DialogTransferBinding.inflate(layoutInflater)

        val cardColor = try {
            Color.parseColor(debitAccount.color)
        } catch (_: Exception) {
            Color.parseColor("#1E88E5")
        }
        dialogBinding.cardDebitPreview.setCardBackgroundColor(cardColor)
        dialogBinding.textDebitCardBank.text = debitAccount.bankName
        dialogBinding.textDebitCardName.text = debitAccount.name
        dialogBinding.textDebitCardBalance.text = "Доступно: ${formatCurrencyAmount(debitAccount.currentBalance, debitAccount.currency)}"

        val destinationAccounts = allAccounts.filter { it.id != debitAccount.id }
        var selectedCreditAccount: AccountEntity? = if (existingCreditTx != null) {
            allAccounts.firstOrNull { it.id == existingCreditTx.accountId }
        } else {
            destinationAccounts.firstOrNull()
        }

        if (existingDebitTx != null) {
            dialogBinding.editTransferAmount.setText(existingDebitTx.amount.abs().toPlainString())
            dialogBinding.editTransferDesc.setText(existingDebitTx.description)
        }

        lateinit var destAdapter: AccountsAdapter
        destAdapter = AccountsAdapter(
            onAccountSelected = { account ->
                selectedCreditAccount = account
                destAdapter.setSelectedAccount(account)
            },
            onAddClicked = {}
        )

        dialogBinding.recyclerDestinationCards.apply {
            layoutManager = LinearLayoutManager(requireContext(), RecyclerView.HORIZONTAL, false)
            adapter = destAdapter
        }
        destAdapter.submitList(destinationAccounts)
        if (selectedCreditAccount != null) {
            destAdapter.setSelectedAccount(selectedCreditAccount)
        }

        val btnText = if (existingDebitTx != null) R.string.dialog_save else R.string.action_transfer_tab

        MaterialAlertDialogBuilder(requireContext())
            .setView(dialogBinding.root)
            .setPositiveButton(btnText) { _, _ ->
                val destination = selectedCreditAccount
                if (destination == null) {
                    Toast.makeText(requireContext(), "Выберите карту зачисления", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                val amountStr = dialogBinding.editTransferAmount.text?.toString().orEmpty()
                val description = dialogBinding.editTransferDesc.text?.toString().orEmpty()

                viewModel.transferBetweenAccounts(
                    debitAccount,
                    destination,
                    amountStr,
                    description,
                    existingDebitTx,
                    existingCreditTx
                )
            }
            .setNegativeButton(R.string.dialog_cancel, null)
            .show()
    }

    private fun showPayDialog(debitAccount: AccountEntity, transactionToEdit: TransactionEntity? = null) {
        val dialogBinding = DialogPayBinding.inflate(layoutInflater)

        val cardColor = try {
            Color.parseColor(debitAccount.color)
        } catch (_: Exception) {
            Color.parseColor("#1E88E5")
        }
        dialogBinding.cardPayPreview.setCardBackgroundColor(cardColor)
        dialogBinding.textPayCardBank.text = debitAccount.bankName
        dialogBinding.textPayCardName.text = debitAccount.name
        dialogBinding.textPayCardBalance.text = "Доступно: ${formatCurrencyAmount(debitAccount.currentBalance, debitAccount.currency)}"

        if (transactionToEdit != null) {
            dialogBinding.editPayAmount.setText(transactionToEdit.amount.abs().toPlainString())
            dialogBinding.editPayDesc.setText(transactionToEdit.description)

            if (transactionToEdit.title.contains(" — ")) {
                val whatStr = transactionToEdit.title.substringBefore(" — ")
                val whereStr = transactionToEdit.title.substringAfter(" — ")
                dialogBinding.editCustomWhat.setText(whatStr)
                dialogBinding.editCustomWhere.setText(whereStr)
            } else {
                dialogBinding.editCustomWhat.setText(transactionToEdit.title)
            }
        }

        val whatAdapter = CatalogWhatAdapter {}
        dialogBinding.recyclerPayWhat.apply {
            layoutManager = LinearLayoutManager(requireContext(), RecyclerView.HORIZONTAL, false)
            adapter = whatAdapter
        }

        val whereAdapter = CatalogWhereAdapter {}
        dialogBinding.recyclerPayWhere.apply {
            layoutManager = LinearLayoutManager(requireContext(), RecyclerView.HORIZONTAL, false)
            adapter = whereAdapter
        }

        viewModel.whatCatalog.observe(viewLifecycleOwner) { whatList ->
            whatAdapter.submitList(whatList)
        }

        viewModel.whereCatalog.observe(viewLifecycleOwner) { whereList ->
            whereAdapter.submitList(whereList)
        }

        val btnText = if (transactionToEdit != null) R.string.dialog_save else R.string.action_pay

        MaterialAlertDialogBuilder(requireContext())
            .setView(dialogBinding.root)
            .setPositiveButton(btnText) { _, _ ->
                val amountStr = dialogBinding.editPayAmount.text?.toString().orEmpty()
                val description = dialogBinding.editPayDesc.text?.toString().orEmpty()

                val selectedWhat = whatAdapter.getSelectedItem()
                val customWhat = dialogBinding.editCustomWhat.text?.toString().orEmpty()

                val selectedWhere = whereAdapter.getSelectedItem()
                val customWhere = dialogBinding.editCustomWhere.text?.toString().orEmpty()

                viewModel.recordPayment(
                    account = debitAccount,
                    amountString = amountStr,
                    selectedWhat = if (customWhat.isBlank()) selectedWhat else null,
                    customWhat = customWhat,
                    selectedWhere = if (customWhere.isBlank()) selectedWhere else null,
                    customWhere = customWhere,
                    description = description,
                    existingTransaction = transactionToEdit
                )
            }
            .setNegativeButton(R.string.dialog_cancel, null)
            .show()
    }

    private fun showDeductDialog(debitAccount: AccountEntity, transactionToEdit: TransactionEntity? = null) {
        val dialogBinding = DialogDeductBinding.inflate(layoutInflater)

        val cardColor = try {
            Color.parseColor(debitAccount.color)
        } catch (_: Exception) {
            Color.parseColor("#1E88E5")
        }
        dialogBinding.cardDeductPreview.setCardBackgroundColor(cardColor)
        dialogBinding.textDeductCardBank.text = debitAccount.bankName
        dialogBinding.textDeductCardName.text = debitAccount.name
        dialogBinding.textDeductCardBalance.text = "Доступно: ${formatCurrencyAmount(debitAccount.currentBalance, debitAccount.currency)}"

        if (transactionToEdit != null) {
            dialogBinding.editDeductAmount.setText(transactionToEdit.amount.abs().toPlainString())
            dialogBinding.editDeductDesc.setText(transactionToEdit.description)
        }

        val btnText = if (transactionToEdit != null) R.string.dialog_save else R.string.action_deduct

        MaterialAlertDialogBuilder(requireContext())
            .setView(dialogBinding.root)
            .setPositiveButton(btnText) { _, _ ->
                val amountStr = dialogBinding.editDeductAmount.text?.toString().orEmpty()
                val description = dialogBinding.editDeductDesc.text?.toString().orEmpty()
                val title = if (transactionToEdit != null) transactionToEdit.title else "Списание средств"
                viewModel.expenseAccount(debitAccount, amountStr, title, description, transactionToEdit)
            }
            .setNegativeButton(R.string.dialog_cancel, null)
            .show()
    }

    private fun showEditTransactionsDialog() {
        val dialogBinding = DialogEditTransactionsBinding.inflate(layoutInflater)
        var dialog: AlertDialog? = null

        dialogBinding.buttonBackFromEditList.setOnClickListener {
            dialog?.dismiss()
        }

        val editAdapter = TransactionsAdapter(
            getAccountById = { accountId ->
                currentAccounts.firstOrNull { it.id == accountId }
            },
            onItemClick = { transaction ->
                dialog?.dismiss()
                onEditTransactionClicked(transaction)
            }
        )

        dialogBinding.recyclerEditTransactions.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = editAdapter
        }

        val allTx = viewModel.transactions.value.orEmpty()
        editAdapter.submitList(allTx)

        dialog = MaterialAlertDialogBuilder(requireContext())
            .setView(dialogBinding.root)
            .create()

        dialog.show()

        dialog.window?.setLayout(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
    }

    private fun onEditTransactionClicked(transaction: TransactionEntity) {
        val account = currentAccounts.firstOrNull { it.id == transaction.accountId } ?: currentAccounts.firstOrNull() ?: return
        when {
            transaction.operationType == "DEPOSIT" -> {
                showDepositDialog(account, transaction)
            }
            transaction.operationType == "TRANSFER" -> {
                lifecycleScope.launch {
                    val pair = viewModel.getTransactionsByOperationId(transaction.operationId)
                    val debitTx = pair.firstOrNull { it.amount < BigDecimal.ZERO } ?: transaction
                    val creditTx = pair.firstOrNull { it.amount > BigDecimal.ZERO }
                    val fromAccount = currentAccounts.firstOrNull { it.id == debitTx.accountId } ?: account
                    showTransferDialog(fromAccount, currentAccounts, debitTx, creditTx)
                }
            }
            transaction.operationType == "PAY" || transaction.title.contains(" — ") -> {
                showPayDialog(account, transaction)
            }
            transaction.operationType == "DEDUCT" || transaction.operationType == "EXPENSE" -> {
                showDeductDialog(account, transaction)
            }
            else -> {
                showEditSingleTransactionDialog(transaction)
            }
        }
    }

    private fun showEditSingleTransactionDialog(transaction: TransactionEntity) {
        val dialogBinding = DialogEditSingleTransactionBinding.inflate(layoutInflater)
        var dialog: AlertDialog? = null

        dialogBinding.editTxDate.setOnClickListener {
            showDatePicker(requireContext(), dialogBinding.editTxDate)
        }

        dialogBinding.editTxDate.setText(transaction.date)
        dialogBinding.editTxTitle.setText(transaction.title)
        dialogBinding.editTxDesc.setText(transaction.description)
        dialogBinding.editTxAmount.setText(transaction.amount.toPlainString())

        dialogBinding.buttonDeleteSingleTx.setOnClickListener {
            dialog?.dismiss()
            confirmDeleteTransaction(transaction)
        }

        dialog = MaterialAlertDialogBuilder(requireContext())
            .setView(dialogBinding.root)
            .setPositiveButton(R.string.dialog_save) { _, _ ->
                val newDate = dialogBinding.editTxDate.text?.toString()?.ifBlank { transaction.date } ?: transaction.date
                val newTitle = dialogBinding.editTxTitle.text?.toString()?.ifBlank { transaction.title } ?: transaction.title
                val newDesc = dialogBinding.editTxDesc.text?.toString().orEmpty()
                val amtStr = dialogBinding.editTxAmount.text?.toString()?.replace(',', '.')?.trim().orEmpty()
                val newAmount = try { BigDecimal(amtStr) } catch (_: Exception) { transaction.amount }

                val updatedTx = transaction.copy(
                    date = newDate,
                    title = newTitle,
                    description = newDesc,
                    amount = newAmount
                )
                viewModel.updateTransaction(updatedTx)
            }
            .setNegativeButton(R.string.dialog_cancel, null)
            .show()
    }

    private fun confirmDeleteTransaction(transaction: TransactionEntity) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.confirm_delete_tx)
            .setMessage("${transaction.title} (${transaction.date})")
            .setPositiveButton(R.string.action_delete) { _, _ ->
                viewModel.deleteTransaction(transaction)
            }
            .setNegativeButton(R.string.dialog_cancel, null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

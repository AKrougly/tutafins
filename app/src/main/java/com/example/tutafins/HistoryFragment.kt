package com.example.tutafins

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.tutafins.data.db.AccountEntity
import com.example.tutafins.data.db.TransactionEntity
import com.example.tutafins.databinding.DialogEditSingleTransactionBinding
import com.example.tutafins.databinding.DialogEditTransactionsBinding
import com.example.tutafins.databinding.FragmentHistoryBinding
import com.example.tutafins.ui.means.MeansViewModel
import com.example.tutafins.ui.means.MeansViewModelFactory
import com.example.tutafins.ui.means.TransactionsAdapter
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.math.BigDecimal

class HistoryFragment : Fragment() {

    private var _binding: FragmentHistoryBinding? = null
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
        _binding = FragmentHistoryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupTransactionsTable()
        setupButtons()
        observeViewModel()
    }

    private fun setupTransactionsTable() {
        transactionsAdapter = TransactionsAdapter(
            getAccountById = { accountId ->
                currentAccounts.firstOrNull { it.id == accountId }
            }
        )
        binding.recyclerAllHistory.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = transactionsAdapter
        }
    }

    private fun setupButtons() {
        binding.buttonEditTransactions.setOnClickListener {
            showEditTransactionsDialog()
        }
    }

    private fun updateTransactionsList() {
        val allTx = viewModel.transactions.value.orEmpty()
        val showAll = viewModel.isAllTransactionsShown.value ?: true
        val selectedId = viewModel.selectedAccount.value?.id

        val filteredList = if (showAll || selectedId == null) {
            allTx
        } else {
            allTx.filter { it.accountId == selectedId }
        }
        transactionsAdapter.submitList(filteredList)
    }

    private fun observeViewModel() {
        viewModel.accounts.observe(viewLifecycleOwner) { list ->
            currentAccounts = list
            updateTransactionsList()
        }

        viewModel.selectedAccount.observe(viewLifecycleOwner) { _ ->
            updateTransactionsList()
        }

        viewModel.transactions.observe(viewLifecycleOwner) { _ ->
            updateTransactionsList()
        }

        viewModel.isAllTransactionsShown.observe(viewLifecycleOwner) { _ ->
            updateTransactionsList()
        }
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
                showEditSingleTransactionDialog(transaction)
            }
        )

        dialogBinding.recyclerEditTransactions.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = editAdapter
        }

        val allTx = viewModel.transactions.value.orEmpty()
        val showAll = viewModel.isAllTransactionsShown.value ?: true
        val selectedId = viewModel.selectedAccount.value?.id

        val filteredList = if (showAll || selectedId == null) {
            allTx
        } else {
            allTx.filter { it.accountId == selectedId }
        }
        editAdapter.submitList(filteredList)

        dialog = MaterialAlertDialogBuilder(requireContext())
            .setView(dialogBinding.root)
            .create()

        dialog.show()

        dialog.window?.setLayout(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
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

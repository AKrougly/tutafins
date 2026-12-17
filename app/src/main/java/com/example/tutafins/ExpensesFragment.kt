package com.example.tutafins

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.tutafins.data.db.AccountEntity
import com.example.tutafins.databinding.DialogDeductBinding
import com.example.tutafins.databinding.DialogPayBinding
import com.example.tutafins.databinding.FragmentExpensesBinding
import com.example.tutafins.ui.means.CatalogWhatAdapter
import com.example.tutafins.ui.means.CatalogWhereAdapter
import com.example.tutafins.ui.means.MeansViewModel
import com.example.tutafins.ui.means.MeansViewModelFactory
import com.example.tutafins.ui.means.TransactionsAdapter
import com.example.tutafins.ui.means.formatCurrencyAmount
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class ExpensesFragment : Fragment() {

    private var _binding: FragmentExpensesBinding? = null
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
        _binding = FragmentExpensesBinding.inflate(inflater, container, false)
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
        binding.recyclerExpenses.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = transactionsAdapter
        }
    }

    private fun setupButtons() {
        binding.buttonExpensesPay.setOnClickListener {
            val account = viewModel.selectedAccount.value ?: currentAccounts.firstOrNull()
            if (account != null) {
                showPayDialog(account)
            } else {
                Toast.makeText(requireContext(), getString(R.string.select_account_warning), Toast.LENGTH_SHORT).show()
            }
        }

        binding.buttonExpensesDeduct.setOnClickListener {
            val account = viewModel.selectedAccount.value ?: currentAccounts.firstOrNull()
            if (account != null) {
                showDeductDialog(account)
            } else {
                Toast.makeText(requireContext(), getString(R.string.select_account_warning), Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun updateTransactionsList() {
        val allTx = viewModel.transactions.value.orEmpty()
        val showAll = viewModel.isAllTransactionsShown.value ?: true
        val selectedId = viewModel.selectedAccount.value?.id

        val filteredList = if (showAll || selectedId == null) {
            allTx.filter { it.operationType == "EXPENSE" || it.amount < java.math.BigDecimal.ZERO }
        } else {
            allTx.filter { it.accountId == selectedId && (it.operationType == "EXPENSE" || it.amount < java.math.BigDecimal.ZERO) }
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

    private fun showPayDialog(debitAccount: AccountEntity) {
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

        MaterialAlertDialogBuilder(requireContext())
            .setView(dialogBinding.root)
            .setPositiveButton(R.string.action_pay) { _, _ ->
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
                    description = description
                )
            }
            .setNegativeButton(R.string.dialog_cancel, null)
            .show()
    }

    private fun showDeductDialog(debitAccount: AccountEntity) {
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

        MaterialAlertDialogBuilder(requireContext())
            .setView(dialogBinding.root)
            .setPositiveButton(R.string.action_deduct) { _, _ ->
                val amountStr = dialogBinding.editDeductAmount.text?.toString().orEmpty()
                val description = dialogBinding.editDeductDesc.text?.toString().orEmpty()
                viewModel.expenseAccount(debitAccount, amountStr, "Списание средств", description)
            }
            .setNegativeButton(R.string.dialog_cancel, null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

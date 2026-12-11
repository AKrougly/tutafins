package com.example.tutafins

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.example.tutafins.databinding.DialogAddAccountBinding
import com.example.tutafins.databinding.FragmentMeansBinding
import com.example.tutafins.ui.means.AccountsAdapter
import com.example.tutafins.ui.means.DepositResult
import com.example.tutafins.ui.means.MeansViewModel
import com.example.tutafins.ui.means.MeansViewModelFactory
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import java.text.NumberFormat
import java.util.Locale

class MeansFragment : Fragment() {

    private var _binding: FragmentMeansBinding? = null
    private val binding get() = _binding!!

    private val viewModel: MeansViewModel by viewModels {
        MeansViewModelFactory((requireActivity().application as TutaFinsApplication).repository)
    }

    private lateinit var accountsAdapter: AccountsAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMeansBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerView()
        setupIncomeChips()
        setupDepositPanel()
        observeViewModel()
    }

    private fun setupRecyclerView() {
        accountsAdapter = AccountsAdapter(
            onAccountSelected = { account ->
                viewModel.selectAccount(account)
            },
            onAddClicked = {
                showAddAccountDialog()
            }
        )
        binding.recyclerAccounts.adapter = accountsAdapter
    }

    private fun setupIncomeChips() {
        binding.chipGroupIncome.setOnCheckedStateChangeListener { _, checkedIds ->
            if (checkedIds.isNotEmpty()) {
                val selectedType = when (checkedIds.first()) {
                    R.id.chip_salary -> getString(R.string.income_salary)
                    R.id.chip_advance -> getString(R.string.income_advance)
                    R.id.chip_pension -> getString(R.string.income_pension)
                    R.id.chip_loan -> getString(R.string.income_loan)
                    else -> getString(R.string.income_salary)
                }
                viewModel.selectIncomeType(selectedType)
            }
        }
    }

    private fun setupDepositPanel() {
        binding.buttonDeposit.setOnClickListener {
            binding.inputLayoutAmount.error = null
            val amountStr = binding.inputAmount.text?.toString().orEmpty()
            viewModel.deposit(amountStr)
        }
    }

    private fun observeViewModel() {
        viewModel.accounts.observe(viewLifecycleOwner) { list ->
            accountsAdapter.submitList(list)
            if (list.isNotEmpty() && viewModel.selectedAccount.value == null) {
                viewModel.selectAccount(list.first())
            }
        }

        viewModel.totalBalance.observe(viewLifecycleOwner) { total ->
            val amount = total ?: 0.0
            val format = NumberFormat.getCurrencyInstance(Locale.Builder().setLanguage("ru").setRegion("RU").build())
            binding.textTotalBalanceValue.text = format.format(amount)
        }

        viewModel.selectedAccount.observe(viewLifecycleOwner) { account ->
            accountsAdapter.setSelectedAccount(account)
            if (account != null) {
                binding.textSelectedAccountInfo.text = getString(
                    R.string.selected_account_label,
                    account.name,
                    account.bankName
                )
            } else {
                binding.textSelectedAccountInfo.text = getString(R.string.select_account_warning)
            }
        }

        viewModel.depositEvent.observe(viewLifecycleOwner) { result ->
            result?.let {
                when (it) {
                    is DepositResult.Success -> {
                        val format = NumberFormat.getCurrencyInstance(Locale.Builder().setLanguage("ru").setRegion("RU").build())
                        val amountText = format.format(it.amount)
                        val incomeType = viewModel.selectedIncomeType.value.orEmpty()
                        val message = "Зачислено $amountText ($incomeType) на счет \"${it.accountName}\""
                        Snackbar.make(binding.root, message, Snackbar.LENGTH_LONG).show()
                        binding.inputAmount.text?.clear()
                    }
                    is DepositResult.InvalidAmount -> {
                        binding.inputLayoutAmount.error = getString(R.string.enter_valid_amount)
                    }
                    is DepositResult.NoAccountSelected -> {
                        Toast.makeText(requireContext(), getString(R.string.select_account_warning), Toast.LENGTH_SHORT).show()
                    }
                }
                viewModel.clearDepositEvent()
            }
        }
    }

    private fun showAddAccountDialog() {
        val dialogBinding = DialogAddAccountBinding.inflate(layoutInflater)

        MaterialAlertDialogBuilder(requireContext())
            .setView(dialogBinding.root)
            .setPositiveButton(R.string.dialog_add) { _, _ ->
                val name = dialogBinding.editAccountName.text?.toString()?.ifBlank { "Карта" } ?: "Карта"
                val bankName = dialogBinding.editBankName.text?.toString()?.ifBlank { "Сбербанк" } ?: "Сбербанк"
                val number = dialogBinding.editNumber.text?.toString()?.ifBlank { "*0000" } ?: "*0000"
                val expiry = dialogBinding.editExpiry.text?.toString()?.ifBlank { "12/28" } ?: "12/28"
                val balance = dialogBinding.editInitialBalance.text?.toString()?.toDoubleOrNull() ?: 0.0
                val type = if (dialogBinding.radioWallet.isChecked) "WALLET" else "CARD"

                viewModel.addAccount(
                    name = name,
                    bankName = bankName,
                    number = number,
                    expiryDate = expiry,
                    initialBalance = balance,
                    type = type
                )
            }
            .setNegativeButton(R.string.dialog_cancel, null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

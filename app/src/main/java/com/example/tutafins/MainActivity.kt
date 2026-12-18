package com.example.tutafins

import android.app.DatePickerDialog
import android.content.Context
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.PopupMenu
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.example.tutafins.data.db.AccountEntity
import com.example.tutafins.data.db.CatalogWhatEntity
import com.example.tutafins.data.db.CatalogWhereEntity
import com.example.tutafins.databinding.ActivityMainBinding
import com.example.tutafins.databinding.DialogAddAccountBinding
import com.example.tutafins.databinding.DialogCatalogWhatBinding
import com.example.tutafins.databinding.DialogCatalogWhereBinding
import com.example.tutafins.databinding.DialogSettingsBinding
import com.example.tutafins.ui.means.AccountsAdapter
import com.example.tutafins.ui.means.CatalogWhatAdapter
import com.example.tutafins.ui.means.CatalogWhereAdapter
import com.example.tutafins.ui.means.MeansViewModel
import com.example.tutafins.ui.means.MeansViewModelFactory
import com.example.tutafins.ui.means.formatCurrencyAmount
import com.google.android.material.card.MaterialCardView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.tabs.TabLayoutMediator
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    val viewModel: MeansViewModel by viewModels {
        MeansViewModelFactory((application as TutaFinsApplication).repository)
    }

    private lateinit var accountsAdapter: AccountsAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0)
            insets
        }

        setSupportActionBar(binding.toolbar)

        setupAccountsHeader()
        observeViewModel()

        val adapter = MainPagerAdapter(this)
        binding.contentMain.viewPager.adapter = adapter

        TabLayoutMediator(binding.tabLayout, binding.contentMain.viewPager) { tab, position ->
            tab.text = when (position) {
                0 -> getString(R.string.tab_means)
                1 -> getString(R.string.tab_expenses)
                2 -> getString(R.string.tab_history)
                else -> ""
            }
        }.attach()
    }

    private fun setupAccountsHeader() {
        accountsAdapter = AccountsAdapter(
            onAccountSelected = { account ->
                viewModel.selectAccount(account)
            },
            onAddClicked = {
                showAddOrEditAccountDialog(null)
            }
        )
        binding.recyclerAccounts.apply {
            layoutManager = LinearLayoutManager(this@MainActivity, RecyclerView.HORIZONTAL, false)
            adapter = accountsAdapter
            addOnScrollListener(object : RecyclerView.OnScrollListener() {
                override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                    super.onScrolled(recyclerView, dx, dy)
                    updateScrollButtonsVisibility()
                }
            })
        }

        binding.buttonScrollLeft.setOnClickListener {
            val layoutManager = binding.recyclerAccounts.layoutManager as? LinearLayoutManager ?: return@setOnClickListener
            val firstVisible = layoutManager.findFirstVisibleItemPosition()
            if (firstVisible > 0) {
                binding.recyclerAccounts.smoothScrollToPosition(firstVisible - 1)
            } else {
                binding.recyclerAccounts.smoothScrollBy(-250, 0)
            }
        }

        binding.buttonScrollRight.setOnClickListener {
            val layoutManager = binding.recyclerAccounts.layoutManager as? LinearLayoutManager ?: return@setOnClickListener
            val lastVisible = layoutManager.findLastCompletelyVisibleItemPosition()
            val totalCount = accountsAdapter.itemCount
            if (lastVisible < totalCount - 1) {
                binding.recyclerAccounts.smoothScrollToPosition(lastVisible + 1)
            } else {
                binding.recyclerAccounts.smoothScrollBy(250, 0)
            }
        }

        binding.buttonAccountMenu.setOnClickListener { view ->
            val popup = PopupMenu(this, view)
            popup.menuInflater.inflate(R.menu.menu_accounts, popup.menu)
            popup.setOnMenuItemClickListener { menuItem ->
                when (menuItem.itemId) {
                    R.id.action_edit_account -> {
                        val currentAccount = viewModel.selectedAccount.value
                        if (currentAccount != null) {
                            showAddOrEditAccountDialog(currentAccount)
                        } else {
                            Toast.makeText(this, getString(R.string.select_account_warning), Toast.LENGTH_SHORT).show()
                        }
                        true
                    }
                    R.id.action_add_account -> {
                        showAddOrEditAccountDialog(null)
                        true
                    }
                    else -> false
                }
            }
            popup.show()
        }
    }

    private fun updateScrollButtonsVisibility() {
        val canScrollLeft = binding.recyclerAccounts.canScrollHorizontally(-1)
        val canScrollRight = binding.recyclerAccounts.canScrollHorizontally(1)

        binding.buttonScrollLeft.visibility = if (canScrollLeft) View.VISIBLE else View.GONE
        binding.buttonScrollRight.visibility = if (canScrollRight) View.VISIBLE else View.GONE
    }

    private fun observeViewModel() {
        viewModel.accounts.observe(this) { list ->
            accountsAdapter.submitList(list) {
                binding.recyclerAccounts.post {
                    updateScrollButtonsVisibility()
                }
            }
            if (list.isNotEmpty() && viewModel.selectedAccount.value == null) {
                viewModel.selectAccount(list.first())
            }
        }

        viewModel.totalBalance.observe(this) { total ->
            val amount = total ?: BigDecimal.ZERO
            binding.textTotalBalanceValue.text = formatCurrencyAmount(amount, "RUB")
        }

        viewModel.selectedAccount.observe(this) { account ->
            accountsAdapter.setSelectedAccount(account)
        }
    }

    fun showAddOrEditAccountDialog(accountToEdit: AccountEntity? = null) {
        val dialogBinding = DialogAddAccountBinding.inflate(layoutInflater)
        val isEditing = accountToEdit != null
        var selectedColor = accountToEdit?.color ?: "#1E88E5"

        dialogBinding.editInitialBalanceDate.setOnClickListener {
            showDatePicker(this, dialogBinding.editInitialBalanceDate)
        }

        if (accountToEdit != null) {
            val sumTransactions = accountToEdit.currentBalance.subtract(accountToEdit.initialBalance)

            dialogBinding.textDialogTitle.setText(R.string.edit_account_title)
            dialogBinding.editAccountName.setText(accountToEdit.name)
            dialogBinding.editBankName.setText(accountToEdit.bankName)
            dialogBinding.editNumber.setText(accountToEdit.number)
            dialogBinding.editExpiry.setText(accountToEdit.expiryDate)
            dialogBinding.editInitialBalance.setText(accountToEdit.initialBalance.toPlainString())
            dialogBinding.editInitialBalanceDate.setText(accountToEdit.initialBalanceDate)
            dialogBinding.editCurrentBalance.setText(accountToEdit.currentBalance.toPlainString())

            dialogBinding.editInitialBalance.addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    val initBal = try {
                        BigDecimal(s?.toString()?.replace(',', '.')?.trim().orEmpty())
                    } catch (_: Exception) {
                        BigDecimal.ZERO
                    }
                    val newCurrent = initBal.add(sumTransactions)
                    dialogBinding.editCurrentBalance.setText(newCurrent.toPlainString())
                }
                override fun afterTextChanged(s: Editable?) {}
            })

            when (accountToEdit.currency) {
                "BYN" -> dialogBinding.radioByn.isChecked = true
                "USD" -> dialogBinding.radioUsd.isChecked = true
                "EUR" -> dialogBinding.radioEur.isChecked = true
                else -> dialogBinding.radioRub.isChecked = true
            }

            if (accountToEdit.type == "WALLET") {
                dialogBinding.radioWallet.isChecked = true
            } else {
                dialogBinding.radioCard.isChecked = true
            }

            dialogBinding.switchMaskNumber.isChecked = accountToEdit.isNumberMasked
            dialogBinding.switchHideBalance.isChecked = accountToEdit.isBalanceHidden
        } else {
            dialogBinding.textDialogTitle.setText(R.string.dialog_add_account_title)
            val currentDate = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(Date())
            dialogBinding.editInitialBalanceDate.setText(currentDate)

            // Auto-fill current balance from initial balance on new card creation
            dialogBinding.editInitialBalance.addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    dialogBinding.editCurrentBalance.setText(s)
                }
                override fun afterTextChanged(s: Editable?) {}
            })
        }

        val colorViews = mutableListOf<MaterialCardView>()
        val colorOptions = listOf("#1E88E5", "#4CAF50", "#E53935", "#8E24AA", "#FB8C00", "#00897B", "#37474F", "#3F51B5")

        fun updateColorSelection(chosenHex: String) {
            selectedColor = chosenHex
            colorViews.forEach { card ->
                val cardHex = card.tag as? String
                if (cardHex == chosenHex) {
                    card.strokeColor = Color.BLACK
                    card.strokeWidth = 6
                } else {
                    card.strokeColor = Color.TRANSPARENT
                    card.strokeWidth = 0
                }
            }
        }

        val density = resources.displayMetrics.density
        val sizePx = (36 * density).toInt()
        val marginPx = (4 * density).toInt()

        colorOptions.forEach { hex ->
            val colorCard = MaterialCardView(this).apply {
                layoutParams = LinearLayout.LayoutParams(sizePx, sizePx).apply {
                    setMargins(marginPx, marginPx, marginPx, marginPx)
                }
                radius = (sizePx / 2).toFloat()
                tag = hex
                setCardBackgroundColor(Color.parseColor(hex))
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    updateColorSelection(hex)
                }
            }
            colorViews.add(colorCard)
            dialogBinding.containerColors.addView(colorCard)
        }

        updateColorSelection(selectedColor)

        val positiveText = if (isEditing) R.string.dialog_save else R.string.dialog_add

        MaterialAlertDialogBuilder(this)
            .setView(dialogBinding.root)
            .setPositiveButton(positiveText) { _, _ ->
                val name = dialogBinding.editAccountName.text?.toString()?.ifBlank { "Карта" } ?: "Карта"
                val bankName = dialogBinding.editBankName.text?.toString()?.ifBlank { "Сбербанк" } ?: "Сбербанк"
                val number = dialogBinding.editNumber.text?.toString()?.ifBlank { "4276123456784321" } ?: "4276123456784321"
                val expiry = dialogBinding.editExpiry.text?.toString()?.ifBlank { "12/28" } ?: "12/28"

                val initBalStr = dialogBinding.editInitialBalance.text?.toString()?.replace(',', '.')?.trim().orEmpty()
                val initialBalance = try { BigDecimal(initBalStr) } catch (_: Exception) { BigDecimal.ZERO }

                val initialDate = dialogBinding.editInitialBalanceDate.text?.toString().orEmpty()

                val currBalStr = dialogBinding.editCurrentBalance.text?.toString()?.replace(',', '.')?.trim().orEmpty()
                val currentBalance = try { BigDecimal(currBalStr) } catch (_: Exception) { initialBalance }

                val type = if (dialogBinding.radioWallet.isChecked) "WALLET" else "CARD"
                val currency = when (dialogBinding.radioGroupCurrency.checkedRadioButtonId) {
                    R.id.radio_byn -> "BYN"
                    R.id.radio_usd -> "USD"
                    R.id.radio_eur -> "EUR"
                    else -> "RUB"
                }
                val isMasked = dialogBinding.switchMaskNumber.isChecked
                val isHidden = dialogBinding.switchHideBalance.isChecked

                if (accountToEdit != null) {
                    val updatedCard = accountToEdit.copy(
                        name = name,
                        bankName = bankName,
                        number = number,
                        expiryDate = expiry,
                        type = type,
                        color = selectedColor,
                        currency = currency,
                        isNumberMasked = isMasked,
                        isBalanceHidden = isHidden
                    )
                    viewModel.updateAccountAndAdjustBalance(
                        account = updatedCard,
                        newInitialBalance = initialBalance,
                        newInitialBalanceDate = initialDate,
                        newCurrentBalance = currentBalance
                    )
                } else {
                    viewModel.addAccount(
                        name = name,
                        bankName = bankName,
                        number = number,
                        expiryDate = expiry,
                        initialBalance = initialBalance,
                        initialBalanceDate = initialDate,
                        currentBalance = currentBalance,
                        type = type,
                        color = selectedColor,
                        currency = currency,
                        isNumberMasked = isMasked,
                        isBalanceHidden = isHidden
                    )
                }
            }
            .setNegativeButton(R.string.dialog_cancel, null)
            .show()
    }

    private fun showCatalogWhatDialog() {
        val dialogBinding = DialogCatalogWhatBinding.inflate(layoutInflater)
        var selectedItem: CatalogWhatEntity? = null

        val catalogAdapter = CatalogWhatAdapter { item ->
            selectedItem = item
        }
        dialogBinding.recyclerCatalogWhat.adapter = catalogAdapter

        viewModel.whatCatalog.observe(this) { list ->
            catalogAdapter.submitList(list)
            if (selectedItem == null && list.isNotEmpty()) {
                selectedItem = list.first()
            }
        }

        dialogBinding.buttonAddWhat.setOnClickListener {
            val name = dialogBinding.editNewWhatName.text?.toString().orEmpty()
            if (name.isNotBlank()) {
                viewModel.addWhatItem(name)
                dialogBinding.editNewWhatName.setText("")
            } else {
                Toast.makeText(this, "Введите наименование товара", Toast.LENGTH_SHORT).show()
            }
        }

        dialogBinding.buttonDeleteWhat.setOnClickListener {
            val itemToDelete = selectedItem ?: catalogAdapter.getSelectedItem()
            if (itemToDelete != null) {
                viewModel.deleteWhatItem(itemToDelete)
                selectedItem = null
            } else {
                Toast.makeText(this, "Выберите элемент для удаления", Toast.LENGTH_SHORT).show()
            }
        }

        MaterialAlertDialogBuilder(this)
            .setView(dialogBinding.root)
            .setPositiveButton(R.string.dialog_save, null)
            .show()
    }

    private fun showCatalogWhereDialog() {
        val dialogBinding = DialogCatalogWhereBinding.inflate(layoutInflater)
        var selectedItem: CatalogWhereEntity? = null

        val catalogAdapter = CatalogWhereAdapter { item ->
            selectedItem = item
        }
        dialogBinding.recyclerCatalogWhere.adapter = catalogAdapter

        viewModel.whereCatalog.observe(this) { list ->
            catalogAdapter.submitList(list)
            if (selectedItem == null && list.isNotEmpty()) {
                selectedItem = list.first()
            }
        }

        dialogBinding.buttonAddWhere.setOnClickListener {
            val name = dialogBinding.editNewWhereName.text?.toString().orEmpty()
            val type = dialogBinding.editNewWhereType.text?.toString().orEmpty()
            if (name.isNotBlank()) {
                viewModel.addWhereItem(name, type)
                dialogBinding.editNewWhereName.setText("")
                dialogBinding.editNewWhereType.setText("")
            } else {
                Toast.makeText(this, "Введите наименование места", Toast.LENGTH_SHORT).show()
            }
        }

        dialogBinding.buttonDeleteWhere.setOnClickListener {
            val itemToDelete = selectedItem ?: catalogAdapter.getSelectedItem()
            if (itemToDelete != null) {
                viewModel.deleteWhereItem(itemToDelete)
                selectedItem = null
            } else {
                Toast.makeText(this, "Выберите элемент для удаления", Toast.LENGTH_SHORT).show()
            }
        }

        MaterialAlertDialogBuilder(this)
            .setView(dialogBinding.root)
            .setPositiveButton(R.string.dialog_save, null)
            .show()
    }

    private fun showSettingsDialog() {
        val dialogBinding = DialogSettingsBinding.inflate(layoutInflater)
        dialogBinding.switchShowAllTransactions.isChecked = viewModel.isAllTransactionsShown.value ?: true

        dialogBinding.switchShowAllTransactions.setOnCheckedChangeListener { _, isChecked ->
            viewModel.setAllTransactionsShown(isChecked)
        }

        MaterialAlertDialogBuilder(this)
            .setView(dialogBinding.root)
            .setPositiveButton(R.string.dialog_save, null)
            .show()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_main, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_settings -> {
                val toolbarView = findViewById<View>(R.id.action_settings) ?: binding.toolbar
                val popup = PopupMenu(this, toolbarView)
                popup.menuInflater.inflate(R.menu.menu_settings, popup.menu)
                popup.setOnMenuItemClickListener { menuItem ->
                    when (menuItem.itemId) {
                        R.id.action_catalog_what -> {
                            showCatalogWhatDialog()
                            true
                        }
                        R.id.action_catalog_where -> {
                            showCatalogWhereDialog()
                            true
                        }
                        R.id.action_settings_item -> {
                            showSettingsDialog()
                            true
                        }
                        else -> false
                    }
                }
                popup.show()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private class MainPagerAdapter(activity: FragmentActivity) : FragmentStateAdapter(activity) {
        override fun getItemCount(): Int = 3

        override fun createFragment(position: Int): Fragment {
            return when (position) {
                0 -> MeansFragment()
                1 -> ExpensesFragment()
                2 -> HistoryFragment()
                else -> throw IllegalArgumentException("Invalid position: $position")
            }
        }
    }
}

fun showDatePicker(context: Context, editText: EditText) {
    val calendar = Calendar.getInstance()
    DatePickerDialog(
        context,
        { _, year, month, dayOfMonth ->
            val dateStr = String.format(Locale.getDefault(), "%02d.%02d.%04d", dayOfMonth, month + 1, year)
            editText.setText(dateStr)
        },
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH),
        calendar.get(Calendar.DAY_OF_MONTH)
    ).show()
}

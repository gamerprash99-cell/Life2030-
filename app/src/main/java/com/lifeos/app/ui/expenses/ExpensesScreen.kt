package com.lifeos.app.ui.expenses

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lifeos.app.core.di.LambdaViewModelFactory
import com.lifeos.app.core.di.LocalServiceLocator
import com.lifeos.app.core.util.CurrencyFormatter
import com.lifeos.app.core.util.DateTimeUtils
import com.lifeos.app.core.util.SettingsStore
import com.lifeos.app.data.db.entities.ExpenseEntity
import com.lifeos.app.data.repository.ExpenseRepository
import com.lifeos.app.domain.model.BudgetProgress
import com.lifeos.app.domain.model.ExpenseCategories
import com.lifeos.app.domain.model.isAutomaticallyCaptured
import com.lifeos.app.ui.components.GlassChip
import com.lifeos.app.ui.components.GroupedCard
import com.lifeos.app.ui.components.GroupedInsetDivider
import com.lifeos.app.ui.components.GroupedSectionHeader
import com.lifeos.app.ui.components.LifeOSEmptyState
import com.lifeos.app.ui.components.LifeOSEyebrow
import com.lifeos.app.ui.components.LifeOSPrimaryButton
import com.lifeos.app.ui.components.LifeOSSecondaryButton
import com.lifeos.app.ui.components.LifeOSSurface
import com.lifeos.app.ui.components.LifeOSTopBar
import com.lifeos.app.ui.theme.LifeOSMonoFamily
import com.lifeos.app.ui.theme.LifeOSRadius
import com.lifeos.app.ui.theme.LifeOSSpacing
import com.lifeos.app.ui.theme.LocalLifeOSSemanticColors
import androidx.compose.material3.Surface
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class ExpensesViewModel(
    private val expenseRepository: ExpenseRepository,
    private val settingsStore: SettingsStore
) : ViewModel() {
    private val monthStart = DateTimeUtils.startOfMonthEpochDay()
    private val monthEnd = DateTimeUtils.endOfMonthEpochDay()

    val expensesThisMonth: StateFlow<List<ExpenseEntity>> = expenseRepository.observeInRange(monthStart, monthEnd)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val totalThisMonth: StateFlow<Double> = expenseRepository.observeTotalInRange(monthStart, monthEnd)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val monthlyBudget: StateFlow<Double?> = settingsStore.monthlyBudget
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun setMonthlyBudget(amount: Double?) {
        viewModelScope.launch { settingsStore.setMonthlyBudget(amount) }
    }

    fun addExpense(amount: Double, category: String, merchant: String?) {
        if (amount <= 0.0) return
        viewModelScope.launch {
            val now = DateTimeUtils.today()
            val minutes = java.time.LocalTime.now().let { it.hour * 60 + it.minute }
            expenseRepository.addExpense(
                amount = amount, category = category, dateEpochDay = now.toEpochDay(),
                timeMinutes = minutes, merchant = merchant
            )
        }
    }
}

@Composable
fun ExpensesScreen(onBack: (() -> Unit)? = null) {
    val locator = LocalServiceLocator.current
    val viewModel: ExpensesViewModel = viewModel(
        factory = LambdaViewModelFactory { ExpensesViewModel(locator.expenseRepository, locator.settingsStore) }
    )

    val expenses by viewModel.expensesThisMonth.collectAsState()
    val total by viewModel.totalThisMonth.collectAsState()
    val budget by viewModel.monthlyBudget.collectAsState()
    var showAddSheet by remember { mutableStateOf(false) }
    var showBudgetSheet by remember { mutableStateOf(false) }

    val today = remember { LocalDate.now() }
    val monthLabel = remember(today) { today.format(DateTimeFormatter.ofPattern("MMMM yyyy")) }
    val dailyAverage = if (expenses.isEmpty()) 0.0 else total / today.dayOfMonth.coerceAtLeast(1)
    val progress = BudgetProgress.forMonth(budget = budget, spent = total)

    val categoryTotals = remember(expenses) {
        expenses
            .groupBy { it.category }
            .map { (cat, list) -> cat to list.sumOf { it.amount } }
            .sortedByDescending { it.second }
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            if (onBack != null) {
                LifeOSTopBar(
                    title = "Expenses",
                    subtitle = monthLabel,
                    onBack = onBack,
                    actions = {
                        Surface(
                            onClick = { showAddSheet = true },
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("expenses_add_fab")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "Add expense", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                                Text("Add", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimary)
                            }
                        }
                    }
                )
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxWidth(),
            contentPadding = PaddingValues(
                start = LifeOSSpacing.screenPadding,
                end = LifeOSSpacing.screenPadding,
                top = if (onBack != null) 8.dp else 12.dp,
                bottom = 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (onBack == null) {
                item(key = "header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Expenses",
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = monthLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            onClick = { showAddSheet = true },
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("expenses_add_fab")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    Icons.Filled.Add,
                                    contentDescription = "Add expense",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    "Add",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                    }
                }
            }

            item(key = "hero") {
                if (progress == null) {
                    FirstBudgetCard(
                        spent = total,
                        count = expenses.size,
                        onSetBudget = { showBudgetSheet = true }
                    )
                } else {
                    BudgetCard(
                        progress = progress,
                        dailyAverage = dailyAverage,
                        onEdit = { showBudgetSheet = true }
                    )
                }
            }

            if (categoryTotals.isNotEmpty()) {
                item(key = "categories") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        GroupedSectionHeader("By Category")
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(categoryTotals, key = { it.first }) { (category, amount) ->
                                LifeOSSurface(
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(ExpenseCategories.emojiFor(category), style = MaterialTheme.typography.titleMedium)
                                        Column {
                                            Text(
                                                category,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                CurrencyFormatter.format(amount),
                                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = LifeOSMonoFamily),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "ledger-section") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GroupedSectionHeader(
                        title = "Recent Transactions",
                        count = if (expenses.isNotEmpty()) "${expenses.size}" else null
                    )
                    if (expenses.isEmpty()) {
                        GroupedCard {
                            Box(modifier = Modifier.padding(16.dp)) {
                                LifeOSEmptyState(
                                    icon = Icons.Filled.Payments,
                                    title = "No expenses logged",
                                    body = "Tap Add to record coffee, groceries, or a monthly bill.",
                                    actionLabel = "Log first expense",
                                    onAction = { showAddSheet = true }
                                )
                            }
                        }
                    } else {
                        GroupedCard {
                            expenses.forEachIndexed { index, expense ->
                                ExpenseGroupedRow(expense)
                                if (index < expenses.lastIndex) {
                                    GroupedInsetDivider(startIndent = 68.dp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBudgetSheet) {
        SetBudgetSheet(
            current = budget,
            onDismiss = { showBudgetSheet = false },
            onSave = { amount ->
                viewModel.setMonthlyBudget(amount)
                showBudgetSheet = false
            }
        )
    }

    if (showAddSheet) {
        AddExpenseSheet(
            onDismiss = { showAddSheet = false },
            onSave = { amount, category, merchant ->
                viewModel.addExpense(amount, category, merchant)
                showAddSheet = false
            }
        )
    }
}

@Composable
private fun ExpenseGroupedRow(expense: ExpenseEntity) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                ExpenseCategories.emojiFor(expense.category),
                style = MaterialTheme.typography.titleMedium
            )
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                expense.merchant ?: expense.category,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    expense.category,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "· ${DateTimeUtils.formatMinutes(expense.timeMinutes)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = LifeOSMonoFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (expense.isAutomaticallyCaptured()) {
                AutoDetectedLabel()
            }
        }
        Text(
            CurrencyFormatter.format(expense.amount),
            style = MaterialTheme.typography.titleMedium.copy(fontFamily = LifeOSMonoFamily),
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun FirstBudgetCard(spent: Double, count: Int, onSetBudget: () -> Unit) {
    GroupedCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Monthly Spend",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    onClick = onSetBudget,
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    modifier = Modifier.testTag("expenses_set_budget_button")
                ) {
                    Text(
                        "Set budget",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
            Text(
                CurrencyFormatter.format(spent),
                style = MaterialTheme.typography.displaySmall.copy(
                    fontFamily = LifeOSMonoFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                if (count == 0) "Set a monthly budget to see remaining headroom automatically."
                else "$count transaction${if (count == 1) "" else "s"} logged · add a monthly cap to track remaining balance.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun BudgetCard(progress: BudgetProgress, dailyAverage: Double, onEdit: () -> Unit) {
    val over = progress.isOverBudget
    val percent = BudgetProgress.percentOfBudget(progress) ?: 0
    val animatedFraction by animateFloatAsState(progress.fraction.coerceIn(0f, 1f), tween(550), label = "budgetBar")
    val status = if (over) {
        "${CurrencyFormatter.format(progress.overage)} over budget"
    } else {
        "${CurrencyFormatter.format(progress.remaining)} left"
    }
    val accentColor = if (over) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary

    GroupedCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (over) "Over Monthly Budget" else "Monthly Budget",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = accentColor
                )
                Surface(
                    onClick = onEdit,
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.testTag("expenses_edit_budget_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Filled.Edit,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            "Edit",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    CurrencyFormatter.format(progress.spent),
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontFamily = LifeOSMonoFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    "$percent%",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = LifeOSMonoFamily,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = accentColor
                )
            }

            Box(
                Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(LifeOSRadius.pill))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .semantics { contentDescription = "$percent% of monthly budget used, $status" }
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(animatedFraction)
                        .height(8.dp)
                        .clip(RoundedCornerShape(LifeOSRadius.pill))
                        .background(accentColor)
                )
            }

            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ExpenseHeroStat("Daily avg", CurrencyFormatter.format(dailyAverage))
                ExpenseHeroStat("Budget", CurrencyFormatter.format(progress.budget))
                ExpenseHeroStat(
                    label = if (over) "Over" else "Remaining",
                    value = if (over) CurrencyFormatter.format(progress.overage) else CurrencyFormatter.format(progress.remaining)
                )
            }
        }
    }
}

@Composable
private fun ExpenseHeroStat(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            value,
            style = MaterialTheme.typography.titleSmall.copy(fontFamily = LifeOSMonoFamily),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun AutoDetectedLabel() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.semantics { contentDescription = "Automatically detected" }
    ) {
        Icon(
            Icons.Filled.AutoAwesome,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(13.dp)
        )
        Text(
            "Automatically detected",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun SetBudgetSheet(current: Double?, onDismiss: () -> Unit, onSave: (Double?) -> Unit) {
    var amountText by remember { mutableStateOf(current?.let { "%.0f".format(it) } ?: "") }
    val parsed = amountText.toDoubleOrNull()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Monthly budget", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Applies to the current calendar month. LifeOS calculates your remaining headroom locally.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("budget_amount_input"),
                label = { Text("Amount (INR)") },
                leadingIcon = { Text("₹", style = MaterialTheme.typography.titleMedium) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(LifeOSRadius.medium)
            )
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LifeOSSecondaryButton(
                    text = "Cancel",
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                )
                LifeOSPrimaryButton(
                    text = "Save budget",
                    onClick = { onSave(parsed) },
                    enabled = parsed != null && parsed > 0,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("budget_save_button")
                )
            }
            if (current != null) {
                TextButton(
                    onClick = { onSave(null) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                ) {
                    Text("Remove budget", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun AddExpenseSheet(
    onDismiss: () -> Unit,
    onSave: (Double, String, String?) -> Unit
) {
    var amountText by remember { mutableStateOf("") }
    var merchant by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(ExpenseCategories.ALL.first().name) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Log expense", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Record a purchase into this month's ledger.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("expense_amount_input"),
                label = { Text("Amount (INR)") },
                leadingIcon = { Text("₹", style = MaterialTheme.typography.titleMedium) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(LifeOSRadius.medium)
            )
            OutlinedTextField(
                value = merchant,
                onValueChange = { merchant = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("expense_merchant_input"),
                label = { Text("Merchant or note (optional)") },
                singleLine = true,
                shape = RoundedCornerShape(LifeOSRadius.medium)
            )

            LifeOSEyebrow("Category")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ExpenseCategories.ALL) { cat ->
                    val isSelected = selectedCategory == cat.name
                    GlassChip(
                        selected = isSelected,
                        modifier = Modifier.clickable { selectedCategory = cat.name }
                    ) {
                        Text(
                            "${cat.emoji}  ${cat.name}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LifeOSSecondaryButton(
                    text = "Cancel",
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                )
                LifeOSPrimaryButton(
                    text = "Save expense",
                    onClick = {
                        val amount = amountText.toDoubleOrNull() ?: 0.0
                        if (amount > 0) onSave(amount, selectedCategory, merchant.ifBlank { null })
                    },
                    enabled = amountText.toDoubleOrNull()?.let { it > 0 } == true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("expense_save_button")
                )
            }
        }
    }
}

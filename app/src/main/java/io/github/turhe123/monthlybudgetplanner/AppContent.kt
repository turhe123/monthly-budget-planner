package io.github.turhe123.monthlybudgetplanner

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import java.time.YearMonth
import java.time.format.TextStyle

private fun money(c: Long) = BudgetLogic.format(c)

@Composable
fun AppContent(modifier: Modifier = Modifier, vm: BudgetViewModel = viewModel()) {
    val screen = vm.screen
    BackHandler(enabled = screen != "main") { vm.screen = "main" }
    Box(modifier.fillMaxSize()) {
        when {
            screen == "income" -> IncomeScreen(vm)
            screen.startsWith("spend:") -> SpendScreen(vm, screen.removePrefix("spend:"))
            else -> MainScreen(vm)
        }
    }
}

@Composable
private fun MainScreen(vm: BudgetViewModel) {
    val m = vm.month
    val t = BudgetLogic.totals(m)
    var showAdd by rememberSaveable { mutableStateOf(false) }
    var toDelete by rememberSaveable { mutableStateOf<String?>(null) }
    val ym = YearMonth.parse(vm.monthKey)
    val monthName = ym.month.getDisplayName(TextStyle.FULL, androidx.compose.ui.platform.LocalConfiguration.current.locales[0]) + " " + ym.year

    Column(Modifier.fillMaxSize()) {
    LazyColumn(
        Modifier.weight(1f),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp, 8.dp, 16.dp, 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Text("Budget", style = MaterialTheme.typography.titleLarge)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { vm.shift(-1) }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Previous month")
                }
                Text(monthName, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                IconButton(onClick = { vm.shift(1) }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Next month")
                }
            }
        }
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        Modifier.fillMaxWidth().height(48.dp).clickable { vm.screen = "income" },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Income", Modifier.weight(1f))
                        Text(money(t.income), style = MaterialTheme.typography.titleMedium)
                    }
                    Text("Tap Income to change it.", style = MaterialTheme.typography.bodySmall)
                    SummaryRow("Planned", money(t.planned))
                    SummaryRow("Spent", money(t.spent))
                    SummaryRow("Left to spend", money(t.left))
                    if (t.planned > t.income) {
                        Text("Planned is more than income", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
        if (m.cats.isEmpty()) {
            item {
                Text("Plan how much to spend in each area this month and see what is left.")
                Spacer(Modifier.height(8.dp))
                Text("No categories yet. Set your income, then tap Add Category.")
            }
        }
        items(m.cats, key = { it.name }) { c ->
            val spent = BudgetLogic.spentIn(m, c.name)
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(start = 16.dp, top = 8.dp, bottom = 12.dp, end = 4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(c.name, style = MaterialTheme.typography.titleMedium)
                            Text("${money(spent)} of ${money(c.limit)}")
                        }
                        IconButton(onClick = { vm.screen = "spend:${c.name}" }) {
                            Icon(Icons.Default.Add, contentDescription = "Add spend ${c.name}")
                        }
                        IconButton(onClick = { toDelete = c.name }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete category ${c.name}")
                        }
                    }
                    val over = spent > c.limit
                    LinearProgressIndicator(
                        progress = { if (c.limit <= 0) (if (over) 1f else 0f) else (spent.toFloat() / c.limit).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().padding(end = 12.dp),
                        color = if (over) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    )
                    if (over) {
                        Text("Over by ${money(spent - c.limit)}", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
    Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.End) {
        Button(onClick = { showAdd = true }) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(Modifier.size(8.dp))
            Text("Add Category")
        }
    }
    }
    if (showAdd) AddCategoryDialog(vm) { showAdd = false }
    toDelete?.let { name ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("Delete $name?") },
            text = { Text("This also removes its spending entries for this month.") },
            confirmButton = {
                TextButton(onClick = { vm.change { b, k -> BudgetLogic.deleteCategory(b, k, name) }; toDelete = null }) {
                    Text("Delete")
                }
            },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(label, Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun AddCategoryDialog(vm: BudgetViewModel, onClose: () -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var limit by rememberSaveable { mutableStateOf("") }
    var nameErr by rememberSaveable { mutableStateOf<String?>(null) }
    var limitErr by rememberSaveable { mutableStateOf<String?>(null) }
    Dialog(onDismissRequest = onClose) {
        Card {
            Column(
                Modifier.padding(16.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("New category", style = MaterialTheme.typography.titleLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        val err = BudgetLogic.nameError(vm.budget, vm.monthKey, name)
                        val lim = BudgetLogic.parseAmount(limit)
                        nameErr = err
                        limitErr = if (lim == null) "Enter a valid amount" else null
                        if (err == null && lim != null) {
                            vm.change { b, k -> BudgetLogic.addCategory(b, k, name, lim) }
                            onClose()
                        }
                    }) { Text("Save") }
                    OutlinedButton(onClick = onClose) { Text("Cancel") }
                }
                OutlinedTextField(
                    name, { name = it; nameErr = null }, Modifier.fillMaxWidth(),
                    label = { Text("Category name") }, singleLine = true, isError = nameErr != null,
                    supportingText = { Text(nameErr ?: "For example Food or Rent.") },
                )
                OutlinedTextField(
                    limit, { limit = it; limitErr = null }, Modifier.fillMaxWidth(),
                    label = { Text("Monthly limit") }, singleLine = true, isError = limitErr != null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    supportingText = { Text(limitErr ?: "The most you plan to spend here each month.") },
                )
            }
        }
    }
}

@Composable
private fun IncomeScreen(vm: BudgetViewModel) {
    var text by rememberSaveable { mutableStateOf(if (vm.month.income > 0) money(vm.month.income) else "") }
    var err by rememberSaveable { mutableStateOf<String?>(null) }
    Column(
        Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Set Income", style = MaterialTheme.typography.titleLarge)
        OutlinedTextField(
            text, { text = it; err = null }, Modifier.fillMaxWidth(),
            label = { Text("Monthly income") }, singleLine = true, isError = err != null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            supportingText = { Text(err ?: "What you expect to earn this month. Later months start with the same income.") },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                val c = BudgetLogic.parseAmount(text, allowZero = true)
                if (c == null) err = "Enter a valid amount" else {
                    vm.change { b, k -> BudgetLogic.setIncome(b, k, c) }
                    vm.screen = "main"
                }
            }) { Text("Save") }
            OutlinedButton(onClick = { vm.screen = "main" }) { Text("Cancel") }
        }
    }
}

@Composable
private fun SpendScreen(vm: BudgetViewModel, category: String) {
    var amount by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var err by rememberSaveable { mutableStateOf<String?>(null) }
    val entries = vm.month.spends.filter { it.category == category }
    LazyColumn(
        Modifier.fillMaxSize().imePadding(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Text("Add Spend", style = MaterialTheme.typography.titleLarge)
            Text("Category: $category")
        }
        item {
            OutlinedTextField(
                amount, { amount = it; err = null }, Modifier.fillMaxWidth(),
                label = { Text("Amount") }, singleLine = true, isError = err != null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                supportingText = { Text(err ?: "How much you spent.") },
            )
        }
        item {
            OutlinedTextField(
                note, { note = it }, Modifier.fillMaxWidth(),
                label = { Text("Note") }, singleLine = true,
                supportingText = { Text("Optional, for example Groceries.") },
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    val c = BudgetLogic.parseAmount(amount)
                    if (c == null) err = "Enter a valid amount" else {
                        vm.change { b, k -> BudgetLogic.addSpend(b, k, category, c, note) }
                        vm.screen = "main"
                    }
                }) { Text("Save") }
                OutlinedButton(onClick = { vm.screen = "main" }) { Text("Cancel") }
            }
        }
        item { Text("Spending this month", style = MaterialTheme.typography.titleMedium) }
        if (entries.isEmpty()) item { Text("Nothing spent here yet.") }
        items(entries, key = { it.id }) { e ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(money(e.cents), style = MaterialTheme.typography.titleMedium)
                    if (e.note.isNotEmpty()) Text(e.note)
                }
                TextButton(
                    onClick = { vm.change { b, k -> BudgetLogic.deleteSpend(b, k, e.id) } },
                    modifier = Modifier.semantics { contentDescription = "Delete ${money(e.cents)}" },
                ) { Text("Delete") }
            }
        }
    }
}

package com.example.feature.finance

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.DateFormatter
import com.example.core.FcfaFormatter
import com.example.core.InputValidator
import com.example.data.local.ExpenseCategoryEntity
import com.example.domain.model.ExpenseStatus
import com.example.domain.model.SessionContext
import com.example.domain.security.PermissionGuard
import com.example.ui.components.CategoryBreakdownBar
import com.example.ui.components.InlineMessageBanner
import com.example.ui.components.JappaleCard
import com.example.ui.components.JappaleEmptyState
import com.example.ui.components.JappaleOutlinedButton
import com.example.ui.components.JappalePrimaryButton
import com.example.ui.components.JappaleScreenHeader
import com.example.ui.components.JappaleStatTile
import com.example.ui.components.JappaleTextField
import com.example.ui.components.MonthlyFinanceChart
import com.example.ui.components.StatusPill
import com.example.ui.theme.AccentGold
import com.example.ui.theme.BackgroundLight
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.ErrorRedSoft
import com.example.ui.theme.NavyDark
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PrimaryBlueLight
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenSoft
import com.example.ui.theme.SurfaceMuted
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

enum class MovementFilter { ALL, INCOME, EXPENSE }

@Composable
fun FinanceScreen(
    session: SessionContext,
    uiState: FinanceUiState,
    currency: String,
    onAddExpense: (String, String, String, String, Long, Long, String?, () -> Unit) -> Unit,
    onAddCategory: (String, String, () -> Unit) -> Unit,
    onCancelExpense: (String) -> Unit,
    onSaveJustification: (android.net.Uri) -> String?,
    onClearMessage: () -> Unit
) {
    val canManage = PermissionGuard.canManageExpenses(session.role)
    var filter by remember { mutableStateOf(MovementFilter.ALL) }
    var showExpenseDialog by remember { mutableStateOf(false) }
    var showCategoryDialog by remember { mutableStateOf(false) }

    val filteredMovements = remember(uiState.movements, filter) {
        when (filter) {
            MovementFilter.ALL -> uiState.movements
            MovementFilter.INCOME -> uiState.movements.filter { it.isIncome }
            MovementFilter.EXPENSE -> uiState.movements.filter { !it.isIncome }
        }
    }

    val categoryBreakdown = remember(uiState.categories, uiState.expenses) {
        uiState.categories.mapNotNull { cat ->
            val sum = uiState.expenses
                .filter { it.categoryId == cat.id && it.status == ExpenseStatus.APPROVED.key }
                .sumOf { it.amountXof }
            if (sum <= 0L) null else {
                val color = runCatching { Color(android.graphics.Color.parseColor(cat.colorHex)) }
                    .getOrDefault(PrimaryBlue)
                Triple(cat.name, sum, color)
            }
        }
    }

    Scaffold(
        containerColor = BackgroundLight,
        floatingActionButton = {
            if (canManage) {
                FloatingActionButton(
                    onClick = { onClearMessage(); showExpenseDialog = true },
                    containerColor = AccentGold,
                    contentColor = NavyDark,
                    modifier = Modifier.testTag("add_expense_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Ajouter une dépense")
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                JappaleScreenHeader(
                    title = stringResource(R.string.nav_finance),
                    subtitle = "Solde : ${FcfaFormatter.format(uiState.balanceXof, currency)}",
                    modifier = Modifier.padding(horizontal = 0.dp)
                )
            }

            uiState.message?.let {
                item { InlineMessageBanner(it, isError = uiState.isError) }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    JappaleStatTile(
                        label = "Recettes confirmées",
                        value = FcfaFormatter.formatCompact(uiState.totalIncomeXof),
                        caption = currency,
                        icon = Icons.Default.ArrowDownward,
                        tint = SuccessGreen,
                        softBg = SuccessGreenSoft,
                        modifier = Modifier.weight(1f)
                    )
                    JappaleStatTile(
                        label = "Dépenses validées",
                        value = FcfaFormatter.formatCompact(uiState.totalExpensesXof),
                        caption = currency,
                        icon = Icons.Default.ArrowUpward,
                        tint = ErrorRed,
                        softBg = ErrorRedSoft,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                JappaleCard {
                    Column {
                        Text("Évolution mensuelle", style = MaterialTheme.typography.titleMedium, color = NavyDark)
                        Spacer(modifier = Modifier.height(10.dp))
                        MonthlyFinanceChart(points = uiState.monthlySeries, showExpenses = true)
                    }
                }
            }

            if (categoryBreakdown.isNotEmpty()) {
                item {
                    JappaleCard {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Dépenses par catégorie", style = MaterialTheme.typography.titleMedium, color = NavyDark)
                                if (canManage) {
                                    TextButton(onClick = { showCategoryDialog = true }) {
                                        Text("+ Catégorie", color = PrimaryBlue)
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            CategoryBreakdownBar(categoryBreakdown)
                        }
                    }
                }
            } else if (canManage) {
                item {
                    JappaleOutlinedButton(
                        text = "Gérer / Ajouter une catégorie de dépense",
                        onClick = { showCategoryDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        MovementFilter.ALL to "Tous",
                        MovementFilter.INCOME to "Recettes",
                        MovementFilter.EXPENSE to "Dépenses"
                    ).forEach { (f, label) ->
                        FilterChip(
                            selected = filter == f,
                            onClick = { filter = f },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PrimaryBlueLight, selectedLabelColor = NavyDark)
                        )
                    }
                }
            }

            if (filteredMovements.isEmpty()) {
                item {
                    JappaleCard {
                        JappaleEmptyState(
                            icon = Icons.Default.Receipt,
                            title = stringResource(R.string.empty_expenses_title),
                            description = stringResource(R.string.empty_expenses_desc)
                        )
                    }
                }
            } else {
                items(filteredMovements, key = { it.id }) { m ->
                    JappaleCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(if (m.isIncome) SuccessGreenSoft else ErrorRedSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (m.isIncome) Icons.Default.ArrowDownward else Icons.Default.ArrowUpward,
                                    contentDescription = null,
                                    tint = if (m.isIncome) SuccessGreen else ErrorRed,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(m.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(m.subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                Text(DateFormatter.formatDate(m.date), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                if (m.cancelled) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    StatusPill("Annulée", SurfaceMuted, TextSecondary)
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${if (m.isIncome) "+" else "-"}${FcfaFormatter.format(m.amountXof, currency)}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                    color = when {
                                        m.cancelled -> TextMuted
                                        m.isIncome -> SuccessGreen
                                        else -> ErrorRed
                                    }
                                )
                                if (!m.isIncome && !m.cancelled && canManage) {
                                    IconButton(onClick = { onCancelExpense(m.id) }) {
                                        Icon(Icons.Default.Cancel, contentDescription = "Annuler la dépense", tint = TextMuted)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showExpenseDialog) {
        AddExpenseDialog(
            categories = uiState.categories,
            errorMessage = if (uiState.isError) uiState.message else null,
            onSaveJustification = onSaveJustification,
            onDismiss = { showExpenseDialog = false; onClearMessage() },
            onSave = { catId, title, desc, ben, amount, date, uri ->
                onAddExpense(catId, title, desc, ben, amount, date, uri) { showExpenseDialog = false }
            }
        )
    }

    if (showCategoryDialog) {
        AddCategoryDialog(
            onDismiss = { showCategoryDialog = false },
            onSave = { name, color ->
                onAddCategory(name, color) { showCategoryDialog = false }
            }
        )
    }
}

@Composable
private fun AddExpenseDialog(
    categories: List<ExpenseCategoryEntity>,
    errorMessage: String?,
    onSaveJustification: (android.net.Uri) -> String?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, Long, Long, String?) -> Unit
) {
    var selectedCategory by remember { mutableStateOf(categories.firstOrNull()) }
    var title by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var beneficiary by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var dateText by remember { mutableStateOf(DateFormatter.formatDate(System.currentTimeMillis())) }
    var justificationUri by remember { mutableStateOf<String?>(null) }
    var localError by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            justificationUri = onSaveJustification(uri)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nouvelle dépense", style = MaterialTheme.typography.headlineSmall, color = NavyDark) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                (localError ?: errorMessage)?.let { InlineMessageBanner(it, isError = true) }
                Text("Catégorie", style = MaterialTheme.typography.labelMedium, color = NavyDark)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(categories) { c ->
                        FilterChip(
                            selected = selectedCategory?.id == c.id,
                            onClick = { selectedCategory = c },
                            label = { Text(c.name) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PrimaryBlueLight, selectedLabelColor = NavyDark)
                        )
                    }
                }
                JappaleTextField(title, { title = it }, "Libellé de la dépense")
                JappaleTextField(amountText, { amountText = it }, "Montant (FCFA)", keyboardType = KeyboardType.Number)
                JappaleTextField(beneficiary, { beneficiary = it }, "Bénéficiaire (facultatif)")
                JappaleTextField(dateText, { dateText = it }, "Date (jj/mm/aaaa)")
                JappaleTextField(description, { description = it }, "Description", singleLine = false)
                JappaleOutlinedButton(
                    text = if (justificationUri != null) "Justificatif joint ✓" else "Joindre un justificatif",
                    icon = Icons.Default.AttachFile,
                    onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            JappalePrimaryButton(
                text = "Enregistrer",
                onClick = {
                    val cat = selectedCategory
                    val amount = InputValidator.parseAmountXof(amountText)
                    val date = DateFormatter.parseDate(dateText)
                    when {
                        cat == null -> localError = "Choisissez une catégorie."
                        amount == null -> localError = "Montant invalide."
                        date == null -> localError = "Date invalide."
                        else -> {
                            localError = null
                            onSave(cat.id, title, description, beneficiary, amount, date, justificationUri)
                        }
                    }
                }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel), color = TextSecondary) }
        }
    )
}

@Composable
private fun AddCategoryDialog(
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var colorHex by remember { mutableStateOf("#164E78") }
    val colors = listOf("#102A43", "#164E78", "#16A36A", "#E5B93F", "#D97706", "#DC3545")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nouvelle catégorie", style = MaterialTheme.typography.headlineSmall, color = NavyDark) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                JappaleTextField(name, { name = it }, "Nom de la catégorie")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(colors) { hex ->
                        FilterChip(
                            selected = colorHex == hex,
                            onClick = { colorHex = hex },
                            label = {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(Color(android.graphics.Color.parseColor(hex)))
                                )
                            }
                        )
                    }
                }
            }
        },
        confirmButton = {
            JappalePrimaryButton(text = "Ajouter", onClick = { onSave(name, colorHex) })
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel), color = TextSecondary) }
        }
    )
}

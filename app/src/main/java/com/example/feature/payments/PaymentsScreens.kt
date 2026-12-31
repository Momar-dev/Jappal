package com.example.feature.payments

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.DateFormatter
import com.example.core.FcfaFormatter
import com.example.core.InputValidator
import com.example.data.local.AssociationMemberEntity
import com.example.data.local.ContributionEntity
import com.example.domain.model.PaymentDetail
import com.example.domain.model.PaymentMethod
import com.example.domain.model.PaymentStatus
import com.example.domain.model.SessionContext
import com.example.domain.security.PermissionGuard
import com.example.ui.components.InlineMessageBanner
import com.example.ui.components.JappaleCard
import com.example.ui.components.JappaleEmptyState
import com.example.ui.components.JappaleOutlinedButton
import com.example.ui.components.JappalePrimaryButton
import com.example.ui.components.JappaleScreenHeader
import com.example.ui.components.JappaleSearchField
import com.example.ui.components.JappaleTextField
import com.example.ui.components.MethodBadgeLabel
import com.example.ui.components.PaymentStatusPill
import com.example.ui.components.StatusPill
import com.example.ui.theme.AccentGold
import com.example.ui.theme.BackgroundLight
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.NavyDark
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PrimaryBlueLight
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SurfaceMuted
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberSoft

@Composable
fun PaymentsListScreen(
    session: SessionContext,
    uiState: PaymentsUiState,
    currency: String,
    onRecordPayments: (String, List<Pair<String, Long>>, Long, PaymentMethod, String, String, () -> Unit) -> Unit,
    onVerifyPayment: (String) -> Unit,
    onCancelPayment: (String, String, () -> Unit) -> Unit,
    onUpdateDetails: (String, String, String, () -> Unit) -> Unit,
    onSharePdf: (PaymentDetail, Boolean) -> Unit,
    onPrintPdf: (PaymentDetail) -> Unit,
    onClearMessage: () -> Unit
) {
    val canRecord = PermissionGuard.canRecordPayments(session.role)
    var query by remember { mutableStateOf("") }
    var methodFilter by remember { mutableStateOf<PaymentMethod?>(null) }
    var statusFilter by remember { mutableStateOf<PaymentStatus?>(null) }
    var showRecordDialog by remember { mutableStateOf(false) }
    var selectedPayment by remember { mutableStateOf<PaymentDetail?>(null) }

    val filtered = remember(uiState.payments, query, methodFilter, statusFilter) {
        uiState.payments.filter { p ->
            val q = query.isBlank() ||
                p.memberName.contains(query, ignoreCase = true) ||
                p.contributionName.contains(query, ignoreCase = true) ||
                p.transactionReference.contains(query, ignoreCase = true) ||
                (p.receiptNumber?.contains(query, ignoreCase = true) == true)
            val m = methodFilter == null || p.method == methodFilter
            val s = statusFilter == null || p.status == statusFilter
            q && m && s
        }
    }

    Scaffold(
        containerColor = BackgroundLight,
        floatingActionButton = {
            if (canRecord) {
                FloatingActionButton(
                    onClick = { onClearMessage(); showRecordDialog = true },
                    containerColor = AccentGold,
                    contentColor = NavyDark,
                    modifier = Modifier.testTag("record_payment_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Enregistrer un paiement")
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            JappaleScreenHeader(
                title = stringResource(R.string.nav_payments),
                subtitle = "${filtered.size} transaction(s)"
            )

            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                uiState.message?.let { InlineMessageBanner(it, isError = uiState.isError) }
                JappaleSearchField(
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = "Membre, cotisation, référence ou reçu…"
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(
                            selected = statusFilter == null,
                            onClick = { statusFilter = null },
                            label = { Text("Tous statuts") },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PrimaryBlueLight, selectedLabelColor = NavyDark)
                        )
                    }
                    items(PaymentStatus.entries) { st ->
                        val label = when (st) {
                            PaymentStatus.CONFIRMED -> "Confirmés"
                            PaymentStatus.PENDING_VERIFICATION -> "À vérifier"
                            PaymentStatus.CANCELLED -> "Annulés"
                        }
                        FilterChip(
                            selected = statusFilter == st,
                            onClick = { statusFilter = if (statusFilter == st) null else st },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PrimaryBlueLight, selectedLabelColor = NavyDark)
                        )
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(PaymentMethod.entries) { method ->
                        FilterChip(
                            selected = methodFilter == method,
                            onClick = { methodFilter = if (methodFilter == method) null else method },
                            label = { Text(MethodBadgeLabel(method)) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PrimaryBlueLight, selectedLabelColor = NavyDark)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (filtered.isEmpty()) {
                JappaleEmptyState(
                    icon = Icons.Default.Payments,
                    title = stringResource(R.string.empty_payments_title),
                    description = stringResource(R.string.empty_payments_desc),
                    actionLabel = if (canRecord && uiState.members.isNotEmpty() && uiState.contributions.isNotEmpty()) "Enregistrer un paiement" else null,
                    onAction = if (canRecord && uiState.members.isNotEmpty() && uiState.contributions.isNotEmpty()) ({ showRecordDialog = true }) else null
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { p ->
                        JappaleCard(onClick = { selectedPayment = p }) {
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(p.memberName, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            "${p.contributionName} • ${MethodBadgeLabel(p.method)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        FcfaFormatter.format(p.amountXof, currency),
                                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                        color = NavyDark
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        PaymentStatusPill(p.status)
                                        if (!p.receiptNumber.isNullOrBlank()) {
                                            StatusPill(p.receiptNumber, SurfaceMuted, NavyDark)
                                        }
                                    }
                                    Text(DateFormatter.formatDate(p.paymentDate), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRecordDialog) {
        RecordPaymentDialog(
            members = uiState.members,
            contributions = uiState.contributions,
            currency = currency,
            errorMessage = if (uiState.isError) uiState.message else null,
            onDismiss = { showRecordDialog = false; onClearMessage() },
            onSave = { mId, items, date, method, ref, desc ->
                onRecordPayments(mId, items, date, method, ref, desc) {
                    showRecordDialog = false
                }
            }
        )
    }

    selectedPayment?.let { payment ->
        PaymentReceiptDetailDialog(
            session = session,
            payment = uiState.payments.firstOrNull { it.id == payment.id } ?: payment,
            currency = currency,
            onDismiss = { selectedPayment = null },
            onVerify = { onVerifyPayment(payment.id) },
            onShareWhatsApp = { onSharePdf(payment, true) },
            onShareGeneric = { onSharePdf(payment, false) },
            onPrint = { onPrintPdf(payment) },
            onCancel = { reason ->
                onCancelPayment(payment.id, reason) { selectedPayment = null }
            },
            onEdit = { ref, desc ->
                onUpdateDetails(payment.id, ref, desc) { selectedPayment = null }
            }
        )
    }
}

@Composable
private fun RecordPaymentDialog(
    members: List<AssociationMemberEntity>,
    contributions: List<ContributionEntity>,
    currency: String,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSave: (String, List<Pair<String, Long>>, Long, PaymentMethod, String, String) -> Unit
) {
    var selectedMember by remember { mutableStateOf(members.firstOrNull()) }
    var memberMenuExpanded by remember { mutableStateOf(false) }
    var method by remember { mutableStateOf(PaymentMethod.CASH) }
    var reference by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var dateText by remember { mutableStateOf(DateFormatter.formatDate(System.currentTimeMillis())) }
    val checkedContribs = remember { mutableStateMapOf<String, String>() }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Enregistrer un paiement", style = MaterialTheme.typography.headlineSmall, color = NavyDark) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                (localError ?: errorMessage)?.let { InlineMessageBanner(it, isError = true) }

                if (members.isEmpty() || contributions.isEmpty()) {
                    Text(
                        "Ajoutez d'abord au moins un membre actif et une cotisation active.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ErrorRed
                    )
                    return@Column
                }

                Text("Membre", style = MaterialTheme.typography.labelMedium, color = NavyDark)
                Column {
                    JappaleOutlinedButton(
                        text = selectedMember?.let { "${it.fullName} (${it.memberNumber})" } ?: "Choisir un membre",
                        onClick = { memberMenuExpanded = true },
                        modifier = Modifier.fillMaxWidth()
                    )
                    DropdownMenu(
                        expanded = memberMenuExpanded,
                        onDismissRequest = { memberMenuExpanded = false }
                    ) {
                        members.forEach { m ->
                            DropdownMenuItem(
                                text = { Text("${m.fullName} (${m.memberNumber})") },
                                onClick = { selectedMember = m; memberMenuExpanded = false }
                            )
                        }
                    }
                }

                Text("Cotisation(s) et montant (partiel ou intégral)", style = MaterialTheme.typography.labelMedium, color = NavyDark)
                contributions.forEach { c ->
                    val isChecked = checkedContribs.containsKey(c.id)
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (isChecked) checkedContribs.remove(c.id)
                                    else checkedContribs[c.id] = c.amountXof.toString()
                                },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = { checked ->
                                    if (checked) checkedContribs[c.id] = c.amountXof.toString()
                                    else checkedContribs.remove(c.id)
                                }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(c.name, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                Text("Attendu : ${FcfaFormatter.format(c.amountXof, currency)}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            }
                        }
                        if (isChecked) {
                            JappaleTextField(
                                value = checkedContribs[c.id] ?: "",
                                onValueChange = { checkedContribs[c.id] = it },
                                label = "Montant versé ($currency)",
                                keyboardType = KeyboardType.Number,
                                modifier = Modifier.padding(start = 16.dp, bottom = 6.dp)
                            )
                        }
                    }
                }

                Text("Mode de paiement", style = MaterialTheme.typography.labelMedium, color = NavyDark)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(PaymentMethod.entries) { m ->
                        FilterChip(
                            selected = method == m,
                            onClick = { method = m },
                            label = { Text(MethodBadgeLabel(m)) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PrimaryBlueLight, selectedLabelColor = NavyDark)
                        )
                    }
                }

                if (method.requiresManualVerification) {
                    InlineMessageBanner(stringResource(R.string.mobile_payment_warning), isError = false)
                }

                JappaleTextField(
                    value = reference,
                    onValueChange = { reference = it },
                    label = if (method.requiresManualVerification) "Référence transaction *" else "Référence (facultatif)",
                    placeholder = "Ex. WV-2026-0091"
                )
                JappaleTextField(dateText, { dateText = it }, "Date (jj/mm/aaaa)")
                JappaleTextField(description, { description = it }, "Note (facultatif)", singleLine = false)
            }
        },
        confirmButton = {
            JappalePrimaryButton(
                text = "Enregistrer",
                enabled = members.isNotEmpty() && contributions.isNotEmpty(),
                onClick = {
                    val member = selectedMember ?: return@JappalePrimaryButton
                    val date = DateFormatter.parseDate(dateText)
                    val parsedItems = checkedContribs.entries.mapNotNull { (cId, amountStr) ->
                        InputValidator.parseAmountXof(amountStr)?.let { cId to it }
                    }
                    when {
                        date == null -> localError = "Date invalide (jj/mm/aaaa)."
                        parsedItems.isEmpty() -> localError = "Cochez au moins une cotisation avec un montant valide."
                        method.requiresManualVerification && reference.trim().length < 4 -> {
                            localError = "Saisissez la référence de transaction mobile."
                        }
                        else -> {
                            localError = null
                            onSave(member.id, parsedItems, date, method, reference, description)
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
private fun PaymentReceiptDetailDialog(
    session: SessionContext,
    payment: PaymentDetail,
    currency: String,
    onDismiss: () -> Unit,
    onVerify: () -> Unit,
    onShareWhatsApp: () -> Unit,
    onShareGeneric: () -> Unit,
    onPrint: () -> Unit,
    onCancel: (String) -> Unit,
    onEdit: (String, String) -> Unit
) {
    val canManage = PermissionGuard.canVerifyPayments(session.role)
    var showCancelInput by remember { mutableStateOf(false) }
    var cancelReason by remember { mutableStateOf("") }
    var showEditInput by remember { mutableStateOf(false) }
    var editRef by remember { mutableStateOf(payment.transactionReference) }
    var editDesc by remember { mutableStateOf(payment.description) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Détail du paiement", style = MaterialTheme.typography.headlineSmall, color = NavyDark)
                PaymentStatusPill(payment.status)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    FcfaFormatter.format(payment.amountXof, currency),
                    style = MaterialTheme.typography.headlineLarge.copy(fontFeatureSettings = "tnum"),
                    color = NavyDark
                )
                ReceiptMeta("Reçu", payment.receiptNumber ?: "Émis après confirmation")
                ReceiptMeta("Membre", "${payment.memberName} (${payment.memberNumber})")
                ReceiptMeta("Cotisation", payment.contributionName)
                ReceiptMeta("Mode", MethodBadgeLabel(payment.method))
                ReceiptMeta("Date", DateFormatter.formatDateTime(payment.paymentDate))
                ReceiptMeta("Référence", payment.transactionReference.ifBlank { "—" })
                ReceiptMeta("Enregistré par", payment.recordedByName)
                ReceiptMeta("Validé par", payment.verifiedByName ?: "En attente")
                if (payment.description.isNotBlank()) ReceiptMeta("Note", payment.description)
                if (payment.cancellationReason.isNotBlank()) {
                    InlineMessageBanner("Annulé : ${payment.cancellationReason}", isError = true)
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                if (canManage && payment.status == PaymentStatus.PENDING_VERIFICATION) {
                    JappalePrimaryButton(
                        text = stringResource(R.string.action_verify),
                        icon = Icons.Default.Verified,
                        containerColor = SuccessGreen,
                        onClick = onVerify,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    JappaleOutlinedButton(
                        text = "WhatsApp",
                        icon = Icons.Default.Share,
                        onClick = onShareWhatsApp,
                        modifier = Modifier.weight(1f)
                    )
                    JappaleOutlinedButton(
                        text = "PDF / Imprimer",
                        icon = Icons.Default.Print,
                        onClick = onPrint,
                        modifier = Modifier.weight(1f)
                    )
                }
                JappaleOutlinedButton(
                    text = "Partager le reçu PDF",
                    icon = Icons.Default.CheckCircle,
                    onClick = onShareGeneric,
                    modifier = Modifier.fillMaxWidth()
                )

                if (canManage && payment.status != PaymentStatus.CANCELLED) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { showEditInput = !showEditInput; showCancelInput = false }) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Modifier")
                        }
                        TextButton(onClick = { showCancelInput = !showCancelInput; showEditInput = false }) {
                            Icon(Icons.Default.Cancel, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Annuler", color = ErrorRed)
                        }
                    }
                }

                if (showEditInput) {
                    JappaleTextField(editRef, { editRef = it }, "Référence")
                    JappaleTextField(editDesc, { editDesc = it }, "Description", singleLine = false)
                    JappalePrimaryButton(
                        text = "Sauvegarder la modification",
                        onClick = { onEdit(editRef, editDesc) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (showCancelInput) {
                    JappaleTextField(cancelReason, { cancelReason = it }, "Motif d'annulation *", singleLine = false)
                    JappalePrimaryButton(
                        text = "Confirmer l'annulation",
                        containerColor = ErrorRed,
                        onClick = { onCancel(cancelReason) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Fermer", color = NavyDark) }
        }
    )
}

@Composable
private fun ReceiptMeta(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Spacer(modifier = Modifier.width(12.dp))
        Text(value, style = MaterialTheme.typography.bodySmall, color = NavyDark, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

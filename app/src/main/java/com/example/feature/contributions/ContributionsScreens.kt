package com.example.feature.contributions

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddCard
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.DateFormatter
import com.example.core.FcfaFormatter
import com.example.core.InputValidator
import com.example.data.local.AssociationMemberEntity
import com.example.domain.model.ContributionStatus
import com.example.domain.model.Periodicity
import com.example.domain.model.SessionContext
import com.example.domain.security.PermissionGuard
import com.example.ui.components.AssignmentStatePill
import com.example.ui.components.InlineMessageBanner
import com.example.ui.components.JappaleCard
import com.example.ui.components.JappaleEmptyState
import com.example.ui.components.JappaleOutlinedButton
import com.example.ui.components.JappalePrimaryButton
import com.example.ui.components.JappaleScreenHeader
import com.example.ui.components.JappaleTextField
import com.example.ui.components.StatusPill
import com.example.ui.theme.AccentGold
import com.example.ui.theme.BackgroundLight
import com.example.ui.theme.NavyDark
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PrimaryBlueLight
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenSoft
import com.example.ui.theme.SurfaceMuted
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ContributionsListScreen(
    session: SessionContext,
    uiState: ContributionsUiState,
    currency: String,
    onOpenDetail: (String) -> Unit,
    onCreate: (String, String, Long, Periodicity, Long, Long, Boolean, List<String>, () -> Unit) -> Unit,
    onClearMessage: () -> Unit
) {
    val canManage = PermissionGuard.canManageContributions(session.role)
    var showActiveOnly by remember { mutableStateOf(true) }
    var showDialog by remember { mutableStateOf(false) }

    val list = remember(uiState.items, showActiveOnly) {
        if (showActiveOnly) {
            uiState.items.filter { it.contribution.status == ContributionStatus.ACTIVE.key }
        } else {
            uiState.items
        }
    }

    Scaffold(
        containerColor = BackgroundLight,
        floatingActionButton = {
            if (canManage) {
                FloatingActionButton(
                    onClick = { onClearMessage(); showDialog = true },
                    containerColor = AccentGold,
                    contentColor = NavyDark,
                    modifier = Modifier.testTag("add_contribution_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Créer une cotisation")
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
                title = stringResource(R.string.nav_contributions),
                subtitle = "${uiState.items.size} cotisation(s)"
            )

            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                uiState.message?.let { InlineMessageBanner(it, isError = uiState.isError) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = showActiveOnly,
                        onClick = { showActiveOnly = true },
                        label = { Text("Actives") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PrimaryBlueLight, selectedLabelColor = NavyDark)
                    )
                    FilterChip(
                        selected = !showActiveOnly,
                        onClick = { showActiveOnly = false },
                        label = { Text("Toutes") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PrimaryBlueLight, selectedLabelColor = NavyDark)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (list.isEmpty()) {
                JappaleEmptyState(
                    icon = Icons.Default.AddCard,
                    title = stringResource(R.string.empty_contributions_title),
                    description = stringResource(R.string.empty_contributions_desc),
                    actionLabel = if (canManage && uiState.activeMembers.isNotEmpty()) "Créer une cotisation" else null,
                    onAction = if (canManage && uiState.activeMembers.isNotEmpty()) ({ showDialog = true }) else null
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(list, key = { it.contribution.id }) { summary ->
                        val c = summary.contribution
                        val progress = if (summary.expectedXof > 0L) {
                            (summary.collectedXof.toFloat() / summary.expectedXof.toFloat()).coerceIn(0f, 1f)
                        } else 0f
                        JappaleCard(onClick = { onOpenDetail(c.id) }) {
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(c.name, style = MaterialTheme.typography.titleLarge, color = NavyDark)
                                        Text(
                                            text = "${periodicityLabel(Periodicity.fromKey(c.periodicity))} • Échéance : ${DateFormatter.formatDate(c.dueDate)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary
                                        )
                                    }
                                    if (c.status == ContributionStatus.ACTIVE.key) {
                                        StatusPill("Active", SuccessGreenSoft, SuccessGreen)
                                    } else {
                                        StatusPill("Clôturée", SurfaceMuted, TextSecondary)
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = FcfaFormatter.format(c.amountXof, currency),
                                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                        color = PrimaryBlue
                                    )
                                    Text(
                                        text = "${summary.paidCount}/${summary.assignedCount} à jour (${(progress * 100).toInt()}%)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextSecondary
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(7.dp),
                                    color = SuccessGreen,
                                    trackColor = SurfaceMuted
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        CreateContributionDialog(
            activeMembers = uiState.activeMembers,
            errorMessage = if (uiState.isError) uiState.message else null,
            onDismiss = { showDialog = false; onClearMessage() },
            onSave = { name, desc, amount, period, start, due, targetAll, selectedIds ->
                onCreate(name, desc, amount, period, start, due, targetAll, selectedIds) {
                    showDialog = false
                }
            }
        )
    }
}

@Composable
fun ContributionDetailScreen(
    session: SessionContext,
    detail: ContributionDetailUiState,
    currency: String,
    onBack: () -> Unit,
    onUpdateStatus: (String, String, String, Long, ContributionStatus) -> Unit
) {
    val contrib = detail.contribution
    val canManage = PermissionGuard.canManageContributions(session.role)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight)
    ) {
        JappaleScreenHeader(
            title = contrib?.name ?: "Cotisation",
            subtitle = contrib?.let { periodicityLabel(Periodicity.fromKey(it.periodicity)) },
            onBack = onBack
        )

        if (contrib == null) {
            JappaleEmptyState(
                icon = Icons.Default.AddCard,
                title = "Cotisation introuvable",
                description = "Cette cotisation n'est plus disponible."
            )
            return@Column
        }

        val expected = detail.memberStatuses.sumOf { it.expectedAmountXof }
        val collected = detail.memberStatuses.sumOf { it.confirmedPaidXof }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                JappaleCard {
                    Column {
                        Text(
                            FcfaFormatter.format(contrib.amountXof, currency),
                            style = MaterialTheme.typography.headlineLarge.copy(fontFeatureSettings = "tnum"),
                            color = NavyDark
                        )
                        if (contrib.description.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(contrib.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Du ${DateFormatter.formatDate(contrib.startDate)} au ${DateFormatter.formatDate(contrib.dueDate)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            "Collecté : ${FcfaFormatter.format(collected, currency)} / ${FcfaFormatter.format(expected, currency)}",
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            color = SuccessGreen
                        )
                        if (canManage) {
                            Spacer(modifier = Modifier.height(12.dp))
                            val nextStatus = if (contrib.status == ContributionStatus.ACTIVE.key) ContributionStatus.INACTIVE else ContributionStatus.ACTIVE
                            JappaleOutlinedButton(
                                text = if (nextStatus == ContributionStatus.INACTIVE) "Désactiver la cotisation" else "Réactiver la cotisation",
                                icon = if (nextStatus == ContributionStatus.INACTIVE) Icons.Default.Block else Icons.Default.CheckCircle,
                                onClick = {
                                    onUpdateStatus(contrib.id, contrib.name, contrib.description, contrib.dueDate, nextStatus)
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            item {
                Text("Suivi par membre (${detail.memberStatuses.size})", style = MaterialTheme.typography.titleLarge, color = NavyDark)
            }

            items(detail.memberStatuses, key = { it.assignmentId }) { item ->
                JappaleCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.memberName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(
                                "${item.memberNumber} • Confirmé : ${FcfaFormatter.format(item.confirmedPaidXof, currency)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            if (item.unpaidAmountXof > 0L) {
                                Text(
                                    "Reste : ${FcfaFormatter.format(item.unpaidAmountXof, currency)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PrimaryBlue
                                )
                            }
                        }
                        AssignmentStatePill(item.state)
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateContributionDialog(
    activeMembers: List<AssociationMemberEntity>,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSave: (String, String, Long, Periodicity, Long, Long, Boolean, List<String>) -> Unit
) {
    val today = remember { DateFormatter.startOfToday() }
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var periodicity by remember { mutableStateOf(Periodicity.MONTHLY) }
    var startDateText by remember { mutableStateOf(DateFormatter.formatDate(today)) }
    var dueDateText by remember { mutableStateOf(DateFormatter.formatDate(DateFormatter.addDays(today, 30))) }
    var targetAll by remember { mutableStateOf(true) }
    val selectedIds = remember { mutableStateListOf<String>() }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nouvelle cotisation", style = MaterialTheme.typography.headlineSmall, color = NavyDark) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                (localError ?: errorMessage)?.let { InlineMessageBanner(it, isError = true) }
                JappaleTextField(name, { name = it }, "Nom de la cotisation", placeholder = "Ex. Mensualité Janvier")
                JappaleTextField(amountText, { amountText = it }, "Montant (FCFA)", keyboardType = KeyboardType.Number)
                JappaleTextField(description, { description = it }, "Description (facultatif)", singleLine = false)

                Text("Périodicité", style = MaterialTheme.typography.labelMedium, color = NavyDark)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(Periodicity.entries) { p ->
                        FilterChip(
                            selected = periodicity == p,
                            onClick = { periodicity = p },
                            label = { Text(periodicityLabel(p)) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PrimaryBlueLight, selectedLabelColor = NavyDark)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    JappaleTextField(startDateText, { startDateText = it }, "Début (jj/mm/aaaa)", modifier = Modifier.weight(1f))
                    JappaleTextField(dueDateText, { dueDateText = it }, "Limite (jj/mm/aaaa)", modifier = Modifier.weight(1f))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Tous les membres actifs (${activeMembers.size})", style = MaterialTheme.typography.bodyMedium, color = NavyDark)
                    Switch(checked = targetAll, onCheckedChange = { targetAll = it })
                }

                if (!targetAll) {
                    activeMembers.forEach { m ->
                        val checked = m.id in selectedIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (checked) selectedIds.remove(m.id) else selectedIds.add(m.id)
                                },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(checked = checked, onCheckedChange = {
                                if (it) {
                                    if (m.id !in selectedIds) selectedIds.add(m.id)
                                } else selectedIds.remove(m.id)
                            })
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("${m.fullName} (${m.memberNumber})", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        },
        confirmButton = {
            JappalePrimaryButton(
                text = "Créer",
                onClick = {
                    val amount = InputValidator.parseAmountXof(amountText)
                    val start = DateFormatter.parseDate(startDateText)
                    val due = DateFormatter.parseDate(dueDateText)
                    when {
                        amount == null -> localError = "Montant FCFA invalide."
                        start == null || due == null -> localError = "Format de date requis : jj/mm/aaaa."
                        else -> {
                            localError = null
                            onSave(name, description, amount, periodicity, start, due, targetAll, selectedIds.toList())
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

fun periodicityLabel(p: Periodicity): String {
    return when (p) {
        Periodicity.WEEKLY -> "Hebdomadaire"
        Periodicity.MONTHLY -> "Mensuelle"
        Periodicity.QUARTERLY -> "Trimestrielle"
        Periodicity.SEMIANNUAL -> "Semestrielle"
        Periodicity.ANNUAL -> "Annuelle"
    }
}

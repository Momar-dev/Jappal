package com.example.feature.delays

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.DateFormatter
import com.example.core.FcfaFormatter
import com.example.domain.model.AssignmentPaymentState
import com.example.domain.model.MemberDelayItem
import com.example.domain.model.SessionContext
import com.example.domain.security.PermissionGuard
import com.example.ui.components.AssignmentStatePill
import com.example.ui.components.InlineMessageBanner
import com.example.ui.components.JappaleCard
import com.example.ui.components.JappaleEmptyState
import com.example.ui.components.JappaleOutlinedButton
import com.example.ui.components.JappaleScreenHeader
import com.example.ui.components.JappaleSearchField
import com.example.ui.theme.BackgroundLight
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.NavyDark
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PrimaryBlueLight
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber

enum class DelayFilter { OVERDUE, PARTIAL, PAID, ALL }

@Composable
fun DelaysScreen(
    session: SessionContext,
    uiState: DelaysUiState,
    currency: String,
    onBack: (() -> Unit)?,
    onSendReminder: (MemberDelayItem, Boolean) -> Unit
) {
    val canRemind = PermissionGuard.canSendReminders(session.role)
    var filter by remember { mutableStateOf(DelayFilter.OVERDUE) }
    var query by remember { mutableStateOf("") }
    var selectedContributionId by remember { mutableStateOf<String?>(null) }

    val filtered = remember(uiState.allItems, filter, query, selectedContributionId) {
        uiState.allItems.filter { item ->
            val matchFilter = when (filter) {
                DelayFilter.OVERDUE -> item.state == AssignmentPaymentState.OVERDUE
                DelayFilter.PARTIAL -> item.state == AssignmentPaymentState.PARTIAL
                DelayFilter.PAID -> item.state == AssignmentPaymentState.PAID
                DelayFilter.ALL -> true
            }
            val matchContrib = selectedContributionId == null || item.contributionId == selectedContributionId
            val matchQuery = query.isBlank() ||
                item.memberName.contains(query, ignoreCase = true) ||
                item.contributionName.contains(query, ignoreCase = true)
            matchFilter && matchContrib && matchQuery
        }
    }

    val overdueTotal = uiState.allItems
        .filter { it.state == AssignmentPaymentState.OVERDUE }
        .sumOf { it.unpaidAmountXof }
    val overdueCount = uiState.allItems.count { it.state == AssignmentPaymentState.OVERDUE }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight)
    ) {
        JappaleScreenHeader(
            title = stringResource(R.string.nav_delays),
            subtitle = "$overdueCount retard(s) • ${FcfaFormatter.format(overdueTotal, currency)} impayés",
            onBack = onBack
        )

        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            uiState.message?.let { InlineMessageBanner(it, isError = false) }
            JappaleSearchField(query = query, onQueryChange = { query = it }, placeholder = "Filtrer par membre ou cotisation…")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val tabs = listOf(
                    DelayFilter.OVERDUE to "Retards",
                    DelayFilter.PARTIAL to "Partiels",
                    DelayFilter.PAID to "À jour",
                    DelayFilter.ALL to "Tous"
                )
                items(tabs) { (key, label) ->
                    FilterChip(
                        selected = filter == key,
                        onClick = { filter = key },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PrimaryBlueLight, selectedLabelColor = NavyDark)
                    )
                }
            }
            if (uiState.contributions.size > 1) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(
                            selected = selectedContributionId == null,
                            onClick = { selectedContributionId = null },
                            label = { Text("Toutes cotisations") }
                        )
                    }
                    items(uiState.contributions) { c ->
                        FilterChip(
                            selected = selectedContributionId == c.id,
                            onClick = { selectedContributionId = if (selectedContributionId == c.id) null else c.id },
                            label = { Text(c.name) }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (filtered.isEmpty()) {
            JappaleEmptyState(
                icon = if (filter == DelayFilter.OVERDUE) Icons.Default.CheckCircle else Icons.Default.Warning,
                title = if (filter == DelayFilter.OVERDUE) stringResource(R.string.empty_delays_title) else "Aucun élément",
                description = if (filter == DelayFilter.OVERDUE) stringResource(R.string.empty_delays_desc) else "Essayez un autre filtre ou une autre recherche."
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.assignmentId }) { item ->
                    JappaleCard {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.memberName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text("${item.contributionName} • ${item.memberNumber}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                                AssignmentStatePill(item.state)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "Confirmé : ${FcfaFormatter.format(item.confirmedPaidXof, currency)} / ${FcfaFormatter.format(item.expectedAmountXof, currency)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                                if (item.unpaidAmountXof > 0L) {
                                    Text(
                                        "Reste : ${FcfaFormatter.format(item.unpaidAmountXof, currency)}",
                                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                        color = if (item.state == AssignmentPaymentState.OVERDUE) ErrorRed else PrimaryBlue
                                    )
                                }
                            }
                            if (item.pendingPaidXof > 0L) {
                                Text(
                                    "Paiement mobile en attente : ${FcfaFormatter.format(item.pendingPaidXof, currency)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WarningAmber
                                )
                            }
                            Text(
                                text = if (item.daysOverdue > 0L) {
                                    "Échéance dépassée depuis ${item.daysOverdue} jour(s) (${DateFormatter.formatDate(item.dueDate)})"
                                } else {
                                    "Échéance : ${DateFormatter.formatDate(item.dueDate)}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (item.daysOverdue > 0L) ErrorRed else TextMuted
                            )
                            if (canRemind && item.unpaidAmountXof > 0L) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    JappaleOutlinedButton(
                                        text = "WhatsApp",
                                        icon = Icons.Default.NotificationsActive,
                                        onClick = { onSendReminder(item, true) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    JappaleOutlinedButton(
                                        text = "SMS",
                                        icon = Icons.Default.Sms,
                                        onClick = { onSendReminder(item, false) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

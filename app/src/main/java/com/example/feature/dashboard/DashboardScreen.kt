package com.example.feature.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddCard
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.DateFormatter
import com.example.core.FcfaFormatter
import com.example.domain.model.AssignmentPaymentState
import com.example.domain.model.SessionContext
import com.example.domain.model.UserRole
import com.example.ui.components.AssignmentStatePill
import com.example.ui.components.JappaleCard
import com.example.ui.components.JappaleEmptyState
import com.example.ui.components.JappaleHeroBalanceCard
import com.example.ui.components.JappaleSectionHeader
import com.example.ui.components.JappaleStatTile
import com.example.ui.components.MethodBadgeLabel
import com.example.ui.components.MonthlyFinanceChart
import com.example.ui.components.PaymentStatusPill
import com.example.ui.components.RoleBadge
import com.example.ui.components.SyncStatusBanner
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentGoldDark
import com.example.ui.theme.AccentGoldSoft
import com.example.ui.theme.BackgroundLight
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.ErrorRedSoft
import com.example.ui.theme.NavyDark
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PrimaryBlueLight
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenSoft
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberSoft

@Composable
fun DashboardScreen(
    session: SessionContext,
    uiState: DashboardUiState,
    currency: String,
    onOpenNotifications: () -> Unit,
    onOpenMembers: () -> Unit,
    onOpenContributions: () -> Unit,
    onOpenPayments: () -> Unit,
    onOpenDelays: () -> Unit,
    onOpenFinance: () -> Unit,
    onOpenReports: () -> Unit
) {
    val isMember = session.role == UserRole.MEMBER
    val metrics = uiState.metrics

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = session.associationName,
                        style = MaterialTheme.typography.headlineMedium,
                        color = NavyDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RoleBadge(session.role)
                        Text(
                            text = "Code : ${session.associationCode}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
                IconButton(
                    onClick = onOpenNotifications,
                    modifier = Modifier.testTag("dashboard_notifications_button")
                ) {
                    BadgedBox(
                        badge = {
                            if (uiState.unreadNotifications > 0) {
                                Badge(containerColor = ErrorRed) {
                                    Text(uiState.unreadNotifications.coerceAtMost(99).toString())
                                }
                            }
                        }
                    ) {
                        Icon(Icons.Default.Notifications, contentDescription = "Alertes", tint = NavyDark)
                    }
                }
            }
        }

        item {
            SyncStatusBanner(
                isOnline = uiState.isOnline,
                pendingSyncCount = uiState.pendingSyncCount
            )
        }

        if (isMember) {
            item {
                val expected = uiState.memberDueItems.sumOf { it.expectedAmountXof }
                val paid = uiState.memberDueItems.sumOf { it.confirmedPaidXof }
                val remaining = uiState.memberDueItems.sumOf { it.unpaidAmountXof }
                val rate = if (expected > 0L) (paid.toFloat() / expected.toFloat()) * 100f else 100f
                JappaleHeroBalanceCard(
                    title = "Reste à régler",
                    value = FcfaFormatter.format(remaining, currency),
                    subtitle = "Déjà confirmé : ${FcfaFormatter.format(paid, currency)}",
                    recoveryPercent = rate,
                    trailingBadge = session.fullName
                )
            }

            item {
                JappaleSectionHeader(title = "Mes échéances")
            }

            if (uiState.memberDueItems.isEmpty()) {
                item {
                    JappaleCard {
                        JappaleEmptyState(
                            icon = Icons.Default.CalendarMonth,
                            title = "Aucune échéance assignée",
                            description = "Vos cotisations et leur état de règlement apparaîtront ici."
                        )
                    }
                }
            } else {
                items(uiState.memberDueItems) { item ->
                    JappaleCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.contributionName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Échéance : ${DateFormatter.formatDate(item.dueDate)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                                if (item.pendingPaidXof > 0L) {
                                    Text(
                                        text = "En attente de vérification : ${FcfaFormatter.format(item.pendingPaidXof, currency)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = WarningAmber
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = FcfaFormatter.format(item.unpaidAmountXof, currency),
                                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                    color = if (item.state == AssignmentPaymentState.OVERDUE) ErrorRed else NavyDark
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                AssignmentStatePill(item.state)
                            }
                        }
                    }
                }
            }
        } else {
            item {
                JappaleHeroBalanceCard(
                    title = stringResource(R.string.dashboard_balance),
                    value = FcfaFormatter.format(metrics.availableBalanceXof, currency),
                    subtitle = "Encaissé : ${FcfaFormatter.format(metrics.totalCollectedXof, currency)}  •  Dépenses : ${FcfaFormatter.format(metrics.totalExpensesXof, currency)}",
                    recoveryPercent = metrics.recoveryRatePercent,
                    trailingBadge = "${metrics.activeMembers}/${metrics.totalMembers} actifs"
                )
            }

            if (metrics.pendingVerificationCount > 0) {
                item {
                    JappaleCard(
                        onClick = onOpenPayments,
                        containerColor = WarningAmberSoft,
                        borderColor = WarningAmber.copy(alpha = 0.4f)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = WarningAmber)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${metrics.pendingVerificationCount} paiement(s) mobile à vérifier",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = NavyDark
                                )
                                Text(
                                    text = "Montant en attente : ${FcfaFormatter.format(metrics.totalPendingVerificationXof, currency)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            Text(
                                text = "Vérifier",
                                style = MaterialTheme.typography.labelLarge,
                                color = WarningAmber
                            )
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        JappaleStatTile(
                            label = stringResource(R.string.dashboard_expected),
                            value = FcfaFormatter.formatCompact(metrics.totalExpectedXof),
                            caption = currency,
                            icon = Icons.Default.ReceiptLong,
                            tint = PrimaryBlue,
                            softBg = PrimaryBlueLight,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenContributions
                        )
                        JappaleStatTile(
                            label = stringResource(R.string.dashboard_collected),
                            value = FcfaFormatter.formatCompact(metrics.totalCollectedXof),
                            caption = "${metrics.recoveryRatePercent.toInt()}% atteint",
                            icon = Icons.Default.TrendingUp,
                            tint = SuccessGreen,
                            softBg = SuccessGreenSoft,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenPayments
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        JappaleStatTile(
                            label = stringResource(R.string.dashboard_remaining),
                            value = FcfaFormatter.formatCompact(metrics.totalRemainingXof),
                            caption = currency,
                            icon = Icons.Default.AccountBalanceWallet,
                            tint = AccentGoldDark,
                            softBg = AccentGoldSoft,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenDelays
                        )
                        JappaleStatTile(
                            label = stringResource(R.string.dashboard_overdue_count),
                            value = metrics.overdueCount.toString(),
                            caption = if (metrics.overdueCount > 0) "À relancer" else "Tout est à jour",
                            icon = Icons.Default.Warning,
                            tint = if (metrics.overdueCount > 0) ErrorRed else SuccessGreen,
                            softBg = if (metrics.overdueCount > 0) ErrorRedSoft else SuccessGreenSoft,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenDelays
                        )
                    }
                }
            }

            item {
                JappaleSectionHeader(title = stringResource(R.string.dashboard_quick_actions))
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (session.role == UserRole.ADMIN) {
                        item {
                            QuickActionChip("Membre", Icons.Default.PersonAdd, PrimaryBlue, PrimaryBlueLight, onOpenMembers)
                        }
                        item {
                            QuickActionChip("Cotisation", Icons.Default.AddCard, AccentGoldDark, AccentGoldSoft, onOpenContributions)
                        }
                    }
                    item {
                        QuickActionChip("Paiement", Icons.Default.Payments, SuccessGreen, SuccessGreenSoft, onOpenPayments)
                    }
                    item {
                        QuickActionChip("Finances", Icons.Default.AccountBalanceWallet, NavyDark, SurfaceWhite, onOpenFinance)
                    }
                    item {
                        QuickActionChip("Rapports", Icons.Default.Assessment, PrimaryBlue, PrimaryBlueLight, onOpenReports)
                    }
                }
            }

            item {
                JappaleCard {
                    Column {
                        Text(
                            text = stringResource(R.string.dashboard_monthly_chart),
                            style = MaterialTheme.typography.titleMedium,
                            color = NavyDark
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        MonthlyFinanceChart(
                            points = metrics.monthlySeries,
                            showExpenses = true
                        )
                    }
                }
            }
        }

        item {
            JappaleSectionHeader(
                title = stringResource(R.string.dashboard_recent_payments),
                actionLabel = stringResource(R.string.action_view_all),
                onActionClick = onOpenPayments
            )
        }

        if (uiState.recentPayments.isEmpty()) {
            item {
                JappaleCard {
                    JappaleEmptyState(
                        icon = Icons.Default.Payments,
                        title = stringResource(R.string.empty_payments_title),
                        description = stringResource(R.string.empty_payments_desc)
                    )
                }
            }
        } else {
            items(uiState.recentPayments, key = { it.id }) { payment ->
                JappaleCard(onClick = onOpenPayments) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(PrimaryBlueLight),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Payments, contentDescription = null, tint = PrimaryBlue, modifier = Modifier.size(20.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(payment.memberName, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = "${payment.contributionName} • ${MethodBadgeLabel(payment.method)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = DateFormatter.formatDate(payment.paymentDate),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = FcfaFormatter.format(payment.amountXof, currency),
                                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                color = NavyDark
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            PaymentStatusPill(payment.status)
                        }
                    }
                }
            }
        }

        if (!isMember && uiState.upcomingDeadlines.isNotEmpty()) {
            item {
                JappaleSectionHeader(
                    title = stringResource(R.string.dashboard_upcoming_deadlines),
                    actionLabel = stringResource(R.string.action_view_all),
                    onActionClick = onOpenContributions
                )
            }
            items(uiState.upcomingDeadlines, key = { it.id }) { contrib ->
                JappaleCard(onClick = onOpenContributions) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(contrib.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(
                                text = "Échéance : ${DateFormatter.formatDate(contrib.dueDate)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Text(
                            text = FcfaFormatter.format(contrib.amountXof, currency),
                            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                            color = PrimaryBlue
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionChip(
    label: String,
    icon: ImageVector,
    tint: Color,
    bg: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = SurfaceWhite,
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(bg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = NavyDark)
        }
    }
}

package com.example.feature.reports

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.FcfaFormatter
import com.example.ui.components.InlineMessageBanner
import com.example.ui.components.JappaleCard
import com.example.ui.components.JappaleOutlinedButton
import com.example.ui.components.JappalePrimaryButton
import com.example.ui.components.JappaleScreenHeader
import com.example.ui.theme.BackgroundLight
import com.example.ui.theme.NavyDark
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.TextSecondary

@Composable
fun ReportsScreen(
    uiState: ReportsSummaryState,
    currency: String,
    onBack: (() -> Unit)?,
    onExport: (ReportType, Boolean) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight)
    ) {
        JappaleScreenHeader(
            title = stringResource(R.string.nav_reports),
            subtitle = "Exports PDF et CSV calculés en temps réel",
            onBack = onBack
        )

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            uiState.feedback?.let {
                item { InlineMessageBanner(it, isError = false) }
            }

            item {
                JappaleCard {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Synthèse instantanée", style = MaterialTheme.typography.titleMedium, color = NavyDark)
                        SummaryRow("Membres enregistrés", uiState.membersCount.toString())
                        SummaryRow("Cotisations attendues", FcfaFormatter.format(uiState.expectedXof, currency))
                        SummaryRow("Recettes confirmées", FcfaFormatter.format(uiState.collectedXof, currency))
                        SummaryRow("Dépenses validées", FcfaFormatter.format(uiState.expensesXof, currency))
                        SummaryRow("Solde disponible", FcfaFormatter.format(uiState.balanceXof, currency))
                        SummaryRow("Retards détectés", uiState.overdueCount.toString())
                    }
                }
            }

            items(ReportType.entries) { type ->
                JappaleCard {
                    Column {
                        Text(type.label, style = MaterialTheme.typography.titleMedium, color = NavyDark)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            reportDescription(type),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            JappalePrimaryButton(
                                text = "PDF",
                                icon = Icons.Default.PictureAsPdf,
                                onClick = { onExport(type, true) },
                                modifier = Modifier.weight(1f)
                            )
                            JappaleOutlinedButton(
                                text = "CSV",
                                icon = Icons.Default.TableChart,
                                borderColor = PrimaryBlue,
                                contentColor = PrimaryBlue,
                                onClick = { onExport(type, false) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Text(value, style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"), color = NavyDark)
    }
}

private fun reportDescription(type: ReportType): String = when (type) {
    ReportType.GLOBAL -> "Vue complète : membres, cotisations, recettes, dépenses et solde."
    ReportType.CONTRIBUTIONS -> "Liste des cotisations actives et clôturées avec échéances."
    ReportType.PAYMENTS -> "Journal des paiements, modes et statuts de vérification."
    ReportType.DELAYS -> "Membres en retard avec montants impayés et jours écoulés."
    ReportType.EXPENSES -> "Dépenses approuvées classées par catégorie et date."
    ReportType.REVENUES -> "Comparatif mensuel des recettes, dépenses et flux net."
}

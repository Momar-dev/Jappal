package com.example.feature.reports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.DateFormatter
import com.example.core.FcfaFormatter
import com.example.data.local.AssociationEntity
import com.example.data.repository.AssociationDataRepository
import com.example.data.repository.AuthRepository
import com.example.data.service.CsvReportExporter
import com.example.data.service.PdfReceiptGenerator
import com.example.domain.calculator.FinanceCalculator
import com.example.domain.model.AssignmentPaymentState
import com.example.domain.model.ExpenseStatus
import com.example.domain.model.PaymentStatus
import com.example.domain.model.SessionContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ReportType(val label: String) {
    GLOBAL("Rapport global"),
    CONTRIBUTIONS("Cotisations"),
    PAYMENTS("Paiements"),
    DELAYS("Retards"),
    EXPENSES("Dépenses"),
    REVENUES("Recettes mensuelles")
}

data class ReportsSummaryState(
    val expectedXof: Long = 0L,
    val collectedXof: Long = 0L,
    val expensesXof: Long = 0L,
    val balanceXof: Long = 0L,
    val overdueCount: Int = 0,
    val membersCount: Int = 0,
    val feedback: String? = null
)

class ReportsViewModel(
    private val session: SessionContext,
    private val authRepository: AuthRepository,
    private val dataRepository: AssociationDataRepository,
    private val pdfGenerator: PdfReceiptGenerator,
    private val csvExporter: CsvReportExporter
) : ViewModel() {

    private val _feedback = MutableStateFlow<String?>(null)
    val feedback: StateFlow<String?> = _feedback.asStateFlow()

    val uiState: StateFlow<ReportsSummaryState> = combine(
        combine(
            dataRepository.observeMembers(session.associationId),
            dataRepository.observeContributions(session.associationId),
            dataRepository.observeAssignments(session.associationId)
        ) { m, c, a -> Triple(m, c, a) },
        combine(
            dataRepository.observeRawPayments(session.associationId),
            dataRepository.observeExpenses(session.associationId),
            _feedback
        ) { p, e, f -> Triple(p, e, f) }
    ) { (members, contribs, assignments), (payments, expenses, feedback) ->
        val metrics = FinanceCalculator.computeDashboardMetrics(members, assignments, payments, expenses, contributions = contribs)
        ReportsSummaryState(
            expectedXof = metrics.totalExpectedXof,
            collectedXof = metrics.totalCollectedXof,
            expensesXof = metrics.totalExpensesXof,
            balanceXof = metrics.availableBalanceXof,
            overdueCount = metrics.overdueCount,
            membersCount = members.size,
            feedback = feedback
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ReportsSummaryState())

    fun exportReport(type: ReportType, asPdf: Boolean) {
        viewModelScope.launch {
            runCatching {
                val association: AssociationEntity = authRepository.observeAssociation(session.associationId).first()
                    ?: throw IllegalStateException("Association introuvable.")
                val members = dataRepository.observeMembers(session.associationId).first()
                val contribs = dataRepository.observeContributions(session.associationId).first()
                val assignments = dataRepository.observeAssignments(session.associationId).first()
                val rawPayments = dataRepository.observeRawPayments(session.associationId).first()
                val detailedPayments = dataRepository.observePaymentDetails(session.associationId).first()
                val expenses = dataRepository.observeExpenses(session.associationId).first()
                val categories = dataRepository.observeExpenseCategories(session.associationId).first().associateBy { it.id }

                val metrics = FinanceCalculator.computeDashboardMetrics(members, assignments, rawPayments, expenses, contributions = contribs)
                val delays = FinanceCalculator.computeDelayItems(members, contribs, assignments, rawPayments)

                val (headers, rows, highlights) = when (type) {
                    ReportType.GLOBAL -> Triple(
                        listOf("Indicateur", "Valeur"),
                        listOf(
                            listOf("Membres totaux", members.size.toString()),
                            listOf("Membres actifs", metrics.activeMembers.toString()),
                            listOf("Cotisations attendues", FcfaFormatter.format(metrics.totalExpectedXof)),
                            listOf("Recettes confirmées", FcfaFormatter.format(metrics.totalCollectedXof)),
                            listOf("En attente vérification", FcfaFormatter.format(metrics.totalPendingVerificationXof)),
                            listOf("Dépenses validées", FcfaFormatter.format(metrics.totalExpensesXof)),
                            listOf("Solde disponible", FcfaFormatter.format(metrics.availableBalanceXof)),
                            listOf("Taux recouvrement", "${metrics.recoveryRatePercent.toInt()}%"),
                            listOf("Retards", metrics.overdueCount.toString())
                        ),
                        listOf(
                            "Solde disponible" to FcfaFormatter.format(metrics.availableBalanceXof),
                            "Taux de recouvrement" to "${metrics.recoveryRatePercent.toInt()}%"
                        )
                    )
                    ReportType.CONTRIBUTIONS -> Triple(
                        listOf("Cotisation", "Montant", "Échéance", "Statut"),
                        contribs.map {
                            listOf(it.name, FcfaFormatter.format(it.amountXof), DateFormatter.formatDate(it.dueDate), it.status)
                        },
                        listOf("Total attendu" to FcfaFormatter.format(metrics.totalExpectedXof))
                    )
                    ReportType.PAYMENTS -> Triple(
                        listOf("Membre", "Cotisation", "Montant", "Mode", "Statut"),
                        detailedPayments.map {
                            listOf(it.memberName, it.contributionName, FcfaFormatter.format(it.amountXof), it.method.key, it.status.key)
                        },
                        listOf("Encaissé confirmé" to FcfaFormatter.format(metrics.totalCollectedXof))
                    )
                    ReportType.DELAYS -> Triple(
                        listOf("Membre", "Cotisation", "Impayé", "Jours"),
                        delays.filter { it.state == AssignmentPaymentState.OVERDUE }.map {
                            listOf(it.memberName, it.contributionName, FcfaFormatter.format(it.unpaidAmountXof), it.daysOverdue.toString())
                        },
                        listOf("Nombre de retards" to metrics.overdueCount.toString())
                    )
                    ReportType.EXPENSES -> Triple(
                        listOf("Libellé", "Catégorie", "Montant", "Date"),
                        expenses.filter { it.status == ExpenseStatus.APPROVED.key }.map {
                            listOf(it.title, categories[it.categoryId]?.name ?: "-", FcfaFormatter.format(it.amountXof), DateFormatter.formatDate(it.expenseDate))
                        },
                        listOf("Total dépenses" to FcfaFormatter.format(metrics.totalExpensesXof))
                    )
                    ReportType.REVENUES -> Triple(
                        listOf("Mois", "Recettes", "Dépenses", "Net"),
                        metrics.monthlySeries.map {
                            listOf(
                                "${it.label} ${it.year}",
                                FcfaFormatter.format(it.revenueXof),
                                FcfaFormatter.format(it.expenseXof),
                                FcfaFormatter.format(it.revenueXof - it.expenseXof)
                            )
                        },
                        listOf("Total recettes" to FcfaFormatter.format(metrics.totalCollectedXof))
                    )
                }

                if (asPdf) {
                    val file = pdfGenerator.generateSummaryReport(
                        association = association,
                        reportTitle = type.label,
                        periodLabel = DateFormatter.formatMonthYear(System.currentTimeMillis()),
                        highlights = highlights,
                        headers = headers,
                        rows = rows
                    )
                    csvExporter.shareFile(file, "application/pdf", "${type.label} — ${association.name}")
                } else {
                    val file = csvExporter.exportCsv(type.name, headers, rows)
                    csvExporter.shareFile(file, "text/csv", "${type.label} (CSV) — ${association.name}")
                }
                _feedback.value = "${type.label} exporté (${if (asPdf) "PDF" else "CSV"})."
            }.onFailure {
                _feedback.value = it.message ?: "Export impossible."
            }
        }
    }
}

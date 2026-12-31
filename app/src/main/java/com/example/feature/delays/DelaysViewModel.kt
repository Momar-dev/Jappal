package com.example.feature.delays

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.DateFormatter
import com.example.core.FcfaFormatter
import com.example.data.local.ContributionEntity
import com.example.data.repository.AssociationDataRepository
import com.example.data.service.CsvReportExporter
import com.example.domain.calculator.FinanceCalculator
import com.example.domain.model.AssignmentPaymentState
import com.example.domain.model.MemberDelayItem
import com.example.domain.model.SessionContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DelaysUiState(
    val allItems: List<MemberDelayItem> = emptyList(),
    val contributions: List<ContributionEntity> = emptyList(),
    val message: String? = null
)

class DelaysViewModel(
    private val session: SessionContext,
    private val dataRepository: AssociationDataRepository,
    private val csvReportExporter: CsvReportExporter
) : ViewModel() {

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    val uiState: StateFlow<DelaysUiState> = combine(
        combine(
            dataRepository.observeMembers(session.associationId),
            dataRepository.observeContributions(session.associationId),
            dataRepository.observeAssignments(session.associationId)
        ) { m, c, a -> Triple(m, c, a) },
        dataRepository.observeRawPayments(session.associationId),
        _message
    ) { (members, contribs, assignments), payments, msg ->
        val delays = FinanceCalculator.computeDelayItems(members, contribs, assignments, payments)
        DelaysUiState(
            allItems = delays,
            contributions = contribs,
            message = msg
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DelaysUiState())

    fun sendReminder(item: MemberDelayItem, useWhatsApp: Boolean) {
        viewModelScope.launch {
            val text = "Bonjour ${item.memberName}, rappel de ${session.associationName} : " +
                "votre cotisation « ${item.contributionName} » présente un reste de " +
                "${FcfaFormatter.format(item.unpaidAmountXof)} (échéance du ${DateFormatter.formatDate(item.dueDate)}). " +
                "Merci pour votre engagement."
            dataRepository.logReminderSent(
                session = session,
                memberId = item.memberId,
                memberName = item.memberName,
                contributionName = item.contributionName,
                unpaidAmountXof = item.unpaidAmountXof
            )
            csvReportExporter.shareReminderText(item.memberPhone, text, useWhatsApp)
            _message.value = "Rappel enregistré pour ${item.memberName}."
        }
    }

    fun clearMessage() {
        _message.value = null
    }
}

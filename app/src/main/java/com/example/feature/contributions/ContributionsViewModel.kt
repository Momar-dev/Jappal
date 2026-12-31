package com.example.feature.contributions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AssociationMemberEntity
import com.example.data.local.ContributionEntity
import com.example.data.repository.AssociationDataRepository
import com.example.domain.calculator.FinanceCalculator
import com.example.domain.model.ContributionStatus
import com.example.domain.model.MemberDelayItem
import com.example.domain.model.Periodicity
import com.example.domain.model.RecordStatus
import com.example.domain.model.SessionContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ContributionSummary(
    val contribution: ContributionEntity,
    val assignedCount: Int,
    val paidCount: Int,
    val expectedXof: Long,
    val collectedXof: Long
)

data class ContributionsUiState(
    val items: List<ContributionSummary> = emptyList(),
    val activeMembers: List<AssociationMemberEntity> = emptyList(),
    val message: String? = null,
    val isError: Boolean = false
)

data class ContributionDetailUiState(
    val contribution: ContributionEntity? = null,
    val memberStatuses: List<MemberDelayItem> = emptyList()
)

class ContributionsViewModel(
    private val session: SessionContext,
    private val dataRepository: AssociationDataRepository
) : ViewModel() {

    private val _message = MutableStateFlow<Pair<String, Boolean>?>(null)
    val message: StateFlow<Pair<String, Boolean>?> = _message.asStateFlow()

    val uiState: StateFlow<ContributionsUiState> = combine(
        combine(
            dataRepository.observeContributions(session.associationId),
            dataRepository.observeAssignments(session.associationId),
            dataRepository.observeMembers(session.associationId)
        ) { c, a, m -> Triple(c, a, m) },
        dataRepository.observeRawPayments(session.associationId),
        _message
    ) { (contributions, assignments, members), payments, msg ->
        val delays = FinanceCalculator.computeDelayItems(members, contributions, assignments, payments)
        val summaries = contributions.map { c ->
            val related = delays.filter { it.contributionId == c.id }
            ContributionSummary(
                contribution = c,
                assignedCount = related.size,
                paidCount = related.count { it.unpaidAmountXof == 0L },
                expectedXof = related.sumOf { it.expectedAmountXof },
                collectedXof = related.sumOf { it.confirmedPaidXof }
            )
        }
        ContributionsUiState(
            items = summaries,
            activeMembers = members.filter { it.status == RecordStatus.ACTIVE.key },
            message = msg?.first,
            isError = msg?.second ?: false
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ContributionsUiState())

    fun observeDetail(contributionId: String): StateFlow<ContributionDetailUiState> {
        return combine(
            combine(
                dataRepository.observeContribution(session.associationId, contributionId),
                dataRepository.observeContributions(session.associationId),
                dataRepository.observeMembers(session.associationId)
            ) { c, allC, m -> Triple(c, allC, m) },
            combine(
                dataRepository.observeAssignments(session.associationId),
                dataRepository.observeRawPayments(session.associationId)
            ) { a, p -> a to p }
        ) { (contrib, allC, members), (assignments, payments) ->
            val statuses = FinanceCalculator.computeDelayItems(members, allC, assignments, payments)
                .filter { it.contributionId == contributionId }
            ContributionDetailUiState(contrib, statuses)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ContributionDetailUiState())
    }

    fun clearMessage() {
        _message.value = null
    }

    fun createContribution(
        name: String,
        description: String,
        amountXof: Long,
        periodicity: Periodicity,
        startDate: Long,
        dueDate: Long,
        targetAll: Boolean,
        selectedMemberIds: List<String>,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            dataRepository.createContribution(
                session, name, description, amountXof, periodicity, startDate, dueDate, targetAll, selectedMemberIds
            ).fold(
                onSuccess = {
                    _message.value = "Cotisation créée et assignée." to false
                    onSuccess()
                },
                onFailure = {
                    _message.value = (it.message ?: "Création impossible.") to true
                }
            )
        }
    }

    fun updateContribution(
        contributionId: String,
        name: String,
        description: String,
        dueDate: Long,
        status: ContributionStatus,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            dataRepository.updateContribution(session, contributionId, name, description, dueDate, status).fold(
                onSuccess = {
                    _message.value = "Cotisation mise à jour." to false
                    onSuccess()
                },
                onFailure = {
                    _message.value = (it.message ?: "Mise à jour impossible.") to true
                }
            )
        }
    }
}

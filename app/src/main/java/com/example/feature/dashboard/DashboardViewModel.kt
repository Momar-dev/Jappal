package com.example.feature.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.ContributionEntity
import com.example.data.repository.AssociationDataRepository
import com.example.data.service.NetworkStatusMonitor
import com.example.domain.calculator.FinanceCalculator
import com.example.domain.model.AssignmentPaymentState
import com.example.domain.model.DashboardMetrics
import com.example.domain.model.MemberDelayItem
import com.example.domain.model.PaymentDetail
import com.example.domain.model.SessionContext
import com.example.domain.model.SyncStatus
import com.example.domain.model.UserRole
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class DashboardUiState(
    val metrics: DashboardMetrics = DashboardMetrics(),
    val recentPayments: List<PaymentDetail> = emptyList(),
    val upcomingDeadlines: List<ContributionEntity> = emptyList(),
    val memberDueItems: List<MemberDelayItem> = emptyList(),
    val unreadNotifications: Int = 0,
    val pendingSyncCount: Int = 0,
    val isOnline: Boolean = true
)

class DashboardViewModel(
    private val session: SessionContext,
    private val dataRepository: AssociationDataRepository,
    networkStatusMonitor: NetworkStatusMonitor
) : ViewModel() {

    private val isOnlineFlow = networkStatusMonitor.observeOnline()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val uiState: StateFlow<DashboardUiState> = combine(
        combine(
            dataRepository.observeMembers(session.associationId),
            dataRepository.observeContributions(session.associationId),
            dataRepository.observeAssignments(session.associationId)
        ) { m, c, a -> Triple(m, c, a) },
        combine(
            dataRepository.observeRawPayments(session.associationId),
            dataRepository.observePaymentDetails(session.associationId),
            dataRepository.observeExpenses(session.associationId)
        ) { rp, dp, e -> Triple(rp, dp, e) },
        combine(
            dataRepository.observeNotifications(session.associationId, session.profileId),
            isOnlineFlow
        ) { notifs, online -> notifs to online }
    ) { (members, contributions, assignments), (rawPayments, paymentDetails, expenses), (notifs, online) ->
        val now = System.currentTimeMillis()
        val metrics = FinanceCalculator.computeDashboardMetrics(
            members = members,
            assignments = assignments,
            payments = rawPayments,
            expenses = expenses,
            nowMillis = now,
            contributions = contributions
        )
        val delays = FinanceCalculator.computeDelayItems(
            members = members,
            contributions = contributions,
            assignments = assignments,
            payments = rawPayments,
            nowMillis = now
        )
        val filteredPayments = if (session.role == UserRole.MEMBER) {
            paymentDetails.filter { it.memberId == session.linkedMemberId }
        } else {
            paymentDetails
        }
        val memberDue = if (session.role == UserRole.MEMBER) {
            delays.filter { it.memberId == session.linkedMemberId }
        } else {
            delays.filter { it.state == AssignmentPaymentState.OVERDUE || it.state == AssignmentPaymentState.PARTIAL }
        }
        val upcoming = contributions
            .filter { it.status == "ACTIVE" }
            .sortedBy { it.dueDate }
            .take(4)

        DashboardUiState(
            metrics = metrics,
            recentPayments = filteredPayments.take(5),
            upcomingDeadlines = upcoming,
            memberDueItems = memberDue,
            unreadNotifications = notifs.count { !it.isRead },
            pendingSyncCount = rawPayments.count { it.syncStatus == SyncStatus.PENDING_SYNC.key },
            isOnline = online
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        DashboardUiState()
    )
}

package com.example.feature.members

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AssociationMemberEntity
import com.example.data.repository.AssociationDataRepository
import com.example.data.service.MediaStorageHelper
import com.example.domain.calculator.FinanceCalculator
import com.example.domain.model.AssignmentPaymentState
import com.example.domain.model.MemberDelayItem
import com.example.domain.model.PaymentDetail
import com.example.domain.model.RecordStatus
import com.example.domain.model.SessionContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class MemberFilter { ALL, ACTIVE, INACTIVE, OVERDUE }

data class MemberListUiState(
    val members: List<AssociationMemberEntity> = emptyList(),
    val overdueMemberIds: Set<String> = emptySet(),
    val message: String? = null,
    val isError: Boolean = false
)

data class MemberDetailUiState(
    val member: AssociationMemberEntity? = null,
    val assignments: List<MemberDelayItem> = emptyList(),
    val payments: List<PaymentDetail> = emptyList()
)

class MembersViewModel(
    private val session: SessionContext,
    private val dataRepository: AssociationDataRepository,
    private val mediaStorageHelper: MediaStorageHelper
) : ViewModel() {

    private val _message = MutableStateFlow<Pair<String, Boolean>?>(null)
    val message: StateFlow<Pair<String, Boolean>?> = _message.asStateFlow()

    val uiState: StateFlow<MemberListUiState> = combine(
        combine(
            dataRepository.observeMembers(session.associationId),
            dataRepository.observeContributions(session.associationId),
            dataRepository.observeAssignments(session.associationId)
        ) { m, c, a -> Triple(m, c, a) },
        dataRepository.observeRawPayments(session.associationId),
        _message
    ) { (members, contributions, assignments), payments, msg ->
        val delays = FinanceCalculator.computeDelayItems(members, contributions, assignments, payments)
        val overdueIds = delays
            .filter { it.state == AssignmentPaymentState.OVERDUE }
            .map { it.memberId }
            .toSet()
        MemberListUiState(
            members = members,
            overdueMemberIds = overdueIds,
            message = msg?.first,
            isError = msg?.second ?: false
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MemberListUiState())

    fun observeDetail(memberId: String): StateFlow<MemberDetailUiState> {
        return combine(
            combine(
                dataRepository.observeMember(session.associationId, memberId),
                dataRepository.observeMembers(session.associationId),
                dataRepository.observeContributions(session.associationId)
            ) { member, allMembers, contribs -> Triple(member, allMembers, contribs) },
            combine(
                dataRepository.observeAssignments(session.associationId),
                dataRepository.observeRawPayments(session.associationId),
                dataRepository.observePaymentDetails(session.associationId)
            ) { assignments, rawPayments, detailedPayments -> Triple(assignments, rawPayments, detailedPayments) }
        ) { (member, allMembers, contribs), (assignments, rawPayments, detailedPayments) ->
            val delays = FinanceCalculator.computeDelayItems(allMembers, contribs, assignments, rawPayments)
                .filter { it.memberId == memberId }
            val memberPayments = detailedPayments.filter { it.memberId == memberId }
            MemberDetailUiState(member, delays, memberPayments)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MemberDetailUiState())
    }

    fun clearMessage() {
        _message.value = null
    }

    fun savePhoto(uri: Uri): String? = mediaStorageHelper.copyPickerUriToInternal(uri, "member")

    fun addMember(
        firstName: String,
        lastName: String,
        phone: String,
        email: String,
        address: String,
        photoUri: String?,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            dataRepository.addMember(
                session = session,
                firstName = firstName,
                lastName = lastName,
                phone = phone,
                email = email,
                address = address,
                joinedAt = System.currentTimeMillis(),
                photoUri = photoUri
            ).fold(
                onSuccess = {
                    _message.value = "Membre ajouté (${it.memberNumber})." to false
                    onSuccess()
                },
                onFailure = {
                    _message.value = (it.message ?: "Erreur lors de l'ajout.") to true
                }
            )
        }
    }

    fun updateMember(
        memberId: String,
        firstName: String,
        lastName: String,
        phone: String,
        email: String,
        address: String,
        photoUri: String?,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            dataRepository.updateMember(
                session = session,
                memberId = memberId,
                firstName = firstName,
                lastName = lastName,
                phone = phone,
                email = email,
                address = address,
                photoUri = photoUri
            ).fold(
                onSuccess = {
                    _message.value = "Fiche membre mise à jour." to false
                    onSuccess()
                },
                onFailure = {
                    _message.value = (it.message ?: "Modification impossible.") to true
                }
            )
        }
    }

    fun toggleStatus(member: AssociationMemberEntity) {
        val next = if (member.status == RecordStatus.ACTIVE.key) RecordStatus.INACTIVE else RecordStatus.ACTIVE
        viewModelScope.launch {
            dataRepository.setMemberStatus(session, member.id, next).fold(
                onSuccess = {
                    val label = if (next == RecordStatus.ACTIVE) "Membre réactivé." else "Membre désactivé."
                    _message.value = label to false
                },
                onFailure = {
                    _message.value = (it.message ?: "Action impossible.") to true
                }
            )
        }
    }
}

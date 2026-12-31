package com.example.feature.payments

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AssociationMemberEntity
import com.example.data.local.ContributionEntity
import com.example.data.repository.AssociationDataRepository
import com.example.data.service.CsvReportExporter
import com.example.data.service.NetworkStatusMonitor
import com.example.domain.model.PaymentDetail
import com.example.domain.model.PaymentMethod
import com.example.domain.model.RecordStatus
import com.example.domain.model.SessionContext
import com.example.domain.model.UserRole
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PaymentsUiState(
    val payments: List<PaymentDetail> = emptyList(),
    val members: List<AssociationMemberEntity> = emptyList(),
    val contributions: List<ContributionEntity> = emptyList(),
    val isOnline: Boolean = true,
    val message: String? = null,
    val isError: Boolean = false
)

class PaymentsViewModel(
    private val session: SessionContext,
    private val dataRepository: AssociationDataRepository,
    private val csvReportExporter: CsvReportExporter,
    networkStatusMonitor: NetworkStatusMonitor
) : ViewModel() {

    private val _message = MutableStateFlow<Pair<String, Boolean>?>(null)
    val message: StateFlow<Pair<String, Boolean>?> = _message.asStateFlow()

    val uiState: StateFlow<PaymentsUiState> = combine(
        combine(
            dataRepository.observePaymentDetails(session.associationId),
            dataRepository.observeMembers(session.associationId),
            dataRepository.observeContributions(session.associationId)
        ) { p, m, c -> Triple(p, m, c) },
        networkStatusMonitor.observeOnline(),
        _message
    ) { (payments, members, contributions), isOnline, msg ->
        val scoped = if (session.role == UserRole.MEMBER) {
            payments.filter { it.memberId == session.linkedMemberId }
        } else {
            payments
        }
        PaymentsUiState(
            payments = scoped,
            members = members.filter { it.status == RecordStatus.ACTIVE.key },
            contributions = contributions.filter { it.status == "ACTIVE" },
            isOnline = isOnline,
            message = msg?.first,
            isError = msg?.second ?: false
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PaymentsUiState())

    fun clearMessage() {
        _message.value = null
    }

    fun recordPayments(
        memberId: String,
        items: List<Pair<String, Long>>,
        paymentDate: Long,
        method: PaymentMethod,
        reference: String,
        description: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            dataRepository.recordPayments(
                session = session,
                memberId = memberId,
                items = items,
                paymentDate = paymentDate,
                method = method,
                transactionReference = reference,
                description = description,
                isOnline = uiState.value.isOnline
            ).fold(
                onSuccess = { saved ->
                    val statusMsg = if (method.requiresManualVerification) {
                        "${saved.size} paiement(s) enregistré(s) en attente de vérification."
                    } else {
                        "${saved.size} paiement(s) confirmé(s) avec reçu généré."
                    }
                    _message.value = statusMsg to false
                    onSuccess()
                },
                onFailure = {
                    _message.value = (it.message ?: "Enregistrement impossible.") to true
                }
            )
        }
    }

    fun verifyPayment(paymentId: String) {
        viewModelScope.launch {
            dataRepository.verifyPayment(session, paymentId).fold(
                onSuccess = { _message.value = "Paiement vérifié et confirmé." to false },
                onFailure = { _message.value = (it.message ?: "Validation impossible.") to true }
            )
        }
    }

    fun cancelPayment(paymentId: String, reason: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            dataRepository.cancelPayment(session, paymentId, reason).fold(
                onSuccess = {
                    _message.value = "Paiement annulé avec justification archivée." to false
                    onSuccess()
                },
                onFailure = {
                    _message.value = (it.message ?: "Annulation impossible.") to true
                }
            )
        }
    }

    fun updatePaymentDetails(paymentId: String, ref: String, desc: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            dataRepository.updatePaymentDetails(session, paymentId, ref, desc).fold(
                onSuccess = {
                    _message.value = "Paiement mis à jour." to false
                    onSuccess()
                },
                onFailure = {
                    _message.value = (it.message ?: "Modification impossible.") to true
                }
            )
        }
    }

    fun shareReceiptPdf(payment: PaymentDetail, viaWhatsApp: Boolean) {
        viewModelScope.launch {
            dataRepository.generateOrGetReceiptPdf(session, payment).fold(
                onSuccess = { file ->
                    csvReportExporter.shareFile(
                        file = file,
                        mimeType = "application/pdf",
                        title = "Reçu ${payment.receiptNumber ?: ""} — ${payment.memberName}",
                        targetPackage = if (viaWhatsApp) "com.whatsapp" else null
                    )
                },
                onFailure = {
                    _message.value = (it.message ?: "Erreur PDF.") to true
                }
            )
        }
    }

    fun printReceiptPdf(payment: PaymentDetail) {
        viewModelScope.launch {
            dataRepository.generateOrGetReceiptPdf(session, payment).fold(
                onSuccess = { file ->
                    csvReportExporter.printPdf(file, "Reçu_${payment.receiptNumber ?: payment.id}")
                },
                onFailure = {
                    _message.value = (it.message ?: "Impression impossible.") to true
                }
            )
        }
    }
}

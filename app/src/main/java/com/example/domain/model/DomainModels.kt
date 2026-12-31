package com.example.domain.model

data class SessionContext(
    val profileId: String,
    val associationId: String,
    val associationName: String,
    val associationCode: String,
    val fullName: String,
    val firstName: String,
    val lastName: String,
    val email: String,
    val phone: String,
    val avatarUri: String?,
    val role: UserRole,
    val linkedMemberId: String?,
    val expiresAt: Long
)

data class MonthlyRevenuePoint(
    val label: String,
    val year: Int,
    val month: Int,
    val revenueXof: Long,
    val expenseXof: Long
)

data class DashboardMetrics(
    val totalMembers: Int = 0,
    val activeMembers: Int = 0,
    val totalExpectedXof: Long = 0L,
    val totalCollectedXof: Long = 0L,
    val totalPendingVerificationXof: Long = 0L,
    val totalRemainingXof: Long = 0L,
    val totalExpensesXof: Long = 0L,
    val availableBalanceXof: Long = 0L,
    val overdueCount: Int = 0,
    val pendingVerificationCount: Int = 0,
    val recoveryRatePercent: Float = 0f,
    val monthlySeries: List<MonthlyRevenuePoint> = emptyList()
)

data class MemberDelayItem(
    val assignmentId: String,
    val memberId: String,
    val memberName: String,
    val memberNumber: String,
    val memberPhone: String,
    val contributionId: String,
    val contributionName: String,
    val expectedAmountXof: Long,
    val confirmedPaidXof: Long,
    val pendingPaidXof: Long,
    val unpaidAmountXof: Long,
    val dueDate: Long,
    val daysOverdue: Long,
    val state: AssignmentPaymentState
)

data class PaymentDetail(
    val id: String,
    val associationId: String,
    val memberId: String,
    val memberName: String,
    val memberNumber: String,
    val memberPhone: String,
    val contributionId: String,
    val contributionName: String,
    val assignmentId: String?,
    val amountXof: Long,
    val paymentDate: Long,
    val method: PaymentMethod,
    val transactionReference: String,
    val description: String,
    val status: PaymentStatus,
    val cancellationReason: String,
    val syncStatus: SyncStatus,
    val recordedByName: String,
    val verifiedByName: String?,
    val verifiedAt: Long?,
    val receiptNumber: String?,
    val receiptPdfPath: String?,
    val batchId: String
)

data class AssociationUserAccess(
    val membershipId: String,
    val profileId: String,
    val fullName: String,
    val email: String,
    val phone: String,
    val role: UserRole,
    val status: RecordStatus
)

data class NotificationPreferences(
    val newContribution: Boolean = true,
    val deadlineSoon: Boolean = true,
    val paymentRecorded: Boolean = true,
    val paymentConfirmed: Boolean = true,
    val overdueReminder: Boolean = true,
    val announcements: Boolean = true
)

sealed interface UiResult<out T> {
    data object Loading : UiResult<Nothing>
    data class Success<T>(val data: T) : UiResult<T>
    data class Error(val message: String) : UiResult<Nothing>
}

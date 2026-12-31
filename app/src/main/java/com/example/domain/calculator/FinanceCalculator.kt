package com.example.domain.calculator

import com.example.core.DateFormatter
import com.example.data.local.AssociationMemberEntity
import com.example.data.local.ContributionAssignmentEntity
import com.example.data.local.ContributionEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.PaymentEntity
import com.example.domain.model.AssignmentPaymentState
import com.example.domain.model.DashboardMetrics
import com.example.domain.model.ExpenseStatus
import com.example.domain.model.MemberDelayItem
import com.example.domain.model.MonthlyRevenuePoint
import com.example.domain.model.PaymentStatus
import com.example.domain.model.RecordStatus
import java.util.Calendar

object FinanceCalculator {

    fun computeDashboardMetrics(
        members: List<AssociationMemberEntity>,
        assignments: List<ContributionAssignmentEntity>,
        payments: List<PaymentEntity>,
        expenses: List<ExpenseEntity>,
        nowMillis: Long = System.currentTimeMillis(),
        contributions: List<ContributionEntity> = emptyList()
    ): DashboardMetrics {
        val activeMembers = members.count { it.status == RecordStatus.ACTIVE.key }
        val totalExpected = assignments.sumOf { it.expectedAmountXof }
        val confirmedPayments = payments.filter { it.status == PaymentStatus.CONFIRMED.key }
        val pendingPayments = payments.filter { it.status == PaymentStatus.PENDING_VERIFICATION.key }
        val approvedExpenses = expenses.filter { it.status == ExpenseStatus.APPROVED.key }

        val totalCollected = confirmedPayments.sumOf { it.amountXof }
        val totalPendingVerification = pendingPayments.sumOf { it.amountXof }
        val totalExpenses = approvedExpenses.sumOf { it.amountXof }
        val remaining = (totalExpected - totalCollected).coerceAtLeast(0L)
        val balance = totalCollected - totalExpenses
        val rate = if (totalExpected > 0L) {
            ((totalCollected.toFloat() / totalExpected.toFloat()) * 100f).coerceIn(0f, 100f)
        } else {
            0f
        }

        val delayItems = computeDelayItems(
            members = members,
            contributions = contributions,
            assignments = assignments,
            payments = payments,
            nowMillis = nowMillis
        )
        val overdueCount = delayItems.count { it.state == AssignmentPaymentState.OVERDUE }
        val monthlySeries = computeMonthlySeries(confirmedPayments, approvedExpenses, nowMillis)

        return DashboardMetrics(
            totalMembers = members.size,
            activeMembers = activeMembers,
            totalExpectedXof = totalExpected,
            totalCollectedXof = totalCollected,
            totalPendingVerificationXof = totalPendingVerification,
            totalRemainingXof = remaining,
            totalExpensesXof = totalExpenses,
            availableBalanceXof = balance,
            overdueCount = overdueCount,
            pendingVerificationCount = pendingPayments.size,
            recoveryRatePercent = rate,
            monthlySeries = monthlySeries
        )
    }

    fun computeDelayItems(
        members: List<AssociationMemberEntity>,
        contributions: List<ContributionEntity>,
        assignments: List<ContributionAssignmentEntity>,
        payments: List<PaymentEntity>,
        nowMillis: Long = System.currentTimeMillis()
    ): List<MemberDelayItem> {
        val memberMap = members.associateBy { it.id }
        val contributionMap = contributions.associateBy { it.id }
        val today = DateFormatter.startOfToday()

        val confirmedByKey = payments
            .filter { it.status == PaymentStatus.CONFIRMED.key }
            .groupBy { it.contributionId to it.memberId }
            .mapValues { (_, list) -> list.sumOf { it.amountXof } }

        val pendingByKey = payments
            .filter { it.status == PaymentStatus.PENDING_VERIFICATION.key }
            .groupBy { it.contributionId to it.memberId }
            .mapValues { (_, list) -> list.sumOf { it.amountXof } }

        return assignments.mapNotNull { assignment ->
            val member = memberMap[assignment.memberId] ?: return@mapNotNull null
            val contribution = contributionMap[assignment.contributionId] ?: return@mapNotNull null
            val key = assignment.contributionId to assignment.memberId
            val confirmed = confirmedByKey[key] ?: 0L
            val pending = pendingByKey[key] ?: 0L
            val unpaid = (assignment.expectedAmountXof - confirmed).coerceAtLeast(0L)
            val overdueDays = if (unpaid > 0L && assignment.dueDate < today) {
                DateFormatter.daysBetween(assignment.dueDate, nowMillis)
            } else {
                0L
            }
            val state = when {
                unpaid == 0L -> AssignmentPaymentState.PAID
                overdueDays > 0L -> AssignmentPaymentState.OVERDUE
                confirmed > 0L -> AssignmentPaymentState.PARTIAL
                else -> AssignmentPaymentState.UPCOMING
            }

            MemberDelayItem(
                assignmentId = assignment.id,
                memberId = member.id,
                memberName = member.fullName,
                memberNumber = member.memberNumber,
                memberPhone = member.phone,
                contributionId = contribution.id,
                contributionName = contribution.name,
                expectedAmountXof = assignment.expectedAmountXof,
                confirmedPaidXof = confirmed,
                pendingPaidXof = pending,
                unpaidAmountXof = unpaid,
                dueDate = assignment.dueDate,
                daysOverdue = overdueDays,
                state = state
            )
        }.sortedWith(
            compareByDescending<MemberDelayItem> { it.state == AssignmentPaymentState.OVERDUE }
                .thenByDescending { it.daysOverdue }
                .thenBy { it.dueDate }
        )
    }

    fun computeMonthlySeries(
        confirmedPayments: List<PaymentEntity>,
        approvedExpenses: List<ExpenseEntity>,
        nowMillis: Long = System.currentTimeMillis()
    ): List<MonthlyRevenuePoint> {
        val points = mutableListOf<MonthlyRevenuePoint>()
        val cal = Calendar.getInstance()
        cal.timeInMillis = nowMillis
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        cal.add(Calendar.MONTH, -5)

        val revenueByMonth = confirmedPayments.groupBy { payment ->
            val c = Calendar.getInstance().apply { timeInMillis = payment.paymentDate }
            c.get(Calendar.YEAR) to c.get(Calendar.MONTH)
        }.mapValues { (_, list) -> list.sumOf { it.amountXof } }

        val expenseByMonth = approvedExpenses.groupBy { expense ->
            val c = Calendar.getInstance().apply { timeInMillis = expense.expenseDate }
            c.get(Calendar.YEAR) to c.get(Calendar.MONTH)
        }.mapValues { (_, list) -> list.sumOf { it.amountXof } }

        repeat(6) {
            val year = cal.get(Calendar.YEAR)
            val month = cal.get(Calendar.MONTH)
            val key = year to month
            points.add(
                MonthlyRevenuePoint(
                    label = DateFormatter.formatMonthShort(cal.timeInMillis),
                    year = year,
                    month = month,
                    revenueXof = revenueByMonth[key] ?: 0L,
                    expenseXof = expenseByMonth[key] ?: 0L
                )
            )
            cal.add(Calendar.MONTH, 1)
        }
        return points
    }
}

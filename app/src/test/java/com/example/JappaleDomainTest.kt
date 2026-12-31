package com.example

import com.example.core.DateFormatter
import com.example.core.FcfaFormatter
import com.example.core.InputValidator
import com.example.core.PasswordHasher
import com.example.data.local.AssociationMemberEntity
import com.example.data.local.ContributionAssignmentEntity
import com.example.data.local.ContributionEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.PaymentEntity
import com.example.domain.calculator.FinanceCalculator
import com.example.domain.model.AssignmentPaymentState
import com.example.domain.model.PaymentMethod
import com.example.domain.model.PaymentStatus
import com.example.domain.model.SessionContext
import com.example.domain.model.UserRole
import com.example.domain.security.PermissionGuard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class JappaleDomainTest {

    @Test
    fun passwordHasher_verifiesValidAndRejectsInvalid() {
        val salt1 = PasswordHasher.generateSalt()
        val salt2 = PasswordHasher.generateSalt()
        assertNotEquals(salt1, salt2)
        val hash = PasswordHasher.hashPassword("Jappale2026".toCharArray(), salt1)
        assertTrue(PasswordHasher.verifyPassword("Jappale2026".toCharArray(), salt1, hash))
        assertFalse(PasswordHasher.verifyPassword("WrongPass123".toCharArray(), salt1, hash))
    }

    @Test
    fun senegalPhoneValidation_normalizesAndValidates() {
        assertEquals("+221771234567", InputValidator.normalizeSenegalPhone("77 123 45 67"))
        assertEquals("+221781112233", InputValidator.normalizeSenegalPhone("+221 78 111 22 33"))
        assertTrue(InputValidator.isValidSenegalPhone("77 123 45 67"))
        assertTrue(InputValidator.isValidSenegalPhone("+221 76 999 88 77"))
        assertTrue(InputValidator.isValidSenegalPhone("33 821 00 00"))
        assertFalse(InputValidator.isValidSenegalPhone("12345"))
        assertFalse(InputValidator.isValidSenegalPhone("+33 6 12 34 56 78"))
    }

    @Test
    fun fcfaFormatter_formatsWithSpaces() {
        val formatted = FcfaFormatter.format(25000L)
        assertTrue(formatted.contains("25"))
        assertTrue(formatted.contains("000"))
        assertTrue(formatted.endsWith("FCFA"))
        assertEquals("1,5M", FcfaFormatter.formatCompact(1_500_000L))
    }

    @Test
    fun financeCalculator_excludesPendingPaymentsFromConfirmedBalance() {
        val now = DateFormatter.startOfToday()
        val pastDue = now - 5L * 24L * 60L * 60L * 1000L
        val members = listOf(
            AssociationMemberEntity(id = "m1", associationId = "a1", memberNumber = "MBR-0001", firstName = "Aminata", lastName = "Diop", phone = "+221771234567"),
            AssociationMemberEntity(id = "m2", associationId = "a1", memberNumber = "MBR-0002", firstName = "Moussa", lastName = "Ndiaye", phone = "+221781234567")
        )
        val contribs = listOf(
            ContributionEntity(id = "c1", associationId = "a1", name = "Mensualité", amountXof = 10000L, periodicity = "MONTHLY", startDate = pastDue - 30L * 86400000L, dueDate = pastDue, createdBy = "u1")
        )
        val assignments = listOf(
            ContributionAssignmentEntity(id = "as1", associationId = "a1", contributionId = "c1", memberId = "m1", expectedAmountXof = 10000L, dueDate = pastDue),
            ContributionAssignmentEntity(id = "as2", associationId = "a1", contributionId = "c1", memberId = "m2", expectedAmountXof = 10000L, dueDate = pastDue)
        )
        val payments = listOf(
            PaymentEntity(
                id = "p1", associationId = "a1", memberId = "m1", contributionId = "c1",
                amountXof = 10000L, paymentDate = now, method = PaymentMethod.CASH.key,
                status = PaymentStatus.CONFIRMED.key, recordedBy = "u1", recordedByName = "Admin"
            ),
            PaymentEntity(
                id = "p2", associationId = "a1", memberId = "m2", contributionId = "c1",
                amountXof = 10000L, paymentDate = now, method = PaymentMethod.WAVE.key,
                transactionReference = "WV-001",
                status = PaymentStatus.PENDING_VERIFICATION.key, recordedBy = "u1", recordedByName = "Admin"
            )
        )
        val expenses = listOf(
            ExpenseEntity(
                id = "e1", associationId = "a1", categoryId = "cat1", title = "Salle",
                amountXof = 3000L, expenseDate = now, recordedBy = "u1", recordedByName = "Admin"
            )
        )

        val metrics = FinanceCalculator.computeDashboardMetrics(members, assignments, payments, expenses, now, contribs)
        assertEquals(20000L, metrics.totalExpectedXof)
        assertEquals(10000L, metrics.totalCollectedXof)
        assertEquals(10000L, metrics.totalPendingVerificationXof)
        assertEquals(10000L, metrics.totalRemainingXof)
        assertEquals(7000L, metrics.availableBalanceXof)
        assertEquals(1, metrics.overdueCount)
        assertEquals(1, metrics.pendingVerificationCount)
        assertEquals(50f, metrics.recoveryRatePercent, 0.1f)

        val delays = FinanceCalculator.computeDelayItems(members, contribs, assignments, payments, now)
        val m1State = delays.first { it.memberId == "m1" }.state
        val m2State = delays.first { it.memberId == "m2" }.state
        assertEquals(AssignmentPaymentState.PAID, m1State)
        assertEquals(AssignmentPaymentState.OVERDUE, m2State)
    }

    @Test
    fun paymentMethod_requiresManualVerificationForMobileMoney() {
        assertTrue(PaymentMethod.WAVE.requiresManualVerification)
        assertTrue(PaymentMethod.ORANGE_MONEY.requiresManualVerification)
        assertFalse(PaymentMethod.CASH.requiresManualVerification)
        assertFalse(PaymentMethod.BANK_TRANSFER.requiresManualVerification)
    }

    @Test
    fun permissionGuard_enforcesRoleAndAssociationIsolation() {
        assertTrue(PermissionGuard.canManageMembers(UserRole.ADMIN))
        assertFalse(PermissionGuard.canManageMembers(UserRole.TREASURER))
        assertTrue(PermissionGuard.canVerifyPayments(UserRole.TREASURER))
        assertFalse(PermissionGuard.canVerifyPayments(UserRole.MEMBER))
        assertFalse(PermissionGuard.canViewFinances(UserRole.MEMBER))

        val session = SessionContext(
            profileId = "p1", associationId = "assoc_1", associationName = "Test",
            associationCode = "TST-0001", fullName = "Awa Fall", firstName = "Awa", lastName = "Fall",
            email = "awa@test.sn", phone = "+221771234567", avatarUri = null, role = UserRole.MEMBER,
            linkedMemberId = "m1", expiresAt = System.currentTimeMillis() + 60_000L
        )
        assertEquals(session, PermissionGuard.requireAssociation(session, "assoc_1"))
        val rejected = runCatching { PermissionGuard.requireAssociation(session, "assoc_2") }.exceptionOrNull()
        assertTrue(rejected is SecurityException)
    }

    @Test
    fun inputValidator_validatesPasswordStrength() {
        assertNull(InputValidator.validatePassword("Senegal2026"))
        assertTrue(InputValidator.validatePassword("abc1") != null)
        assertTrue(InputValidator.validatePassword("onlyletters") != null)
        assertTrue(InputValidator.validatePassword("12345678") != null)
    }
}

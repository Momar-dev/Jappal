package com.example.domain.security

import com.example.domain.model.SessionContext
import com.example.domain.model.UserRole

object PermissionGuard {

    fun canManageMembers(role: UserRole): Boolean = role == UserRole.ADMIN

    fun canManageContributions(role: UserRole): Boolean = role == UserRole.ADMIN

    fun canManageUsers(role: UserRole): Boolean = role == UserRole.ADMIN

    fun canManageAssociation(role: UserRole): Boolean = role == UserRole.ADMIN

    fun canViewAuditLogs(role: UserRole): Boolean = role == UserRole.ADMIN

    fun canRecordPayments(role: UserRole): Boolean = role == UserRole.ADMIN || role == UserRole.TREASURER

    fun canVerifyPayments(role: UserRole): Boolean = role == UserRole.ADMIN || role == UserRole.TREASURER

    fun canCancelPayments(role: UserRole): Boolean = role == UserRole.ADMIN || role == UserRole.TREASURER

    fun canManageExpenses(role: UserRole): Boolean = role == UserRole.ADMIN || role == UserRole.TREASURER

    fun canViewFinances(role: UserRole): Boolean = role == UserRole.ADMIN || role == UserRole.TREASURER

    fun canViewReports(role: UserRole): Boolean = role == UserRole.ADMIN || role == UserRole.TREASURER

    fun canSendReminders(role: UserRole): Boolean = role == UserRole.ADMIN || role == UserRole.TREASURER

    fun requireSession(session: SessionContext?): SessionContext {
        if (session == null || session.expiresAt < System.currentTimeMillis()) {
            throw SecurityException("Session expirée. Veuillez vous reconnecter.")
        }
        return session
    }

    fun requireAssociation(session: SessionContext?, associationId: String): SessionContext {
        val active = requireSession(session)
        if (active.associationId != associationId) {
            throw SecurityException("Accès refusé à cette association.")
        }
        return active
    }

    fun requireRole(session: SessionContext?, allowed: Set<UserRole>): SessionContext {
        val active = requireSession(session)
        if (active.role !in allowed) {
            throw SecurityException("Autorisation insuffisante pour cette action.")
        }
        return active
    }
}

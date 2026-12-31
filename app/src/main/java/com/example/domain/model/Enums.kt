package com.example.domain.model

enum class UserRole(val key: String) {
    ADMIN("ADMIN"),
    TREASURER("TREASURER"),
    MEMBER("MEMBER");

    companion object {
        fun fromKey(key: String): UserRole = entries.firstOrNull { it.key == key } ?: MEMBER
    }
}

enum class RecordStatus(val key: String) {
    ACTIVE("ACTIVE"),
    INACTIVE("INACTIVE");

    companion object {
        fun fromKey(key: String): RecordStatus = entries.firstOrNull { it.key == key } ?: ACTIVE
    }
}

enum class ContributionStatus(val key: String) {
    ACTIVE("ACTIVE"),
    CLOSED("CLOSED"),
    INACTIVE("INACTIVE");

    companion object {
        fun fromKey(key: String): ContributionStatus = entries.firstOrNull { it.key == key } ?: ACTIVE
    }
}

enum class Periodicity(val key: String) {
    WEEKLY("WEEKLY"),
    MONTHLY("MONTHLY"),
    QUARTERLY("QUARTERLY"),
    SEMIANNUAL("SEMIANNUAL"),
    ANNUAL("ANNUAL");

    companion object {
        fun fromKey(key: String): Periodicity = entries.firstOrNull { it.key == key } ?: MONTHLY
    }
}

enum class PaymentMethod(val key: String) {
    CASH("CASH"),
    WAVE("WAVE"),
    ORANGE_MONEY("ORANGE_MONEY"),
    BANK_TRANSFER("BANK_TRANSFER"),
    OTHER("OTHER");

    val requiresManualVerification: Boolean
        get() = this == WAVE || this == ORANGE_MONEY

    companion object {
        fun fromKey(key: String): PaymentMethod = entries.firstOrNull { it.key == key } ?: CASH
    }
}

enum class PaymentStatus(val key: String) {
    PENDING_VERIFICATION("PENDING_VERIFICATION"),
    CONFIRMED("CONFIRMED"),
    CANCELLED("CANCELLED");

    companion object {
        fun fromKey(key: String): PaymentStatus = entries.firstOrNull { it.key == key } ?: PENDING_VERIFICATION
    }
}

enum class SyncStatus(val key: String) {
    LOCAL_ONLY("LOCAL_ONLY"),
    PENDING_SYNC("PENDING_SYNC"),
    SYNCED("SYNCED");

    companion object {
        fun fromKey(key: String): SyncStatus = entries.firstOrNull { it.key == key } ?: LOCAL_ONLY
    }
}

enum class AssignmentPaymentState {
    PAID,
    PARTIAL,
    OVERDUE,
    UPCOMING
}

enum class NotificationType(val key: String) {
    NEW_CONTRIBUTION("NEW_CONTRIBUTION"),
    DEADLINE_SOON("DEADLINE_SOON"),
    PAYMENT_RECORDED("PAYMENT_RECORDED"),
    PAYMENT_CONFIRMED("PAYMENT_CONFIRMED"),
    OVERDUE("OVERDUE"),
    ANNOUNCEMENT("ANNOUNCEMENT");

    companion object {
        fun fromKey(key: String): NotificationType = entries.firstOrNull { it.key == key } ?: ANNOUNCEMENT
    }
}

enum class AppLanguage(val code: String, val label: String) {
    FR("fr", "Français"),
    WO("wo", "Wolof"),
    EN("en", "English");

    companion object {
        fun fromCode(code: String): AppLanguage = entries.firstOrNull { it.code == code } ?: FR
    }
}

enum class ExpenseStatus(val key: String) {
    APPROVED("APPROVED"),
    CANCELLED("CANCELLED");

    companion object {
        fun fromKey(key: String): ExpenseStatus = entries.firstOrNull { it.key == key } ?: APPROVED
    }
}

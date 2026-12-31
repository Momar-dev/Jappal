package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "profiles",
    indices = [Index(value = ["email"], unique = true)]
)
data class ProfileEntity(
    @PrimaryKey val id: String,
    val email: String,
    @ColumnInfo(name = "first_name") val firstName: String,
    @ColumnInfo(name = "last_name") val lastName: String,
    val phone: String,
    @ColumnInfo(name = "password_hash") val passwordHash: String,
    @ColumnInfo(name = "password_salt") val passwordSalt: String,
    @ColumnInfo(name = "avatar_uri") val avatarUri: String? = null,
    @ColumnInfo(name = "is_active") val isActive: Boolean = true,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "associations",
    indices = [Index(value = ["code"], unique = true)]
)
data class AssociationEntity(
    @PrimaryKey val id: String,
    val code: String,
    val name: String,
    val description: String = "",
    val phone: String = "",
    val email: String = "",
    val address: String = "",
    @ColumnInfo(name = "logo_uri") val logoUri: String? = null,
    val currency: String = "XOF",
    @ColumnInfo(name = "is_active") val isActive: Boolean = true,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "memberships",
    foreignKeys = [
        ForeignKey(
            entity = AssociationEntity::class,
            parentColumns = ["id"],
            childColumns = ["association_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["profile_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["association_id", "profile_id"], unique = true),
        Index(value = ["profile_id"])
    ]
)
data class MembershipEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "association_id") val associationId: String,
    @ColumnInfo(name = "profile_id") val profileId: String,
    val role: String,
    val status: String = "ACTIVE",
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "association_members",
    foreignKeys = [
        ForeignKey(
            entity = AssociationEntity::class,
            parentColumns = ["id"],
            childColumns = ["association_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["profile_id"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["association_id", "member_number"], unique = true),
        Index(value = ["association_id", "status"]),
        Index(value = ["profile_id"])
    ]
)
data class AssociationMemberEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "association_id") val associationId: String,
    @ColumnInfo(name = "profile_id") val profileId: String? = null,
    @ColumnInfo(name = "member_number") val memberNumber: String,
    @ColumnInfo(name = "first_name") val firstName: String,
    @ColumnInfo(name = "last_name") val lastName: String,
    val phone: String,
    val email: String = "",
    val address: String = "",
    @ColumnInfo(name = "joined_at") val joinedAt: Long = System.currentTimeMillis(),
    val status: String = "ACTIVE",
    @ColumnInfo(name = "photo_uri") val photoUri: String? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
) {
    val fullName: String get() = "$firstName $lastName".trim()
}

@Entity(
    tableName = "contributions",
    foreignKeys = [
        ForeignKey(
            entity = AssociationEntity::class,
            parentColumns = ["id"],
            childColumns = ["association_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["association_id", "due_date"])]
)
data class ContributionEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "association_id") val associationId: String,
    val name: String,
    val description: String = "",
    @ColumnInfo(name = "amount_xof") val amountXof: Long,
    val periodicity: String,
    @ColumnInfo(name = "start_date") val startDate: Long,
    @ColumnInfo(name = "due_date") val dueDate: Long,
    @ColumnInfo(name = "target_all_members") val targetAllMembers: Boolean = true,
    val status: String = "ACTIVE",
    @ColumnInfo(name = "created_by") val createdBy: String,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "contribution_assignments",
    foreignKeys = [
        ForeignKey(
            entity = AssociationEntity::class,
            parentColumns = ["id"],
            childColumns = ["association_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ContributionEntity::class,
            parentColumns = ["id"],
            childColumns = ["contribution_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = AssociationMemberEntity::class,
            parentColumns = ["id"],
            childColumns = ["member_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["contribution_id", "member_id"], unique = true),
        Index(value = ["association_id", "member_id"]),
        Index(value = ["member_id"])
    ]
)
data class ContributionAssignmentEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "association_id") val associationId: String,
    @ColumnInfo(name = "contribution_id") val contributionId: String,
    @ColumnInfo(name = "member_id") val memberId: String,
    @ColumnInfo(name = "expected_amount_xof") val expectedAmountXof: Long,
    @ColumnInfo(name = "due_date") val dueDate: Long,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "payments",
    foreignKeys = [
        ForeignKey(
            entity = AssociationEntity::class,
            parentColumns = ["id"],
            childColumns = ["association_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = AssociationMemberEntity::class,
            parentColumns = ["id"],
            childColumns = ["member_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ContributionEntity::class,
            parentColumns = ["id"],
            childColumns = ["contribution_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["association_id", "payment_date"]),
        Index(value = ["member_id"]),
        Index(value = ["contribution_id"]),
        Index(value = ["association_id", "transaction_reference"])
    ]
)
data class PaymentEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "association_id") val associationId: String,
    @ColumnInfo(name = "member_id") val memberId: String,
    @ColumnInfo(name = "contribution_id") val contributionId: String,
    @ColumnInfo(name = "assignment_id") val assignmentId: String? = null,
    @ColumnInfo(name = "amount_xof") val amountXof: Long,
    @ColumnInfo(name = "payment_date") val paymentDate: Long,
    val method: String,
    @ColumnInfo(name = "transaction_reference") val transactionReference: String = "",
    val description: String = "",
    val status: String,
    @ColumnInfo(name = "cancellation_reason") val cancellationReason: String = "",
    @ColumnInfo(name = "sync_status") val syncStatus: String = "LOCAL_ONLY",
    @ColumnInfo(name = "recorded_by") val recordedBy: String,
    @ColumnInfo(name = "recorded_by_name") val recordedByName: String,
    @ColumnInfo(name = "verified_by") val verifiedBy: String? = null,
    @ColumnInfo(name = "verified_by_name") val verifiedByName: String? = null,
    @ColumnInfo(name = "verified_at") val verifiedAt: Long? = null,
    @ColumnInfo(name = "batch_id") val batchId: String = "",
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "payment_receipts",
    foreignKeys = [
        ForeignKey(
            entity = AssociationEntity::class,
            parentColumns = ["id"],
            childColumns = ["association_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = PaymentEntity::class,
            parentColumns = ["id"],
            childColumns = ["payment_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["payment_id"], unique = true),
        Index(value = ["receipt_number"], unique = true),
        Index(value = ["association_id"])
    ]
)
data class PaymentReceiptEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "association_id") val associationId: String,
    @ColumnInfo(name = "payment_id") val paymentId: String,
    @ColumnInfo(name = "receipt_number") val receiptNumber: String,
    @ColumnInfo(name = "issued_at") val issuedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "pdf_path") val pdfPath: String = "",
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "expense_categories",
    foreignKeys = [
        ForeignKey(
            entity = AssociationEntity::class,
            parentColumns = ["id"],
            childColumns = ["association_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["association_id", "name"], unique = true)]
)
data class ExpenseCategoryEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "association_id") val associationId: String,
    val name: String,
    @ColumnInfo(name = "color_hex") val colorHex: String = "#164E78",
    @ColumnInfo(name = "is_default") val isDefault: Boolean = false,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "expenses",
    foreignKeys = [
        ForeignKey(
            entity = AssociationEntity::class,
            parentColumns = ["id"],
            childColumns = ["association_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ExpenseCategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["category_id"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["association_id", "expense_date"]),
        Index(value = ["category_id"])
    ]
)
data class ExpenseEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "association_id") val associationId: String,
    @ColumnInfo(name = "category_id") val categoryId: String,
    val title: String,
    val description: String = "",
    val beneficiary: String = "",
    @ColumnInfo(name = "amount_xof") val amountXof: Long,
    @ColumnInfo(name = "expense_date") val expenseDate: Long,
    @ColumnInfo(name = "justification_uri") val justificationUri: String? = null,
    val status: String = "APPROVED",
    @ColumnInfo(name = "recorded_by") val recordedBy: String,
    @ColumnInfo(name = "recorded_by_name") val recordedByName: String,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "notifications",
    foreignKeys = [
        ForeignKey(
            entity = AssociationEntity::class,
            parentColumns = ["id"],
            childColumns = ["association_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["association_id", "created_at"])]
)
data class NotificationEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "association_id") val associationId: String,
    @ColumnInfo(name = "recipient_profile_id") val recipientProfileId: String? = null,
    val type: String,
    val title: String,
    val message: String,
    @ColumnInfo(name = "is_read") val isRead: Boolean = false,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "audit_logs",
    foreignKeys = [
        ForeignKey(
            entity = AssociationEntity::class,
            parentColumns = ["id"],
            childColumns = ["association_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["association_id", "created_at"])]
)
data class AuditLogEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "association_id") val associationId: String,
    @ColumnInfo(name = "actor_profile_id") val actorProfileId: String? = null,
    @ColumnInfo(name = "actor_name") val actorName: String,
    val action: String,
    @ColumnInfo(name = "entity_type") val entityType: String,
    @ColumnInfo(name = "entity_id") val entityId: String,
    val details: String,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

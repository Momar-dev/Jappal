package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfileDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(profile: ProfileEntity)

    @Update
    suspend fun update(profile: ProfileEntity)

    @Query("SELECT * FROM profiles WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ProfileEntity?

    @Query("SELECT * FROM profiles WHERE LOWER(email) = LOWER(:email) LIMIT 1")
    suspend fun getByEmail(email: String): ProfileEntity?

    @Query("SELECT * FROM profiles WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<ProfileEntity?>

    @Query("SELECT COUNT(*) FROM profiles")
    suspend fun count(): Int
}

@Dao
interface AssociationDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(association: AssociationEntity)

    @Update
    suspend fun update(association: AssociationEntity)

    @Query("SELECT * FROM associations WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): AssociationEntity?

    @Query("SELECT * FROM associations WHERE UPPER(code) = UPPER(:code) LIMIT 1")
    suspend fun getByCode(code: String): AssociationEntity?

    @Query("SELECT * FROM associations WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<AssociationEntity?>

    @Query("SELECT * FROM associations WHERE is_active = 1 ORDER BY name ASC")
    fun observeAllActive(): Flow<List<AssociationEntity>>
}

@Dao
interface MembershipDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(membership: MembershipEntity)

    @Update
    suspend fun update(membership: MembershipEntity)

    @Query("SELECT * FROM memberships WHERE profile_id = :profileId AND status = 'ACTIVE' ORDER BY created_at DESC LIMIT 1")
    suspend fun getPrimaryMembership(profileId: String): MembershipEntity?

    @Query("SELECT * FROM memberships WHERE association_id = :associationId AND profile_id = :profileId LIMIT 1")
    suspend fun getMembership(associationId: String, profileId: String): MembershipEntity?

    @Query("SELECT * FROM memberships WHERE association_id = :associationId ORDER BY created_at ASC")
    fun observeByAssociation(associationId: String): Flow<List<MembershipEntity>>

    @Query("SELECT * FROM memberships WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): MembershipEntity?
}

@Dao
interface MemberDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(member: AssociationMemberEntity)

    @Update
    suspend fun update(member: AssociationMemberEntity)

    @Query("SELECT * FROM association_members WHERE association_id = :associationId ORDER BY last_name ASC, first_name ASC")
    fun observeByAssociation(associationId: String): Flow<List<AssociationMemberEntity>>

    @Query("SELECT * FROM association_members WHERE association_id = :associationId AND status = 'ACTIVE' ORDER BY last_name ASC, first_name ASC")
    suspend fun getActiveByAssociation(associationId: String): List<AssociationMemberEntity>

    @Query("SELECT * FROM association_members WHERE id = :id AND association_id = :associationId LIMIT 1")
    suspend fun getById(associationId: String, id: String): AssociationMemberEntity?

    @Query("SELECT * FROM association_members WHERE id = :id AND association_id = :associationId LIMIT 1")
    fun observeById(associationId: String, id: String): Flow<AssociationMemberEntity?>

    @Query("SELECT * FROM association_members WHERE association_id = :associationId AND profile_id = :profileId LIMIT 1")
    suspend fun getByProfile(associationId: String, profileId: String): AssociationMemberEntity?

    @Query("SELECT COUNT(*) FROM association_members WHERE association_id = :associationId")
    suspend fun countByAssociation(associationId: String): Int
}

@Dao
interface ContributionDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(contribution: ContributionEntity)

    @Update
    suspend fun update(contribution: ContributionEntity)

    @Query("SELECT * FROM contributions WHERE association_id = :associationId ORDER BY due_date DESC")
    fun observeByAssociation(associationId: String): Flow<List<ContributionEntity>>

    @Query("SELECT * FROM contributions WHERE id = :id AND association_id = :associationId LIMIT 1")
    suspend fun getById(associationId: String, id: String): ContributionEntity?

    @Query("SELECT * FROM contributions WHERE id = :id AND association_id = :associationId LIMIT 1")
    fun observeById(associationId: String, id: String): Flow<ContributionEntity?>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAssignments(assignments: List<ContributionAssignmentEntity>)

    @Query("SELECT * FROM contribution_assignments WHERE association_id = :associationId ORDER BY due_date ASC")
    fun observeAssignments(associationId: String): Flow<List<ContributionAssignmentEntity>>

    @Query("SELECT * FROM contribution_assignments WHERE association_id = :associationId AND contribution_id = :contributionId")
    suspend fun getAssignmentsForContribution(associationId: String, contributionId: String): List<ContributionAssignmentEntity>

    @Query("SELECT * FROM contribution_assignments WHERE association_id = :associationId AND member_id = :memberId")
    fun observeAssignmentsForMember(associationId: String, memberId: String): Flow<List<ContributionAssignmentEntity>>

    @Query("SELECT * FROM contribution_assignments WHERE contribution_id = :contributionId AND member_id = :memberId LIMIT 1")
    suspend fun getAssignment(contributionId: String, memberId: String): ContributionAssignmentEntity?

    @Query("DELETE FROM contribution_assignments WHERE contribution_id = :contributionId AND member_id NOT IN (:keepMemberIds)")
    suspend fun deleteUnselectedAssignments(contributionId: String, keepMemberIds: List<String>)
}

@Dao
interface PaymentDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(payment: PaymentEntity)

    @Update
    suspend fun update(payment: PaymentEntity)

    @Query("SELECT * FROM payments WHERE association_id = :associationId ORDER BY payment_date DESC, created_at DESC")
    fun observeByAssociation(associationId: String): Flow<List<PaymentEntity>>

    @Query("SELECT * FROM payments WHERE association_id = :associationId AND member_id = :memberId ORDER BY payment_date DESC, created_at DESC")
    fun observeByMember(associationId: String, memberId: String): Flow<List<PaymentEntity>>

    @Query("SELECT * FROM payments WHERE id = :id AND association_id = :associationId LIMIT 1")
    suspend fun getById(associationId: String, id: String): PaymentEntity?

    @Query("SELECT COUNT(*) FROM payments WHERE association_id = :associationId AND UPPER(transaction_reference) = UPPER(:reference) AND transaction_reference != '' AND status != 'CANCELLED'")
    suspend fun countActiveByReference(associationId: String, reference: String): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertReceipt(receipt: PaymentReceiptEntity)

    @Update
    suspend fun updateReceipt(receipt: PaymentReceiptEntity)

    @Query("SELECT * FROM payment_receipts WHERE association_id = :associationId")
    fun observeReceipts(associationId: String): Flow<List<PaymentReceiptEntity>>

    @Query("SELECT * FROM payment_receipts WHERE payment_id = :paymentId LIMIT 1")
    suspend fun getReceiptByPayment(paymentId: String): PaymentReceiptEntity?

    @Query("SELECT COUNT(*) FROM payment_receipts WHERE association_id = :associationId")
    suspend fun countReceiptsByAssociation(associationId: String): Int
}

@Dao
interface FinanceDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCategories(categories: List<ExpenseCategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCategory(category: ExpenseCategoryEntity)

    @Query("SELECT * FROM expense_categories WHERE association_id = :associationId ORDER BY name ASC")
    fun observeCategories(associationId: String): Flow<List<ExpenseCategoryEntity>>

    @Query("SELECT * FROM expense_categories WHERE id = :id AND association_id = :associationId LIMIT 1")
    suspend fun getCategoryById(associationId: String, id: String): ExpenseCategoryEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertExpense(expense: ExpenseEntity)

    @Update
    suspend fun updateExpense(expense: ExpenseEntity)

    @Query("SELECT * FROM expenses WHERE association_id = :associationId ORDER BY expense_date DESC, created_at DESC")
    fun observeExpenses(associationId: String): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses WHERE id = :id AND association_id = :associationId LIMIT 1")
    suspend fun getExpenseById(associationId: String, id: String): ExpenseEntity?
}

@Dao
interface NotificationDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(notification: NotificationEntity)

    @Query("SELECT * FROM notifications WHERE association_id = :associationId AND (recipient_profile_id IS NULL OR recipient_profile_id = :profileId) ORDER BY created_at DESC")
    fun observeForUser(associationId: String, profileId: String): Flow<List<NotificationEntity>>

    @Query("UPDATE notifications SET is_read = 1 WHERE id = :id AND association_id = :associationId")
    suspend fun markAsRead(associationId: String, id: String)

    @Query("UPDATE notifications SET is_read = 1 WHERE association_id = :associationId AND (recipient_profile_id IS NULL OR recipient_profile_id = :profileId)")
    suspend fun markAllAsRead(associationId: String, profileId: String)
}

@Dao
interface AuditLogDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(log: AuditLogEntity)

    @Query("SELECT * FROM audit_logs WHERE association_id = :associationId ORDER BY created_at DESC LIMIT 250")
    fun observeByAssociation(associationId: String): Flow<List<AuditLogEntity>>
}

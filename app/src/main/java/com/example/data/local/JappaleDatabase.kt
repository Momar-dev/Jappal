package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ProfileEntity::class,
        AssociationEntity::class,
        MembershipEntity::class,
        AssociationMemberEntity::class,
        ContributionEntity::class,
        ContributionAssignmentEntity::class,
        PaymentEntity::class,
        PaymentReceiptEntity::class,
        ExpenseCategoryEntity::class,
        ExpenseEntity::class,
        NotificationEntity::class,
        AuditLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class JappaleDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
    abstract fun associationDao(): AssociationDao
    abstract fun membershipDao(): MembershipDao
    abstract fun memberDao(): MemberDao
    abstract fun contributionDao(): ContributionDao
    abstract fun paymentDao(): PaymentDao
    abstract fun financeDao(): FinanceDao
    abstract fun notificationDao(): NotificationDao
    abstract fun auditLogDao(): AuditLogDao

    companion object {
        @Volatile
        private var instance: JappaleDatabase? = null

        fun getInstance(context: Context): JappaleDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    JappaleDatabase::class.java,
                    "jappale.db"
                )
                    .fallbackToDestructiveMigration(false)
                    .build()
                    .also { instance = it }
            }
        }
    }
}

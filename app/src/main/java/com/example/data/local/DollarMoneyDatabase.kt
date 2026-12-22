package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.dao.CourseDao
import com.example.data.local.dao.EnrollmentDao
import com.example.data.local.dao.ReferralDao
import com.example.data.local.dao.UserDao
import com.example.data.local.entity.BankAccountEntity
import com.example.data.local.entity.CourseEntity
import com.example.data.local.entity.EnrollmentEntity
import com.example.data.local.entity.LessonEntity
import com.example.data.local.entity.LessonProgressEntity
import com.example.data.local.entity.ReferralLevelEntity
import com.example.data.local.entity.UserEntity
import com.example.data.local.entity.WalletTransactionEntity
import com.example.data.local.entity.WithdrawalRequestEntity

@Database(
    entities = [
        UserEntity::class,
        CourseEntity::class,
        LessonEntity::class,
        EnrollmentEntity::class,
        WalletTransactionEntity::class,
        LessonProgressEntity::class,
        BankAccountEntity::class,
        WithdrawalRequestEntity::class,
        ReferralLevelEntity::class
    ],
    version = 6,
    exportSchema = false
)
abstract class DollarMoneyDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun courseDao(): CourseDao
    abstract fun enrollmentDao(): EnrollmentDao
    abstract fun referralDao(): ReferralDao

    companion object {
        @Volatile
        private var INSTANCE: DollarMoneyDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE courses ADD COLUMN dailyIncentiveInr INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE enrollments ADD COLUMN dailyIncentiveInr INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE enrollments ADD COLUMN lastCreditedDay INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS wallet_transactions (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        userId INTEGER NOT NULL,
                        courseId TEXT NOT NULL,
                        title TEXT NOT NULL,
                        amountInr INTEGER NOT NULL,
                        creditDay INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_wallet_transactions_userId ON wallet_transactions(userId)"
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS index_wallet_transactions_userId_courseId_creditDay ON wallet_transactions(userId, courseId, creditDay)"
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS bank_accounts (
                        userId INTEGER NOT NULL PRIMARY KEY,
                        bankingName TEXT NOT NULL,
                        accountNumber TEXT NOT NULL,
                        ifscCode TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS withdrawal_requests (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        userId INTEGER NOT NULL,
                        bankingName TEXT NOT NULL,
                        accountNumber TEXT NOT NULL,
                        ifscCode TEXT NOT NULL,
                        amountInr INTEGER NOT NULL,
                        status TEXT NOT NULL,
                        referenceId TEXT NOT NULL,
                        requestedAt INTEGER NOT NULL,
                        processedAt INTEGER
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_withdrawal_requests_userId ON withdrawal_requests(userId)"
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE enrollments ADD COLUMN utrNumber TEXT NOT NULL DEFAULT ''"
                )
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE users ADD COLUMN referralCode TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE users ADD COLUMN referredByUserId INTEGER")
                db.execSQL("ALTER TABLE users ADD COLUMN matrixParentId INTEGER")
                db.execSQL("ALTER TABLE users ADD COLUMN matrixSlot INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    "UPDATE users SET referralCode = 'DM' || (1000 + id) WHERE role = 'MEMBER' AND referralCode = ''"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS referral_levels (
                        levelNumber INTEGER NOT NULL PRIMARY KEY,
                        requiredMembers INTEGER NOT NULL,
                        incentiveInr INTEGER NOT NULL,
                        giftReward TEXT NOT NULL DEFAULT ''
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE enrollments ADD COLUMN status TEXT NOT NULL DEFAULT 'APPROVED'"
                )
            }
        }

        fun getInstance(context: Context): DollarMoneyDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DollarMoneyDatabase::class.java,
                    "dollar_money.db"
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6
                    )
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

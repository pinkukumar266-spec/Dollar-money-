package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "users",
    indices = [
        Index(value = ["email"], unique = true),
        Index(value = ["mobile"], unique = true)
    ]
)
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fullName: String,
    val email: String? = null,
    val mobile: String? = null,
    val passwordHash: String,
    val role: String, // "MEMBER" or "ADMIN"
    val createdAt: Long = System.currentTimeMillis(),
    val referralCode: String = "",
    val referredByUserId: Long? = null,
    val matrixParentId: Long? = null,
    val matrixSlot: Int = 0
)

@Entity(tableName = "courses")
data class CourseEntity(
    @PrimaryKey val id: String,
    val orderIndex: Int,
    val titleHindi: String,
    val titleEnglish: String,
    val subtitleHindi: String,
    val descriptionHindi: String,
    val priceInr: Int,
    val durationHindi: String,
    val levelHindi: String,
    val instructorName: String,
    val highlightsHindi: String,
    val dailyIncentiveInr: Int = 0
)

@Entity(
    tableName = "lessons",
    indices = [Index(value = ["courseId"])]
)
data class LessonEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val courseId: String,
    val lessonNumber: Int,
    val titleHindi: String,
    val durationMinutes: Int,
    val isFreePreview: Boolean,
    val summaryHindi: String,
    val contentHindi: String,
    val actionTaskHindi: String
)

@Entity(
    tableName = "enrollments",
    indices = [
        Index(value = ["userId"]),
        Index(value = ["courseId"]),
        Index(value = ["userId", "courseId"], unique = true)
    ]
)
data class EnrollmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val courseId: String,
    val amountPaidInr: Int,
    val paymentMethod: String,
    val transactionRef: String,
    val utrNumber: String = "",
    val purchasedAt: Long = System.currentTimeMillis(),
    val dailyIncentiveInr: Int = 0,
    val lastCreditedDay: Long = 0,
    val status: String = "APPROVED" // "PENDING", "APPROVED", "REJECTED"
)

@Entity(
    tableName = "wallet_transactions",
    indices = [
        Index(value = ["userId"]),
        Index(value = ["userId", "courseId", "creditDay"], unique = true)
    ]
)
data class WalletTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val courseId: String,
    val title: String,
    val amountInr: Int,
    val creditDay: Long,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "lesson_progress",
    primaryKeys = ["userId", "lessonId"],
    indices = [Index(value = ["userId", "courseId"])]
)
data class LessonProgressEntity(
    val userId: Long,
    val courseId: String,
    val lessonId: Long,
    val completedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "bank_accounts")
data class BankAccountEntity(
    @PrimaryKey val userId: Long,
    val bankingName: String,
    val accountNumber: String,
    val ifscCode: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "withdrawal_requests",
    indices = [Index(value = ["userId"])]
)
data class WithdrawalRequestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val bankingName: String,
    val accountNumber: String,
    val ifscCode: String,
    val amountInr: Int,
    val status: String, // "PENDING", "APPROVED", "REJECTED"
    val referenceId: String,
    val requestedAt: Long = System.currentTimeMillis(),
    val processedAt: Long? = null
)

@Entity(tableName = "referral_levels")
data class ReferralLevelEntity(
    @PrimaryKey val levelNumber: Int,
    val requiredMembers: Int,
    val incentiveInr: Int,
    val giftReward: String = ""
)

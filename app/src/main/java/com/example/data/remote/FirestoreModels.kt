package com.example.data.remote

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class CloudCourseDoc(
    @DocumentId val id: String = "",
    val titleEnglish: String = "",
    val titleHindi: String = "",
    val subtitleHindi: String = "",
    val descriptionHindi: String = "",
    val highlightsHindi: String = "",
    val priceInr: Int = 0,
    val dailyIncentiveInr: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudLessonDoc(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val lessonNumber: Int = 1,
    val titleHindi: String = "",
    val durationMinutes: Int = 15,
    val summaryHindi: String = "",
    val contentHindi: String = "",
    val actionTaskHindi: String = "",
    val freePreview: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudReferralLevelDoc(
    @DocumentId val id: String = "",
    val levelNumber: Int = 1,
    val requiredMembers: Int = 20,
    val incentiveInr: Int = 0,
    val giftReward: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudReferralSettingsDoc(
    @DocumentId val id: String = "",
    val directReferralBonusInr: Int = 100,
    val updatedByUid: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudAdminLockDoc(
    @DocumentId val id: String = "",
    val locked: Boolean = false,
    val adminUid: String = "",
    val adminName: String = "",
    val adminContact: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudBroadcastUpdateDoc(
    @DocumentId val id: String = "",
    val title: String = "",
    val message: String = "",
    val category: String = "ANNOUNCEMENT",
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudMemberDirectoryDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val localMemberId: Long = 0L,
    val fullName: String = "",
    val referralCode: String = "",
    val referredByCode: String? = null,
    val matrixParentCode: String? = null,
    val matrixSlot: Int = 0,
    val funded: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudUserDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val contactIdentifier: String = "",
    val role: String = "MEMBER",
    val referralCode: String = "",
    val localUserId: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudEnrollmentDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val courseId: String = "",
    val amountPaidInr: Int = 0,
    val paymentMethod: String = "",
    val transactionRef: String = "",
    val utrNumber: String = "",
    val dailyIncentiveInr: Int = 0,
    val status: String = "APPROVED",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudWalletTxDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val courseId: String = "",
    val title: String = "",
    val amountInr: Int = 0,
    val creditDay: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudBankAccountDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val bankingName: String = "",
    val accountNumber: String = "",
    val ifscCode: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudWithdrawalDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val bankingName: String = "",
    val accountNumber: String = "",
    val ifscCode: String = "",
    val amountInr: Int = 0,
    val status: String = "PENDING",
    val referenceId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class BroadcastUpdateItem(
    val id: String,
    val title: String,
    val message: String,
    val category: String,
    val createdByUid: String,
    val createdAtMillis: Long
)

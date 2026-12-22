package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.data.local.entity.BankAccountEntity
import com.example.data.local.entity.CourseEntity
import com.example.data.local.entity.EnrollmentEntity
import com.example.data.local.entity.LessonEntity
import com.example.data.local.entity.LessonProgressEntity
import com.example.data.local.entity.ReferralLevelEntity
import com.example.data.local.entity.UserEntity
import com.example.data.local.entity.WalletTransactionEntity
import com.example.data.local.entity.WithdrawalRequestEntity
import kotlinx.coroutines.flow.Flow

data class EnrollmentWithDetails(
    val enrollmentId: Long,
    val userId: Long,
    val memberName: String,
    val memberContact: String,
    val courseId: String,
    val courseTitleHindi: String,
    val amountPaidInr: Int,
    val paymentMethod: String,
    val transactionRef: String,
    val utrNumber: String,
    val purchasedAt: Long,
    val dailyIncentiveInr: Int,
    val status: String
)

data class WithdrawalWithMember(
    val withdrawalId: Long,
    val userId: Long,
    val memberName: String,
    val memberContact: String,
    val bankingName: String,
    val accountNumber: String,
    val ifscCode: String,
    val amountInr: Int,
    val status: String,
    val referenceId: String,
    val requestedAt: Long,
    val processedAt: Long?
)

@Dao
interface UserDao {
    @Query("SELECT EXISTS(SELECT 1 FROM users WHERE role = 'ADMIN')")
    fun observeHasAdmin(): Flow<Boolean>

    @Query("SELECT COUNT(*) FROM users WHERE role = 'ADMIN'")
    suspend fun countAdmins(): Int

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    fun observeUserById(id: Long): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getUserById(id: Long): UserEntity?

    @Query("SELECT * FROM users WHERE (email = :identifier OR mobile = :identifier) LIMIT 1")
    suspend fun findByIdentifier(identifier: String): UserEntity?

    @Query("SELECT * FROM users WHERE (email = :identifier OR mobile = :identifier) AND id != :excludeUserId LIMIT 1")
    suspend fun findByIdentifierExcludingUser(identifier: String, excludeUserId: Long): UserEntity?

    @Query("SELECT * FROM users WHERE role = 'MEMBER' ORDER BY createdAt DESC")
    fun observeMembers(): Flow<List<UserEntity>>

    @Query("SELECT * FROM users WHERE role = 'MEMBER' ORDER BY createdAt ASC, id ASC")
    suspend fun getAllMembersOrderedAsc(): List<UserEntity>

    @Query("SELECT * FROM users WHERE UPPER(referralCode) = UPPER(:code) AND role = 'MEMBER' LIMIT 1")
    suspend fun findMemberByReferralCode(code: String): UserEntity?

    @Query("SELECT * FROM users WHERE UPPER(referralCode) = UPPER(:code) AND role = 'MEMBER' AND id != :excludeUserId LIMIT 1")
    suspend fun findMemberByReferralCodeExcludingUser(code: String, excludeUserId: Long): UserEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: UserEntity): Long

    @Query("UPDATE users SET referralCode = :referralCode WHERE id = :userId")
    suspend fun updateReferralCode(userId: Long, referralCode: String)

    @Query(
        """
        UPDATE users
        SET referralCode = :referralCode,
            referredByUserId = :referredByUserId,
            matrixParentId = :matrixParentId,
            matrixSlot = :matrixSlot
        WHERE id = :userId AND role = 'MEMBER'
        """
    )
    suspend fun updateMemberNetworkPlacement(
        userId: Long,
        referralCode: String,
        referredByUserId: Long?,
        matrixParentId: Long?,
        matrixSlot: Int
    )

    @Query("UPDATE users SET passwordHash = :newHash WHERE id = :userId")
    suspend fun updatePasswordHash(userId: Long, newHash: String)

    @Query("SELECT * FROM users WHERE role = 'ADMIN' LIMIT 1")
    suspend fun getAdminUser(): UserEntity?

    @Query("UPDATE users SET fullName = :fullName, email = :email, mobile = :mobile WHERE id = :userId AND role = 'MEMBER'")
    suspend fun updateMemberDetails(userId: Long, fullName: String, email: String?, mobile: String?)

    @Query(
        """
        UPDATE users
        SET fullName = :fullName,
            referralCode = :referralCode,
            referredByUserId = :referredByUserId,
            matrixParentId = :matrixParentId,
            matrixSlot = :matrixSlot
        WHERE id = :userId
        """
    )
    suspend fun updateUserFromCloud(
        userId: Long,
        fullName: String,
        referralCode: String,
        referredByUserId: Long?,
        matrixParentId: Long?,
        matrixSlot: Int
    )

    @Query("DELETE FROM enrollments WHERE userId = :userId")
    suspend fun deleteEnrollmentsForUser(userId: Long)

    @Query("DELETE FROM wallet_transactions WHERE userId = :userId")
    suspend fun deleteWalletTransactionsForUser(userId: Long)

    @Query("DELETE FROM lesson_progress WHERE userId = :userId")
    suspend fun deleteLessonProgressForUser(userId: Long)

    @Query("DELETE FROM bank_accounts WHERE userId = :userId")
    suspend fun deleteBankAccountForUser(userId: Long)

    @Query("DELETE FROM withdrawal_requests WHERE userId = :userId")
    suspend fun deleteWithdrawalsForUser(userId: Long)

    @Query("DELETE FROM users WHERE id = :userId AND role = 'MEMBER'")
    suspend fun deleteMemberUserRow(userId: Long)

    @Transaction
    suspend fun deleteMemberCascade(userId: Long) {
        deleteEnrollmentsForUser(userId)
        deleteWalletTransactionsForUser(userId)
        deleteLessonProgressForUser(userId)
        deleteBankAccountForUser(userId)
        deleteWithdrawalsForUser(userId)
        deleteMemberUserRow(userId)
    }

    @Transaction
    suspend fun registerAdminOnce(admin: UserEntity): Long? {
        if (countAdmins() > 0) {
            return null
        }
        return insertUser(admin)
    }
}

@Dao
interface CourseDao {
    @Query("SELECT * FROM courses ORDER BY orderIndex ASC")
    fun observeAllCourses(): Flow<List<CourseEntity>>

    @Query("SELECT COUNT(*) FROM courses")
    suspend fun countCourses(): Int

    @Query("SELECT id FROM courses")
    suspend fun getExistingCourseIds(): List<String>

    @Query("SELECT * FROM courses WHERE id = :courseId LIMIT 1")
    suspend fun getCourseById(courseId: String): CourseEntity?

    @Query("SELECT * FROM courses ORDER BY orderIndex ASC")
    suspend fun getAllCoursesList(): List<CourseEntity>

    @Query("SELECT COALESCE(MAX(orderIndex), 0) FROM courses")
    suspend fun getMaxCourseOrderIndex(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCourses(courses: List<CourseEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCourse(course: CourseEntity)

    @Query("UPDATE courses SET priceInr = :priceInr, dailyIncentiveInr = :dailyIncentiveInr WHERE id = :courseId")
    suspend fun updateCoursePlan(courseId: String, priceInr: Int, dailyIncentiveInr: Int)

    @Query(
        """
        UPDATE courses
        SET titleEnglish = :titleEnglish,
            titleHindi = :titleHindi,
            subtitleHindi = :subtitleHindi,
            priceInr = :priceInr,
            dailyIncentiveInr = :dailyIncentiveInr
        WHERE id = :courseId
        """
    )
    suspend fun updateCourseDetails(
        courseId: String,
        titleEnglish: String,
        titleHindi: String,
        subtitleHindi: String,
        priceInr: Int,
        dailyIncentiveInr: Int
    )

    @Query("DELETE FROM courses WHERE id = :courseId")
    suspend fun deleteCourseById(courseId: String)

    @Query("DELETE FROM lessons WHERE courseId = :courseId")
    suspend fun deleteLessonsByCourseId(courseId: String)

    @Query("DELETE FROM enrollments WHERE courseId = :courseId")
    suspend fun deleteEnrollmentsByCourseId(courseId: String)

    @Query("DELETE FROM lesson_progress WHERE courseId = :courseId")
    suspend fun deleteProgressByCourseId(courseId: String)

    @Transaction
    suspend fun deleteCourseCascade(courseId: String) {
        deleteProgressByCourseId(courseId)
        deleteLessonsByCourseId(courseId)
        deleteEnrollmentsByCourseId(courseId)
        deleteCourseById(courseId)
    }

    @Query("SELECT * FROM lessons WHERE courseId = :courseId ORDER BY lessonNumber ASC")
    fun observeLessonsForCourse(courseId: String): Flow<List<LessonEntity>>

    @Query("SELECT * FROM lessons ORDER BY courseId, lessonNumber ASC")
    fun observeAllLessons(): Flow<List<LessonEntity>>

    @Query("SELECT * FROM lessons ORDER BY courseId, lessonNumber ASC")
    suspend fun getAllLessonsList(): List<LessonEntity>

    @Query("SELECT * FROM lessons WHERE id = :lessonId LIMIT 1")
    suspend fun getLessonById(lessonId: Long): LessonEntity?

    @Query("SELECT * FROM lessons WHERE courseId = :courseId AND lessonNumber = :lessonNumber LIMIT 1")
    suspend fun findLesson(courseId: String, lessonNumber: Int): LessonEntity?

    @Query("SELECT COALESCE(MAX(lessonNumber), 0) FROM lessons WHERE courseId = :courseId")
    suspend fun getMaxLessonNumber(courseId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLessons(lessons: List<LessonEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLesson(lesson: LessonEntity): Long

    @Query(
        """
        UPDATE lessons
        SET titleHindi = :titleHindi,
            durationMinutes = :durationMinutes,
            summaryHindi = :summaryHindi,
            contentHindi = :contentHindi,
            actionTaskHindi = :actionTaskHindi,
            isFreePreview = :isFreePreview
        WHERE id = :lessonId
        """
    )
    suspend fun updateLesson(
        lessonId: Long,
        titleHindi: String,
        durationMinutes: Int,
        summaryHindi: String,
        contentHindi: String,
        actionTaskHindi: String,
        isFreePreview: Boolean
    )

    @Query("DELETE FROM lesson_progress WHERE lessonId = :lessonId")
    suspend fun deleteProgressByLessonId(lessonId: Long)

    @Query("DELETE FROM lessons WHERE id = :lessonId")
    suspend fun deleteLessonById(lessonId: Long)

    @Transaction
    suspend fun deleteLessonCascade(lessonId: Long) {
        deleteProgressByLessonId(lessonId)
        deleteLessonById(lessonId)
    }
}

@Dao
interface EnrollmentDao {
    @Query("SELECT * FROM enrollments WHERE userId = :userId ORDER BY purchasedAt DESC")
    fun observeUserEnrollments(userId: Long): Flow<List<EnrollmentEntity>>

    @Query("SELECT * FROM enrollments WHERE userId = :userId ORDER BY purchasedAt DESC")
    suspend fun getUserEnrollmentsList(userId: Long): List<EnrollmentEntity>

    @Query("SELECT * FROM enrollments WHERE id = :enrollmentId LIMIT 1")
    suspend fun getEnrollmentById(enrollmentId: Long): EnrollmentEntity?

    @Query("SELECT * FROM enrollments WHERE userId = :userId AND courseId = :courseId LIMIT 1")
    suspend fun findEnrollment(userId: Long, courseId: String): EnrollmentEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertEnrollment(enrollment: EnrollmentEntity): Long

    @Query("UPDATE enrollments SET dailyIncentiveInr = :dailyIncentiveInr, lastCreditedDay = :lastCreditedDay WHERE id = :enrollmentId")
    suspend fun updateEnrollmentCreditState(
        enrollmentId: Long,
        dailyIncentiveInr: Int,
        lastCreditedDay: Long
    )

    @Query("UPDATE enrollments SET status = :status, lastCreditedDay = :lastCreditedDay WHERE id = :enrollmentId")
    suspend fun updateEnrollmentStatus(
        enrollmentId: Long,
        status: String,
        lastCreditedDay: Long
    )

    @Query("UPDATE enrollments SET dailyIncentiveInr = :dailyIncentiveInr WHERE courseId = :courseId")
    suspend fun updateCourseEnrollmentsDailyIncentive(courseId: String, dailyIncentiveInr: Int)

    @Query(
        """
        UPDATE enrollments
        SET amountPaidInr = :amountPaidInr,
            dailyIncentiveInr = :dailyIncentiveInr,
            paymentMethod = :paymentMethod,
            transactionRef = :transactionRef,
            utrNumber = :utrNumber,
            status = :status
        WHERE id = :enrollmentId
        """
    )
    suspend fun updateEnrollmentPaymentAndIncentive(
        enrollmentId: Long,
        amountPaidInr: Int,
        dailyIncentiveInr: Int,
        paymentMethod: String,
        transactionRef: String,
        utrNumber: String,
        status: String
    )

    @Query("DELETE FROM enrollments WHERE id = :enrollmentId")
    suspend fun deleteEnrollmentById(enrollmentId: Long)

    @Query(
        """
        SELECT 
            e.id AS enrollmentId,
            e.userId AS userId,
            u.fullName AS memberName,
            COALESCE(u.mobile, u.email, '') AS memberContact,
            e.courseId AS courseId,
            c.titleHindi AS courseTitleHindi,
            e.amountPaidInr AS amountPaidInr,
            e.paymentMethod AS paymentMethod,
            e.transactionRef AS transactionRef,
            e.utrNumber AS utrNumber,
            e.purchasedAt AS purchasedAt,
            e.dailyIncentiveInr AS dailyIncentiveInr,
            e.status AS status
        FROM enrollments e
        INNER JOIN users u ON e.userId = u.id
        INNER JOIN courses c ON e.courseId = c.id
        ORDER BY CASE WHEN e.status = 'PENDING' THEN 0 ELSE 1 END, e.purchasedAt DESC
        """
    )
    fun observeAllEnrollmentsWithDetails(): Flow<List<EnrollmentWithDetails>>

    @Query("SELECT * FROM wallet_transactions WHERE userId = :userId ORDER BY creditDay DESC, createdAt DESC")
    fun observeWalletTransactions(userId: Long): Flow<List<WalletTransactionEntity>>

    @Query("SELECT * FROM wallet_transactions ORDER BY createdAt DESC")
    fun observeAllWalletTransactions(): Flow<List<WalletTransactionEntity>>

    @Query("SELECT COALESCE(SUM(amountInr), 0) FROM wallet_transactions WHERE userId = :userId")
    suspend fun getTotalCreditedAmount(userId: Long): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertWalletTransaction(tx: WalletTransactionEntity): Long

    @Query("SELECT * FROM bank_accounts WHERE userId = :userId LIMIT 1")
    fun observeBankAccount(userId: Long): Flow<BankAccountEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBankAccount(bankAccount: BankAccountEntity)

    @Query("SELECT * FROM withdrawal_requests WHERE userId = :userId ORDER BY requestedAt DESC")
    fun observeUserWithdrawals(userId: Long): Flow<List<WithdrawalRequestEntity>>

    @Query("SELECT COALESCE(SUM(amountInr), 0) FROM withdrawal_requests WHERE userId = :userId AND status != 'REJECTED'")
    suspend fun getReservedWithdrawalsAmount(userId: Long): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertWithdrawalRequest(request: WithdrawalRequestEntity): Long

    @Query("SELECT * FROM withdrawal_requests WHERE id = :withdrawalId LIMIT 1")
    suspend fun getWithdrawalById(withdrawalId: Long): WithdrawalRequestEntity?

    @Query("SELECT * FROM withdrawal_requests WHERE referenceId = :referenceId LIMIT 1")
    suspend fun findWithdrawalByReference(referenceId: String): WithdrawalRequestEntity?

    @Query("UPDATE withdrawal_requests SET status = :status, processedAt = :processedAt WHERE id = :withdrawalId")
    suspend fun updateWithdrawalStatus(withdrawalId: Long, status: String, processedAt: Long)

    @Query(
        """
        UPDATE withdrawal_requests
        SET bankingName = :bankingName,
            accountNumber = :accountNumber,
            ifscCode = :ifscCode,
            amountInr = :amountInr,
            status = :status,
            processedAt = :processedAt
        WHERE id = :withdrawalId
        """
    )
    suspend fun updateWithdrawalDetails(
        withdrawalId: Long,
        bankingName: String,
        accountNumber: String,
        ifscCode: String,
        amountInr: Int,
        status: String,
        processedAt: Long?
    )

    @Query("DELETE FROM withdrawal_requests WHERE id = :withdrawalId")
    suspend fun deleteWithdrawalById(withdrawalId: Long)

    @Transaction
    suspend fun submitWithdrawalAtomic(
        request: WithdrawalRequestEntity,
        bankAccount: BankAccountEntity
    ): Long? {
        val totalCredited = getTotalCreditedAmount(request.userId)
        val totalReserved = getReservedWithdrawalsAmount(request.userId)
        val available = totalCredited - totalReserved
        if (request.amountInr <= 0 || request.amountInr > available) {
            return null
        }
        upsertBankAccount(bankAccount)
        return insertWithdrawalRequest(request)
    }

    @Query(
        """
        SELECT
            w.id AS withdrawalId,
            w.userId AS userId,
            u.fullName AS memberName,
            COALESCE(u.mobile, u.email, '') AS memberContact,
            w.bankingName AS bankingName,
            w.accountNumber AS accountNumber,
            w.ifscCode AS ifscCode,
            w.amountInr AS amountInr,
            w.status AS status,
            w.referenceId AS referenceId,
            w.requestedAt AS requestedAt,
            w.processedAt AS processedAt
        FROM withdrawal_requests w
        INNER JOIN users u ON w.userId = u.id
        ORDER BY w.requestedAt DESC
        """
    )
    fun observeAllWithdrawalsWithMembers(): Flow<List<WithdrawalWithMember>>

    @Query("SELECT DISTINCT userId FROM enrollments WHERE status = 'APPROVED'")
    fun observeFundedMemberIds(): Flow<List<Long>>

    @Query("SELECT COUNT(*) FROM enrollments WHERE userId = :userId AND status = 'APPROVED'")
    suspend fun countUserEnrollments(userId: Long): Int

    @Query("SELECT * FROM lesson_progress WHERE userId = :userId")
    fun observeUserProgress(userId: Long): Flow<List<LessonProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun markLessonCompleted(progress: LessonProgressEntity)

    @Query("DELETE FROM lesson_progress WHERE userId = :userId AND lessonId = :lessonId")
    suspend fun unmarkLessonCompleted(userId: Long, lessonId: Long)
}

@Dao
interface ReferralDao {
    @Query("SELECT * FROM referral_levels ORDER BY levelNumber ASC")
    fun observeAllLevels(): Flow<List<ReferralLevelEntity>>

    @Query("SELECT * FROM referral_levels ORDER BY levelNumber ASC")
    suspend fun getAllLevelsList(): List<ReferralLevelEntity>

    @Query("SELECT COUNT(*) FROM referral_levels")
    suspend fun countLevels(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLevels(levels: List<ReferralLevelEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLevel(level: ReferralLevelEntity)

    @Query("DELETE FROM referral_levels WHERE levelNumber = :levelNumber")
    suspend fun deleteLevelByNumber(levelNumber: Int)

    @Query("DELETE FROM referral_levels")
    suspend fun clearAllLevels()
}

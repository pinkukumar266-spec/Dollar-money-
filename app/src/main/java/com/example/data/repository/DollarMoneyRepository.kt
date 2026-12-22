package com.example.data.repository

import com.example.data.local.CourseSeedData
import com.example.data.local.SessionPreferences
import com.example.data.local.dao.CourseDao
import com.example.data.local.dao.EnrollmentDao
import com.example.data.local.dao.EnrollmentWithDetails
import com.example.data.local.dao.ReferralDao
import com.example.data.local.dao.UserDao
import com.example.data.local.dao.WithdrawalWithMember
import com.example.data.local.entity.BankAccountEntity
import com.example.data.local.entity.CourseEntity
import com.example.data.local.entity.EnrollmentEntity
import com.example.data.local.entity.LessonEntity
import com.example.data.local.entity.LessonProgressEntity
import com.example.data.local.entity.ReferralLevelEntity
import com.example.data.local.entity.UserEntity
import com.example.data.local.entity.WalletTransactionEntity
import com.example.data.local.entity.WithdrawalRequestEntity
import com.example.domain.ReferralMatrixEngine
import com.example.security.BankValidator
import com.example.security.ContactValidator
import com.example.security.PasswordHasher
import com.example.data.remote.CloudSyncRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import java.util.concurrent.TimeUnit

sealed interface AuthResult {
    data class Success(val user: UserEntity) : AuthResult
    data class Error(val message: String) : AuthResult
}

sealed interface ResetLookupResult {
    data class CodeGenerated(
        val userId: Long,
        val accountName: String,
        val maskedContact: String,
        val verificationCode: String
    ) : ResetLookupResult
    data class Error(val message: String) : ResetLookupResult
}

sealed interface PurchaseResult {
    data class Success(val enrollment: EnrollmentEntity) : PurchaseResult
    data class Error(val message: String) : PurchaseResult
}

sealed interface WithdrawalResult {
    data class Success(val request: WithdrawalRequestEntity) : WithdrawalResult
    data class Error(val message: String) : WithdrawalResult
}

class DollarMoneyRepository(
    private val userDao: UserDao,
    private val courseDao: CourseDao,
    private val enrollmentDao: EnrollmentDao,
    private val referralDao: ReferralDao,
    private val sessionPreferences: SessionPreferences,
    private val cloudSync: CloudSyncRepository? = null
) {
    companion object {
        const val ROLE_MEMBER = "MEMBER"
        const val ROLE_ADMIN = "ADMIN"
        const val WITHDRAWAL_PENDING = "PENDING"
        const val WITHDRAWAL_APPROVED = "APPROVED"
        const val WITHDRAWAL_REJECTED = "REJECTED"
        const val ENROLLMENT_PENDING = "PENDING"
        const val ENROLLMENT_APPROVED = "APPROVED"
        const val ENROLLMENT_REJECTED = "REJECTED"
        private const val CATALOG_SEED_VERSION = 4
        private const val REFERRAL_LEVELS_SEED_VERSION = 1
    }

    val hasAdminAccount: Flow<Boolean> = userDao.observeHasAdmin()
    val allCourses: Flow<List<CourseEntity>> = courseDao.observeAllCourses()
    val allLessons: Flow<List<LessonEntity>> = courseDao.observeAllLessons()
    val allMembers: Flow<List<UserEntity>> = userDao.observeMembers()
    val allEnrollmentsWithDetails: Flow<List<EnrollmentWithDetails>> =
        enrollmentDao.observeAllEnrollmentsWithDetails()
    val allWithdrawalsWithMembers: Flow<List<WithdrawalWithMember>> =
        enrollmentDao.observeAllWithdrawalsWithMembers()
    val allWalletTransactions: Flow<List<WalletTransactionEntity>> =
        enrollmentDao.observeAllWalletTransactions()
    val allReferralLevels: Flow<List<ReferralLevelEntity>> =
        referralDao.observeAllLevels()
    val directReferralBonusInr: Flow<Int> = sessionPreferences.directReferralBonusFlow
    val fundedMemberIds: Flow<List<Long>> = enrollmentDao.observeFundedMemberIds()

    @OptIn(ExperimentalCoroutinesApi::class)
    val currentUser: Flow<UserEntity?> = sessionPreferences.activeUserIdFlow.flatMapLatest { id ->
        if (id == null) flowOf(null) else userDao.observeUserById(id)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val currentUserEnrollments: Flow<List<EnrollmentEntity>> =
        sessionPreferences.activeUserIdFlow.flatMapLatest { id ->
            if (id == null) flowOf(emptyList()) else enrollmentDao.observeUserEnrollments(id)
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    val currentUserWalletTransactions: Flow<List<WalletTransactionEntity>> =
        sessionPreferences.activeUserIdFlow.flatMapLatest { id ->
            if (id == null) flowOf(emptyList()) else enrollmentDao.observeWalletTransactions(id)
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    val currentUserBankAccount: Flow<BankAccountEntity?> =
        sessionPreferences.activeUserIdFlow.flatMapLatest { id ->
            if (id == null) flowOf(null) else enrollmentDao.observeBankAccount(id)
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    val currentUserWithdrawals: Flow<List<WithdrawalRequestEntity>> =
        sessionPreferences.activeUserIdFlow.flatMapLatest { id ->
            if (id == null) flowOf(emptyList()) else enrollmentDao.observeUserWithdrawals(id)
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    val currentUserProgress: Flow<List<LessonProgressEntity>> =
        sessionPreferences.activeUserIdFlow.flatMapLatest { id ->
            if (id == null) flowOf(emptyList()) else enrollmentDao.observeUserProgress(id)
        }

    suspend fun ensureCoursesSeeded() {
        val seedVersion = sessionPreferences.getCatalogSeedVersion()
        if (seedVersion >= CATALOG_SEED_VERSION && courseDao.countCourses() > 0) {
            return
        }

        val existingIds = courseDao.getExistingCourseIds().toSet()
        for (course in CourseSeedData.courses) {
            if (existingIds.contains(course.id)) {
                courseDao.updateCoursePlan(
                    courseId = course.id,
                    priceInr = course.priceInr,
                    dailyIncentiveInr = course.dailyIncentiveInr
                )
            }
        }
        val missingCourses = CourseSeedData.courses.filter { !existingIds.contains(it.id) }
        if (missingCourses.isNotEmpty()) {
            courseDao.insertCourses(missingCourses)
            val missingCourseIds = missingCourses.map { it.id }.toSet()
            val missingLessons = CourseSeedData.lessons.filter { missingCourseIds.contains(it.courseId) }
            if (missingLessons.isNotEmpty()) {
                courseDao.insertLessons(missingLessons)
            }
        }
        sessionPreferences.setCatalogSeedVersion(CATALOG_SEED_VERSION)
        ensureReferralSystemSeeded()
    }

    suspend fun ensureReferralSystemSeeded() {
        val levelSeedVersion = sessionPreferences.getReferralLevelsSeedVersion()
        if (levelSeedVersion < REFERRAL_LEVELS_SEED_VERSION || referralDao.countLevels() == 0) {
            if (levelSeedVersion < REFERRAL_LEVELS_SEED_VERSION) {
                referralDao.insertLevels(ReferralMatrixEngine.defaultLevels)
                sessionPreferences.setReferralLevelsSeedVersion(REFERRAL_LEVELS_SEED_VERSION)
            }
        }
        // Backfill referral codes for any existing members created before v5
        val existingMembers = userDao.getAllMembersOrderedAsc()
        for (member in existingMembers) {
            if (member.referralCode.isBlank()) {
                userDao.updateReferralCode(
                    member.id,
                    ReferralMatrixEngine.defaultReferralCodeForUser(member.id)
                )
            }
        }
    }

    suspend fun registerMember(
        fullName: String,
        emailOrMobile: String,
        password: String,
        referralCodeInput: String = ""
    ): AuthResult {
        val cleanName = fullName.trim()
        if (cleanName.length < 2) {
            return AuthResult.Error("Please enter your full name (at least 2 characters).")
        }
        if (password.length < 6) {
            return AuthResult.Error("Password must be at least 6 characters long.")
        }

        val parsed = ContactValidator.parseEmailOrMobile(emailOrMobile)
        val email: String?
        val mobile: String?
        val normalizedKey: String

        when (parsed) {
            is ContactValidator.ParsedContact.Email -> {
                email = parsed.normalized
                mobile = null
                normalizedKey = parsed.normalized
            }
            is ContactValidator.ParsedContact.Mobile -> {
                email = null
                mobile = parsed.normalized
                normalizedKey = parsed.normalized
            }
            ContactValidator.ParsedContact.Invalid -> {
                return AuthResult.Error("Please enter a valid Email ID or 10-digit Mobile Number.")
            }
        }

        if (userDao.findByIdentifier(normalizedKey) != null) {
            return AuthResult.Error("An account with this Email or Mobile Number already exists. Please log in.")
        }

        val parsedReferralCode = ReferralMatrixEngine.parseReferralCode(referralCodeInput)
        val sponsor: UserEntity? = if (parsedReferralCode.isNotEmpty()) {
            userDao.findMemberByReferralCode(parsedReferralCode)
                ?: return AuthResult.Error(
                    "Invalid Referral Code ($parsedReferralCode). Please check the link/code or leave it blank."
                )
        } else {
            null
        }

        // Compute 1-to-3 matrix placement so every new member supports uplines in 1 -> 3 -> 9 -> 27 order
        val allMembers = userDao.getAllMembersOrderedAsc()
        val matrixRootId = sponsor?.id ?: allMembers.firstOrNull()?.id
        val placement = if (matrixRootId != null) {
            ReferralMatrixEngine.findNextMatrixSlot(matrixRootId, allMembers)
        } else {
            null
        }

        val user = UserEntity(
            fullName = cleanName,
            email = email,
            mobile = mobile,
            passwordHash = PasswordHasher.hashPassword(password),
            role = ROLE_MEMBER,
            referralCode = "",
            referredByUserId = sponsor?.id,
            matrixParentId = placement?.first,
            matrixSlot = placement?.second ?: 0
        )
        val newId = userDao.insertUser(user)
        var generatedCode = ReferralMatrixEngine.defaultReferralCodeForUser(newId)
        while (userDao.findMemberByReferralCodeExcludingUser(generatedCode, newId) != null) {
            generatedCode = "DM${newId + (10..99).random()}R${(10..99).random()}"
        }
        userDao.updateReferralCode(newId, generatedCode)

        val created = userDao.getUserById(newId) ?: user.copy(id = newId, referralCode = generatedCode)
        syncMemberToCloud(created, funded = false)
        syncLevelRewardsForUplines(created.id)
        sessionPreferences.setActiveUserId(created.id)
        return AuthResult.Success(created)
    }

    private suspend fun syncMemberToCloud(
        member: UserEntity,
        funded: Boolean? = null
    ) {
        val cs = cloudSync ?: return
        val sponsorCode = member.referredByUserId?.let { userDao.getUserById(it)?.referralCode }
        val matrixParentCode = member.matrixParentId?.let { userDao.getUserById(it)?.referralCode }
        val isFunded = funded ?: (enrollmentDao.countUserEnrollments(member.id) > 0)
        cs.syncUserProfile(member)
        cs.syncMemberDirectoryEntry(
            member = member,
            sponsorCode = sponsorCode,
            matrixParentCode = matrixParentCode,
            funded = isFunded
        )
    }

    suspend fun registerAdminOnce(
        fullName: String,
        emailOrMobile: String,
        password: String,
        cloudAdminLocked: Boolean = false
    ): AuthResult {
        val cleanName = fullName.trim()
        if (cleanName.length < 2) {
            return AuthResult.Error("Please enter the Admin full name.")
        }
        if (password.length < 6) {
            return AuthResult.Error("Admin password must be at least 6 characters long.")
        }

        val parsed = ContactValidator.parseEmailOrMobile(emailOrMobile)
        val email: String?
        val mobile: String?
        val normalizedKey: String

        when (parsed) {
            is ContactValidator.ParsedContact.Email -> {
                email = parsed.normalized
                mobile = null
                normalizedKey = parsed.normalized
            }
            is ContactValidator.ParsedContact.Mobile -> {
                email = null
                mobile = parsed.normalized
                normalizedKey = parsed.normalized
            }
            ContactValidator.ParsedContact.Invalid -> {
                return AuthResult.Error("Please enter a valid Email ID or 10-digit Mobile Number.")
            }
        }

        if (cloudAdminLocked || userDao.countAdmins() > 0) {
            return AuthResult.Error("Admin ID is locked! It can only be created once and already exists.")
        }

        if (userDao.findByIdentifier(normalizedKey) != null) {
            return AuthResult.Error("This Email or Mobile Number is already registered.")
        }

        val admin = UserEntity(
            fullName = cleanName,
            email = email,
            mobile = mobile,
            passwordHash = PasswordHasher.hashPassword(password),
            role = ROLE_ADMIN
        )
        val insertedId = userDao.registerAdminOnce(admin)
            ?: return AuthResult.Error("Admin ID is permanently locked and cannot be created again.")

        val created = userDao.getUserById(insertedId) ?: admin.copy(id = insertedId)
        cloudSync?.lockSingleAdminInCloud(created)
        cloudSync?.bootstrapDefaultCatalogIfNeeded()
        sessionPreferences.setActiveUserId(created.id)
        return AuthResult.Success(created)
    }

    suspend fun login(
        emailOrMobile: String,
        password: String,
        expectedRole: String
    ): AuthResult {
        if (password.isEmpty()) {
            return AuthResult.Error("Please enter your password.")
        }
        val parsed = ContactValidator.parseEmailOrMobile(emailOrMobile)
        val normalized = when (parsed) {
            is ContactValidator.ParsedContact.Email -> parsed.normalized
            is ContactValidator.ParsedContact.Mobile -> parsed.normalized
            ContactValidator.ParsedContact.Invalid ->
                return AuthResult.Error("Please enter a valid Email ID or 10-digit Mobile Number.")
        }

        val user = userDao.findByIdentifier(normalized)
            ?: return AuthResult.Error("No account found with this Email or Mobile Number.")

        if (user.role != expectedRole) {
            return if (expectedRole == ROLE_ADMIN) {
                AuthResult.Error("This is a Member ID. Please switch to the Member ID tab to log in.")
            } else {
                AuthResult.Error("This is an Admin ID. Please switch to the Admin Panel tab to log in.")
            }
        }

        if (!PasswordHasher.verifyPassword(password, user.passwordHash)) {
            return AuthResult.Error("Incorrect password! Tap 'Forgot Password?' if you need to reset it.")
        }

        sessionPreferences.setActiveUserId(user.id)
        if (user.role == ROLE_MEMBER) {
            syncMemberToCloud(user)
            syncMemberWalletIncentives(user.id)
        } else if (user.role == ROLE_ADMIN) {
            cloudSync?.bootstrapDefaultCatalogIfNeeded()
        }
        return AuthResult.Success(user)
    }

    suspend fun initiateForgotPassword(emailOrMobile: String): ResetLookupResult {
        val parsed = ContactValidator.parseEmailOrMobile(emailOrMobile)
        val normalized = when (parsed) {
            is ContactValidator.ParsedContact.Email -> parsed.normalized
            is ContactValidator.ParsedContact.Mobile -> parsed.normalized
            ContactValidator.ParsedContact.Invalid ->
                return ResetLookupResult.Error("Please enter your registered Email ID or 10-digit Mobile Number.")
        }

        val user = userDao.findByIdentifier(normalized)
            ?: return ResetLookupResult.Error("No account found with this Email or Mobile Number.")

        val masked = if (user.mobile != null) {
            "******" + user.mobile.takeLast(4)
        } else {
            val parts = (user.email ?: "").split("@")
            if (parts.size == 2 && parts[0].length > 2) {
                parts[0].take(2) + "***@" + parts[1]
            } else {
                user.email ?: ""
            }
        }

        return ResetLookupResult.CodeGenerated(
            userId = user.id,
            accountName = user.fullName,
            maskedContact = masked,
            verificationCode = PasswordHasher.generateVerificationCode()
        )
    }

    suspend fun resetPassword(userId: Long, newPassword: String): String? {
        if (newPassword.length < 6) {
            return "New password must be at least 6 characters long."
        }
        val newHash = PasswordHasher.hashPassword(newPassword)
        userDao.updatePasswordHash(userId, newHash)
        return null
    }

    suspend fun purchaseCourse(
        userId: Long,
        course: CourseEntity,
        paymentMethod: String,
        utrNumber: String,
        currentDayEpoch: Long = todayEpochDay()
    ): PurchaseResult {
        val cleanUtr = BankValidator.normalizeUtr(utrNumber)
        if (!BankValidator.isValidUtr(cleanUtr)) {
            return PurchaseResult.Error(
                "Please enter a valid UTR Number (10 to 22 letters/digits, e.g. 12-digit UPI UTR)."
            )
        }

        val dailyRate = if (course.dailyIncentiveInr > 0) {
            course.dailyIncentiveInr
        } else {
            CourseSeedData.dailyIncentiveForCourse(course.id, course.priceInr)
        }

        val existing = enrollmentDao.findEnrollment(userId, course.id)
        if (existing != null) {
            return when (existing.status) {
                ENROLLMENT_APPROVED -> {
                    syncMemberWalletIncentives(userId, currentDayEpoch)
                    PurchaseResult.Success(existing)
                }
                ENROLLMENT_PENDING -> PurchaseResult.Success(existing)
                else -> {
                    // Rejected previously -> allow resubmitting with new UTR for Admin approval
                    val newRef = PasswordHasher.generateTransactionRef()
                    enrollmentDao.updateEnrollmentPaymentAndIncentive(
                        enrollmentId = existing.id,
                        amountPaidInr = course.priceInr,
                        dailyIncentiveInr = dailyRate,
                        paymentMethod = paymentMethod,
                        transactionRef = newRef,
                        utrNumber = cleanUtr,
                        status = ENROLLMENT_PENDING
                    )
                    val resubmitted = existing.copy(
                        amountPaidInr = course.priceInr,
                        dailyIncentiveInr = dailyRate,
                        paymentMethod = paymentMethod,
                        transactionRef = newRef,
                        utrNumber = cleanUtr,
                        status = ENROLLMENT_PENDING
                    )
                    cloudSync?.syncEnrollment(resubmitted)
                    PurchaseResult.Success(resubmitted)
                }
            }
        }

        val enrollment = EnrollmentEntity(
            userId = userId,
            courseId = course.id,
            amountPaidInr = course.priceInr,
            paymentMethod = paymentMethod,
            transactionRef = PasswordHasher.generateTransactionRef(),
            utrNumber = cleanUtr,
            dailyIncentiveInr = dailyRate,
            lastCreditedDay = 0L,
            status = ENROLLMENT_PENDING
        )
        val id = enrollmentDao.insertEnrollment(enrollment)
        if (id == -1L) {
            val retry = enrollmentDao.findEnrollment(userId, course.id)
            if (retry != null) return PurchaseResult.Success(retry)
            return PurchaseResult.Error("Could not submit course fund deposit request. Please try again.")
        }

        val savedEnrollment = enrollment.copy(id = id)
        cloudSync?.syncEnrollment(savedEnrollment)

        return PurchaseResult.Success(savedEnrollment)
    }

    private suspend fun creditDirectReferralCommissionIfEligible(depositingMemberId: Long) {
        val member = userDao.getUserById(depositingMemberId) ?: return
        val sponsorId = member.referredByUserId ?: return
        if (enrollmentDao.countUserEnrollments(depositingMemberId) <= 0) return

        val sponsor = userDao.getUserById(sponsorId) ?: return
        if (sponsor.role != ROLE_MEMBER) return

        val commissionInr = sessionPreferences.getDirectReferralBonusInr()
        if (commissionInr <= 0) return

        val tx = WalletTransactionEntity(
            userId = sponsor.id,
            courseId = "referral_direct_${member.id}",
            title = "Direct Referral Commission • ${member.fullName} (${member.referralCode})",
            amountInr = commissionInr,
            creditDay = 1L
        )
        enrollmentDao.insertWalletTransaction(tx)
        syncOwnedOrAdminWalletTx(tx)
    }

    suspend fun claimReferralAndLevelRewardsForMember(
        memberId: Long,
        fundedMemberIds: Set<Long>
    ) {
        val member = userDao.getUserById(memberId) ?: return
        if (member.role != ROLE_MEMBER) return
        val allMembers = userDao.getAllMembersOrderedAsc()
        val levels = referralDao.getAllLevelsList()

        val commissionInr = sessionPreferences.getDirectReferralBonusInr()
        if (commissionInr > 0) {
            val directReferrals = allMembers.filter { it.referredByUserId == memberId }
            for (referral in directReferrals) {
                val isFunded = fundedMemberIds.contains(referral.id) ||
                    enrollmentDao.countUserEnrollments(referral.id) > 0
                if (isFunded) {
                    val tx = WalletTransactionEntity(
                        userId = memberId,
                        courseId = "referral_direct_${referral.id}",
                        title = "Direct Referral Commission • ${referral.fullName} (${referral.referralCode})",
                        amountInr = commissionInr,
                        creditDay = 1L
                    )
                    val inserted = enrollmentDao.insertWalletTransaction(tx)
                    if (inserted != -1L) {
                        syncOwnedOrAdminWalletTx(tx)
                    }
                }
            }
        }
        if (levels.isNotEmpty()) {
            creditUnlockedLevelsForMember(memberId, allMembers, levels)
        }
    }

    private suspend fun syncOwnedOrAdminWalletTx(tx: WalletTransactionEntity) {
        val cs = cloudSync ?: return
        val activeId = sessionPreferences.getActiveUserId()
        val isAdminActive = activeId != null && userDao.getUserById(activeId)?.role == ROLE_ADMIN
        if (activeId == tx.userId || isAdminActive) {
            cs.syncWalletTransaction(tx)
        }
    }

    suspend fun syncLevelRewardsForUplines(memberId: Long) {
        val allMembers = userDao.getAllMembersOrderedAsc()
        val levels = referralDao.getAllLevelsList()
        if (levels.isEmpty()) return

        val uplineIds = ReferralMatrixEngine.getUplineAncestors(memberId, allMembers)
        for (uplineId in uplineIds) {
            creditUnlockedLevelsForMember(uplineId, allMembers, levels)
        }
    }

    suspend fun syncAllMembersLevelRewards() {
        val allMembers = userDao.getAllMembersOrderedAsc()
        val levels = referralDao.getAllLevelsList()
        if (levels.isEmpty()) return

        for (member in allMembers) {
            creditUnlockedLevelsForMember(member.id, allMembers, levels)
        }
    }

    private suspend fun creditUnlockedLevelsForMember(
        memberId: Long,
        allMembers: List<UserEntity>,
        levels: List<ReferralLevelEntity>
    ) {
        val teamCount = ReferralMatrixEngine.countMatrixDownline(memberId, allMembers)
        for (level in levels) {
            if (teamCount >= level.requiredMembers && level.incentiveInr > 0) {
                val giftSuffix = level.giftReward.trim().takeIf { it.isNotEmpty() }
                    ?.let { " + $it" } ?: ""
                val tx = WalletTransactionEntity(
                    userId = memberId,
                    courseId = "level_reward_${level.levelNumber}",
                    title = "Level ${level.levelNumber} Team Milestone (${level.requiredMembers} Members)$giftSuffix",
                    amountInr = level.incentiveInr,
                    creditDay = 1L
                )
                val inserted = enrollmentDao.insertWalletTransaction(tx)
                if (inserted != -1L) {
                    syncOwnedOrAdminWalletTx(tx)
                }
            }
        }
    }

    suspend fun syncMemberWalletIncentives(
        userId: Long,
        currentDayEpoch: Long = todayEpochDay()
    ): Int {
        val enrollments = enrollmentDao.getUserEnrollmentsList(userId)
        var newlyCreditedAmount = 0

        for (enrollment in enrollments) {
            if (enrollment.status != ENROLLMENT_APPROVED) continue
            val dailyRate = if (enrollment.dailyIncentiveInr > 0) {
                enrollment.dailyIncentiveInr
            } else {
                CourseSeedData.dailyIncentiveForCourse(
                    enrollment.courseId,
                    enrollment.amountPaidInr
                )
            }
            val courseTitle = courseDao.getCourseById(enrollment.courseId)?.titleEnglish
                ?: CourseSeedData.courses.firstOrNull { it.id == enrollment.courseId }?.titleEnglish
                ?: "Course Plan"

            val purchaseDay = TimeUnit.MILLISECONDS.toDays(enrollment.purchasedAt)
            val startDay = if (enrollment.lastCreditedDay == 0L) {
                purchaseDay
            } else {
                enrollment.lastCreditedDay + 1L
            }

            if (startDay <= currentDayEpoch) {
                val safeStart = maxOf(startDay, currentDayEpoch - 365L)
                for (day in safeStart..currentDayEpoch) {
                    val tx = WalletTransactionEntity(
                        userId = userId,
                        courseId = enrollment.courseId,
                        title = "Daily Return Incentive • $courseTitle",
                        amountInr = dailyRate,
                        creditDay = day
                    )
                    val inserted = enrollmentDao.insertWalletTransaction(tx)
                    if (inserted != -1L) {
                        newlyCreditedAmount += dailyRate
                        syncOwnedOrAdminWalletTx(tx)
                    }
                }
                enrollmentDao.updateEnrollmentCreditState(
                    enrollmentId = enrollment.id,
                    dailyIncentiveInr = dailyRate,
                    lastCreditedDay = currentDayEpoch
                )
            } else if (enrollment.dailyIncentiveInr != dailyRate) {
                enrollmentDao.updateEnrollmentCreditState(
                    enrollmentId = enrollment.id,
                    dailyIncentiveInr = dailyRate,
                    lastCreditedDay = enrollment.lastCreditedDay
                )
            }
        }
        return newlyCreditedAmount
    }

    suspend fun saveBankDetails(
        userId: Long,
        bankingName: String,
        accountNumber: String,
        ifscCode: String
    ): String? {
        val cleanName = bankingName.trim()
        val cleanAccount = BankValidator.normalizeAccountNumber(accountNumber)
        val cleanIfsc = BankValidator.normalizeIfsc(ifscCode)

        if (cleanName.length < 2) {
            return "Please enter a valid Banking Name (Account Holder Name)."
        }
        if (!BankValidator.isValidAccountNumber(cleanAccount)) {
            return "Please enter a valid Bank Account Number (9 to 18 digits)."
        }
        if (!BankValidator.isValidIfsc(cleanIfsc)) {
            return "Please enter a valid 11-character IFSC Code (e.g. SBIN0001234)."
        }

        val bankAccount = BankAccountEntity(
            userId = userId,
            bankingName = cleanName,
            accountNumber = cleanAccount,
            ifscCode = cleanIfsc
        )
        enrollmentDao.upsertBankAccount(bankAccount)
        cloudSync?.syncBankAccount(bankAccount)
        return null
    }

    suspend fun submitWithdrawal(
        userId: Long,
        bankingName: String,
        accountNumber: String,
        ifscCode: String,
        amountInr: Int
    ): WithdrawalResult {
        val cleanName = bankingName.trim()
        val cleanAccount = BankValidator.normalizeAccountNumber(accountNumber)
        val cleanIfsc = BankValidator.normalizeIfsc(ifscCode)

        if (cleanName.length < 2) {
            return WithdrawalResult.Error("Please enter a valid Banking Name (Account Holder Name).")
        }
        if (!BankValidator.isValidAccountNumber(cleanAccount)) {
            return WithdrawalResult.Error("Please enter a valid Bank Account Number (9 to 18 digits).")
        }
        if (!BankValidator.isValidIfsc(cleanIfsc)) {
            return WithdrawalResult.Error("Please enter a valid 11-character IFSC Code (e.g. SBIN0001234).")
        }
        if (amountInr <= 0) {
            return WithdrawalResult.Error("Please enter a withdrawal amount greater than ₹0.")
        }

        val bankAccount = BankAccountEntity(
            userId = userId,
            bankingName = cleanName,
            accountNumber = cleanAccount,
            ifscCode = cleanIfsc
        )
        val request = WithdrawalRequestEntity(
            userId = userId,
            bankingName = cleanName,
            accountNumber = cleanAccount,
            ifscCode = cleanIfsc,
            amountInr = amountInr,
            status = WITHDRAWAL_PENDING,
            referenceId = PasswordHasher.generateWithdrawalRef()
        )
        val insertedId = enrollmentDao.submitWithdrawalAtomic(request, bankAccount)
            ?: return WithdrawalResult.Error("Insufficient Wallet balance for this withdrawal amount.")

        val savedRequest = request.copy(id = insertedId)
        cloudSync?.syncBankAccount(bankAccount)
        cloudSync?.syncWithdrawal(savedRequest)
        return WithdrawalResult.Success(savedRequest)
    }

    suspend fun processWithdrawalStatus(withdrawalId: Long, approve: Boolean) {
        val status = if (approve) WITHDRAWAL_APPROVED else WITHDRAWAL_REJECTED
        val processedAt = System.currentTimeMillis()
        enrollmentDao.updateWithdrawalStatus(
            withdrawalId = withdrawalId,
            status = status,
            processedAt = processedAt
        )
        enrollmentDao.getWithdrawalById(withdrawalId)?.let { updated ->
            cloudSync?.syncWithdrawal(updated)
            cloudSync?.sendBroadcastUpdate(
                title = "Withdrawal ${if (approve) "Approved" else "Updated"}",
                message = "Payout request ${updated.referenceId} (₹${updated.amountInr}) marked as $status by Admin.",
                category = "WITHDRAWAL"
            )
        }
    }

    fun todayEpochDay(): Long = TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis())

    suspend fun toggleLessonProgress(
        userId: Long,
        courseId: String,
        lessonId: Long,
        markComplete: Boolean
    ) {
        if (markComplete) {
            enrollmentDao.markLessonCompleted(
                LessonProgressEntity(
                    userId = userId,
                    courseId = courseId,
                    lessonId = lessonId
                )
            )
        } else {
            enrollmentDao.unmarkLessonCompleted(userId, lessonId)
        }
    }

    suspend fun addHindiLesson(
        courseId: String,
        titleHindi: String,
        durationMinutes: Int,
        summaryHindi: String,
        contentHindi: String,
        actionTaskHindi: String
    ): String? {
        if (titleHindi.isBlank() || summaryHindi.isBlank() || contentHindi.isBlank()) {
            return "Please fill in the lesson title, summary, and full Hindi content."
        }
        val nextNum = courseDao.getMaxLessonNumber(courseId) + 1
        val entity = LessonEntity(
            courseId = courseId,
            lessonNumber = nextNum,
            titleHindi = titleHindi.trim(),
            durationMinutes = durationMinutes.coerceIn(5, 180),
            isFreePreview = false,
            summaryHindi = summaryHindi.trim(),
            contentHindi = contentHindi.trim(),
            actionTaskHindi = actionTaskHindi.trim().ifBlank {
                "इस पाठ में सीखे गए मुख्य बिंदुओं को आज अपने कार्य में लागू करें।"
            }
        )
        courseDao.insertLesson(entity)
        cloudSync?.publishLesson(entity)
        cloudSync?.sendBroadcastUpdate(
            title = "New Hindi Lesson Added",
            message = "Lesson $nextNum (${entity.titleHindi}) is now live in the app!",
            category = "LESSON"
        )
        return null
    }

    suspend fun adminCreateCourse(
        titleEnglish: String,
        titleHindi: String,
        subtitleHindi: String,
        priceInr: Int,
        dailyIncentiveInr: Int
    ): String? {
        val cleanEng = titleEnglish.trim()
        val cleanHindi = titleHindi.trim()
        val cleanSub = subtitleHindi.trim()
        if (cleanEng.length < 2 || cleanHindi.length < 2) {
            return "Please enter both English and Hindi course titles."
        }
        if (priceInr <= 0) {
            return "Course price must be greater than ₹0."
        }
        if (dailyIncentiveInr < 0) {
            return "Daily incentive cannot be negative."
        }
        val slug = cleanEng.lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .ifEmpty { "course" } + "_" + (System.currentTimeMillis() % 10000)
        val nextOrder = courseDao.getMaxCourseOrderIndex() + 1

        val course = CourseEntity(
            id = slug,
            orderIndex = nextOrder,
            titleHindi = cleanHindi,
            titleEnglish = cleanEng,
            subtitleHindi = cleanSub.ifBlank { cleanHindi },
            descriptionHindi = cleanSub.ifBlank { cleanHindi },
            priceInr = priceInr,
            durationHindi = "कस्टम कोर्स",
            levelHindi = "सभी के लिए",
            instructorName = "Dollar Money Admin",
            highlightsHindi = "स्टेप-बाय-स्टेप हिंदी गाइड|दैनिक रिटर्न इंसेंटिव प्लान",
            dailyIncentiveInr = dailyIncentiveInr
        )
        courseDao.insertCourse(course)
        cloudSync?.publishCourse(course, isNew = true)
        cloudSync?.sendBroadcastUpdate(
            title = "New Course Plan Live: $cleanEng",
            message = "$cleanHindi (Deposit ₹$priceInr • +₹$dailyIncentiveInr/day incentive) added by Admin.",
            category = "COURSE"
        )
        return null
    }

    suspend fun adminUpdateCourse(
        courseId: String,
        titleEnglish: String,
        titleHindi: String,
        subtitleHindi: String,
        priceInr: Int,
        dailyIncentiveInr: Int,
        applyIncentiveToExistingEnrollments: Boolean
    ): String? {
        val cleanEng = titleEnglish.trim()
        val cleanHindi = titleHindi.trim()
        val cleanSub = subtitleHindi.trim()
        if (cleanEng.length < 2 || cleanHindi.length < 2) {
            return "Please enter valid English and Hindi course titles."
        }
        if (priceInr <= 0) {
            return "Course price must be greater than ₹0."
        }
        if (dailyIncentiveInr < 0) {
            return "Daily incentive cannot be negative."
        }
        courseDao.updateCourseDetails(
            courseId = courseId,
            titleEnglish = cleanEng,
            titleHindi = cleanHindi,
            subtitleHindi = cleanSub.ifBlank { cleanHindi },
            priceInr = priceInr,
            dailyIncentiveInr = dailyIncentiveInr
        )
        if (applyIncentiveToExistingEnrollments) {
            enrollmentDao.updateCourseEnrollmentsDailyIncentive(
                courseId = courseId,
                dailyIncentiveInr = dailyIncentiveInr
            )
        }
        courseDao.getCourseById(courseId)?.let { updated ->
            cloudSync?.publishCourse(updated, isNew = false)
            cloudSync?.sendBroadcastUpdate(
                title = "Course Plan Updated: $cleanEng",
                message = "Deposit ₹$priceInr • Daily Return Incentive updated to +₹$dailyIncentiveInr/day.",
                category = "COURSE"
            )
        }
        return null
    }

    suspend fun adminDeleteCourse(courseId: String) {
        val title = courseDao.getCourseById(courseId)?.titleEnglish ?: courseId
        courseDao.deleteCourseCascade(courseId)
        cloudSync?.deleteCourseInCloud(courseId)
        cloudSync?.sendBroadcastUpdate(
            title = "Course Catalog Updated",
            message = "Course $title was removed by Admin.",
            category = "COURSE"
        )
    }

    suspend fun adminUpdateLesson(
        lessonId: Long,
        titleHindi: String,
        durationMinutes: Int,
        summaryHindi: String,
        contentHindi: String,
        actionTaskHindi: String,
        isFreePreview: Boolean
    ): String? {
        if (titleHindi.isBlank() || summaryHindi.isBlank() || contentHindi.isBlank()) {
            return "Please fill in the lesson title, summary, and full Hindi content."
        }
        courseDao.updateLesson(
            lessonId = lessonId,
            titleHindi = titleHindi.trim(),
            durationMinutes = durationMinutes.coerceIn(5, 180),
            summaryHindi = summaryHindi.trim(),
            contentHindi = contentHindi.trim(),
            actionTaskHindi = actionTaskHindi.trim(),
            isFreePreview = isFreePreview
        )
        courseDao.getLessonById(lessonId)?.let { updated ->
            cloudSync?.publishLesson(updated)
            cloudSync?.sendBroadcastUpdate(
                title = "Hindi Lesson Updated",
                message = "Lesson ${updated.lessonNumber} (${updated.titleHindi}) has been updated by Admin.",
                category = "LESSON"
            )
        }
        return null
    }

    suspend fun adminDeleteLesson(lessonId: Long) {
        val existing = courseDao.getLessonById(lessonId)
        courseDao.deleteLessonCascade(lessonId)
        if (existing != null) {
            cloudSync?.deleteLessonInCloud(existing.courseId, existing.lessonNumber)
            cloudSync?.sendBroadcastUpdate(
                title = "Course Curriculum Updated",
                message = "Lesson ${existing.lessonNumber} (${existing.titleHindi}) was removed by Admin.",
                category = "LESSON"
            )
        }
    }

    suspend fun adminUpdateMember(
        userId: Long,
        fullName: String,
        emailOrMobile: String,
        newPasswordOptional: String
    ): String? {
        val cleanName = fullName.trim()
        if (cleanName.length < 2) {
            return "Member full name must be at least 2 characters."
        }
        val parsed = ContactValidator.parseEmailOrMobile(emailOrMobile)
        val email: String?
        val mobile: String?
        val normalizedKey: String
        when (parsed) {
            is ContactValidator.ParsedContact.Email -> {
                email = parsed.normalized
                mobile = null
                normalizedKey = parsed.normalized
            }
            is ContactValidator.ParsedContact.Mobile -> {
                email = null
                mobile = parsed.normalized
                normalizedKey = parsed.normalized
            }
            ContactValidator.ParsedContact.Invalid -> {
                return "Please enter a valid Email ID or 10-digit Mobile Number."
            }
        }

        if (userDao.findByIdentifierExcludingUser(normalizedKey, userId) != null) {
            return "Another user already uses this Email or Mobile Number."
        }

        if (newPasswordOptional.isNotBlank()) {
            if (newPasswordOptional.length < 6) {
                return "New password must be at least 6 characters."
            }
            userDao.updatePasswordHash(userId, PasswordHasher.hashPassword(newPasswordOptional))
        }

        userDao.updateMemberDetails(
            userId = userId,
            fullName = cleanName,
            email = email,
            mobile = mobile
        )
        userDao.getUserById(userId)?.let { updated ->
            syncMemberToCloud(updated)
        }
        return null
    }

    suspend fun adminDeleteMember(userId: Long): String? {
        val user = userDao.getUserById(userId) ?: return "Member not found."
        if (user.role == ROLE_ADMIN) {
            return "Admin account cannot be deleted."
        }
        cloudSync?.deleteMemberFromCloud(user)
        userDao.deleteMemberCascade(userId)
        return null
    }

    suspend fun adminAdjustMemberWalletIncentive(
        userId: Long,
        amountDeltaInr: Int,
        reasonNote: String
    ): String? {
        if (amountDeltaInr == 0) {
            return "Please enter an adjustment amount greater than ₹0."
        }
        if (amountDeltaInr < 0) {
            val totalCredited = enrollmentDao.getTotalCreditedAmount(userId)
            val totalReserved = enrollmentDao.getReservedWithdrawalsAmount(userId)
            val available = (totalCredited - totalReserved).coerceAtLeast(0)
            if (-amountDeltaInr > available) {
                return "Cannot deduct ₹${-amountDeltaInr}. Member's available balance is ₹$available."
            }
        }
        val cleanNote = reasonNote.trim()
        val label = if (amountDeltaInr > 0) {
            if (cleanNote.isNotEmpty()) "Admin Bonus • $cleanNote" else "Admin Incentive Credit"
        } else {
            if (cleanNote.isNotEmpty()) "Admin Adjustment • $cleanNote" else "Admin Incentive Deduction"
        }

        val tx = WalletTransactionEntity(
            userId = userId,
            courseId = "admin_adjustment",
            title = label,
            amountInr = amountDeltaInr,
            creditDay = System.currentTimeMillis()
        )
        enrollmentDao.insertWalletTransaction(tx)
        cloudSync?.syncWalletTransaction(tx)
        userDao.getUserById(userId)?.let { member ->
            cloudSync?.sendBroadcastUpdate(
                title = "Wallet Incentive Update",
                message = "${member.fullName} wallet updated (${if (amountDeltaInr > 0) "+₹$amountDeltaInr" else "-₹${-amountDeltaInr}"}).",
                category = "PAYMENT"
            )
        }
        return null
    }

    suspend fun adminGrantCourseEnrollment(
        userId: Long,
        course: CourseEntity,
        amountPaidInr: Int,
        dailyIncentiveInr: Int,
        paymentMethod: String,
        utrNumber: String = ""
    ): String? {
        if (amountPaidInr < 0) {
            return "Payment amount cannot be negative."
        }
        if (dailyIncentiveInr < 0) {
            return "Daily incentive cannot be negative."
        }
        val cleanUtr = BankValidator.normalizeUtr(utrNumber)
        if (utrNumber.isNotBlank() && !BankValidator.isValidUtr(cleanUtr)) {
            return "Please enter a valid UTR Number (10 to 22 letters/digits) or leave blank."
        }
        val existing = enrollmentDao.findEnrollment(userId, course.id)
        if (existing != null) {
            return "This member already owns ${course.titleEnglish}. Edit their existing payment record instead."
        }
        val today = todayEpochDay()
        val enrollment = EnrollmentEntity(
            userId = userId,
            courseId = course.id,
            amountPaidInr = amountPaidInr,
            paymentMethod = paymentMethod.trim().ifEmpty { "Admin Approved" },
            transactionRef = PasswordHasher.generateTransactionRef(),
            utrNumber = if (utrNumber.isBlank()) "" else cleanUtr,
            dailyIncentiveInr = dailyIncentiveInr,
            lastCreditedDay = today,
            status = ENROLLMENT_APPROVED
        )
        val id = enrollmentDao.insertEnrollment(enrollment)
        if (id == -1L) {
            return "Could not grant course enrollment."
        }
        val savedEnrollment = enrollment.copy(id = id)
        cloudSync?.syncEnrollment(savedEnrollment)

        if (dailyIncentiveInr > 0) {
            val dailyTx = WalletTransactionEntity(
                userId = userId,
                courseId = course.id,
                title = "Daily Return Incentive • ${course.titleEnglish}",
                amountInr = dailyIncentiveInr,
                creditDay = today
            )
            enrollmentDao.insertWalletTransaction(dailyTx)
            cloudSync?.syncWalletTransaction(dailyTx)
        }
        userDao.getUserById(userId)?.let { member ->
            syncMemberToCloud(member, funded = true)
            cloudSync?.sendBroadcastUpdate(
                title = "Course Fund Deposit Approved",
                message = "${course.titleEnglish} unlocked for ${member.fullName} (Daily return +₹$dailyIncentiveInr/day).",
                category = "PAYMENT"
            )
        }
        creditDirectReferralCommissionIfEligible(userId)
        return null
    }

    suspend fun processEnrollmentApproval(enrollmentId: Long, approve: Boolean): String? {
        val existing = enrollmentDao.getEnrollmentById(enrollmentId)
            ?: return "Course fund deposit request not found."
        val targetStatus = if (approve) ENROLLMENT_APPROVED else ENROLLMENT_REJECTED
        val today = todayEpochDay()
        val newCreditedDay = if (approve && existing.lastCreditedDay == 0L) today else existing.lastCreditedDay

        enrollmentDao.updateEnrollmentStatus(
            enrollmentId = enrollmentId,
            status = targetStatus,
            lastCreditedDay = newCreditedDay
        )

        val updated = existing.copy(status = targetStatus, lastCreditedDay = newCreditedDay)
        cloudSync?.syncEnrollment(updated)

        val courseTitle = courseDao.getCourseById(existing.courseId)?.titleEnglish
            ?: CourseSeedData.courses.firstOrNull { it.id == existing.courseId }?.titleEnglish
            ?: existing.courseId
        val member = userDao.getUserById(existing.userId)

        if (approve) {
            if (existing.status != ENROLLMENT_APPROVED && existing.dailyIncentiveInr > 0) {
                val dailyTx = WalletTransactionEntity(
                    userId = existing.userId,
                    courseId = existing.courseId,
                    title = "Daily Return Incentive • $courseTitle",
                    amountInr = existing.dailyIncentiveInr,
                    creditDay = today
                )
                enrollmentDao.insertWalletTransaction(dailyTx)
                cloudSync?.syncWalletTransaction(dailyTx)
            }
            if (member != null) {
                syncMemberToCloud(member, funded = true)
            }
            creditDirectReferralCommissionIfEligible(existing.userId)
            cloudSync?.sendBroadcastUpdate(
                title = "Course Fund Deposit Approved",
                message = "$courseTitle unlocked for ${member?.fullName ?: "Member"} (Ref: ${existing.transactionRef}).",
                category = "PAYMENT"
            )
        } else {
            cloudSync?.sendBroadcastUpdate(
                title = "Course Fund Deposit Rejected",
                message = "$courseTitle request (${existing.transactionRef}) rejected by Admin. Please re-verify UTR.",
                category = "PAYMENT"
            )
        }
        return null
    }

    suspend fun adminUpdateEnrollmentPayment(
        enrollmentId: Long,
        amountPaidInr: Int,
        dailyIncentiveInr: Int,
        paymentMethod: String,
        transactionRef: String,
        utrNumber: String,
        status: String? = null
    ): String? {
        if (amountPaidInr < 0) {
            return "Payment amount cannot be negative."
        }
        if (dailyIncentiveInr < 0) {
            return "Daily incentive cannot be negative."
        }
        if (paymentMethod.isBlank()) {
            return "Please specify a payment method."
        }
        val cleanUtr = BankValidator.normalizeUtr(utrNumber)
        if (utrNumber.isNotBlank() && !BankValidator.isValidUtr(cleanUtr)) {
            return "Please enter a valid UTR Number (10 to 22 letters/digits) or leave blank."
        }
        val previous = enrollmentDao.getEnrollmentById(enrollmentId)
        val normalizedStatus = when (status) {
            ENROLLMENT_PENDING, ENROLLMENT_APPROVED, ENROLLMENT_REJECTED -> status
            else -> previous?.status ?: ENROLLMENT_APPROVED
        }
        enrollmentDao.updateEnrollmentPaymentAndIncentive(
            enrollmentId = enrollmentId,
            amountPaidInr = amountPaidInr,
            dailyIncentiveInr = dailyIncentiveInr,
            paymentMethod = paymentMethod.trim(),
            transactionRef = transactionRef.trim().ifEmpty { PasswordHasher.generateTransactionRef() },
            utrNumber = if (utrNumber.isBlank()) "" else cleanUtr,
            status = normalizedStatus
        )
        val updated = enrollmentDao.getEnrollmentById(enrollmentId)
        if (updated != null) {
            val transitionedToApproved =
                previous != null && previous.status != ENROLLMENT_APPROVED && normalizedStatus == ENROLLMENT_APPROVED
            if (transitionedToApproved) {
                val today = todayEpochDay()
                enrollmentDao.updateEnrollmentStatus(
                    enrollmentId = updated.id,
                    status = ENROLLMENT_APPROVED,
                    lastCreditedDay = if (updated.lastCreditedDay == 0L) today else updated.lastCreditedDay
                )
                if (dailyIncentiveInr > 0) {
                    val courseTitle = courseDao.getCourseById(updated.courseId)?.titleEnglish
                        ?: CourseSeedData.courses.firstOrNull { it.id == updated.courseId }?.titleEnglish
                        ?: updated.courseId
                    val dailyTx = WalletTransactionEntity(
                        userId = updated.userId,
                        courseId = updated.courseId,
                        title = "Daily Return Incentive • $courseTitle",
                        amountInr = dailyIncentiveInr,
                        creditDay = today
                    )
                    enrollmentDao.insertWalletTransaction(dailyTx)
                    cloudSync?.syncWalletTransaction(dailyTx)
                }
                userDao.getUserById(updated.userId)?.let { member ->
                    syncMemberToCloud(member, funded = true)
                }
                creditDirectReferralCommissionIfEligible(updated.userId)
            }
            cloudSync?.syncEnrollment(updated)
            cloudSync?.sendBroadcastUpdate(
                title = "Deposit Incentive Updated",
                message = "Payment record ${updated.transactionRef} updated (₹$amountPaidInr • +₹$dailyIncentiveInr/day • $normalizedStatus).",
                category = "PAYMENT"
            )
        }
        return null
    }

    suspend fun adminDeleteEnrollment(enrollmentId: Long) {
        val existing = enrollmentDao.getEnrollmentById(enrollmentId)
        enrollmentDao.deleteEnrollmentById(enrollmentId)
        if (existing != null) {
            cloudSync?.deleteEnrollmentInCloud(existing.userId, existing.courseId)
        }
    }

    suspend fun adminUpdateWithdrawal(
        withdrawalId: Long,
        bankingName: String,
        accountNumber: String,
        ifscCode: String,
        amountInr: Int,
        status: String
    ): String? {
        val cleanName = bankingName.trim()
        val cleanAccount = BankValidator.normalizeAccountNumber(accountNumber)
        val cleanIfsc = BankValidator.normalizeIfsc(ifscCode)
        if (cleanName.length < 2) {
            return "Please enter a valid Banking Name."
        }
        if (!BankValidator.isValidAccountNumber(cleanAccount)) {
            return "Account number must be 9 to 18 digits."
        }
        if (!BankValidator.isValidIfsc(cleanIfsc)) {
            return "Please enter a valid 11-character IFSC Code."
        }
        if (amountInr <= 0) {
            return "Withdrawal amount must be greater than ₹0."
        }
        val normalizedStatus = when (status) {
            WITHDRAWAL_APPROVED, WITHDRAWAL_REJECTED, WITHDRAWAL_PENDING -> status
            else -> WITHDRAWAL_PENDING
        }
        val processedAt = if (normalizedStatus == WITHDRAWAL_PENDING) null else System.currentTimeMillis()
        enrollmentDao.updateWithdrawalDetails(
            withdrawalId = withdrawalId,
            bankingName = cleanName,
            accountNumber = cleanAccount,
            ifscCode = cleanIfsc,
            amountInr = amountInr,
            status = normalizedStatus,
            processedAt = processedAt
        )
        enrollmentDao.getWithdrawalById(withdrawalId)?.let { updated ->
            cloudSync?.syncWithdrawal(updated)
            cloudSync?.sendBroadcastUpdate(
                title = "Withdrawal Status Updated",
                message = "Withdrawal ${updated.referenceId} (₹${updated.amountInr}) updated to $normalizedStatus.",
                category = "WITHDRAWAL"
            )
        }
        return null
    }

    suspend fun adminDeleteWithdrawal(withdrawalId: Long) {
        val existing = enrollmentDao.getWithdrawalById(withdrawalId)
        enrollmentDao.deleteWithdrawalById(withdrawalId)
        if (existing != null) {
            cloudSync?.deleteWithdrawalInCloud(existing.userId, existing.referenceId)
        }
    }

    suspend fun adminUpdateDirectReferralBonus(amountInr: Int): String? {
        if (amountInr < 0) {
            return "Direct referral commission cannot be negative."
        }
        sessionPreferences.setDirectReferralBonusInr(amountInr)
        cloudSync?.publishDirectReferralBonus(amountInr)
        cloudSync?.sendBroadcastUpdate(
            title = "Direct Referral Bonus Updated",
            message = "Direct referral commission is now ₹$amountInr per funded member!",
            category = "REFERRAL"
        )
        return null
    }

    suspend fun adminUpsertReferralLevel(
        levelNumber: Int,
        requiredMembers: Int,
        incentiveInr: Int,
        giftReward: String
    ): String? {
        if (levelNumber <= 0) {
            return "Level number must be 1 or higher."
        }
        if (requiredMembers <= 0) {
            return "Required team members must be greater than 0."
        }
        if (incentiveInr < 0) {
            return "Level incentive cannot be negative."
        }
        val level = ReferralLevelEntity(
            levelNumber = levelNumber,
            requiredMembers = requiredMembers,
            incentiveInr = incentiveInr,
            giftReward = giftReward.trim()
        )
        referralDao.upsertLevel(level)
        cloudSync?.publishReferralLevel(level)
        val giftText = level.giftReward.takeIf { it.isNotEmpty() }?.let { " + $it" } ?: ""
        cloudSync?.sendBroadcastUpdate(
            title = "Team Level $levelNumber Updated",
            message = "$requiredMembers team members → ₹$incentiveInr incentive$giftText.",
            category = "REFERRAL"
        )
        syncAllMembersLevelRewards()
        return null
    }

    suspend fun adminDeleteReferralLevel(levelNumber: Int) {
        referralDao.deleteLevelByNumber(levelNumber)
        cloudSync?.deleteReferralLevelInCloud(levelNumber)
        cloudSync?.sendBroadcastUpdate(
            title = "Team Level Plan Updated",
            message = "Level $levelNumber milestone was removed by Admin.",
            category = "REFERRAL"
        )
    }

    suspend fun adminResetDefaultReferralLevels() {
        referralDao.clearAllLevels()
        referralDao.insertLevels(ReferralMatrixEngine.defaultLevels)
        sessionPreferences.setReferralLevelsSeedVersion(REFERRAL_LEVELS_SEED_VERSION)
        cloudSync?.publishDefaultReferralLevels()
        cloudSync?.sendBroadcastUpdate(
            title = "10-Level Reward Plan Synced",
            message = "Standard 10-Level 1x3 matrix incentives & gifts (Cycle to Bike) are active.",
            category = "REFERRAL"
        )
        syncAllMembersLevelRewards()
    }

    suspend fun adminUpdateMemberNetwork(
        userId: Long,
        referralCode: String,
        sponsorId: Long?,
        matrixParentId: Long?
    ): String? {
        val cleanCode = ReferralMatrixEngine.parseReferralCode(referralCode)
        if (cleanCode.length < 3) {
            return "Referral code must be at least 3 alphanumeric characters."
        }
        if (userDao.findMemberByReferralCodeExcludingUser(cleanCode, userId) != null) {
            return "Another member already uses referral code $cleanCode."
        }
        if (sponsorId == userId) {
            return "A member cannot be their own sponsor."
        }

        val allMembers = userDao.getAllMembersOrderedAsc()
        val currentMember = allMembers.firstOrNull { it.id == userId } ?: return "Member not found."

        val resolvedParentId: Long?
        val resolvedSlot: Int
        if (matrixParentId == null) {
            resolvedParentId = null
            resolvedSlot = 0
        } else {
            if (ReferralMatrixEngine.wouldCreateMatrixCycle(userId, matrixParentId, allMembers)) {
                return "Cannot place a member under themselves or their own downline team."
            }
            if (currentMember.matrixParentId == matrixParentId && currentMember.matrixSlot in 1..3) {
                resolvedParentId = matrixParentId
                resolvedSlot = currentMember.matrixSlot
            } else {
                val placement = ReferralMatrixEngine.findNextMatrixSlot(
                    rootUserId = matrixParentId,
                    members = allMembers,
                    excludeUserId = userId
                ) ?: return "Selected matrix parent was not found."
                resolvedParentId = placement.first
                resolvedSlot = placement.second
            }
        }

        userDao.updateMemberNetworkPlacement(
            userId = userId,
            referralCode = cleanCode,
            referredByUserId = sponsorId,
            matrixParentId = resolvedParentId,
            matrixSlot = resolvedSlot
        )
        userDao.getUserById(userId)?.let { updated ->
            syncMemberToCloud(updated)
            cloudSync?.sendBroadcastUpdate(
                title = "Team Network Placement Updated",
                message = "${updated.fullName} (${updated.referralCode}) 1x3 matrix structure updated by Admin.",
                category = "REFERRAL"
            )
        }
        if (enrollmentDao.countUserEnrollments(userId) > 0 && sponsorId != null) {
            creditDirectReferralCommissionIfEligible(userId)
        }
        syncAllMembersLevelRewards()
        return null
    }

    suspend fun adminSendBroadcastAnnouncement(
        title: String,
        message: String,
        category: String = "ANNOUNCEMENT"
    ): String? {
        if (title.trim().length < 2 || message.trim().length < 4) {
            return "Please enter a clear update title and message."
        }
        val res = cloudSync?.sendBroadcastUpdate(title, message, category)
        return res?.exceptionOrNull()?.localizedMessage
    }

    suspend fun adminWithdrawFunds(amountInr: Int, bankingInfo: String): String? {
        if (amountInr <= 0) {
            return "Please enter a valid withdrawal amount greater than ₹0."
        }
        if (bankingInfo.isBlank()) {
            return "Please enter destination bank account or UPI ID for admin withdrawal."
        }
        cloudSync?.sendBroadcastUpdate(
            title = "Admin Wallet Withdrawal",
            message = "Admin successfully withdrew ₹$amountInr to $bankingInfo from collected member deposits.",
            category = "ADMIN_WITHDRAWAL"
        )
        return null
    }

    suspend fun logout() {
        sessionPreferences.setActiveUserId(null)
    }
}

package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.local.CourseSeedData
import com.example.data.local.SessionPreferences
import com.example.data.local.dao.CourseDao
import com.example.data.local.dao.EnrollmentDao
import com.example.data.local.dao.ReferralDao
import com.example.data.local.dao.UserDao
import com.example.data.local.entity.BankAccountEntity
import com.example.data.local.entity.CourseEntity
import com.example.data.local.entity.EnrollmentEntity
import com.example.data.local.entity.LessonEntity
import com.example.data.local.entity.ReferralLevelEntity
import com.example.data.local.entity.UserEntity
import com.example.data.local.entity.WalletTransactionEntity
import com.example.data.local.entity.WithdrawalRequestEntity
import com.example.data.repository.DollarMoneyRepository
import com.example.domain.ReferralMatrixEngine
import com.example.security.ContactValidator
import com.example.security.PasswordHasher
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import java.util.concurrent.ConcurrentHashMap

class CloudSyncRepository(
    private val context: Context,
    private val db: FirebaseFirestore,
    private val userDao: UserDao,
    private val courseDao: CourseDao,
    private val enrollmentDao: EnrollmentDao,
    private val referralDao: ReferralDao,
    private val sessionPreferences: SessionPreferences
) {
    constructor(
        context: Context,
        userDao: UserDao,
        courseDao: CourseDao,
        enrollmentDao: EnrollmentDao,
        referralDao: ReferralDao,
        sessionPreferences: SessionPreferences
    ) : this(
        context = context.applicationContext,
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        userDao = userDao,
        courseDao = courseDao,
        enrollmentDao = enrollmentDao,
        referralDao = referralDao,
        sessionPreferences = sessionPreferences
    )

    private val auth get() = Firebase.auth
    private val syncMutex = Mutex()

    private val uidToReferralCode = ConcurrentHashMap<String, String>()
    private val referralCodeToUid = ConcurrentHashMap<String, String>()
    private val uidToLocalUserId = ConcurrentHashMap<String, Long>()
    private val localUserIdToUid = ConcurrentHashMap<Long, String>()

    private fun currentUidOrNull(): String? = auth.currentUser?.uid?.takeIf { it.isNotBlank() }

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Google Sign-In is required before accessing cloud sync.")
    }

    private fun safeDocId(raw: String): String {
        val cleaned = raw.trim().replace(Regex("[^a-zA-Z0-9_-]"), "_")
        return cleaned.ifBlank { "doc_${System.currentTimeMillis()}" }.take(120)
    }

    private fun lessonDocId(courseId: String, lessonNumber: Int): String {
        return safeDocId("${courseId}_lesson_$lessonNumber")
    }

    private fun memberDirDocId(referralCode: String, fallbackUid: String): String {
        val codePart = referralCode.trim().uppercase()
        return if (codePart.isNotEmpty()) {
            safeDocId("mem_$codePart")
        } else {
            safeDocId("mem_${fallbackUid.take(24)}")
        }
    }

    private fun walletTxDocId(userIdUid: String, courseId: String, creditDay: Long): String {
        return safeDocId("tx_${userIdUid.take(16)}_${courseId}_$creditDay")
    }

    fun resolveFirebaseUidForLocalUser(localUserId: Long, fallbackReferralCode: String = ""): String {
        localUserIdToUid[localUserId]?.let { return it }
        if (fallbackReferralCode.isNotBlank()) {
            referralCodeToUid[fallbackReferralCode.uppercase()]?.let { return it }
        }
        return requireUserId()
    }

    suspend fun checkIsCloudAdmin(uid: String): Boolean {
        if (uid.isBlank()) return false
        if (isVerifiedAdminGoogleUser(auth.currentUser)) return true
        return try {
            val snap = db.collection("admins").document(uid).get().await()
            snap.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "admins/$uid")
            false
        }
    }

    private fun <T> guardedSnapshotFlow(
        uid: String,
        path: String,
        source: Flow<T>
    ): Flow<T> {
        return source.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(exceptionToLog, OperationType.LIST, path)
            }
            throw error
        }
    }

    fun observeAdminLock(uid: String): Flow<Boolean> {
        if (uid.isBlank()) return flowOf(false)
        val path = "app_config/admin_lock"
        return guardedSnapshotFlow(
            uid = uid,
            path = path,
            source = db.collection("app_config").document("admin_lock")
                .snapshots()
                .map { snap -> snap.exists() && (snap.getBoolean("locked") == true) }
        )
    }

    fun observeBroadcastUpdates(uid: String): Flow<List<BroadcastUpdateItem>> {
        if (uid.isBlank()) return flowOf(emptyList())
        val path = "broadcast_updates"
        return guardedSnapshotFlow(
            uid = uid,
            path = path,
            source = db.collection("broadcast_updates")
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        val title = doc.getString("title")?.trim().orEmpty()
                        val message = doc.getString("message")?.trim().orEmpty()
                        if (title.isEmpty() || message.isEmpty()) return@mapNotNull null
                        val category = doc.getString("category") ?: "ANNOUNCEMENT"
                        val createdByUid = doc.getString("createdByUid") ?: ""
                        val ts = doc.getTimestamp(
                            "createdAt",
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                        BroadcastUpdateItem(
                            id = doc.id,
                            title = title,
                            message = message,
                            category = category,
                            createdByUid = createdByUid,
                            createdAtMillis = ts?.toDate()?.time ?: System.currentTimeMillis()
                        )
                    }.sortedByDescending { it.createdAtMillis }
                }
        )
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeCatalogCoursesSync(uid: String): Flow<Unit> {
        if (uid.isBlank()) return flowOf(Unit)
        val path = "courses"
        var previousCloudIds = emptySet<String>()
        return guardedSnapshotFlow(
            uid = uid,
            path = path,
            source = db.collection("courses").snapshots().map { snapshot ->
                syncMutex.withLock {
                    mergeCoursesSnapshot(snapshot, previousCloudIds)
                    previousCloudIds = snapshot.documents.map { it.id }.toSet()
                }
            }
        )
    }

    private suspend fun mergeCoursesSnapshot(
        snapshot: QuerySnapshot,
        previousCloudIds: Set<String>
    ) {
        if (snapshot.isEmpty) {
            if (previousCloudIds.isNotEmpty()) {
                previousCloudIds.forEach { courseDao.deleteCourseCascade(it) }
            }
            return
        }
        val currentIds = snapshot.documents.map { it.id }.toSet()
        for ((idx, doc) in snapshot.documents.withIndex()) {
            val data = doc.data ?: continue
            val existing = courseDao.getCourseById(doc.id)
            val titleEnglish = (data["titleEnglish"] as? String)?.takeIf { it.isNotBlank() }
                ?: existing?.titleEnglish ?: continue
            val titleHindi = (data["titleHindi"] as? String)?.takeIf { it.isNotBlank() }
                ?: existing?.titleHindi ?: titleEnglish
            val subtitleHindi = (data["subtitleHindi"] as? String) ?: existing?.subtitleHindi ?: ""
            val descriptionHindi = (data["descriptionHindi"] as? String)
                ?: existing?.descriptionHindi ?: subtitleHindi
            val highlightsHindi = (data["highlightsHindi"] as? String)
                ?: existing?.highlightsHindi ?: "स्टेप-बाय-स्टेप हिंदी गाइड|दैनिक रिटर्न इंसेंटिव प्लान"
            val priceInr = (data["priceInr"] as? Number)?.toInt() ?: existing?.priceInr ?: 0
            val dailyIncentiveInr = (data["dailyIncentiveInr"] as? Number)?.toInt()
                ?: existing?.dailyIncentiveInr ?: 0

            val seedFallback = CourseSeedData.courses.firstOrNull { it.id == doc.id }
            val merged = CourseEntity(
                id = doc.id,
                orderIndex = existing?.orderIndex ?: seedFallback?.orderIndex ?: (100 + idx),
                titleHindi = titleHindi,
                titleEnglish = titleEnglish,
                subtitleHindi = subtitleHindi,
                descriptionHindi = descriptionHindi,
                priceInr = priceInr,
                durationHindi = existing?.durationHindi ?: seedFallback?.durationHindi ?: "कस्टम कोर्स",
                levelHindi = existing?.levelHindi ?: seedFallback?.levelHindi ?: "सभी के लिए",
                instructorName = existing?.instructorName
                    ?: seedFallback?.instructorName ?: "Dollar Money Admin",
                highlightsHindi = highlightsHindi,
                dailyIncentiveInr = dailyIncentiveInr
            )
            courseDao.insertCourse(merged)
        }
        val removed = previousCloudIds - currentIds
        removed.forEach { courseDao.deleteCourseCascade(it) }
    }

    fun observeCatalogLessonsSync(uid: String): Flow<Unit> {
        if (uid.isBlank()) return flowOf(Unit)
        val path = "lessons"
        var previousDocMap = emptyMap<String, Pair<String, Int>>()
        return guardedSnapshotFlow(
            uid = uid,
            path = path,
            source = db.collection("lessons").snapshots().map { snapshot ->
                syncMutex.withLock {
                    if (snapshot.isEmpty) {
                        previousDocMap.values.forEach { (cId, lNum) ->
                            courseDao.findLesson(cId, lNum)?.let {
                                courseDao.deleteLessonCascade(it.id)
                            }
                        }
                        previousDocMap = emptyMap()
                        return@withLock
                    }

                    val nextDocMap = mutableMapOf<String, Pair<String, Int>>()
                    for (doc in snapshot.documents) {
                        val data = doc.data ?: continue
                        val courseId = (data["courseId"] as? String)?.takeIf { it.isNotBlank() } ?: continue
                        val lessonNumber = (data["lessonNumber"] as? Number)?.toInt() ?: continue
                        val titleHindi = (data["titleHindi"] as? String)?.takeIf { it.isNotBlank() } ?: continue
                        val durationMinutes = (data["durationMinutes"] as? Number)?.toInt() ?: 15
                        val summaryHindi = (data["summaryHindi"] as? String) ?: ""
                        val contentHindi = (data["contentHindi"] as? String) ?: ""
                        val actionTaskHindi = (data["actionTaskHindi"] as? String) ?: ""
                        val freePreview = (data["freePreview"] as? Boolean) ?: false

                        nextDocMap[doc.id] = courseId to lessonNumber
                        val existing = courseDao.findLesson(courseId, lessonNumber)
                        if (existing != null) {
                            courseDao.updateLesson(
                                lessonId = existing.id,
                                titleHindi = titleHindi,
                                durationMinutes = durationMinutes,
                                summaryHindi = summaryHindi,
                                contentHindi = contentHindi,
                                actionTaskHindi = actionTaskHindi,
                                isFreePreview = freePreview
                            )
                        } else {
                            courseDao.insertLesson(
                                LessonEntity(
                                    courseId = courseId,
                                    lessonNumber = lessonNumber,
                                    titleHindi = titleHindi,
                                    durationMinutes = durationMinutes,
                                    isFreePreview = freePreview,
                                    summaryHindi = summaryHindi,
                                    contentHindi = contentHindi,
                                    actionTaskHindi = actionTaskHindi
                                )
                            )
                        }
                    }

                    val removedKeys = previousDocMap.keys - nextDocMap.keys
                    for (removedKey in removedKeys) {
                        val (cId, lNum) = previousDocMap[removedKey] ?: continue
                        courseDao.findLesson(cId, lNum)?.let {
                            courseDao.deleteLessonCascade(it.id)
                        }
                    }
                    previousDocMap = nextDocMap
                }
            }
        )
    }

    fun observeReferralLevelsSync(uid: String): Flow<Unit> {
        if (uid.isBlank()) return flowOf(Unit)
        val path = "referral_levels"
        var previousLevelNumbers = emptySet<Int>()
        return guardedSnapshotFlow(
            uid = uid,
            path = path,
            source = db.collection("referral_levels").snapshots().map { snapshot ->
                syncMutex.withLock {
                    if (snapshot.isEmpty) {
                        previousLevelNumbers.forEach { referralDao.deleteLevelByNumber(it) }
                        previousLevelNumbers = emptySet()
                        return@withLock
                    }
                    val levels = snapshot.documents.mapNotNull { doc ->
                        val data = doc.data ?: return@mapNotNull null
                        val levelNum = (data["levelNumber"] as? Number)?.toInt() ?: return@mapNotNull null
                        val requiredMembers = (data["requiredMembers"] as? Number)?.toInt() ?: return@mapNotNull null
                        val incentiveInr = (data["incentiveInr"] as? Number)?.toInt() ?: 0
                        val giftReward = (data["giftReward"] as? String) ?: ""
                        ReferralLevelEntity(
                            levelNumber = levelNum,
                            requiredMembers = requiredMembers,
                            incentiveInr = incentiveInr,
                            giftReward = giftReward
                        )
                    }
                    if (levels.isNotEmpty()) {
                        referralDao.insertLevels(levels)
                    }
                    val currentNums = levels.map { it.levelNumber }.toSet()
                    (previousLevelNumbers - currentNums).forEach {
                        referralDao.deleteLevelByNumber(it)
                    }
                    previousLevelNumbers = currentNums
                }
            }
        )
    }

    fun observeReferralSettingsSync(uid: String): Flow<Unit> {
        if (uid.isBlank()) return flowOf(Unit)
        val path = "app_config/referral_settings"
        return guardedSnapshotFlow(
            uid = uid,
            path = path,
            source = db.collection("app_config").document("referral_settings")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        val bonus = (snap.data?.get("directReferralBonusInr") as? Number)?.toInt()
                        if (bonus != null) {
                            sessionPreferences.setDirectReferralBonusInr(bonus)
                        }
                    }
                }
        )
    }

    fun observeMemberDirectorySync(uid: String): Flow<Unit> {
        if (uid.isBlank()) return flowOf(Unit)
        val path = "member_directory"
        var previousCodes = emptySet<String>()
        return guardedSnapshotFlow(
            uid = uid,
            path = path,
            source = db.collection("member_directory").snapshots().map { snapshot ->
                syncMutex.withLock {
                    if (snapshot.isEmpty) return@withLock
                    val entries = snapshot.documents.mapNotNull { doc ->
                        val data = doc.data ?: return@mapNotNull null
                        val ownerUid = (data["userId"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                        val fullName = (data["fullName"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                        val referralCode = ((data["referralCode"] as? String) ?: "")
                            .trim()
                            .uppercase()
                            .takeIf { it.isNotBlank() } ?: return@mapNotNull null
                        val referredByCode = (data["referredByCode"] as? String)?.trim()?.uppercase()?.takeIf { it.isNotBlank() }
                        val matrixParentCode = (data["matrixParentCode"] as? String)?.trim()?.uppercase()?.takeIf { it.isNotBlank() }
                        val matrixSlot = (data["matrixSlot"] as? Number)?.toInt() ?: 0
                        val funded = (data["funded"] as? Boolean) ?: false
                        val ts = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        CloudMemberEntry(
                            ownerUid = ownerUid,
                            fullName = fullName,
                            referralCode = referralCode,
                            referredByCode = referredByCode,
                            matrixParentCode = matrixParentCode,
                            matrixSlot = matrixSlot,
                            funded = funded,
                            createdAtMillis = ts?.toDate()?.time ?: System.currentTimeMillis()
                        )
                    }.sortedBy { it.createdAtMillis }

                    val codeToLocalId = mutableMapOf<String, Long>()
                    for (entry in entries) {
                        var existing = userDao.findMemberByReferralCode(entry.referralCode)
                        if (existing == null) {
                            val newId = userDao.insertUser(
                                UserEntity(
                                    fullName = entry.fullName,
                                    email = null,
                                    mobile = null,
                                    passwordHash = "cloud_synced_${entry.ownerUid.take(12)}",
                                    role = DollarMoneyRepository.ROLE_MEMBER,
                                    createdAt = entry.createdAtMillis,
                                    referralCode = entry.referralCode,
                                    referredByUserId = null,
                                    matrixParentId = null,
                                    matrixSlot = entry.matrixSlot
                                )
                            )
                            existing = userDao.getUserById(newId)
                        }
                        if (existing != null) {
                            codeToLocalId[entry.referralCode] = existing.id
                            uidToReferralCode[entry.ownerUid] = entry.referralCode
                            referralCodeToUid[entry.referralCode] = entry.ownerUid
                            uidToLocalUserId[entry.ownerUid] = existing.id
                            localUserIdToUid[existing.id] = entry.ownerUid
                        }
                    }

                    // Pass 2: link sponsors & 1x3 matrix parents and names
                    for (entry in entries) {
                        val localId = codeToLocalId[entry.referralCode] ?: continue
                        val sponsorId = entry.referredByCode?.let { codeToLocalId[it] }
                        val matrixParentId = entry.matrixParentCode?.let { codeToLocalId[it] }
                        userDao.updateUserFromCloud(
                            userId = localId,
                            fullName = entry.fullName,
                            referralCode = entry.referralCode,
                            referredByUserId = sponsorId,
                            matrixParentId = matrixParentId,
                            matrixSlot = entry.matrixSlot
                        )
                    }

                    val currentCodes = entries.map { it.referralCode }.toSet()
                    val removedCodes = previousCodes - currentCodes
                    for (removedCode in removedCodes) {
                        userDao.findMemberByReferralCode(removedCode)?.let { removedUser ->
                            userDao.deleteMemberCascade(removedUser.id)
                        }
                    }
                    previousCodes = currentCodes
                }
            }
        )
    }

    fun observeOwnUserProfileSync(uid: String): Flow<Unit> {
        if (uid.isBlank()) return flowOf(Unit)
        val path = "users/$uid"
        return guardedSnapshotFlow(
            uid = uid,
            path = path,
            source = db.collection("users").document(uid).snapshots().map { doc ->
                if (!doc.exists()) return@map Unit
                syncMutex.withLock {
                    mergeSingleCloudUser(doc)
                    Unit
                }
            }
        )
    }

    fun observeOwnEnrollmentsSync(uid: String): Flow<Unit> {
        if (uid.isBlank()) return flowOf(Unit)
        val path = "users/$uid/enrollments"
        var previousCourseIds = emptySet<String>()
        return guardedSnapshotFlow(
            uid = uid,
            path = path,
            source = db.collection("users").document(uid).collection("enrollments").snapshots().map { snap ->
                syncMutex.withLock {
                    val localUserId = resolveOrCreateLocalUserIdForUid(uid) ?: return@withLock
                    val currentIds = mutableSetOf<String>()
                    for (doc in snap.documents) {
                        val enrollment = mergeEnrollmentDoc(doc, localUserId)
                        if (enrollment != null) {
                            currentIds.add(enrollment.courseId)
                        }
                    }
                    val removed = previousCourseIds - currentIds
                    for (courseId in removed) {
                        enrollmentDao.findEnrollment(localUserId, courseId)?.let {
                            enrollmentDao.deleteEnrollmentById(it.id)
                        }
                    }
                    previousCourseIds = currentIds
                }
            }
        )
    }

    fun observeOwnWalletSync(uid: String): Flow<Unit> {
        if (uid.isBlank()) return flowOf(Unit)
        val path = "users/$uid/wallet_transactions"
        return guardedSnapshotFlow(
            uid = uid,
            path = path,
            source = db.collection("users").document(uid).collection("wallet_transactions").snapshots().map { snap ->
                syncMutex.withLock {
                    val localUserId = resolveOrCreateLocalUserIdForUid(uid) ?: return@withLock
                    for (doc in snap.documents) {
                        mergeWalletTxDoc(doc, localUserId)
                    }
                }
            }
        )
    }

    fun observeOwnBankAccountSync(uid: String): Flow<Unit> {
        if (uid.isBlank()) return flowOf(Unit)
        val path = "users/$uid/bank_accounts/primary"
        return guardedSnapshotFlow(
            uid = uid,
            path = path,
            source = db.collection("users").document(uid).collection("bank_accounts")
                .document("primary").snapshots().map { doc ->
                    if (!doc.exists()) return@map Unit
                    syncMutex.withLock {
                        val localUserId = resolveOrCreateLocalUserIdForUid(uid) ?: return@withLock
                        val data = doc.data ?: return@withLock
                        val name = (data["bankingName"] as? String) ?: return@withLock
                        val acc = (data["accountNumber"] as? String) ?: return@withLock
                        val ifsc = (data["ifscCode"] as? String) ?: return@withLock
                        val ts = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        enrollmentDao.upsertBankAccount(
                            BankAccountEntity(
                                userId = localUserId,
                                bankingName = name,
                                accountNumber = acc,
                                ifscCode = ifsc,
                                updatedAt = ts?.toDate()?.time ?: System.currentTimeMillis()
                            )
                        )
                    }
                }
        )
    }

    fun observeOwnWithdrawalsSync(uid: String): Flow<Unit> {
        if (uid.isBlank()) return flowOf(Unit)
        val path = "users/$uid/withdrawals"
        var previousRefs = emptySet<String>()
        return guardedSnapshotFlow(
            uid = uid,
            path = path,
            source = db.collection("users").document(uid).collection("withdrawals").snapshots().map { snap ->
                syncMutex.withLock {
                    val localUserId = resolveOrCreateLocalUserIdForUid(uid) ?: return@withLock
                    val currentRefs = mutableSetOf<String>()
                    for (doc in snap.documents) {
                        val ref = mergeWithdrawalDoc(doc, localUserId)
                        if (ref != null) currentRefs.add(ref)
                    }
                    val removed = previousRefs - currentRefs
                    for (ref in removed) {
                        enrollmentDao.findWithdrawalByReference(ref)?.let {
                            enrollmentDao.deleteWithdrawalById(it.id)
                        }
                    }
                    previousRefs = currentRefs
                }
            }
        )
    }

    fun observeAdminAllUsersSync(uid: String): Flow<Unit> {
        if (uid.isBlank()) return flowOf(Unit)
        val path = "users"
        return guardedSnapshotFlow(
            uid = uid,
            path = path,
            source = db.collection("users").snapshots().map { snap ->
                syncMutex.withLock {
                    for (doc in snap.documents) {
                        mergeSingleCloudUser(doc)
                    }
                }
            }
        )
    }

    fun observeAdminAllEnrollmentsSync(uid: String): Flow<Unit> {
        if (uid.isBlank()) return flowOf(Unit)
        val path = "enrollments_group"
        return guardedSnapshotFlow(
            uid = uid,
            path = path,
            source = db.collectionGroup("enrollments").snapshots().map { snap ->
                syncMutex.withLock {
                    for (doc in snap.documents) {
                        val ownerUid = doc.getString("userId")?.takeIf { it.isNotBlank() } ?: continue
                        val localUserId = resolveOrCreateLocalUserIdForUid(ownerUid) ?: continue
                        mergeEnrollmentDoc(doc, localUserId)
                    }
                }
            }
        )
    }

    fun observeAdminAllWalletTxSync(uid: String): Flow<Unit> {
        if (uid.isBlank()) return flowOf(Unit)
        val path = "wallet_transactions_group"
        return guardedSnapshotFlow(
            uid = uid,
            path = path,
            source = db.collectionGroup("wallet_transactions").snapshots().map { snap ->
                syncMutex.withLock {
                    for (doc in snap.documents) {
                        val ownerUid = doc.getString("userId")?.takeIf { it.isNotBlank() } ?: continue
                        val localUserId = resolveOrCreateLocalUserIdForUid(ownerUid) ?: continue
                        mergeWalletTxDoc(doc, localUserId)
                    }
                }
            }
        )
    }

    fun observeAdminAllWithdrawalsSync(uid: String): Flow<Unit> {
        if (uid.isBlank()) return flowOf(Unit)
        val path = "withdrawals_group"
        return guardedSnapshotFlow(
            uid = uid,
            path = path,
            source = db.collectionGroup("withdrawals").snapshots().map { snap ->
                syncMutex.withLock {
                    for (doc in snap.documents) {
                        val ownerUid = doc.getString("userId")?.takeIf { it.isNotBlank() } ?: continue
                        val localUserId = resolveOrCreateLocalUserIdForUid(ownerUid) ?: continue
                        mergeWithdrawalDoc(doc, localUserId)
                    }
                }
            }
        )
    }

    private suspend fun mergeSingleCloudUser(doc: DocumentSnapshot): Long? {
        val data = doc.data ?: return null
        val ownerUid = (data["userId"] as? String)?.takeIf { it.isNotBlank() } ?: doc.id
        val fullName = (data["fullName"] as? String)?.takeIf { it.isNotBlank() } ?: return null
        val contact = (data["contactIdentifier"] as? String)?.trim().orEmpty()
        val role = (data["role"] as? String)?.takeIf { it == DollarMoneyRepository.ROLE_ADMIN || it == DollarMoneyRepository.ROLE_MEMBER }
            ?: DollarMoneyRepository.ROLE_MEMBER
        val referralCode = (data["referralCode"] as? String)?.trim()?.uppercase().orEmpty()
        val ts = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)

        val parsedContact = ContactValidator.parseEmailOrMobile(contact)
        val email = (parsedContact as? ContactValidator.ParsedContact.Email)?.normalized
        val mobile = (parsedContact as? ContactValidator.ParsedContact.Mobile)?.normalized
        val normalizedContact = email ?: mobile

        val byIdMap = uidToLocalUserId[ownerUid]?.let { userDao.getUserById(it) }
        val byCode = if (referralCode.isNotBlank()) userDao.findMemberByReferralCode(referralCode) else null
        val byIdentifier = if (normalizedContact != null) userDao.findByIdentifier(normalizedContact) else null
        val byAdmin = if (role == DollarMoneyRepository.ROLE_ADMIN) userDao.getAdminUser() else null
        val existing = byIdMap ?: byCode ?: byIdentifier ?: byAdmin

        val localId = if (existing != null) {
            if (existing.role == DollarMoneyRepository.ROLE_MEMBER && normalizedContact != null) {
                userDao.updateMemberDetails(
                    userId = existing.id,
                    fullName = fullName,
                    email = email,
                    mobile = mobile
                )
            }
            if (referralCode.isNotBlank() && existing.referralCode.isBlank()) {
                userDao.updateReferralCode(existing.id, referralCode)
            }
            existing.id
        } else {
            userDao.insertUser(
                UserEntity(
                    fullName = fullName,
                    email = email,
                    mobile = mobile,
                    passwordHash = "cloud_synced_${ownerUid.take(12)}",
                    role = role,
                    createdAt = ts?.toDate()?.time ?: System.currentTimeMillis(),
                    referralCode = referralCode
                )
            )
        }
        uidToLocalUserId[ownerUid] = localId
        localUserIdToUid[localId] = ownerUid
        if (referralCode.isNotBlank()) {
            uidToReferralCode[ownerUid] = referralCode
            referralCodeToUid[referralCode] = ownerUid
        }
        return localId
    }

    private suspend fun resolveOrCreateLocalUserIdForUid(ownerUid: String): Long? {
        uidToLocalUserId[ownerUid]?.let { id ->
            if (userDao.getUserById(id) != null) return id
        }
        uidToReferralCode[ownerUid]?.let { code ->
            userDao.findMemberByReferralCode(code)?.let { user ->
                uidToLocalUserId[ownerUid] = user.id
                localUserIdToUid[user.id] = ownerUid
                return user.id
            }
        }
        return null
    }

    private suspend fun mergeEnrollmentDoc(
        doc: DocumentSnapshot,
        localUserId: Long
    ): EnrollmentEntity? {
        val data = doc.data ?: return null
        val courseId = (data["courseId"] as? String)?.takeIf { it.isNotBlank() } ?: return null
        val amountPaid = (data["amountPaidInr"] as? Number)?.toInt() ?: 0
        val paymentMethod = (data["paymentMethod"] as? String) ?: "UPI"
        val transactionRef = (data["transactionRef"] as? String) ?: doc.id
        val utrNumber = (data["utrNumber"] as? String) ?: ""
        val dailyIncentive = (data["dailyIncentiveInr"] as? Number)?.toInt() ?: 0
        val status = (data["status"] as? String)
            ?.takeIf { it in setOf("PENDING", "APPROVED", "REJECTED") }
            ?: "APPROVED"
        val ts = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)

        val existing = enrollmentDao.findEnrollment(localUserId, courseId)
        if (existing != null) {
            if (existing.amountPaidInr != amountPaid ||
                existing.dailyIncentiveInr != dailyIncentive ||
                existing.paymentMethod != paymentMethod ||
                existing.transactionRef != transactionRef ||
                existing.utrNumber != utrNumber ||
                existing.status != status
            ) {
                enrollmentDao.updateEnrollmentPaymentAndIncentive(
                    enrollmentId = existing.id,
                    amountPaidInr = amountPaid,
                    dailyIncentiveInr = dailyIncentive,
                    paymentMethod = paymentMethod,
                    transactionRef = transactionRef,
                    utrNumber = utrNumber,
                    status = status
                )
            }
            return existing.copy(status = status)
        }

        val entity = EnrollmentEntity(
            userId = localUserId,
            courseId = courseId,
            amountPaidInr = amountPaid,
            paymentMethod = paymentMethod,
            transactionRef = transactionRef,
            utrNumber = utrNumber,
            purchasedAt = ts?.toDate()?.time ?: System.currentTimeMillis(),
            dailyIncentiveInr = dailyIncentive,
            lastCreditedDay = 0L,
            status = status
        )
        val insertedId = enrollmentDao.insertEnrollment(entity)
        return if (insertedId != -1L) entity.copy(id = insertedId) else enrollmentDao.findEnrollment(localUserId, courseId)
    }

    private suspend fun mergeWalletTxDoc(doc: DocumentSnapshot, localUserId: Long) {
        val data = doc.data ?: return
        val courseId = (data["courseId"] as? String)?.takeIf { it.isNotBlank() } ?: return
        val title = (data["title"] as? String)?.takeIf { it.isNotBlank() } ?: return
        val amountInr = (data["amountInr"] as? Number)?.toInt() ?: 0
        val creditDay = (data["creditDay"] as? Number)?.toLong() ?: 1L
        val ts = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        enrollmentDao.insertWalletTransaction(
            WalletTransactionEntity(
                userId = localUserId,
                courseId = courseId,
                title = title,
                amountInr = amountInr,
                creditDay = creditDay,
                createdAt = ts?.toDate()?.time ?: System.currentTimeMillis()
            )
        )
    }

    private suspend fun mergeWithdrawalDoc(doc: DocumentSnapshot, localUserId: Long): String? {
        val data = doc.data ?: return null
        val referenceId = (data["referenceId"] as? String)?.takeIf { it.isNotBlank() } ?: doc.id
        val bankingName = (data["bankingName"] as? String) ?: return null
        val accountNumber = (data["accountNumber"] as? String) ?: return null
        val ifscCode = (data["ifscCode"] as? String) ?: return null
        val amountInr = (data["amountInr"] as? Number)?.toInt() ?: return null
        val status = (data["status"] as? String) ?: DollarMoneyRepository.WITHDRAWAL_PENDING
        val requestedTs = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        val updatedTs = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        val processedAt = if (status == DollarMoneyRepository.WITHDRAWAL_PENDING) {
            null
        } else {
            updatedTs?.toDate()?.time ?: System.currentTimeMillis()
        }

        val existing = enrollmentDao.findWithdrawalByReference(referenceId)
        if (existing != null) {
            if (existing.status != status ||
                existing.amountInr != amountInr ||
                existing.bankingName != bankingName ||
                existing.accountNumber != accountNumber ||
                existing.ifscCode != ifscCode
            ) {
                enrollmentDao.updateWithdrawalDetails(
                    withdrawalId = existing.id,
                    bankingName = bankingName,
                    accountNumber = accountNumber,
                    ifscCode = ifscCode,
                    amountInr = amountInr,
                    status = status,
                    processedAt = processedAt
                )
            }
        } else {
            enrollmentDao.insertWithdrawalRequest(
                WithdrawalRequestEntity(
                    userId = localUserId,
                    bankingName = bankingName,
                    accountNumber = accountNumber,
                    ifscCode = ifscCode,
                    amountInr = amountInr,
                    status = status,
                    referenceId = referenceId,
                    requestedAt = requestedTs?.toDate()?.time ?: System.currentTimeMillis(),
                    processedAt = processedAt
                )
            )
        }
        return referenceId
    }

    // ---------- CLOUD MUTATION OPERATIONS ----------

    suspend fun bootstrapDefaultCatalogIfNeeded(): Result<Unit> {
        val path = "courses"
        return try {
            val uid = requireUserId()
            val existing = db.collection("courses").limit(1).get().await()
            if (!existing.isEmpty) return Result.success(Unit)

            val batch = db.batch()
            for (course in CourseSeedData.courses) {
                val ref = db.collection("courses").document(safeDocId(course.id))
                batch.set(ref, courseCreateMap(course))
            }
            for (lesson in CourseSeedData.lessons) {
                val docId = lessonDocId(lesson.courseId, lesson.lessonNumber)
                val ref = db.collection("lessons").document(docId)
                batch.set(ref, lessonCreateMap(lesson))
            }
            for (level in ReferralMatrixEngine.defaultLevels) {
                val ref = db.collection("referral_levels").document("level_${level.levelNumber}")
                batch.set(ref, referralLevelCreateMap(level))
            }
            val bonusInr = sessionPreferences.getDirectReferralBonusInr()
            batch.set(
                db.collection("app_config").document("referral_settings"),
                mapOf(
                    "directReferralBonusInr" to bonusInr,
                    "updatedByUid" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun lockSingleAdminInCloud(admin: UserEntity): Result<Unit> {
        val path = "app_config/admin_lock"
        return try {
            val uid = requireUserId()
            val batch = db.batch()
            val adminRef = db.collection("admins").document(uid)
            val lockRef = db.collection("app_config").document("admin_lock")
            val contact = (admin.mobile ?: admin.email ?: auth.currentUser?.email ?: "Admin").take(160)

            batch.set(
                adminRef,
                mapOf(
                    "userId" to uid,
                    "email" to (auth.currentUser?.email ?: contact).take(160),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                lockRef,
                mapOf(
                    "locked" to true,
                    "adminUid" to uid,
                    "adminName" to admin.fullName.take(100).ifBlank { "Admin" },
                    "adminContact" to contact,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            syncUserProfile(admin, ownerUidOverride = uid)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun syncUserProfile(user: UserEntity, ownerUidOverride: String? = null): Result<Unit> {
        var path = "users"
        return try {
            val ownerUid = ownerUidOverride?.takeIf { it.isNotBlank() } ?: requireUserId()
            val docRef = db.collection("users").document(ownerUid)
            path = docRef.path
            val contact = (user.mobile ?: user.email ?: auth.currentUser?.email ?: ownerUid).take(160)
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "fullName" to user.fullName.take(100).ifBlank { "Member" },
                        "contactIdentifier" to contact,
                        "referralCode" to user.referralCode.take(32),
                        "localUserId" to user.id,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to ownerUid,
                        "fullName" to user.fullName.take(100).ifBlank { "Member" },
                        "contactIdentifier" to contact,
                        "role" to user.role,
                        "referralCode" to user.referralCode.take(32),
                        "localUserId" to user.id,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            uidToLocalUserId[ownerUid] = user.id
            localUserIdToUid[user.id] = ownerUid
            if (user.referralCode.isNotBlank()) {
                uidToReferralCode[ownerUid] = user.referralCode
                referralCodeToUid[user.referralCode] = ownerUid
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun syncMemberDirectoryEntry(
        member: UserEntity,
        sponsorCode: String?,
        matrixParentCode: String?,
        funded: Boolean,
        ownerUidOverride: String? = null
    ): Result<Unit> {
        var path = "member_directory"
        return try {
            val ownerUid = ownerUidOverride?.takeIf { it.isNotBlank() }
                ?: resolveFirebaseUidForLocalUser(member.id, member.referralCode)
            val docId = memberDirDocId(member.referralCode, ownerUid)
            val docRef = db.collection("member_directory").document(docId)
            path = docRef.path

            val payload = mutableMapOf<String, Any?>(
                "userId" to ownerUid,
                "localMemberId" to member.id,
                "fullName" to member.fullName.take(100).ifBlank { "Member" },
                "referralCode" to member.referralCode.take(32),
                "referredByCode" to sponsorCode?.takeIf { it.isNotBlank() }?.take(32),
                "matrixParentCode" to matrixParentCode?.takeIf { it.isNotBlank() }?.take(32),
                "matrixSlot" to member.matrixSlot.coerceIn(0, 3),
                "funded" to funded
            )

            val existing = docRef.get().await()
            if (existing.exists()) {
                val updateMap = if (existing.getString("userId") == auth.currentUser?.uid && !checkIsCloudAdmin(requireUserId())) {
                    mapOf(
                        "fullName" to member.fullName.take(100).ifBlank { "Member" },
                        "funded" to funded,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                } else {
                    payload["updatedAt"] = FieldValue.serverTimestamp()
                    payload.filterValues { it != null }
                }
                docRef.update(updateMap).await()
            } else {
                payload["createdAt"] = FieldValue.serverTimestamp()
                payload["updatedAt"] = FieldValue.serverTimestamp()
                docRef.set(payload.filterValues { it != null }).await()
            }

            uidToLocalUserId[ownerUid] = member.id
            localUserIdToUid[member.id] = ownerUid
            if (member.referralCode.isNotBlank()) {
                uidToReferralCode[ownerUid] = member.referralCode
                referralCodeToUid[member.referralCode] = ownerUid
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMemberFromCloud(member: UserEntity): Result<Unit> {
        val ownerUid = localUserIdToUid[member.id] ?: referralCodeToUid[member.referralCode]
        val dirDocId = memberDirDocId(member.referralCode, ownerUid ?: "local_${member.id}")
        return try {
            requireUserId()
            db.collection("member_directory").document(dirDocId).delete().await()
            if (ownerUid != null && ownerUid != auth.currentUser?.uid) {
                db.collection("users").document(ownerUid).delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "member_directory/$dirDocId")
            Result.failure(e)
        }
    }

    suspend fun publishCourse(course: CourseEntity, isNew: Boolean): Result<Unit> {
        val docId = safeDocId(course.id)
        val docRef = db.collection("courses").document(docId)
        return try {
            requireUserId()
            val existing = if (isNew) null else docRef.get().await()
            if (existing != null && existing.exists()) {
                docRef.update(
                    mapOf(
                        "titleEnglish" to course.titleEnglish.take(120),
                        "titleHindi" to course.titleHindi.take(140),
                        "subtitleHindi" to course.subtitleHindi.take(300),
                        "descriptionHindi" to course.descriptionHindi.take(2000),
                        "highlightsHindi" to course.highlightsHindi.take(1000),
                        "priceInr" to course.priceInr.coerceIn(0, 10000000),
                        "dailyIncentiveInr" to course.dailyIncentiveInr.coerceIn(0, 1000000),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(courseCreateMap(course)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteCourseInCloud(courseId: String): Result<Unit> {
        val docRef = db.collection("courses").document(safeDocId(courseId))
        return try {
            requireUserId()
            docRef.delete().await()
            val lessonsSnap = db.collection("lessons").whereEqualTo("courseId", courseId).get().await()
            val batch = db.batch()
            lessonsSnap.documents.forEach { batch.delete(it.reference) }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun publishLesson(lesson: LessonEntity): Result<Unit> {
        val docRef = db.collection("lessons").document(lessonDocId(lesson.courseId, lesson.lessonNumber))
        return try {
            requireUserId()
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "titleHindi" to lesson.titleHindi.take(200),
                        "durationMinutes" to lesson.durationMinutes.coerceIn(1, 600),
                        "summaryHindi" to lesson.summaryHindi.take(1000),
                        "contentHindi" to lesson.contentHindi.take(20000),
                        "actionTaskHindi" to lesson.actionTaskHindi.take(1000),
                        "freePreview" to lesson.isFreePreview,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(lessonCreateMap(lesson)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteLessonInCloud(courseId: String, lessonNumber: Int): Result<Unit> {
        val docRef = db.collection("lessons").document(lessonDocId(courseId, lessonNumber))
        return try {
            requireUserId()
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun publishDirectReferralBonus(amountInr: Int): Result<Unit> {
        val docRef = db.collection("app_config").document("referral_settings")
        return try {
            val uid = requireUserId()
            docRef.set(
                mapOf(
                    "directReferralBonusInr" to amountInr.coerceIn(0, 100000),
                    "updatedByUid" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun publishReferralLevel(level: ReferralLevelEntity): Result<Unit> {
        val docRef = db.collection("referral_levels").document("level_${level.levelNumber}")
        return try {
            requireUserId()
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "requiredMembers" to level.requiredMembers.coerceIn(1, 1000000),
                        "incentiveInr" to level.incentiveInr.coerceIn(0, 10000000),
                        "giftReward" to level.giftReward.take(120),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(referralLevelCreateMap(level)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteReferralLevelInCloud(levelNumber: Int): Result<Unit> {
        val docRef = db.collection("referral_levels").document("level_$levelNumber")
        return try {
            requireUserId()
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun publishDefaultReferralLevels(): Result<Unit> {
        val path = "referral_levels"
        return try {
            requireUserId()
            val existing = db.collection("referral_levels").get().await()
            val batch = db.batch()
            existing.documents.forEach { batch.delete(it.reference) }
            for (level in ReferralMatrixEngine.defaultLevels) {
                val ref = db.collection("referral_levels").document("level_${level.levelNumber}")
                batch.set(ref, referralLevelCreateMap(level))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun syncEnrollment(
        enrollment: EnrollmentEntity,
        ownerUidOverride: String? = null
    ): Result<Unit> {
        val ownerUid = ownerUidOverride?.takeIf { it.isNotBlank() }
            ?: resolveFirebaseUidForLocalUser(enrollment.userId)
        val docRef = db.collection("users").document(ownerUid)
            .collection("enrollments").document(safeDocId(enrollment.courseId))
        return try {
            requireUserId()
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "amountPaidInr" to enrollment.amountPaidInr.coerceIn(0, 10000000),
                        "paymentMethod" to enrollment.paymentMethod.take(80).ifBlank { "UPI" },
                        "transactionRef" to enrollment.transactionRef.take(64).ifBlank { "TXN" },
                        "utrNumber" to enrollment.utrNumber.take(32),
                        "dailyIncentiveInr" to enrollment.dailyIncentiveInr.coerceIn(0, 1000000),
                        "status" to enrollment.status.ifBlank { "PENDING" },
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to ownerUid,
                        "courseId" to enrollment.courseId.take(128),
                        "amountPaidInr" to enrollment.amountPaidInr.coerceIn(0, 10000000),
                        "paymentMethod" to enrollment.paymentMethod.take(80).ifBlank { "UPI" },
                        "transactionRef" to enrollment.transactionRef.take(64).ifBlank { "TXN" },
                        "utrNumber" to enrollment.utrNumber.take(32),
                        "dailyIncentiveInr" to enrollment.dailyIncentiveInr.coerceIn(0, 1000000),
                        "status" to enrollment.status.ifBlank { "PENDING" },
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteEnrollmentInCloud(localUserId: Long, courseId: String): Result<Unit> {
        val ownerUid = resolveFirebaseUidForLocalUser(localUserId)
        val docRef = db.collection("users").document(ownerUid)
            .collection("enrollments").document(safeDocId(courseId))
        return try {
            requireUserId()
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun syncWalletTransaction(
        tx: WalletTransactionEntity,
        ownerUidOverride: String? = null
    ): Result<Unit> {
        val ownerUid = ownerUidOverride?.takeIf { it.isNotBlank() }
            ?: resolveFirebaseUidForLocalUser(tx.userId)
        val docId = walletTxDocId(ownerUid, tx.courseId, tx.creditDay)
        val docRef = db.collection("users").document(ownerUid)
            .collection("wallet_transactions").document(docId)
        return try {
            requireUserId()
            val existing = docRef.get().await()
            if (!existing.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to ownerUid,
                        "courseId" to tx.courseId.take(128),
                        "title" to tx.title.take(200),
                        "amountInr" to tx.amountInr.coerceIn(-10000000, 10000000),
                        "creditDay" to tx.creditDay.coerceAtLeast(0L),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun syncBankAccount(bank: BankAccountEntity): Result<Unit> {
        val ownerUid = resolveFirebaseUidForLocalUser(bank.userId)
        val docRef = db.collection("users").document(ownerUid)
            .collection("bank_accounts").document("primary")
        return try {
            requireUserId()
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "bankingName" to bank.bankingName.take(120),
                        "accountNumber" to bank.accountNumber.take(22),
                        "ifscCode" to bank.ifscCode.take(11),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to ownerUid,
                        "bankingName" to bank.bankingName.take(120),
                        "accountNumber" to bank.accountNumber.take(22),
                        "ifscCode" to bank.ifscCode.take(11),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun syncWithdrawal(
        withdrawal: WithdrawalRequestEntity,
        ownerUidOverride: String? = null
    ): Result<Unit> {
        val ownerUid = ownerUidOverride?.takeIf { it.isNotBlank() }
            ?: resolveFirebaseUidForLocalUser(withdrawal.userId)
        val docId = safeDocId(withdrawal.referenceId)
        val docRef = db.collection("users").document(ownerUid)
            .collection("withdrawals").document(docId)
        return try {
            requireUserId()
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "bankingName" to withdrawal.bankingName.take(120),
                        "accountNumber" to withdrawal.accountNumber.take(22),
                        "ifscCode" to withdrawal.ifscCode.take(11),
                        "amountInr" to withdrawal.amountInr.coerceIn(1, 10000000),
                        "status" to withdrawal.status,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to ownerUid,
                        "bankingName" to withdrawal.bankingName.take(120),
                        "accountNumber" to withdrawal.accountNumber.take(22),
                        "ifscCode" to withdrawal.ifscCode.take(11),
                        "amountInr" to withdrawal.amountInr.coerceIn(1, 10000000),
                        "status" to withdrawal.status,
                        "referenceId" to withdrawal.referenceId.take(64),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteWithdrawalInCloud(localUserId: Long, referenceId: String): Result<Unit> {
        val ownerUid = resolveFirebaseUidForLocalUser(localUserId)
        val docRef = db.collection("users").document(ownerUid)
            .collection("withdrawals").document(safeDocId(referenceId))
        return try {
            requireUserId()
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun sendBroadcastUpdate(
        title: String,
        message: String,
        category: String = "ANNOUNCEMENT"
    ): Result<Unit> {
        val cleanTitle = title.trim().take(140)
        val cleanMessage = message.trim().take(600)
        if (cleanTitle.isEmpty() || cleanMessage.isEmpty()) {
            return Result.failure(IllegalArgumentException("Update title and message are required."))
        }
        val validCategory = if (category in setOf("COURSE", "LESSON", "REFERRAL", "PAYMENT", "WITHDRAWAL", "ANNOUNCEMENT", "SYSTEM")) {
            category
        } else {
            "ANNOUNCEMENT"
        }
        val docId = "upd_${System.currentTimeMillis()}_${(100..999).random()}"
        val docRef = db.collection("broadcast_updates").document(docId)
        return try {
            val uid = requireUserId()
            docRef.set(
                mapOf(
                    "title" to cleanTitle,
                    "message" to cleanMessage,
                    "category" to validCategory,
                    "createdByUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    private fun courseCreateMap(course: CourseEntity): Map<String, Any> = mapOf(
        "titleEnglish" to course.titleEnglish.take(120),
        "titleHindi" to course.titleHindi.take(140),
        "subtitleHindi" to course.subtitleHindi.take(300),
        "descriptionHindi" to course.descriptionHindi.take(2000),
        "highlightsHindi" to course.highlightsHindi.take(1000),
        "priceInr" to course.priceInr.coerceIn(0, 10000000),
        "dailyIncentiveInr" to course.dailyIncentiveInr.coerceIn(0, 1000000),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun lessonCreateMap(lesson: LessonEntity): Map<String, Any> = mapOf(
        "courseId" to lesson.courseId.take(128),
        "lessonNumber" to lesson.lessonNumber.coerceIn(1, 500),
        "titleHindi" to lesson.titleHindi.take(200),
        "durationMinutes" to lesson.durationMinutes.coerceIn(1, 600),
        "summaryHindi" to lesson.summaryHindi.take(1000),
        "contentHindi" to lesson.contentHindi.take(20000),
        "actionTaskHindi" to lesson.actionTaskHindi.take(1000),
        "freePreview" to lesson.isFreePreview,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun referralLevelCreateMap(level: ReferralLevelEntity): Map<String, Any> = mapOf(
        "levelNumber" to level.levelNumber.coerceIn(1, 100),
        "requiredMembers" to level.requiredMembers.coerceIn(1, 1000000),
        "incentiveInr" to level.incentiveInr.coerceIn(0, 10000000),
        "giftReward" to level.giftReward.take(120),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private data class CloudMemberEntry(
        val ownerUid: String,
        val fullName: String,
        val referralCode: String,
        val referredByCode: String?,
        val matrixParentCode: String?,
        val matrixSlot: Int,
        val funded: Boolean,
        val createdAtMillis: Long
    )
}

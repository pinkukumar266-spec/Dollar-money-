package com.example.domain

import com.example.data.local.entity.ReferralLevelEntity
import com.example.data.local.entity.UserEntity
import com.example.data.local.entity.WalletTransactionEntity

data class MatrixDepthStat(
    val depth: Int,
    val filledCount: Int,
    val capacity: Int
)

data class MatrixSubtreeNode(
    val user: UserEntity,
    val depth: Int,
    val slot: Int,
    val directSlotCount: Int,
    val downlineCount: Int,
    val isFunded: Boolean
)

enum class LiveGrowthEventType {
    TEAM_JOIN,
    DEPOSIT_ACTIVE,
    LEVEL_UNLOCKED
}

data class LiveGrowthEvent(
    val id: String,
    val type: LiveGrowthEventType,
    val title: String,
    val subtitle: String,
    val timestamp: Long,
    val badgeText: String
)

data class MemberNetworkStats(
    val directReferrals: List<UserEntity>,
    val fundedDirectCount: Int,
    val directMatrixChildren: List<UserEntity>,
    val totalMatrixTeamCount: Int,
    val fundedMatrixTeamCount: Int,
    val depthStats: List<MatrixDepthStat>,
    val unlockedLevels: List<ReferralLevelEntity>,
    val nextLevel: ReferralLevelEntity?,
    val earnedGifts: List<String>
)

object ReferralMatrixEngine {
    const val MATRIX_WIDTH = 3
    private const val SHARE_LINK_BASE = "https://dollarmoney.app/join?ref="

    val defaultLevels: List<ReferralLevelEntity> = listOf(
        ReferralLevelEntity(levelNumber = 1, requiredMembers = 20, incentiveInr = 1000, giftReward = ""),
        ReferralLevelEntity(levelNumber = 2, requiredMembers = 50, incentiveInr = 2500, giftReward = ""),
        ReferralLevelEntity(levelNumber = 3, requiredMembers = 100, incentiveInr = 3500, giftReward = ""),
        ReferralLevelEntity(levelNumber = 4, requiredMembers = 200, incentiveInr = 4000, giftReward = ""),
        ReferralLevelEntity(levelNumber = 5, requiredMembers = 301, incentiveInr = 6000, giftReward = ""),
        ReferralLevelEntity(levelNumber = 6, requiredMembers = 402, incentiveInr = 7000, giftReward = "Cycle"),
        ReferralLevelEntity(levelNumber = 7, requiredMembers = 505, incentiveInr = 8200, giftReward = "Cooker"),
        ReferralLevelEntity(levelNumber = 8, requiredMembers = 700, incentiveInr = 12000, giftReward = "Washing Machine"),
        ReferralLevelEntity(levelNumber = 9, requiredMembers = 900, incentiveInr = 15000, giftReward = "Fridge"),
        ReferralLevelEntity(levelNumber = 10, requiredMembers = 1000, incentiveInr = 30000, giftReward = "Bike")
    )

    fun defaultReferralCodeForUser(userId: Long): String = "DM${1000 + userId}"

    fun buildReferralLink(referralCode: String): String {
        val clean = parseReferralCode(referralCode)
        return if (clean.isEmpty()) "" else "$SHARE_LINK_BASE$clean"
    }

    fun parseReferralCode(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        val refFromQuery = Regex("[?&]ref=([A-Za-z0-9#-]+)", RegexOption.IGNORE_CASE)
            .find(trimmed)
            ?.groupValues
            ?.getOrNull(1)
        val candidate = refFromQuery ?: trimmed
        return candidate
            .uppercase()
            .replace("#", "")
            .replace("-", "")
            .filter { it.isLetterOrDigit() }
    }

    /**
     * Finds the next available (parentId, slot 1..3) using Breadth-First Search
     * in a 1-to-3 forced matrix rooted at [rootUserId].
     */
    fun findNextMatrixSlot(
        rootUserId: Long,
        members: List<UserEntity>,
        excludeUserId: Long? = null
    ): Pair<Long, Int>? {
        val validMembers = members.filter { it.id != excludeUserId }
        if (validMembers.none { it.id == rootUserId }) return null

        val childrenMap = validMembers
            .groupBy { it.matrixParentId }
            .mapValues { (_, list) ->
                list.sortedWith(compareBy({ it.matrixSlot }, { it.createdAt }, { it.id }))
            }

        val queue = ArrayDeque<Long>()
        val visited = HashSet<Long>()
        queue.addLast(rootUserId)
        visited.add(rootUserId)

        while (queue.isNotEmpty()) {
            val currentId = queue.removeFirst()
            val children = childrenMap[currentId].orEmpty()
            if (children.size < MATRIX_WIDTH) {
                val usedSlots = children.map { it.matrixSlot }.toSet()
                val freeSlot = (1..MATRIX_WIDTH).firstOrNull { it !in usedSlots } ?: (children.size + 1)
                return currentId to freeSlot
            }
            for (child in children) {
                if (visited.add(child.id)) {
                    queue.addLast(child.id)
                }
            }
        }
        return null
    }

    fun wouldCreateMatrixCycle(
        memberId: Long,
        candidateParentId: Long,
        members: List<UserEntity>
    ): Boolean {
        if (memberId == candidateParentId) return true
        val memberMap = members.associateBy { it.id }
        val visited = HashSet<Long>()
        var cursor: Long? = candidateParentId
        while (cursor != null && visited.add(cursor)) {
            if (cursor == memberId) return true
            cursor = memberMap[cursor]?.matrixParentId
        }
        return false
    }

    fun getUplineAncestors(memberId: Long, members: List<UserEntity>): List<Long> {
        val memberMap = members.associateBy { it.id }
        val result = ArrayList<Long>()
        val visited = HashSet<Long>()
        visited.add(memberId)
        var cursor = memberMap[memberId]?.matrixParentId
        while (cursor != null && visited.add(cursor)) {
            if (memberMap.containsKey(cursor)) {
                result.add(cursor)
            }
            cursor = memberMap[cursor]?.matrixParentId
        }
        return result
    }

    fun countMatrixDownline(memberId: Long, members: List<UserEntity>): Int {
        val childrenMap = members.groupBy { it.matrixParentId }
        val queue = ArrayDeque<Long>()
        val visited = HashSet<Long>()
        queue.addLast(memberId)
        visited.add(memberId)
        var count = 0

        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            for (child in childrenMap[current].orEmpty()) {
                if (visited.add(child.id)) {
                    count++
                    queue.addLast(child.id)
                }
            }
        }
        return count
    }

    fun computeMemberNetworkStats(
        memberId: Long,
        members: List<UserEntity>,
        fundedUserIds: Set<Long>,
        levels: List<ReferralLevelEntity>
    ): MemberNetworkStats {
        val directReferrals = members
            .filter { it.referredByUserId == memberId }
            .sortedByDescending { it.createdAt }
        val fundedDirectCount = directReferrals.count { it.id in fundedUserIds }

        val childrenMap = members
            .groupBy { it.matrixParentId }
            .mapValues { (_, list) ->
                list.sortedWith(compareBy({ it.matrixSlot }, { it.createdAt }, { it.id }))
            }

        val directMatrixChildren = childrenMap[memberId].orEmpty()
        val depthStats = ArrayList<MatrixDepthStat>()
        var totalMatrixCount = 0
        var fundedMatrixCount = 0

        var frontier = directMatrixChildren
        val visited = HashSet<Long>()
        visited.add(memberId)
        var depth = 1
        var capacity = MATRIX_WIDTH

        while (frontier.isNotEmpty() && depth <= 10) {
            val uniqueLayer = frontier.filter { visited.add(it.id) }
            if (uniqueLayer.isEmpty()) break
            totalMatrixCount += uniqueLayer.size
            fundedMatrixCount += uniqueLayer.count { it.id in fundedUserIds }
            depthStats.add(
                MatrixDepthStat(
                    depth = depth,
                    filledCount = uniqueLayer.size,
                    capacity = capacity
                )
            )
            frontier = uniqueLayer.flatMap { childrenMap[it.id].orEmpty() }
            depth++
            capacity *= MATRIX_WIDTH
        }

        // Always show at least Depths 1..3 in breakdown so user sees 3 -> 9 -> 27 math clearly
        var targetDepth = depthStats.size + 1
        while (targetDepth <= 3) {
            val cap = when (targetDepth) {
                1 -> 3
                2 -> 9
                else -> 27
            }
            depthStats.add(MatrixDepthStat(depth = targetDepth, filledCount = 0, capacity = cap))
            targetDepth++
        }

        val sortedLevels = levels.sortedBy { it.levelNumber }
        val unlockedLevels = sortedLevels.filter { totalMatrixCount >= it.requiredMembers }
        val nextLevel = sortedLevels.firstOrNull { totalMatrixCount < it.requiredMembers }
        val earnedGifts = unlockedLevels.mapNotNull { lvl ->
            lvl.giftReward.trim().takeIf { it.isNotEmpty() }
        }

        return MemberNetworkStats(
            directReferrals = directReferrals,
            fundedDirectCount = fundedDirectCount,
            directMatrixChildren = directMatrixChildren,
            totalMatrixTeamCount = totalMatrixCount,
            fundedMatrixTeamCount = fundedMatrixCount,
            depthStats = depthStats,
            unlockedLevels = unlockedLevels,
            nextLevel = nextLevel,
            earnedGifts = earnedGifts
        )
    }

    fun getSubtreeMembers(
        memberId: Long,
        members: List<UserEntity>,
        fundedUserIds: Set<Long>
    ): List<MatrixSubtreeNode> {
        val childrenMap = members
            .groupBy { it.matrixParentId }
            .mapValues { (_, list) ->
                list.sortedWith(compareBy({ it.matrixSlot }, { it.createdAt }, { it.id }))
            }
        val result = ArrayList<MatrixSubtreeNode>()
        val visited = HashSet<Long>()
        visited.add(memberId)
        var frontier = childrenMap[memberId].orEmpty()
        var depth = 1

        while (frontier.isNotEmpty() && depth <= 10) {
            val layer = frontier.filter { visited.add(it.id) }
            if (layer.isEmpty()) break
            for (node in layer) {
                val directCount = childrenMap[node.id].orEmpty().size
                result.add(
                    MatrixSubtreeNode(
                        user = node,
                        depth = depth,
                        slot = node.matrixSlot,
                        directSlotCount = directCount,
                        downlineCount = countMatrixDownline(node.id, members),
                        isFunded = node.id in fundedUserIds
                    )
                )
            }
            frontier = layer.flatMap { childrenMap[it.id].orEmpty() }
            depth++
        }
        return result
    }

    fun buildLiveGrowthEvents(
        memberId: Long,
        members: List<UserEntity>,
        fundedUserIds: Set<Long>,
        levels: List<ReferralLevelEntity>,
        walletTransactions: List<WalletTransactionEntity>,
        directBonusInr: Int
    ): List<LiveGrowthEvent> {
        val memberMap = members.associateBy { it.id }
        val subtree = getSubtreeMembers(memberId, members, fundedUserIds)
        val events = ArrayList<LiveGrowthEvent>()

        // 1. Live team joins & spillover events inside this member's 1x3 matrix
        for (node in subtree) {
            val code = node.user.referralCode.ifBlank { defaultReferralCodeForUser(node.user.id) }
            val parentCode = node.user.matrixParentId?.let { pid ->
                memberMap[pid]?.referralCode?.ifBlank { defaultReferralCodeForUser(pid) }
            } ?: "Root"
            val relationLabel = if (node.user.referredByUserId == memberId) {
                "Direct Referral"
            } else {
                "Spillover Support"
            }
            events.add(
                LiveGrowthEvent(
                    id = "join_${node.user.id}",
                    type = LiveGrowthEventType.TEAM_JOIN,
                    title = "${node.user.fullName} ($code) joined Tier ${node.depth}",
                    subtitle = "$relationLabel • Placed in Slot ${node.slot} under $parentCode",
                    timestamp = node.user.createdAt,
                    badgeText = "Tier ${node.depth}"
                )
            )
        }

        // 2. Live Direct Referral Deposit credits & Unlocked Level Milestones from wallet or computed stats
        val levelTxMap = walletTransactions
            .filter { it.userId == memberId && it.courseId.startsWith("level_reward_") }
            .associateBy { it.courseId }

        val referralTxMap = walletTransactions
            .filter { it.userId == memberId && it.courseId.startsWith("referral_direct_") }
            .associateBy { it.courseId }

        val directReferrals = members.filter { it.referredByUserId == memberId }
        for (ref in directReferrals) {
            val tx = referralTxMap["referral_direct_${ref.id}"]
            if (tx != null || ref.id in fundedUserIds) {
                val refCode = ref.referralCode.ifBlank { defaultReferralCodeForUser(ref.id) }
                events.add(
                    LiveGrowthEvent(
                        id = "dep_${ref.id}",
                        type = LiveGrowthEventType.DEPOSIT_ACTIVE,
                        title = "${ref.fullName} ($refCode) activated Course Deposit",
                        subtitle = "Direct referral commission credited to your Wallet",
                        timestamp = tx?.createdAt ?: ref.createdAt,
                        badgeText = "+₹${tx?.amountInr ?: directBonusInr}"
                    )
                )
            }
        }

        val totalTeamCount = subtree.size
        val latestSubtreeTimestamp = subtree.maxOfOrNull { it.user.createdAt } ?: 0L
        for (lvl in levels.sortedBy { it.levelNumber }) {
            if (totalTeamCount >= lvl.requiredMembers) {
                val tx = levelTxMap["level_reward_${lvl.levelNumber}"]
                val giftSuffix = lvl.giftReward.trim().takeIf { it.isNotEmpty() }?.let { " + $it" } ?: ""
                events.add(
                    LiveGrowthEvent(
                        id = "lvl_${lvl.levelNumber}",
                        type = LiveGrowthEventType.LEVEL_UNLOCKED,
                        title = "Level ${lvl.levelNumber} Unlocked (${lvl.requiredMembers} Team Members)",
                        subtitle = "Achievement reward: ₹${lvl.incentiveInr}$giftSuffix",
                        timestamp = tx?.createdAt ?: latestSubtreeTimestamp,
                        badgeText = "L${lvl.levelNumber}"
                    )
                )
            }
        }

        return events.sortedByDescending { it.timestamp }
    }
}

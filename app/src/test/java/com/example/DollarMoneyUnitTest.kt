package com.example

import com.example.data.local.CourseSeedData
import com.example.data.local.entity.UserEntity
import com.example.domain.ReferralMatrixEngine
import com.example.security.BankValidator
import com.example.security.ContactValidator
import com.example.security.PasswordHasher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DollarMoneyUnitTest {

    @Test
    fun `courses have exact requested prices and daily incentives`() {
        val courses = CourseSeedData.courses
        assertEquals(14, courses.size)

        val dm = courses.first { it.id == CourseSeedData.COURSE_DIGITAL_MARKETING }
        val sm = courses.first { it.id == CourseSeedData.COURSE_SHARE_MARKET }
        val tw = courses.first { it.id == CourseSeedData.COURSE_TEAM_WORK }
        val save = courses.first { it.id == CourseSeedData.COURSE_SAVE_MONEY }

        assertEquals(1099, dm.priceInr)
        assertEquals(30, dm.dailyIncentiveInr)

        assertEquals(2099, sm.priceInr)
        assertEquals(60, sm.dailyIncentiveInr)

        assertEquals(2999, tw.priceInr)
        assertEquals(100, tw.dailyIncentiveInr)

        assertEquals(3999, save.priceInr)
        assertEquals(120, save.dailyIncentiveInr)

        assertTrue(courses.any { it.priceInr == 4999 })
        assertTrue(courses.any { it.priceInr == 5999 })
        assertTrue(courses.any { it.priceInr == 7999 })
        assertTrue(courses.any { it.priceInr == 9999 })
        assertTrue(courses.any { it.priceInr == 12999 })
        assertTrue(courses.any { it.priceInr == 15999 })
        assertTrue(courses.any { it.priceInr == 17999 })
        assertTrue(courses.any { it.priceInr == 19999 })
        assertTrue(courses.any { it.priceInr == 24999 })
        assertTrue(courses.any { it.priceInr == 49999 })

        assertEquals(24, CourseSeedData.lessons.size)
    }

    @Test
    fun `contact validator supports email and 10 digit Indian mobile numbers`() {
        val email = ContactValidator.parseEmailOrMobile("User@Example.COM ")
        assertTrue(email is ContactValidator.ParsedContact.Email)
        assertEquals("user@example.com", (email as ContactValidator.ParsedContact.Email).normalized)

        val mobile = ContactValidator.parseEmailOrMobile("+91 98765-43210")
        assertTrue(mobile is ContactValidator.ParsedContact.Mobile)
        assertEquals("9876543210", (mobile as ContactValidator.ParsedContact.Mobile).normalized)

        val invalid = ContactValidator.parseEmailOrMobile("12345")
        assertTrue(invalid is ContactValidator.ParsedContact.Invalid)
    }

    @Test
    fun `password hasher verifies salted PBKDF2 hashes correctly`() {
        val hash = PasswordHasher.hashPassword("Secret#123")
        assertTrue(PasswordHasher.verifyPassword("Secret#123", hash))
        assertFalse(PasswordHasher.verifyPassword("WrongPass", hash))
        assertEquals(6, PasswordHasher.generateVerificationCode().length)
        assertTrue(PasswordHasher.generateWithdrawalRef().startsWith("WD"))
    }

    @Test
    fun `bank validator validates account numbers IFSC codes and masks accounts`() {
        assertTrue(BankValidator.isValidAccountNumber("123456789012"))
        assertTrue(BankValidator.isValidAccountNumber("123456789"))
        assertFalse(BankValidator.isValidAccountNumber("12345678"))
        assertFalse(BankValidator.isValidAccountNumber("1234567890123456789"))

        assertTrue(BankValidator.isValidIfsc("sbin0001234"))
        assertTrue(BankValidator.isValidIfsc("HDFC0000123"))
        assertFalse(BankValidator.isValidIfsc("SBIN1001234"))
        assertFalse(BankValidator.isValidIfsc("SBI0001234"))

        assertEquals("SBIN0001234", BankValidator.normalizeIfsc(" sbin0001234 "))
        assertEquals("••••9012", BankValidator.maskAccountNumber("123456789012"))
    }

    @Test
    fun `bank validator validates and normalizes UTR numbers`() {
        assertTrue(BankValidator.isValidUtr("435219876543"))
        assertTrue(BankValidator.isValidUtr(" hdfcr52026121800001234 "))
        assertEquals("HDFCR52026121800001234", BankValidator.normalizeUtr(" hdfcr-52026121800001234 "))
        assertFalse(BankValidator.isValidUtr(""))
        assertFalse(BankValidator.isValidUtr("123456789"))
    }

    @Test
    fun `referral matrix engine parses links builds 1x3 spillover and verifies 10 levels`() {
        assertEquals("DM1001", ReferralMatrixEngine.parseReferralCode("https://dollarmoney.app/join?ref=DM1001"))
        assertEquals("DM1005", ReferralMatrixEngine.parseReferralCode("#dm-1005"))
        assertEquals("https://dollarmoney.app/join?ref=DM1001", ReferralMatrixEngine.buildReferralLink("DM1001"))

        val levels = ReferralMatrixEngine.defaultLevels
        assertEquals(10, levels.size)
        assertEquals(20, levels[0].requiredMembers)
        assertEquals(1000, levels[0].incentiveInr)
        assertEquals("Cycle", levels[5].giftReward)
        assertEquals("Cooker", levels[6].giftReward)
        assertEquals("Washing Machine", levels[7].giftReward)
        assertEquals("Fridge", levels[8].giftReward)
        assertEquals(1000, levels[9].requiredMembers)
        assertEquals(30000, levels[9].incentiveInr)
        assertEquals("Bike", levels[9].giftReward)

        val members = mutableListOf(
            UserEntity(id = 1, fullName = "Root", passwordHash = "x", role = "MEMBER", referralCode = "DM1001", createdAt = 1L)
        )
        // Simulate 12 signups all referred by Root (id=1):
        // Slots 1..3 go directly under id=1; slots 4..6 spill under id=2; slots 7..9 under id=3; slots 10..12 under id=4.
        for (i in 2..13) {
            val placement = ReferralMatrixEngine.findNextMatrixSlot(1L, members)!!
            members.add(
                UserEntity(
                    id = i.toLong(),
                    fullName = "Member $i",
                    passwordHash = "x",
                    role = "MEMBER",
                    referralCode = "DM${1000 + i}",
                    referredByUserId = 1L,
                    matrixParentId = placement.first,
                    matrixSlot = placement.second,
                    createdAt = i.toLong()
                )
            )
        }

        val rootStats = ReferralMatrixEngine.computeMemberNetworkStats(
            memberId = 1L,
            members = members,
            fundedUserIds = setOf(2L, 3L),
            levels = levels
        )
        assertEquals(3, rootStats.directMatrixChildren.size)
        assertEquals(12, rootStats.totalMatrixTeamCount)
        assertEquals(12, rootStats.directReferrals.size)
        assertEquals(2, rootStats.fundedDirectCount)
        assertEquals(3, rootStats.depthStats[0].filledCount)
        assertEquals(9, rootStats.depthStats[1].filledCount)
        assertEquals(0, rootStats.unlockedLevels.size)
        assertEquals(1, rootStats.nextLevel?.levelNumber)
        assertEquals(3, ReferralMatrixEngine.countMatrixDownline(2L, members))
    }

    @Test
    fun `live growth events and per-member subtree track upline chain and level unlocks`() {
        val levels = ReferralMatrixEngine.defaultLevels
        val members = mutableListOf(
            UserEntity(id = 1, fullName = "Root", passwordHash = "x", role = "MEMBER", referralCode = "DM1001", createdAt = 10L)
        )
        // Add 20 team members under Root so Level 1 unlocks
        for (i in 2..21) {
            val placement = ReferralMatrixEngine.findNextMatrixSlot(1L, members)!!
            members.add(
                UserEntity(
                    id = i.toLong(),
                    fullName = "Member $i",
                    passwordHash = "x",
                    role = "MEMBER",
                    referralCode = "DM${1000 + i}",
                    referredByUserId = 1L,
                    matrixParentId = placement.first,
                    matrixSlot = placement.second,
                    createdAt = (i * 10).toLong()
                )
            )
        }

        val rootSubtree = ReferralMatrixEngine.getSubtreeMembers(1L, members, setOf(2L, 5L))
        assertEquals(20, rootSubtree.size)
        assertEquals(1, rootSubtree.first().depth)
        assertTrue(rootSubtree.first().isFunded)

        // Check upline support chain for a Tier 2 spillover member (Member 5 is under Member 2 -> Root)
        val member5Uplines = ReferralMatrixEngine.getUplineAncestors(5L, members)
        assertEquals(listOf(2L, 1L), member5Uplines)

        val liveEvents = ReferralMatrixEngine.buildLiveGrowthEvents(
            memberId = 1L,
            members = members,
            fundedUserIds = setOf(2L),
            levels = levels,
            walletTransactions = emptyList(),
            directBonusInr = 100
        )
        assertTrue(liveEvents.any { it.id == "lvl_1" && it.badgeText == "L1" })
        assertTrue(liveEvents.any { it.id == "dep_2" && it.badgeText == "+₹100" })
        assertTrue(liveEvents.any { it.id == "join_5" })
    }
}

package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.sessionDataStore by preferencesDataStore(name = "dollar_money_session")

class SessionPreferences(private val context: Context) {
    private val activeUserIdKey = longPreferencesKey("active_user_id")
    private val catalogSeedVersionKey = intPreferencesKey("catalog_seed_version")
    private val directReferralBonusKey = intPreferencesKey("direct_referral_bonus_inr")
    private val referralLevelsSeedVersionKey = intPreferencesKey("referral_levels_seed_version")

    companion object {
        const val DEFAULT_DIRECT_REFERRAL_BONUS_INR = 100
    }

    val activeUserIdFlow: Flow<Long?> = context.sessionDataStore.data.map { prefs ->
        prefs[activeUserIdKey]
    }

    val directReferralBonusFlow: Flow<Int> = context.sessionDataStore.data.map { prefs ->
        prefs[directReferralBonusKey] ?: DEFAULT_DIRECT_REFERRAL_BONUS_INR
    }

    suspend fun setActiveUserId(userId: Long?) {
        context.sessionDataStore.edit { prefs ->
            if (userId == null) {
                prefs.remove(activeUserIdKey)
            } else {
                prefs[activeUserIdKey] = userId
            }
        }
    }

    suspend fun getActiveUserId(): Long? {
        return context.sessionDataStore.data.first()[activeUserIdKey]
    }

    suspend fun getCatalogSeedVersion(): Int {
        return context.sessionDataStore.data.first()[catalogSeedVersionKey] ?: 0
    }

    suspend fun setCatalogSeedVersion(version: Int) {
        context.sessionDataStore.edit { prefs ->
            prefs[catalogSeedVersionKey] = version
        }
    }

    suspend fun getDirectReferralBonusInr(): Int {
        return context.sessionDataStore.data.first()[directReferralBonusKey]
            ?: DEFAULT_DIRECT_REFERRAL_BONUS_INR
    }

    suspend fun setDirectReferralBonusInr(amountInr: Int) {
        context.sessionDataStore.edit { prefs ->
            prefs[directReferralBonusKey] = amountInr.coerceAtLeast(0)
        }
    }

    suspend fun getReferralLevelsSeedVersion(): Int {
        return context.sessionDataStore.data.first()[referralLevelsSeedVersionKey] ?: 0
    }

    suspend fun setReferralLevelsSeedVersion(version: Int) {
        context.sessionDataStore.edit { prefs ->
            prefs[referralLevelsSeedVersionKey] = version
        }
    }
}

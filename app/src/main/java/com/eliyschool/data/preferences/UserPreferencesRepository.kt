package com.eliyschool.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.eliyschool.data.local.ClassLevel
import com.eliyschool.ui.theme.ThemePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "eliyschool_prefs")

data class LearnerProfile(
    val name: String = "",
    val avatarIndex: Int = 0,
    val classLevel: ClassLevel = ClassLevel.FORM_5,
    val onboardingCompleted: Boolean = false,
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val totalXp: Int = 0,
    val streakDays: Int = 1,
    val lastStudyDayEpoch: Long = 0L,
    val peerId: String = "",
    val seedVersion: Int = 0
) {
    val levelNumber: Int get() = (totalXp / 150) + 1
    val xpIntoCurrentLevel: Int get() = totalXp % 150
    val rankTitle: String
        get() = when {
            levelNumber >= 15 -> "GCE Grandmaster"
            levelNumber >= 10 -> "Senior Fellow"
            levelNumber >= 6 -> "Honours Scholar"
            levelNumber >= 3 -> "Rising Star"
            else -> "Curious Explorer"
        }
}

class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val LEARNER_NAME = stringPreferencesKey("learner_name")
        val AVATAR_INDEX = intPreferencesKey("avatar_index")
        val CLASS_LEVEL = stringPreferencesKey("class_level")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val THEME_PREF = stringPreferencesKey("theme_pref")
        val TOTAL_XP = intPreferencesKey("total_xp")
        val STREAK_DAYS = intPreferencesKey("streak_days")
        val LAST_STUDY_DAY = longPreferencesKey("last_study_day")
        val PEER_ID = stringPreferencesKey("peer_id")
        val SEED_VERSION = intPreferencesKey("seed_version")
    }

    val profileFlow: Flow<LearnerProfile> = context.dataStore.data.map { prefs ->
        val classLevelStr = prefs[Keys.CLASS_LEVEL] ?: ClassLevel.FORM_5.name
        val classLevel = runCatching { ClassLevel.valueOf(classLevelStr) }.getOrDefault(ClassLevel.FORM_5)
        val themeStr = prefs[Keys.THEME_PREF] ?: ThemePreference.SYSTEM.name
        val themePref = runCatching { ThemePreference.valueOf(themeStr) }.getOrDefault(ThemePreference.SYSTEM)
        LearnerProfile(
            name = prefs[Keys.LEARNER_NAME] ?: "",
            avatarIndex = prefs[Keys.AVATAR_INDEX] ?: 0,
            classLevel = classLevel,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            themePreference = themePref,
            totalXp = prefs[Keys.TOTAL_XP] ?: 0,
            streakDays = prefs[Keys.STREAK_DAYS] ?: 1,
            lastStudyDayEpoch = prefs[Keys.LAST_STUDY_DAY] ?: 0L,
            peerId = prefs[Keys.PEER_ID] ?: "",
            seedVersion = prefs[Keys.SEED_VERSION] ?: 0
        )
    }

    suspend fun ensurePeerId(): String {
        var generated = ""
        context.dataStore.edit { prefs ->
            val existing = prefs[Keys.PEER_ID]
            if (existing.isNullOrBlank()) {
                generated = "KS-" + UUID.randomUUID().toString().take(8).uppercase()
                prefs[Keys.PEER_ID] = generated
            } else {
                generated = existing
            }
        }
        return generated
    }

    suspend fun saveOnboarding(name: String, avatarIndex: Int, classLevel: ClassLevel) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LEARNER_NAME] = name.trim().ifEmpty { "Scholar" }
            prefs[Keys.AVATAR_INDEX] = avatarIndex
            prefs[Keys.CLASS_LEVEL] = classLevel.name
            prefs[Keys.ONBOARDING_COMPLETED] = true
            if (prefs[Keys.PEER_ID].isNullOrBlank()) {
                prefs[Keys.PEER_ID] = "KS-" + UUID.randomUUID().toString().take(8).uppercase()
            }
            if ((prefs[Keys.LAST_STUDY_DAY] ?: 0L) == 0L) {
                prefs[Keys.LAST_STUDY_DAY] = currentEpochDay()
                prefs[Keys.STREAK_DAYS] = 1
            }
        }
    }

    suspend fun updateClassLevel(classLevel: ClassLevel) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CLASS_LEVEL] = classLevel.name
        }
    }

    suspend fun updateProfileIdentity(name: String, avatarIndex: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LEARNER_NAME] = name.trim().ifEmpty { "Scholar" }
            prefs[Keys.AVATAR_INDEX] = avatarIndex
        }
    }

    suspend fun setThemePreference(themePreference: ThemePreference) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_PREF] = themePreference.name
        }
    }

    suspend fun awardXpAndUpdateStreak(xpDelta: Int) {
        val today = currentEpochDay()
        context.dataStore.edit { prefs ->
            val currentXp = prefs[Keys.TOTAL_XP] ?: 0
            prefs[Keys.TOTAL_XP] = currentXp + xpDelta

            val lastDay = prefs[Keys.LAST_STUDY_DAY] ?: 0L
            val streak = prefs[Keys.STREAK_DAYS] ?: 1
            when {
                lastDay == 0L -> {
                    prefs[Keys.STREAK_DAYS] = 1
                    prefs[Keys.LAST_STUDY_DAY] = today
                }
                today == lastDay + 1 -> {
                    prefs[Keys.STREAK_DAYS] = streak + 1
                    prefs[Keys.LAST_STUDY_DAY] = today
                }
                today > lastDay + 1 -> {
                    prefs[Keys.STREAK_DAYS] = 1
                    prefs[Keys.LAST_STUDY_DAY] = today
                }
            }
        }
    }

    suspend fun setSeedVersion(version: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SEED_VERSION] = version
        }
    }

    private fun currentEpochDay(): Long = System.currentTimeMillis() / 86_400_000L
}

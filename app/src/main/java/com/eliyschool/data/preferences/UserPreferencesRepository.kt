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
    val seedVersion: Int = 0,
    /** XP earned on [xpDayEpoch] (resets every day). */
    val xpToday: Int = 0,
    val xpDayEpoch: Long = 0L,
    val dailyGoalXp: Int = 50,
    /** Last 7 days of XP, oldest first, keyed by epoch day ("day:xp,day:xp"). */
    val xpHistory: String = "",
    val soundOn: Boolean = true,
    val motto: String = "",
    val school: String = "",
    val dreamJob: String = "",
    val favouriteSubject: String = "",
    val joinedEpochDay: Long = 0L,
    val bestStreak: Int = 0
) {
    /** XP earned today (0 if the stored value is from an earlier day). */
    val xpTodayNow: Int get() = if (xpDayEpoch == currentEpochDay()) xpToday else 0

    /** Streak that is still alive: 0 when the learner skipped yesterday and has not studied today. */
    val liveStreak: Int
        get() = if (lastStudyDayEpoch == 0L || currentEpochDay() - lastStudyDayEpoch > 1) 0 else streakDays

    val studiedToday: Boolean get() = lastStudyDayEpoch == currentEpochDay()

    /** XP per day for the last 7 days ending today, oldest first. */
    fun lastSevenDays(): List<Pair<Long, Int>> {
        val map = xpHistory.split(",").mapNotNull {
            val p = it.split(":")
            if (p.size == 2) p[0].toLongOrNull()?.let { d -> d to (p[1].toIntOrNull() ?: 0) } else null
        }.toMap()
        val today = currentEpochDay()
        return (6 downTo 0).map { back -> (today - back) to (map[today - back] ?: 0) }
    }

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
        val XP_TODAY = intPreferencesKey("xp_today")
        val XP_DAY = longPreferencesKey("xp_day")
        val DAILY_GOAL = intPreferencesKey("daily_goal")
        val XP_HISTORY = stringPreferencesKey("xp_history")
        val SOUND_ON = booleanPreferencesKey("sound_on")
        val MOTTO = stringPreferencesKey("motto")
        val SCHOOL = stringPreferencesKey("school")
        val DREAM_JOB = stringPreferencesKey("dream_job")
        val FAV_SUBJECT = stringPreferencesKey("fav_subject")
        val JOINED_DAY = longPreferencesKey("joined_day")
        val BEST_STREAK = intPreferencesKey("best_streak")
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
            seedVersion = prefs[Keys.SEED_VERSION] ?: 0,
            xpToday = prefs[Keys.XP_TODAY] ?: 0,
            xpDayEpoch = prefs[Keys.XP_DAY] ?: 0L,
            dailyGoalXp = prefs[Keys.DAILY_GOAL] ?: 50,
            xpHistory = prefs[Keys.XP_HISTORY] ?: "",
            soundOn = prefs[Keys.SOUND_ON] ?: true,
            motto = prefs[Keys.MOTTO] ?: "",
            school = prefs[Keys.SCHOOL] ?: "",
            dreamJob = prefs[Keys.DREAM_JOB] ?: "",
            favouriteSubject = prefs[Keys.FAV_SUBJECT] ?: "",
            joinedEpochDay = prefs[Keys.JOINED_DAY] ?: 0L,
            bestStreak = prefs[Keys.BEST_STREAK] ?: 0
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
            if ((prefs[Keys.JOINED_DAY] ?: 0L) == 0L) prefs[Keys.JOINED_DAY] = currentEpochDay()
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

            if ((prefs[Keys.JOINED_DAY] ?: 0L) == 0L) prefs[Keys.JOINED_DAY] = today
            val xpDay = prefs[Keys.XP_DAY] ?: 0L
            prefs[Keys.XP_TODAY] = (if (xpDay == today) prefs[Keys.XP_TODAY] ?: 0 else 0) + xpDelta
            prefs[Keys.XP_DAY] = today
            val history = (prefs[Keys.XP_HISTORY] ?: "").split(",").mapNotNull {
                val p = it.split(":")
                if (p.size == 2) p[0].toLongOrNull()?.let { d -> d to (p[1].toIntOrNull() ?: 0) } else null
            }.toMap().toMutableMap()
            history[today] = (history[today] ?: 0) + xpDelta
            prefs[Keys.XP_HISTORY] = history.filterKeys { it > today - 7 }.toSortedMap().entries.joinToString(",") { "${it.key}:${it.value}" }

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
            val s = prefs[Keys.STREAK_DAYS] ?: 1
            if (s > (prefs[Keys.BEST_STREAK] ?: 0)) prefs[Keys.BEST_STREAK] = s
        }
    }

    suspend fun setSoundOn(on: Boolean) {
        context.dataStore.edit { it[Keys.SOUND_ON] = on }
    }

    suspend fun setDailyGoal(xp: Int) {
        context.dataStore.edit { it[Keys.DAILY_GOAL] = xp }
    }

    suspend fun updateAboutMe(motto: String, school: String, dreamJob: String, favouriteSubject: String) {
        context.dataStore.edit {
            it[Keys.MOTTO] = motto.trim().take(140)
            it[Keys.SCHOOL] = school.trim().take(80)
            it[Keys.DREAM_JOB] = dreamJob.trim().take(60)
            it[Keys.FAV_SUBJECT] = favouriteSubject.trim().take(60)
        }
    }

    suspend fun setSeedVersion(version: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SEED_VERSION] = version
        }
    }

}

/** Today's date as days since 1970 in the phone's time zone. */
fun currentEpochDay(): Long {
    val now = System.currentTimeMillis()
    return (now + java.util.TimeZone.getDefault().getOffset(now)) / 86_400_000L
}

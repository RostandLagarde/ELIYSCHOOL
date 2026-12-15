package com.eliyschool.data.seed

import android.content.Context
import androidx.room.withTransaction
import com.eliyschool.data.local.AppDatabase
import com.eliyschool.data.local.LessonEntity
import com.eliyschool.data.local.QuizQuestionEntity
import com.eliyschool.data.local.SubjectEntity
import com.eliyschool.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject

data class SeedBundle(
    val subjects: List<SubjectEntity>,
    val lessons: List<LessonEntity>,
    val questions: List<QuizQuestionEntity>
)

/**
 * The APK only carries the curriculum index (assets/curriculum_index.json): levels, subjects
 * and lesson titles. The lessons themselves are downloaded from the ELIYSCHOOL server when a
 * learner opens them, then kept on the phone for offline study.
 *
 * Bump CURRENT_SEED_VERSION whenever the index format changes. Downloaded lessons and learner
 * progress are kept when the index is refreshed.
 */
object CurriculumSeeder {
    const val CURRENT_SEED_VERSION = 11
    const val ASSET_NAME = "curriculum_index.json"

    suspend fun ensureSeeded(
        context: Context,
        db: AppDatabase,
        prefsRepo: UserPreferencesRepository
    ) {
        val profile = prefsRepo.profileFlow.first()
        val count = db.curriculumDao().getSubjectCount()
        if (profile.seedVersion >= CURRENT_SEED_VERSION && count > 0) return

        val json = context.assets.open(ASSET_NAME).bufferedReader(Charsets.UTF_8).use { it.readText() }
        val index = parse(json)
        applyIndex(db, index.subjects, index.lessons, removeMissing = true)
        prefsRepo.setSeedVersion(CURRENT_SEED_VERSION)
    }

    /**
     * Merges subject and lesson headers into the database. A lesson whose server hash changed is
     * marked as not downloaded, but its old text is kept so it can still be read offline.
     */
    suspend fun applyIndex(
        db: AppDatabase,
        subjects: List<SubjectEntity>,
        headers: List<LessonEntity>,
        removeMissing: Boolean,
        onlySubjectId: String? = null
    ) {
        val dao = db.curriculumDao()
        db.withTransaction {
            if (subjects.isNotEmpty()) {
                dao.insertSubjects(subjects)
                if (removeMissing && onlySubjectId == null) {
                    val keep = subjects.map { it.id }.toSet()
                    dao.getSubjectIds().filter { it !in keep }.chunked(500).forEach { dao.deleteSubjects(it) }
                }
            }
            val existing = (if (onlySubjectId != null) dao.getLessonsForSubjectOnce(onlySubjectId) else dao.getAllLessonsOnce())
                .associateBy { it.id }
            val merged = headers.map { h ->
                val old = existing[h.id]
                if (old == null) {
                    h
                } else {
                    old.copy(
                        subjectId = h.subjectId,
                        orderIndex = h.orderIndex,
                        title = h.title,
                        durationMinutes = h.durationMinutes,
                        contentHash = h.contentHash,
                        downloaded = old.downloaded && old.contentHash == h.contentHash && h.contentHash.isNotEmpty()
                    )
                }
            }
            dao.insertLessons(merged)
            if (removeMissing) {
                val keep = headers.map { it.id }.toSet()
                existing.keys.filter { it !in keep }.chunked(500).forEach { dao.deleteLessons(it) }
            }
        }
    }

    fun parse(json: String): SeedBundle {
        val root = JSONObject(json)
        val subjects = root.getJSONArray("subjects").map(::parseSubject)
        val lessons = root.getJSONArray("lessons").map(::parseLesson)
        val questions = root.optJSONArray("questions")?.map(::parseQuestion) ?: emptyList()
        return SeedBundle(subjects, lessons, questions)
    }

    fun parseSubject(o: JSONObject) = SubjectEntity(
        id = o.getString("id"),
        classLevel = o.getString("classLevel"),
        name = o.getString("name"),
        iconKey = o.optString("iconKey", "general"),
        colorHex = o.optLong("colorHex", 0xFF2E7D32),
        description = o.optString("description"),
        examFocus = o.optString("examFocus")
    )

    /** Parses either a full lesson (from the server) or a header (index / subject list). */
    fun parseLesson(o: JSONObject): LessonEntity {
        val full = o.has("conceptBody")
        return LessonEntity(
            id = o.getString("id"),
            subjectId = o.getString("subjectId"),
            orderIndex = o.getInt("orderIndex"),
            title = o.getString("title"),
            durationMinutes = o.optInt("durationMinutes", 40),
            objectives = o.optString("objectives"),
            conceptBody = o.optString("conceptBody"),
            workedExample = o.optString("workedExample"),
            keyTakeaways = o.optString("keyTakeaways"),
            mustMemorise = o.optString("mustMemorise"),
            exercise = o.optString("exercise"),
            practicePrompt = o.optString("practicePrompt"),
            practiceOptions = o.optString("practiceOptions"),
            practiceCorrectIndex = o.optInt("practiceCorrectIndex", 0),
            practiceExplanation = o.optString("practiceExplanation"),
            xpReward = o.optInt("xpReward", 35),
            contentHash = o.optString("hash"),
            downloaded = full
        )
    }

    fun parseQuestion(o: JSONObject) = QuizQuestionEntity(
        id = o.getString("id"),
        subjectId = o.getString("subjectId"),
        classLevel = o.getString("classLevel"),
        examBoard = o.getString("examBoard"),
        yearLabel = o.optString("yearLabel", "Practice"),
        questionText = o.getString("questionText"),
        options = o.getString("options"),
        correctIndex = o.getInt("correctIndex"),
        stepByStepSolution = o.optString("stepByStepSolution"),
        examinerTip = o.optString("examinerTip"),
        difficulty = o.optString("difficulty", "Standard")
    )

    inline fun <T> JSONArray.map(transform: (JSONObject) -> T): List<T> =
        List(length()) { i -> transform(getJSONObject(i)) }
}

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
 * Loads the bundled ELIYSCHOOL curriculum (assets/curriculum.json) into the offline Room
 * database. The JSON is compiled from the plain-text content files in /content by
 * tools/build_content.py. Bump CURRENT_SEED_VERSION whenever the content changes so that
 * installed apps refresh their curriculum (learner progress is kept).
 */
object CurriculumSeeder {
    const val CURRENT_SEED_VERSION = 3
    const val ASSET_NAME = "curriculum.json"

    suspend fun ensureSeeded(
        context: Context,
        db: AppDatabase,
        prefsRepo: UserPreferencesRepository
    ) {
        val profile = prefsRepo.profileFlow.first()
        val count = db.curriculumDao().getSubjectCount()
        if (profile.seedVersion >= CURRENT_SEED_VERSION && count > 0) return

        val json = context.assets.open(ASSET_NAME).bufferedReader(Charsets.UTF_8).use { it.readText() }
        val bundle = parse(json)

        db.withTransaction {
            val dao = db.curriculumDao()
            dao.clearQuestions()
            dao.clearLessons()
            dao.clearSubjects()
            dao.insertSubjects(bundle.subjects)
            dao.insertLessons(bundle.lessons)
            dao.insertQuestions(bundle.questions)
        }
        prefsRepo.setSeedVersion(CURRENT_SEED_VERSION)
    }

    fun parse(json: String): SeedBundle {
        val root = JSONObject(json)
        val subjects = root.getJSONArray("subjects").map { o ->
            SubjectEntity(
                id = o.getString("id"),
                classLevel = o.getString("classLevel"),
                name = o.getString("name"),
                iconKey = o.getString("iconKey"),
                colorHex = o.getLong("colorHex"),
                description = o.getString("description"),
                examFocus = o.getString("examFocus")
            )
        }
        val lessons = root.getJSONArray("lessons").map { o ->
            LessonEntity(
                id = o.getString("id"),
                subjectId = o.getString("subjectId"),
                orderIndex = o.getInt("orderIndex"),
                title = o.getString("title"),
                durationMinutes = o.getInt("durationMinutes"),
                objectives = o.optString("objectives"),
                conceptBody = o.getString("conceptBody"),
                workedExample = o.getString("workedExample"),
                keyTakeaways = o.optString("keyTakeaways"),
                mustMemorise = o.optString("mustMemorise"),
                exercise = o.optString("exercise"),
                practicePrompt = o.getString("practicePrompt"),
                practiceOptions = o.getString("practiceOptions"),
                practiceCorrectIndex = o.getInt("practiceCorrectIndex"),
                practiceExplanation = o.optString("practiceExplanation"),
                xpReward = o.optInt("xpReward", 35)
            )
        }
        val questions = root.getJSONArray("questions").map { o ->
            QuizQuestionEntity(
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
        }
        return SeedBundle(subjects, lessons, questions)
    }

    private inline fun <T> JSONArray.map(transform: (JSONObject) -> T): List<T> =
        List(length()) { i -> transform(getJSONObject(i)) }
}

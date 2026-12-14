package com.eliyschool.data.repository

import com.eliyschool.data.local.AppDatabase
import com.eliyschool.data.local.ClassLevel
import com.eliyschool.data.local.EarnedBadgeEntity
import com.eliyschool.data.local.LessonEntity
import com.eliyschool.data.local.LessonProgressEntity
import com.eliyschool.data.local.QuizAttemptEntity
import com.eliyschool.data.local.QuizQuestionEntity
import com.eliyschool.data.local.StudyGroupMessageEntity
import com.eliyschool.data.local.SubjectEntity
import com.eliyschool.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.flow.Flow

class CurriculumRepository(
    private val db: AppDatabase,
    private val prefsRepo: UserPreferencesRepository
) {
    private val curriculumDao = db.curriculumDao()
    private val progressDao = db.progressDao()
    private val studyGroupDao = db.studyGroupDao()

    fun getSubjectsForClass(classLevel: ClassLevel): Flow<List<SubjectEntity>> =
        curriculumDao.getSubjectsForClass(classLevel.name)

    fun getAllSubjects(): Flow<List<SubjectEntity>> = curriculumDao.getAllSubjects()

    fun getSubjectById(subjectId: String): Flow<SubjectEntity?> = curriculumDao.getSubjectById(subjectId)

    fun getLessonsForSubject(subjectId: String): Flow<List<LessonEntity>> =
        curriculumDao.getLessonsForSubject(subjectId)

    fun getLessonById(lessonId: String): Flow<LessonEntity?> = curriculumDao.getLessonById(lessonId)

    fun getAllLessons(): Flow<List<LessonEntity>> = curriculumDao.getAllLessons()

    fun getQuestionsForSubject(subjectId: String): Flow<List<QuizQuestionEntity>> =
        curriculumDao.getQuestionsForSubject(subjectId)

    fun getQuestionsForClass(classLevel: ClassLevel): Flow<List<QuizQuestionEntity>> =
        curriculumDao.getQuestionsForClass(classLevel.name)

    fun getExamBankQuestions(): Flow<List<QuizQuestionEntity>> =
        curriculumDao.getExamBankQuestions()

    fun getAllQuestions(): Flow<List<QuizQuestionEntity>> = curriculumDao.getAllQuestions()

    suspend fun getQuestionsForSubjectOnce(subjectId: String): List<QuizQuestionEntity> =
        curriculumDao.getQuestionsForSubjectOnce(subjectId)

    fun getAllLessonProgress(): Flow<List<LessonProgressEntity>> = progressDao.getAllLessonProgress()

    fun getLessonProgressForSubject(subjectId: String): Flow<List<LessonProgressEntity>> =
        progressDao.getLessonProgressForSubject(subjectId)

    fun getAllQuizAttempts(): Flow<List<QuizAttemptEntity>> = progressDao.getAllQuizAttempts()

    fun getEarnedBadges(): Flow<List<EarnedBadgeEntity>> = progressDao.getEarnedBadges()

    suspend fun completeLesson(lesson: LessonEntity, practiceSolved: Boolean) {
        progressDao.upsertLessonProgress(
            LessonProgressEntity(
                lessonId = lesson.id,
                subjectId = lesson.subjectId,
                completed = true,
                practiceSolved = practiceSolved
            )
        )
        val bonus = if (practiceSolved) lesson.xpReward else (lesson.xpReward / 2)
        prefsRepo.awardXpAndUpdateStreak(bonus)
        evaluateBadges()
    }

    suspend fun recordQuizAttempt(
        subjectId: String,
        classLevel: ClassLevel,
        mode: String,
        examLabel: String,
        score: Int,
        totalQuestions: Int,
        durationSeconds: Int
    ): Int {
        val accuracy = if (totalQuestions > 0) score.toFloat() / totalQuestions else 0f
        val baseXp = score * 15
        val bonus = if (accuracy >= 0.8f) 30 else 0
        val modeBonus = if (mode == "MOCK_EXAM") 25 else 0
        val totalXp = baseXp + bonus + modeBonus

        progressDao.insertQuizAttempt(
            QuizAttemptEntity(
                subjectId = subjectId,
                classLevel = classLevel.name,
                mode = mode,
                examLabel = examLabel,
                score = score,
                totalQuestions = totalQuestions,
                xpEarned = totalXp,
                durationSeconds = durationSeconds
            )
        )
        prefsRepo.awardXpAndUpdateStreak(totalXp)
        evaluateBadges(lastAccuracy = accuracy, wasMock = mode == "MOCK_EXAM")
        return totalXp
    }

    private suspend fun evaluateBadges(lastAccuracy: Float = 0f, wasMock: Boolean = false) {
        val completedCount = progressDao.getCompletedLessonsCount()
        val quizCount = progressDao.getQuizAttemptsCount()

        if (completedCount >= 1) {
            progressDao.unlockBadge(
                EarnedBadgeEntity("first_lesson", "First Spark", "Completed your first offline Cameroon curriculum lesson.", "star")
            )
        }
        if (completedCount >= 5) {
            progressDao.unlockBadge(
                EarnedBadgeEntity("five_lessons", "Dedicated Scholar", "Mastered 5 interactive lessons offline.", "book")
            )
        }
        if (quizCount >= 1) {
            progressDao.unlockBadge(
                EarnedBadgeEntity("first_quiz", "Quiz Challenger", "Finished your first interactive subject quiz.", "bolt")
            )
        }
        if (lastAccuracy >= 0.8f) {
            progressDao.unlockBadge(
                EarnedBadgeEntity("ace_80", "Sharp Mind 80%+", "Scored 80% or higher on a quiz or mock paper.", "trophy")
            )
        }
        if (wasMock) {
            progressDao.unlockBadge(
                EarnedBadgeEntity("mock_finisher", "Exam Ready", "Completed a timed FSLC/GCE mock examination.", "timer")
            )
        }
    }

    // Study Group local encrypted log
    fun getRoomMessages(roomCode: String): Flow<List<StudyGroupMessageEntity>> =
        studyGroupDao.getMessagesForRoom(roomCode)

    suspend fun saveStudyGroupMessage(message: StudyGroupMessageEntity) {
        studyGroupDao.insertMessage(message)
    }

    suspend fun clearRoomMessages(roomCode: String) {
        studyGroupDao.clearRoomMessages(roomCode)
    }

    suspend fun unlockStudyGroupBadge() {
        progressDao.unlockBadge(
            EarnedBadgeEntity("p2p_connector", "Encrypted Peer", "Connected to an encrypted IPv4 peer-to-peer study group.", "lock")
        )
    }
}

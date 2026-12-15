package com.eliyschool.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CurriculumDao {
    @Query("SELECT * FROM subjects WHERE classLevel = :classLevel ORDER BY name ASC")
    fun getSubjectsForClass(classLevel: String): Flow<List<SubjectEntity>>

    @Query("SELECT * FROM subjects ORDER BY classLevel, name")
    fun getAllSubjects(): Flow<List<SubjectEntity>>

    @Query("SELECT * FROM subjects WHERE id = :subjectId LIMIT 1")
    fun getSubjectById(subjectId: String): Flow<SubjectEntity?>

    @Query("SELECT COUNT(*) FROM subjects")
    suspend fun getSubjectCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubjects(subjects: List<SubjectEntity>)

    @Query("SELECT * FROM lessons WHERE subjectId = :subjectId ORDER BY orderIndex ASC")
    fun getLessonsForSubject(subjectId: String): Flow<List<LessonEntity>>

    @Query("SELECT * FROM lessons WHERE id = :lessonId LIMIT 1")
    fun getLessonById(lessonId: String): Flow<LessonEntity?>

    @Query("SELECT * FROM lessons")
    fun getAllLessons(): Flow<List<LessonEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLessons(lessons: List<LessonEntity>)

    @Query("SELECT * FROM lessons WHERE id = :lessonId LIMIT 1")
    suspend fun getLessonOnce(lessonId: String): LessonEntity?

    @Query("SELECT * FROM lessons WHERE subjectId = :subjectId")
    suspend fun getLessonsForSubjectOnce(subjectId: String): List<LessonEntity>

    @Query("SELECT * FROM lessons")
    suspend fun getAllLessonsOnce(): List<LessonEntity>

    @Query("DELETE FROM lessons WHERE id IN (:ids)")
    suspend fun deleteLessons(ids: List<String>)

    @Query("SELECT id FROM subjects")
    suspend fun getSubjectIds(): List<String>

    @Query("DELETE FROM subjects WHERE id IN (:ids)")
    suspend fun deleteSubjects(ids: List<String>)

    @Query("SELECT * FROM quiz_questions WHERE subjectId = :subjectId")
    fun getQuestionsForSubject(subjectId: String): Flow<List<QuizQuestionEntity>>

    @Query("SELECT * FROM quiz_questions WHERE examBoard != 'CLASS_QUIZ' ORDER BY examBoard, classLevel")
    fun getExamBankQuestions(): Flow<List<QuizQuestionEntity>>

    @Query("SELECT * FROM quiz_questions WHERE classLevel = :classLevel")
    fun getQuestionsForClass(classLevel: String): Flow<List<QuizQuestionEntity>>

    @Query("SELECT * FROM quiz_questions")
    fun getAllQuestions(): Flow<List<QuizQuestionEntity>>

    @Query("SELECT * FROM quiz_questions WHERE id IN (:ids)")
    suspend fun getQuestionsByIds(ids: List<String>): List<QuizQuestionEntity>

    @Query("SELECT * FROM quiz_questions WHERE subjectId = :subjectId")
    suspend fun getQuestionsForSubjectOnce(subjectId: String): List<QuizQuestionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuestions(questions: List<QuizQuestionEntity>)

    @Query("DELETE FROM subjects")
    suspend fun clearSubjects()

    @Query("DELETE FROM lessons")
    suspend fun clearLessons()

    @Query("DELETE FROM quiz_questions")
    suspend fun clearQuestions()
}

@Dao
interface ProgressDao {
    @Query("SELECT * FROM lesson_progress")
    fun getAllLessonProgress(): Flow<List<LessonProgressEntity>>

    @Query("SELECT * FROM lesson_progress WHERE subjectId = :subjectId")
    fun getLessonProgressForSubject(subjectId: String): Flow<List<LessonProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLessonProgress(progress: LessonProgressEntity)

    @Query("SELECT * FROM quiz_attempts ORDER BY timestamp DESC")
    fun getAllQuizAttempts(): Flow<List<QuizAttemptEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuizAttempt(attempt: QuizAttemptEntity)

    @Query("SELECT * FROM earned_badges ORDER BY unlockedAt DESC")
    fun getEarnedBadges(): Flow<List<EarnedBadgeEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun unlockBadge(badge: EarnedBadgeEntity)

    @Query("SELECT COUNT(*) FROM lesson_progress WHERE completed = 1")
    suspend fun getCompletedLessonsCount(): Int

    @Query("SELECT COUNT(*) FROM quiz_attempts")
    suspend fun getQuizAttemptsCount(): Int
}

@Dao
interface StudyGroupDao {
    @Query("SELECT * FROM study_group_messages WHERE roomCode = :roomCode ORDER BY timestamp ASC")
    fun getMessagesForRoom(roomCode: String): Flow<List<StudyGroupMessageEntity>>

    @Query("SELECT * FROM study_group_messages ORDER BY timestamp DESC LIMIT 50")
    fun getRecentMessages(): Flow<List<StudyGroupMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: StudyGroupMessageEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessages(messages: List<StudyGroupMessageEntity>)

    @Query("SELECT MAX(id) FROM study_group_messages WHERE roomCode = :roomCode")
    suspend fun getLastMessageId(roomCode: String): Long?

    @Query("DELETE FROM study_group_messages WHERE roomCode = :roomCode")
    suspend fun clearRoomMessages(roomCode: String)

    @Query("SELECT * FROM study_group_messages WHERE roomCode = :roomCode AND id > :afterId AND senderId != 'me' ORDER BY id ASC")
    suspend fun messagesFromOthersAfter(roomCode: String, afterId: Long): List<StudyGroupMessageEntity>
}

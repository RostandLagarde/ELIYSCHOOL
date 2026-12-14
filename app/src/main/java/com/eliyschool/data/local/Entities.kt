package com.eliyschool.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class CycleGroup(val displayName: String, val subtitle: String) {
    PRIMARY("Primary", "Class 1 – Class 6 (FSLC)"),
    SECONDARY("Secondary", "Form 1 – Form 5 (GCE O-Level)"),
    HIGH_SCHOOL("High School", "Lower & Upper Sixth (GCE A-Level)")
}

enum class ClassLevel(
    val displayName: String,
    val shortName: String,
    val cycle: CycleGroup,
    val examTag: String
) {
    CLASS_1("Class 1", "C1", CycleGroup.PRIMARY, "Primary Foundation"),
    CLASS_2("Class 2", "C2", CycleGroup.PRIMARY, "Primary Foundation"),
    CLASS_3("Class 3", "C3", CycleGroup.PRIMARY, "Primary Intermediate"),
    CLASS_4("Class 4", "C4", CycleGroup.PRIMARY, "Primary Intermediate"),
    CLASS_5("Class 5", "C5", CycleGroup.PRIMARY, "Pre-FSLC"),
    CLASS_6("Class 6", "C6", CycleGroup.PRIMARY, "FSLC Exam Year"),
    FORM_1("Form 1", "F1", CycleGroup.SECONDARY, "Secondary Foundation"),
    FORM_2("Form 2", "F2", CycleGroup.SECONDARY, "Secondary Intermediate"),
    FORM_3("Form 3", "F3", CycleGroup.SECONDARY, "Pre-O-Level"),
    FORM_4("Form 4", "F4", CycleGroup.SECONDARY, "GCE O-Level Track"),
    FORM_5("Form 5", "F5", CycleGroup.SECONDARY, "GCE O-Level Exam"),
    LOWER_SIXTH("Lower Sixth", "L6", CycleGroup.HIGH_SCHOOL, "GCE A-Level Track"),
    UPPER_SIXTH("Upper Sixth", "U6", CycleGroup.HIGH_SCHOOL, "GCE A-Level Exam")
}

@Entity(tableName = "subjects")
data class SubjectEntity(
    @PrimaryKey val id: String,
    val classLevel: String,
    val name: String,
    val iconKey: String,
    val colorHex: Long,
    val description: String,
    val examFocus: String
)

@Entity(tableName = "lessons")
data class LessonEntity(
    @PrimaryKey val id: String,
    val subjectId: String,
    val orderIndex: Int,
    val title: String,
    val durationMinutes: Int,
    val objectives: String,
    val conceptBody: String,
    val workedExample: String,
    val keyTakeaways: String,
    val mustMemorise: String = "",
    val exercise: String = "",
    val practicePrompt: String,
    val practiceOptions: String,
    val practiceCorrectIndex: Int,
    val practiceExplanation: String,
    val xpReward: Int = 35,
    /** Server version of this lesson's content (sha1). */
    val contentHash: String = "",
    /** True when the full lesson for [contentHash] is stored on the phone. */
    val downloaded: Boolean = false
) {
    /** The lesson text is on the phone (possibly an older version) and can be read offline. */
    fun hasContent(): Boolean = conceptBody.isNotBlank()
    fun optionsList(): List<String> = practiceOptions.split("|||").filter { it.isNotBlank() }
    fun objectivesList(): List<String> = objectives.split("\n").filter { it.isNotBlank() }
    fun takeawaysList(): List<String> = keyTakeaways.split("\n").filter { it.isNotBlank() }
    fun memoriseList(): List<String> = mustMemorise.split("\n").filter { it.isNotBlank() }
    /** Exercise items as (question, answer) pairs; stored one per line as "question|||answer". */
    fun exerciseList(): List<Pair<String, String>> = exercise.split("\n").filter { it.isNotBlank() }.map {
        val parts = it.split("|||", limit = 2)
        parts[0].trim() to parts.getOrElse(1) { "" }.trim()
    }
}

@Entity(tableName = "quiz_questions")
data class QuizQuestionEntity(
    @PrimaryKey val id: String,
    val subjectId: String,
    val classLevel: String,
    val examBoard: String, // CLASS_QUIZ, FSLC, GCE_O_LEVEL, GCE_A_LEVEL
    val yearLabel: String,
    val questionText: String,
    val options: String,
    val correctIndex: Int,
    val stepByStepSolution: String,
    val examinerTip: String,
    val difficulty: String
) {
    fun optionsList(): List<String> = options.split("|||").filter { it.isNotBlank() }
    fun solutionSteps(): List<String> = stepByStepSolution.split("\n").filter { it.isNotBlank() }
}

@Entity(tableName = "lesson_progress")
data class LessonProgressEntity(
    @PrimaryKey val lessonId: String,
    val subjectId: String,
    val completed: Boolean,
    val practiceSolved: Boolean,
    val completedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "quiz_attempts")
data class QuizAttemptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subjectId: String,
    val classLevel: String,
    val mode: String, // QUIZ or MOCK_EXAM
    val examLabel: String,
    val score: Int,
    val totalQuestions: Int,
    val xpEarned: Int,
    val durationSeconds: Int,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "earned_badges")
data class EarnedBadgeEntity(
    @PrimaryKey val badgeId: String,
    val title: String,
    val description: String,
    val iconKey: String,
    val unlockedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "study_group_messages")
data class StudyGroupMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val roomCode: String,
    val senderName: String,
    val senderId: String,
    val content: String,
    val messageType: String, // CHAT, LESSON_SHARE, QUIZ_CHALLENGE, SYSTEM
    val isEncryptedVerified: Boolean = true,
    val timestamp: Long = System.currentTimeMillis()
)

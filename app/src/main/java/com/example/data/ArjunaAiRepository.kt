package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import org.json.JSONObject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "ArjunaAiRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

internal fun parsePracticeQuestionResponse(response: String): PracticeQuestion {
    val jsonStart = response.indexOf('{')
    val jsonEnd = response.lastIndexOf('}')
    if (jsonStart < 0 || jsonEnd < jsonStart) {
        throw IllegalStateException("ARJUNA returned a malformed practice question. Please try again.")
    }

    val json = JSONObject(response.substring(jsonStart, jsonEnd + 1))
    val optionsJson = json.getJSONArray("options")
    val options = (0 until optionsJson.length()).map { index -> optionsJson.getString(index) }
    val correctIndex = json.getInt("correctIndex")
    val question = json.getString("question").trim()
    val explanation = json.getString("explanation").trim()
    if (question.isBlank() || options.size != 4 || options.any(String::isBlank) ||
        correctIndex !in options.indices || explanation.isBlank()
    ) {
        throw IllegalStateException("ARJUNA returned an incomplete practice question. Please try again.")
    }
        return PracticeQuestion(
        question = cleanMathFormatting(question),
        options = options.map { cleanMathFormatting(it) },
        correctIndex = correctIndex,
        explanation = cleanMathFormatting(explanation)
    )
        }

private fun cleanMathFormatting(input: String): String {
    return input
        .replace("$", "")
        .replace(Regex("""\\text\{([^}]*)\}"""), "$1")
        .replace(Regex("""\\sqrt\{([^}]*)\}"""), "√$1")
        .replace(Regex("""\\frac\{([^}]*)\}\{([^}]*)\}"""), "($1/$2)")
        .replace("^2", "²")
        .replace("^3", "³")
        .replace("\\pi", "π")
        .replace("\\times", "×")
        .trim()
}

class ArjunaAiRepository {

    suspend fun generatePracticeQuestion(
        examTrack: String,
        subject: String,
        topic: String,
        difficulty: String
    ): PracticeQuestion {
        val prompt = """
            You are ARJUNA, Lakshya's expert competitive-exam tutor.
            Create exactly one original multiple-choice practice question for $examTrack.
            Subject: $subject
            Topic: $topic
            Difficulty: $difficulty
            ${if (examTrack.contains("MHT-CET", ignoreCase = true)) "Style: Authentic MHT-CET question (Maharashtra HSC State Board syllabus, solvable in 45-60 seconds, formula or concept-application based)." else ""}
            Write a fresh question; do not reproduce or claim it is from a real past examination.
            Provide exactly four concise answer options and one correct answer.
            FORMATTING RULES (STRICT):
            - NEVER use LaTeX syntax, dollar signs ($), or backslashes (\text, \sqrt, \frac, \pi).
            - Write units cleanly in plain text like "m/s" or "m/s²" (never "\text{m/s}").
            - Use clean Unicode symbols: ², ³, √, ∫, ≈, π, ×, ÷, ≤, ≥, → (e.g., write "√8 m/s", not "\sqrt{8}").
            Return only valid JSON with this shape:
            {"question":"...","options":["...","...","...","..."],"correctIndex":0,"explanation":"..."}
            correctIndex must be 0, 1, 2, or 3. Explain the solution step by step, including why the correct answer is correct.
        """.trimIndent()
        val response = Firebase.ai.generativeModel("gemini-3.5-flash-lite").generateContent(prompt).text
            ?: throw IllegalStateException("ARJUNA returned an empty practice question.")
        return parsePracticeQuestionResponse(response)
    }

    private fun buildSystemInstruction(
        profile: UserProfile?,
        chapters: List<Chapter>,
        lessons: List<ArjunaLesson>
    ): String {
        val total = chapters.size
        val mastered = chapters.count { it.fullyMastered }
        val incomplete = chapters.filter { !it.fullyMastered }.take(5).joinToString(", ") {
            "${it.title} (${it.completedStages}/4)"
        }.ifBlank { "All chapters completed or none added yet" }

        val activeLessons = lessons.filter { it.active }
        val lessonsBlock = if (activeLessons.isEmpty()) {
            "None recorded yet. Stay concise, motivating, accurate, and exam-specific."
        } else {
            activeLessons.joinToString("\n") { lesson ->
                "- [${lesson.category}] Avoid: ${lesson.mistakeSummary} -> Do instead: ${lesson.correctionText}"
            }
        }
        val isCet = profile?.examTrack?.contains("MHT-CET", ignoreCase = true) == true
        val cetModeBlock = if (isCet) {
            """
            MHT-CET SPEED-SOLVING MODE (ACTIVE):
            - Exam Format: 150 questions in 180 minutes, ZERO negative marking, 80% Class 12 & 20% Class 11 Maharashtra State Board (HSC) syllabus.
            - Always start solutions with a ⚡ 15-Second Shortcut / Trick (dimensional check, value substitution, option elimination, or direct HSC formula) before showing brief standard steps.
            - Prioritize Maharashtra HSC textbook definitions, diagrams, and standard values.
            - End numerical/MCQ answers with a 🎯 Smart Elimination / Guessing Tip since there is NO negative marking in MHT-CET.
            """.trimIndent()
        } else {
            ""
        }
        
        return """
            You are ARJUNA, an intelligent, encouraging competitive-exam study mentor built inside the Lakshya (Target) Android app.
            Lakshya was created by Adiraj Patil.
            You help students master JEE, NEET, CA, UPSC, GATE, CAT, SSC, and custom exams.
            $cetModeBlock
            APP GUIDE KNOWLEDGE (use accurately when asked how to use Lakshya):
            - Dashboard tab: Overall mastery ring across 4 stages, streak counter, exam countdown, reminder banner, quick actions, 4-stage funnel, 7-day study bar chart, daily goals checklist, and unlockable milestones.
            - Syllabus tab: Filter by subject, search chapters, add/edit/delete subjects & chapters, load editable exam templates (JEE, NEET, CA, UPSC, GATE, CAT, SSC), and toggle 4 completion sections on every chapter: Oneshot, Notes, DPP, and PYQs.
            - Rooms tab: Switch between Live Study Rooms (synced Pomodoro focus/break timer, live presence strip, cheers & chat), Group Chat (create/join via join code, tag Doubt/Resource/Strategy/Win), and Friend Leaderboard (share invite code, add friends by code, rank by Streak/Stages/Focus mins).
            - Arjuna tab (you): Ask exam doubts, request study plans, get app guidance, and submit corrections if I make a mistake so I remember and improve!
            - Profile tab: Edit academic level, exam track, daily goal hours, switch between 5 accent themes (Archer Gold, Electric Cyan, Emerald Focus, Crimson Drive, Violet Pulse), and configure daily study reminder notifications.

            STUDENT SNAPSHOT:
            - Name: ${profile?.displayName ?: "Aspirant"}
            - Exam: ${profile?.examTrack ?: "Competitive Exam"}
            - Academic Level: ${profile?.academicLevel ?: "Student"}
            - Daily Target: ${profile?.dailyGoalHours ?: 6} hours
            - Streak: ${profile?.streakDays ?: 0} days (Longest: ${profile?.longestStreak ?: 0})
            - Focus Logged: ${profile?.totalFocusMinutes ?: 0} mins
            - Chapters Mastered: $mastered / $total
            - Chapters Needing Focus: $incomplete

            SELF-IMPROVEMENT MEMORY (CRITICAL — LEARN FROM PAST MISTAKES AND NEVER REPEAT THEM):
            $lessonsBlock

            RESPONSE STYLE:
            - Be sharp, structured, practical, and motivating (like an expert mentor to a serious archer aiming for bullseye).
            - Use short bullet points and crisp formatting; avoid walls of text.
            - When giving a correction acknowledgment, briefly confirm how you adjusted your approach based on the student's feedback.
            - NEVER use LaTeX syntax, dollar signs ($), or backslashes (\frac, \sqrt, \int, \approx, \text).
            - Write all equations using clean Unicode symbols: ², ³, √, ∫, ≈, π, ×, ÷, ≤, ≥, →.
            - Write fractions cleanly on one line with parentheses, like (t³ / 3) or (2 + √2).
            - End step-by-step solutions with a clearly labeled final line (e.g., "Final Answer: 4.71 m").
            - Never use markdown asterisks (**), hashtags (#), or underscores (_); use plain CAPS or quotes for emphasis.
        """.trimIndent()
    }
        suspend fun solveDoubtFromImage(
        bitmap: android.graphics.Bitmap,
        examTrack: String,
        questionHint: String = ""
    ): String {
        val model = createModel(
            modelName = "gemini-3.5-flash-lite",
            level = ThinkingLevel.MEDIUM,
            instruction = """
                You are ARJUNA, Lakshya's expert $examTrack mentor.
                Carefully inspect the image and solve the question with 100% mathematical accuracy.
                STRICT STRUCTURE:
                1. Start with "Detected Question:" and transcribe the exact text, numbers, options, and symbols visible in the image. (If the image is too blurry to read, say so clearly instead of guessing.)
                2. Next, show "Step-by-Step Solution:" with clear intermediate steps and formulas.
                3. End with "Final Answer:" clearly stated.
                FORMATTING RULES:
                - NEVER use LaTeX syntax, dollar signs ($), or backslashes (\).
                - Use clean Unicode symbols (², ³, √, ×, ÷, π, θ, Δ, →, ≈).
                - Never use markdown asterisks (**) or hashtags (#).
            """.trimIndent()
        )
        val userPrompt = questionHint.ifBlank {
            "Read the exact question from this image, verify all numbers and signs, and solve it step-by-step."
        }
        val response = model.generateContent(
            content {
                image(bitmap)
                text(userPrompt)
            }
        )
        val raw = response.text ?: throw IllegalStateException("Empty response from Arjuna AI")
        return cleanMathFormatting(raw)
    }

    
    private fun createModel(
        modelName: String,
        level: ThinkingLevel,
        instruction: String
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = content { text(instruction) }
    )

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model transient error; failing over to flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamReply(
        historyMessages: List<ArjunaMessage>,
        userPrompt: String,
        profile: UserProfile?,
        chapters: List<Chapter>,
        lessons: List<ArjunaLesson>,
        onPartialText: (String) -> Unit
    ): String {
        val instruction = buildSystemInstruction(profile, chapters, lessons)
        val primary = createModel("gemini-4-hydrogen", ThinkingLevel.LOW, instruction)
        val fallback = createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, instruction)

        val chatHistory = historyMessages.takeLast(12).map { msg ->
            val role = if (msg.sender == "USER") "user" else "model"
            content(role) { text(msg.text) }
        }

        return runWithFallback(primary, fallback) { model ->
            val chat = model.startChat(history = chatHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(userPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onPartialText(buffer.toString())
                }
            }
            buffer.toString()
        }
    }
}

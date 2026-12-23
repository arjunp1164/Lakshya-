package com.example.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import org.json.JSONArray
import org.json.JSONObject

class PracticeStudyRepository(context: Context, uid: String) {
    private val applicationContext = context.applicationContext
    private val preferences = applicationContext.getSharedPreferences("practice_study_$uid", Context.MODE_PRIVATE)

    fun hasInternetConnection(): Boolean {
        val connectivityManager = applicationContext.getSystemService(ConnectivityManager::class.java)
        val network = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun summary(nowMillis: Long = System.currentTimeMillis()): PracticeStudySummary {
        val stats = readStats()
        val topics = stats.keys().asSequence().mapNotNull { key ->
            val value = stats.optJSONObject(key) ?: return@mapNotNull null
            val parts = key.split(KEY_SEPARATOR, limit = 3)
            if (parts.size != 3) return@mapNotNull null
            PracticeTopicStats(
                examTrack = parts[0],
                subject = parts[1],
                topic = parts[2],
                answered = value.optInt("answered"),
                correct = value.optInt("correct")
            )
        }.sortedWith(compareByDescending<PracticeTopicStats> { it.answered }.thenBy { it.topic })
            .toList()
        return PracticeStudySummary(
            answered = topics.sumOf { it.answered },
            correct = topics.sumOf { it.correct },
            dueReviews = readReviews().count { it.dueAtMillis <= nowMillis },
            topics = topics
        )
    }

    fun cacheQuestion(question: PracticeQuestion) {
        val cached = readQuestions()
        val identity = questionIdentity(question)
        val updated = cached.filterNot { questionIdentity(it) == identity } + question
        preferences.edit().putString(KEY_QUESTIONS, JSONArray().apply {
            updated.takeLast(MAX_CACHED_QUESTIONS).forEach { put(questionToJson(it)) }
        }.toString()).apply()
    }

    fun nextCachedQuestion(
        examTrack: String,
        subject: String,
        topic: String,
        difficulty: String
    ): PracticeQuestion? {
        val matches = readQuestions().filter {
            it.examTrack == examTrack &&
                it.subject == subject &&
                it.topic == topic &&
                it.difficulty == difficulty
        }
        if (matches.isEmpty()) return null
        val indexKey = "cache_index_${identityPart(examTrack)}_${identityPart(subject)}_${identityPart(topic)}_${identityPart(difficulty)}"
        val index = preferences.getInt(indexKey, 0).coerceAtLeast(0) % matches.size
        preferences.edit().putInt(indexKey, index + 1).apply()
        return matches[index]
    }

    fun recordAnswer(
        question: PracticeQuestion,
        selectedIndex: Int,
        isReview: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val correct = selectedIndex == question.correctIndex
        val stats = readStats()
        val topicKey = listOf(question.examTrack, question.subject, question.topic)
            .joinToString(KEY_SEPARATOR)
        val topicStats = stats.optJSONObject(topicKey) ?: JSONObject()
        topicStats.put("answered", topicStats.optInt("answered") + 1)
        if (correct) topicStats.put("correct", topicStats.optInt("correct") + 1)
        stats.put(topicKey, topicStats)
        preferences.edit().putString(KEY_STATS, stats.toString()).apply()

        val reviews = readReviews().toMutableList()
        val reviewIndex = reviews.indexOfFirst { questionIdentity(it.question) == questionIdentity(question) }
        if (!correct && !isReview && reviewIndex == -1) {
            reviews += MistakeReviewItem(
                question = question,
                wrongAnswerIndex = selectedIndex,
                dueAtMillis = nowMillis + REVIEW_INTERVAL_MILLIS,
                intervalDays = 0
            )
        } else if (reviewIndex >= 0) {
            val previous = reviews[reviewIndex]
            val intervalDays = if (correct) {
                when {
                    previous.intervalDays < 1 -> 1
                    previous.intervalDays < 3 -> 3
                    else -> 7
                }
            } else {
                1
            }
            reviews[reviewIndex] = previous.copy(
                wrongAnswerIndex = if (correct) previous.wrongAnswerIndex else selectedIndex,
                intervalDays = intervalDays,
                dueAtMillis = nowMillis + intervalDays * DAY_MILLIS
            )
        }
        saveReviews(reviews)
    }

    fun nextDueReview(nowMillis: Long = System.currentTimeMillis()): MistakeReviewItem? =
        readReviews().filter { it.dueAtMillis <= nowMillis }.minByOrNull { it.dueAtMillis }

    private fun readStats(): JSONObject = runCatching {
        JSONObject(preferences.getString(KEY_STATS, "{}") ?: "{}")
    }.getOrElse { JSONObject() }

    private fun readQuestions(): List<PracticeQuestion> = runCatching {
        val array = JSONArray(preferences.getString(KEY_QUESTIONS, "[]") ?: "[]")
        (0 until array.length()).mapNotNull { index ->
            array.optJSONObject(index)?.let(::questionFromJson)
        }
    }.getOrElse { emptyList() }

    private fun readReviews(): List<MistakeReviewItem> = runCatching {
        val array = JSONArray(preferences.getString(KEY_REVIEWS, "[]") ?: "[]")
        (0 until array.length()).mapNotNull { index ->
            val item = array.optJSONObject(index) ?: return@mapNotNull null
            val question = item.optJSONObject("question")?.let(::questionFromJson) ?: return@mapNotNull null
            MistakeReviewItem(
                question = question,
                wrongAnswerIndex = item.optInt("wrongAnswerIndex", -1),
                dueAtMillis = item.optLong("dueAtMillis"),
                intervalDays = item.optInt("intervalDays")
            )
        }
    }.getOrElse { emptyList() }

    private fun saveReviews(reviews: List<MistakeReviewItem>) {
        val array = JSONArray().apply {
            reviews.forEach { item ->
                put(JSONObject()
                    .put("question", questionToJson(item.question))
                    .put("wrongAnswerIndex", item.wrongAnswerIndex)
                    .put("dueAtMillis", item.dueAtMillis)
                    .put("intervalDays", item.intervalDays))
            }
        }
        preferences.edit().putString(KEY_REVIEWS, array.toString()).apply()
    }

    private fun questionToJson(question: PracticeQuestion) = JSONObject()
        .put("question", question.question)
        .put("options", JSONArray(question.options))
        .put("correctIndex", question.correctIndex)
        .put("explanation", question.explanation)
        .put("examTrack", question.examTrack)
        .put("subject", question.subject)
        .put("topic", question.topic)
        .put("difficulty", question.difficulty)

    private fun questionFromJson(json: JSONObject): PracticeQuestion? {
        val options = json.optJSONArray("options") ?: return null
        if (options.length() < 2) return null
        val questionText = json.optString("question").takeIf { it.isNotBlank() } ?: return null
        val correctIndex = json.optInt("correctIndex", -1)
        if (correctIndex !in 0 until options.length()) return null
        return PracticeQuestion(
            question = questionText,
            options = (0 until options.length()).map { options.optString(it) },
            correctIndex = correctIndex,
            explanation = json.optString("explanation"),
            examTrack = json.optString("examTrack"),
            subject = json.optString("subject"),
            topic = json.optString("topic"),
            difficulty = json.optString("difficulty", "Medium")
        )
    }

    private fun questionIdentity(question: PracticeQuestion): String =
        "${question.examTrack}$KEY_SEPARATOR${question.subject}$KEY_SEPARATOR${question.topic}$KEY_SEPARATOR${question.question}"

    private fun identityPart(value: String): String = value.hashCode().toString()

    private companion object {
        const val KEY_SEPARATOR = "\u001f"
        const val KEY_STATS = "topic_stats"
        const val KEY_QUESTIONS = "cached_questions"
        const val KEY_REVIEWS = "mistake_reviews"
        const val MAX_CACHED_QUESTIONS = 100
        const val REVIEW_INTERVAL_MILLIS = 24 * 60 * 60 * 1000L
        const val DAY_MILLIS = 24 * 60 * 60 * 1000L
    }
}

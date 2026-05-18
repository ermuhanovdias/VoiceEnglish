package com.example.voiceenglish.pronunciation

import kotlin.math.max
import kotlin.math.min

enum class WordMatchStatus {
    CORRECT,
    WRONG,
    MISSING,
    EXTRA,
}

data class WordFeedback(
    val expected: String?,
    val spoken: String?,
    val status: WordMatchStatus,
)

data class PronunciationResult(
    val score: Float,
    val summary: String,
    val detail: String,
    val wordFeedbacks: List<WordFeedback> = emptyList(),
    /** True when the phrase has expected words but none were pronounced well enough. */
    val allWordsWrong: Boolean = false,
)

/**
 * Lightweight pronunciation scoring without network calls.
 * Combines character-level similarity, word overlap, and per-word feedback.
 */
object PronunciationCoach {

    private const val WORD_OK_THRESHOLD = 0.72f

    fun evaluate(expected: String, spoken: String): PronunciationResult {
        val target = normalize(expected)
        val user = normalize(spoken)

        if (target.isEmpty() && user.isEmpty()) {
            return PronunciationResult(
                score = 1f,
                summary = "Керемет",
                detail = "Салыстыруға сөйлем жоқ; анық сөйлеп көріңіз.",
                wordFeedbacks = emptyList(),
                allWordsWrong = false,
            )
        }

        if (user.isEmpty()) {
            val missingOnly = analyzeWords(target, user)
            return PronunciationResult(
                score = 0f,
                summary = "Дауыс анықталмады",
                detail = buildDetailKk(missingOnly, 0f),
                wordFeedbacks = missingOnly,
                allWordsWrong = missingOnly.any { it.status == WordMatchStatus.MISSING },
            )
        }

        val wordFeedbacks = analyzeWords(target, user)
        val expectedWords = target.split(' ').filter { it.isNotBlank() }
        val correctCount = wordFeedbacks.count { it.status == WordMatchStatus.CORRECT }
        val allWordsWrong = expectedWords.isNotEmpty() && correctCount == 0

        if (target == user) {
            return PronunciationResult(
                score = 1f,
                summary = "Керемет",
                detail = "Айтылуы үлгіге өте жақын.",
                wordFeedbacks = wordFeedbacks,
                allWordsWrong = false,
            )
        }

        val charSim = characterSimilarity(target, user)
        val wordSim = wordSimilarity(target, user)
        val score = (0.55f * charSim + 0.45f * wordSim).coerceIn(0f, 1f)

        val summary = when {
            allWordsWrong -> "Қайталаңыз"
            score >= 0.92f -> "Керемет"
            score >= 0.78f -> "Жақсы"
            score >= 0.6f -> "Жақында"
            else -> "Жаттығып көріңіз"
        }

        val detail = buildDetailKk(wordFeedbacks, score)

        return PronunciationResult(
            score = score,
            summary = summary,
            detail = detail,
            wordFeedbacks = wordFeedbacks,
            allWordsWrong = allWordsWrong,
        )
    }

    private fun analyzeWords(target: String, user: String): List<WordFeedback> {
        val expected = target.split(' ').filter { it.isNotBlank() }
        val spoken = user.split(' ').filter { it.isNotBlank() }
        if (expected.isEmpty() && spoken.isEmpty()) return emptyList()

        val usedSpoken = BooleanArray(spoken.size)
        val feedbacks = mutableListOf<WordFeedback>()

        for (exp in expected) {
            var bestIdx = -1
            var bestSim = 0f
            for (j in spoken.indices) {
                if (usedSpoken[j]) continue
                val sim = wordCharSimilarity(exp, spoken[j])
                if (sim > bestSim) {
                    bestSim = sim
                    bestIdx = j
                }
            }
            when {
                bestIdx >= 0 && bestSim >= WORD_OK_THRESHOLD -> {
                    usedSpoken[bestIdx] = true
                    feedbacks.add(
                        WordFeedback(
                            expected = exp,
                            spoken = spoken[bestIdx],
                            status = WordMatchStatus.CORRECT,
                        ),
                    )
                }
                bestIdx >= 0 -> {
                    usedSpoken[bestIdx] = true
                    feedbacks.add(
                        WordFeedback(
                            expected = exp,
                            spoken = spoken[bestIdx],
                            status = WordMatchStatus.WRONG,
                        ),
                    )
                }
                else -> {
                    feedbacks.add(
                        WordFeedback(
                            expected = exp,
                            spoken = null,
                            status = WordMatchStatus.MISSING,
                        ),
                    )
                }
            }
        }

        for (j in spoken.indices) {
            if (!usedSpoken[j]) {
                feedbacks.add(
                    WordFeedback(
                        expected = null,
                        spoken = spoken[j],
                        status = WordMatchStatus.EXTRA,
                    ),
                )
            }
        }
        return feedbacks
    }

    private fun wordCharSimilarity(a: String, b: String): Float {
        if (a == b) return 1f
        val dist = levenshtein(a, b)
        val denom = max(a.length, b.length).coerceAtLeast(1)
        return 1f - (dist.toFloat() / denom.toFloat()).coerceIn(0f, 1f)
    }

    private fun buildDetailKk(wordFeedbacks: List<WordFeedback>, score: Float): String {
        val wrong = wordFeedbacks.filter { it.status == WordMatchStatus.WRONG }
        val missing = wordFeedbacks.filter { it.status == WordMatchStatus.MISSING }
        val extra = wordFeedbacks.filter { it.status == WordMatchStatus.EXTRA }

        val parts = mutableListOf<String>()

        if (wrong.isNotEmpty()) {
            val lines = wrong.mapNotNull { fb ->
                val exp = fb.expected ?: return@mapNotNull null
                val heard = fb.spoken ?: "?"
                "«$exp» — естілді «$heard»"
            }
            parts += "Қате сөздер: ${lines.joinToString("; ")}."
        }
        if (missing.isNotEmpty()) {
            val words = missing.mapNotNull { it.expected }
            parts += "Айтылмаған сөздер: ${words.joinToString(", ")}."
        }
        if (extra.isNotEmpty()) {
            val words = extra.mapNotNull { it.spoken }
            parts += "Артық сөздер: ${words.joinToString(", ")}."
        }
        if (parts.isEmpty() && score < 0.92f) {
            parts += "Дауыстықтар мен ударды анығырақ айтып көріңіз."
        }
        if (wordFeedbacks.any { it.status == WordMatchStatus.CORRECT }) {
            parts += "Сәйкестік: ${(score * 100).toInt()}%."
        } else if (wordFeedbacks.isNotEmpty()) {
            parts += "Барлық сөз дұрыс емес — XP берілмейді."
        }
        return parts.joinToString(" ")
    }

    private fun normalize(raw: String): String {
        return raw.lowercase()
            .replace(Regex("[^a-z0-9\\s']"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun characterSimilarity(a: String, b: String): Float {
        val dist = levenshtein(a, b)
        val denom = max(a.length, b.length).coerceAtLeast(1)
        return 1f - (dist.toFloat() / denom.toFloat()).coerceIn(0f, 1f)
    }

    private fun wordSimilarity(a: String, b: String): Float {
        val wa = a.split(' ').filter { it.isNotBlank() }.toSet()
        val wb = b.split(' ').filter { it.isNotBlank() }.toSet()
        if (wa.isEmpty() && wb.isEmpty()) return 1f
        if (wa.isEmpty() || wb.isEmpty()) return 0f
        val inter = wa.intersect(wb).size
        val union = wa.union(wb).size.coerceAtLeast(1)
        return inter.toFloat() / union.toFloat()
    }

    private fun levenshtein(a: String, b: String): Int {
        val n = a.length
        val m = b.length
        if (n == 0) return m
        if (m == 0) return n
        val dp = Array(n + 1) { IntArray(m + 1) }
        for (i in 0..n) dp[i][0] = i
        for (j in 0..m) dp[0][j] = j
        for (i in 1..n) {
            for (j in 1..m) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                dp[i][j] = min(
                    min(dp[i - 1][j] + 1, dp[i][j - 1] + 1),
                    dp[i - 1][j - 1] + cost,
                )
            }
        }
        return dp[n][m]
    }
}

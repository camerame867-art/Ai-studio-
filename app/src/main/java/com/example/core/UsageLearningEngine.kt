package com.example.core

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.cutmindLearningStore: DataStore<Preferences> by preferencesDataStore(
    name = "cutmind_usage_learning"
)

data class UserLearnedProfile(
    val totalActions: Int = 0,
    val totalAutopilotRuns: Int = 0,
    val totalExports: Int = 0,
    val favoriteTool: String? = null,
    val favoriteLut: String? = null,
    val favoriteLanguage: String? = null,
    val favoriteAudioMix: String? = null,
    val favoritePlatform: String? = null,
    val recentPromptStyles: List<String> = emptyList(),
) {
    val skillLevel: String
        get() = when {
            totalActions >= 45 -> "Master Director"
            totalActions >= 20 -> "Pro Creator"
            totalActions >= 6 -> "Rising Editor"
            else -> "Getting Started"
        }

    val personalizedPromptSuggestion: String?
        get() {
            if (totalActions < 2) return null
            val parts = buildList {
                favoritePlatform?.let { add("Optimize for $it") }
                favoriteLut?.let { add("use $it cinema look") }
                favoriteLanguage?.let { add("add $it bold subtitles") }
                favoriteAudioMix?.let { add("mix with $it audio") }
            }
            return if (parts.isEmpty()) recentPromptStyles.firstOrNull()
            else parts.joinToString(", ")
        }

    val adaptiveHintForAi: String
        get() {
            if (totalActions < 2) return ""
            return buildList {
                favoriteLut?.let { add("Preferred look: $it") }
                favoriteLanguage?.let { add("Preferred subtitle language: $it") }
                favoritePlatform?.let { add("Frequent platform: $it") }
                favoriteAudioMix?.let { add("Preferred mix: $it") }
                if (recentPromptStyles.isNotEmpty()) {
                    add("Recent style tastes: ${recentPromptStyles.take(2).joinToString(" | ")}")
                }
            }.joinToString(". ")
        }

    val adaptiveTips: List<String>
        get() = buildList {
            if (favoriteLut != null) {
                add("CutMind noticed you love $favoriteLut — Autopilot prioritizes it automatically.")
            }
            if (favoriteLanguage != null) {
                add("Subtitles adapt toward $favoriteLanguage based on your previous edits.")
            }
            if (favoritePlatform != null) {
                add("Quick exports highlight $favoritePlatform so you finish in fewer taps.")
            }
            if (totalAutopilotRuns >= 2) {
                add("You've run Autopilot $totalAutopilotRuns times — one tap keeps getting smarter.")
            }
            if (isEmpty()) {
                add("Keep editing! CutMind privately learns your favorite looks, languages & platforms on-device.")
            }
        }
}

/**
 * Private On-Device Usage Learning Engine.
 * Observes editing choices locally (never uploads tracking data) to adapt quick suggestions,
 * smart tips, and Autopilot style defaults so every session becomes faster and easier.
 */
class UsageLearningEngine(private val context: Context) {

    private object Keys {
        val TOTAL_ACTIONS = intPreferencesKey("total_actions")
        val TOTAL_AUTOPILOT = intPreferencesKey("total_autopilot_runs")
        val TOTAL_EXPORTS = intPreferencesKey("total_exports")
        val TOOL_MAP = stringPreferencesKey("tool_counts_json")
        val LUT_MAP = stringPreferencesKey("lut_counts_json")
        val LANG_MAP = stringPreferencesKey("lang_counts_json")
        val MIX_MAP = stringPreferencesKey("mix_counts_json")
        val PLATFORM_MAP = stringPreferencesKey("platform_counts_json")
        val PROMPT_SNIPPETS = stringPreferencesKey("prompt_snippets_json")
    }

    val learnedProfile: Flow<UserLearnedProfile> = context.cutmindLearningStore.data.map { prefs ->
        UserLearnedProfile(
            totalActions = prefs[Keys.TOTAL_ACTIONS] ?: 0,
            totalAutopilotRuns = prefs[Keys.TOTAL_AUTOPILOT] ?: 0,
            totalExports = prefs[Keys.TOTAL_EXPORTS] ?: 0,
            favoriteTool = topKey(prefs[Keys.TOOL_MAP]),
            favoriteLut = topKey(prefs[Keys.LUT_MAP]),
            favoriteLanguage = topKey(prefs[Keys.LANG_MAP]),
            favoriteAudioMix = topKey(prefs[Keys.MIX_MAP]),
            favoritePlatform = topKey(prefs[Keys.PLATFORM_MAP]),
            recentPromptStyles = decodeStringList(prefs[Keys.PROMPT_SNIPPETS]),
        )
    }

    suspend fun recordToolUsed(label: String) = bumpMap(Keys.TOOL_MAP, label)
    suspend fun recordLutUsed(label: String) = bumpMap(Keys.LUT_MAP, label)
    suspend fun recordLanguageUsed(label: String) = bumpMap(Keys.LANG_MAP, label)
    suspend fun recordMixUsed(label: String) = bumpMap(Keys.MIX_MAP, label)

    suspend fun recordExport(platformLabel: String) {
        context.cutmindLearningStore.edit { prefs ->
            prefs[Keys.TOTAL_ACTIONS] = (prefs[Keys.TOTAL_ACTIONS] ?: 0) + 1
            prefs[Keys.TOTAL_EXPORTS] = (prefs[Keys.TOTAL_EXPORTS] ?: 0) + 1
            prefs[Keys.PLATFORM_MAP] = incrementJsonCount(prefs[Keys.PLATFORM_MAP], platformLabel)
        }
    }

    suspend fun recordAutopilotPrompt(prompt: String) {
        val clean = prompt.trim().take(90)
        context.cutmindLearningStore.edit { prefs ->
            prefs[Keys.TOTAL_ACTIONS] = (prefs[Keys.TOTAL_ACTIONS] ?: 0) + 1
            prefs[Keys.TOTAL_AUTOPILOT] = (prefs[Keys.TOTAL_AUTOPILOT] ?: 0) + 1
            if (clean.length >= 6) {
                val list = (listOf(clean) + decodeStringList(prefs[Keys.PROMPT_SNIPPETS]))
                    .distinct()
                    .take(5)
                val arr = JSONArray()
                list.forEach { arr.put(it) }
                prefs[Keys.PROMPT_SNIPPETS] = arr.toString()
            }
        }
    }

    suspend fun resetLearnedData() {
        context.cutmindLearningStore.edit { it.clear() }
    }

    private suspend fun bumpMap(key: Preferences.Key<String>, item: String) {
        if (item.isBlank()) return
        context.cutmindLearningStore.edit { prefs ->
            prefs[Keys.TOTAL_ACTIONS] = (prefs[Keys.TOTAL_ACTIONS] ?: 0) + 1
            prefs[key] = incrementJsonCount(prefs[key], item)
        }
    }

    private fun incrementJsonCount(raw: String?, label: String): String {
        val obj = runCatching { if (raw.isNullOrBlank()) JSONObject() else JSONObject(raw) }
            .getOrDefault(JSONObject())
        obj.put(label, obj.optInt(label, 0) + 1)
        return obj.toString()
    }

    private fun topKey(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            val obj = JSONObject(raw)
            var bestKey: String? = null
            var bestCount = 0
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val c = obj.optInt(k, 0)
                if (c > bestCount) {
                    bestCount = c
                    bestKey = k
                }
            }
            bestKey
        }.getOrNull()
    }

    private fun decodeStringList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val s = arr.optString(i).trim()
                    if (s.isNotEmpty()) add(s)
                }
            }
        }.getOrDefault(emptyList())
    }
}

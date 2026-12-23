package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.ProEntitlementState
import com.example.data.model.SubscriptionTier
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.ceil

private val Context.cutmindPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "cutmind_pro_prefs"
)

class ProPlanManager(private val context: Context) {

    companion object {
        // 5-Month Launch Free Access Window: Dec 22, 2026 -> May 22, 2027 (UTC).
        // After this timestamp passes, all Pro features automatically return to paid plans.
        private val utcFmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val LAUNCH_PROMO_END_MS: Long = utcFmt.parse("2027-05-22T23:59:59Z")?.time ?: 1811030399000L
        const val LAUNCH_PROMO_END_LABEL = "May 22, 2027"
    }

    private object Keys {
        val TIER = stringPreferencesKey("subscription_tier")
        val PROMPTS_USED = intPreferencesKey("ai_prompts_used")
        val PROMPTS_DATE = stringPreferencesKey("ai_prompts_date")
        val WATERMARK_ENABLED = booleanPreferencesKey("watermark_enabled")
        val AUTO_EXPORT_AFTER_MASTER = booleanPreferencesKey("auto_export_after_master")
        val TRIAL_ACTIVATED = booleanPreferencesKey("trial_activated")
        val THEME_ID = stringPreferencesKey("cutmind_theme_id")
        val LAST_SEEN_EPOCH_MS = longPreferencesKey("last_seen_epoch_ms")
    }

    val selectedThemeId: Flow<String> = context.cutmindPrefsDataStore.data.map { prefs ->
        prefs[Keys.THEME_ID] ?: "electric_pulse"
    }

    suspend fun setSelectedThemeId(themeId: String) {
        context.cutmindPrefsDataStore.edit { prefs ->
            prefs[Keys.THEME_ID] = themeId
        }
    }

    suspend fun updateClockAnchor() {
        val now = System.currentTimeMillis()
        context.cutmindPrefsDataStore.edit { prefs ->
            val prev = prefs[Keys.LAST_SEEN_EPOCH_MS] ?: 0L
            if (now > prev) prefs[Keys.LAST_SEEN_EPOCH_MS] = now
        }
    }

    private fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    val entitlements: Flow<ProEntitlementState> = context.cutmindPrefsDataStore.data.map { prefs ->
        val tier = runCatching {
            SubscriptionTier.valueOf(prefs[Keys.TIER] ?: SubscriptionTier.FREE.name)
        }.getOrDefault(SubscriptionTier.FREE)

        // Clock-rollback guard: compare against the highest timestamp previously seen
        val effectiveNowMs = maxOf(System.currentTimeMillis(), prefs[Keys.LAST_SEEN_EPOCH_MS] ?: 0L)
        val promoMsLeft = (LAUNCH_PROMO_END_MS - effectiveNowMs).coerceAtLeast(0L)
        val promoActive = promoMsLeft > 0L
        val daysRemaining = if (promoActive) {
            ceil(promoMsLeft.toDouble() / 86_400_000.0).toInt().coerceAtLeast(1)
        } else 0

        val storedDate = prefs[Keys.PROMPTS_DATE].orEmpty()
        val used = if (storedDate == todayKey()) prefs[Keys.PROMPTS_USED] ?: 0 else 0

        val unlockedPro = tier.isPro || promoActive
        val watermark = if (unlockedPro) {
            prefs[Keys.WATERMARK_ENABLED] ?: false
        } else {
            true
        }

        ProEntitlementState(
            tier = tier,
            aiPromptsUsedToday = used,
            dailyFreePromptLimit = 5,
            watermarkEnabled = watermark,
            autoExportAfterMaster = prefs[Keys.AUTO_EXPORT_AFTER_MASTER] ?: false,
            trialActivated = prefs[Keys.TRIAL_ACTIVATED] ?: false,
            isLaunchPromoActive = promoActive,
            launchPromoDaysRemaining = daysRemaining,
            launchPromoEndLabel = LAUNCH_PROMO_END_LABEL,
        )
    }

    suspend fun selectTier(tier: SubscriptionTier, isTrial: Boolean = false) {
        context.cutmindPrefsDataStore.edit { prefs ->
            prefs[Keys.TIER] = tier.name
            if (tier.isPro) {
                prefs[Keys.WATERMARK_ENABLED] = false
                if (isTrial) prefs[Keys.TRIAL_ACTIVATED] = true
            } else {
                prefs[Keys.WATERMARK_ENABLED] = true
            }
        }
    }

    suspend fun recordAiPromptUsage() {
        val today = todayKey()
        context.cutmindPrefsDataStore.edit { prefs ->
            val current = if (prefs[Keys.PROMPTS_DATE] == today) prefs[Keys.PROMPTS_USED] ?: 0 else 0
            prefs[Keys.PROMPTS_DATE] = today
            prefs[Keys.PROMPTS_USED] = current + 1
        }
    }

    suspend fun setWatermarkEnabled(enabled: Boolean) {
        context.cutmindPrefsDataStore.edit { prefs ->
            prefs[Keys.WATERMARK_ENABLED] = enabled
        }
    }

    suspend fun setAutoExportAfterMaster(enabled: Boolean) {
        context.cutmindPrefsDataStore.edit { prefs ->
            prefs[Keys.AUTO_EXPORT_AFTER_MASTER] = enabled
        }
    }
}

package id.zulhanpedia.dotphill

import android.content.Context

object ConfigManager {
    private const val PREFS_NAME = "dotphill_prefs"
    private const val KEY_SERVICE_ENABLED = "service_enabled"
    private const val KEY_PILL_WIDTH = "pill_idle_width_dp"
    private const val KEY_PILL_HEIGHT = "pill_idle_height_dp"
    private const val KEY_PILL_OFFSET_Y = "pill_offset_y_dp"
    private const val KEY_PILL_OFFSET_X = "pill_offset_x_dp"
    private const val KEY_PILL_EXPAND_SEC = "pill_expand_sec"
    private const val KEY_PILL_MAX_PCT = "pill_max_pct"
    private const val MUTE_PREFIX = "mute_until_"

    const val GITHUB_REPO_URL = "https://github.com/ZulhanPedia/Dot-phill"
    const val QUIET_HOURS_ENABLED = false
    const val QUIET_HOURS_START = "23:00"
    const val QUIET_HOURS_END = "06:00"
    const val QUIET_HOURS_ALLOW_ALARM = true
    const val AUTO_START_ON_BOOT = true

    val defaultRules: List<AppRuleConfig> = listOf(
        AppRuleConfig(
            name = "WhatsApp",
            packageName = "com.whatsapp",
            category = "chat",
            enabled = true,
            includeKeywords = listOf(),
            excludeKeywords = listOf("sedang mencadangkan", "mengetik..."),
            allowOngoing = false,
            allowReply = true,
            allowMarkRead = true,
            allowMute = true,
            debounceSeconds = 2,
            respectQuietHours = true,
            destinationId = "dest-telegram"
        ),
        AppRuleConfig(
            name = "Telegram",
            packageName = "org.telegram.messenger",
            category = "chat",
            enabled = true,
            includeKeywords = listOf(),
            excludeKeywords = listOf(),
            allowOngoing = false,
            allowReply = true,
            allowMarkRead = true,
            allowMute = true,
            debounceSeconds = 2,
            respectQuietHours = true,
            destinationId = "dest-webhook"
        ),
        AppRuleConfig(
            name = "Spotify",
            packageName = "com.spotify.music",
            category = "media",
            enabled = true,
            includeKeywords = listOf(),
            excludeKeywords = listOf(),
            allowOngoing = true,
            allowReply = false,
            allowMarkRead = false,
            allowMute = true,
            debounceSeconds = 5,
            respectQuietHours = true,
            destinationId = "dest-webhook"
        ),
        AppRuleConfig(
            name = "YouTube Music",
            packageName = "com.google.android.apps.youtube.music",
            category = "media",
            enabled = false,
            includeKeywords = listOf(),
            excludeKeywords = listOf(),
            allowOngoing = true,
            allowReply = false,
            allowMarkRead = false,
            allowMute = true,
            debounceSeconds = 5,
            respectQuietHours = true,
            destinationId = "dest-local"
        ),
        AppRuleConfig(
            name = "Jam & Alarm",
            packageName = "com.google.android.deskclock",
            category = "alarm",
            enabled = true,
            includeKeywords = listOf(),
            excludeKeywords = listOf(),
            allowOngoing = true,
            allowReply = false,
            allowMarkRead = true,
            allowMute = true,
            debounceSeconds = 0,
            respectQuietHours = false,
            destinationId = "dest-telegram"
        ),
        AppRuleConfig(
            name = "Google Maps",
            packageName = "com.google.android.apps.maps",
            category = "maps",
            enabled = true,
            includeKeywords = listOf(),
            excludeKeywords = listOf("unduh peta offline"),
            allowOngoing = true,
            allowReply = false,
            allowMarkRead = false,
            allowMute = true,
            debounceSeconds = 8,
            respectQuietHours = false,
            destinationId = "dest-webhook"
        ),
        AppRuleConfig(
            name = "Waze",
            packageName = "com.waze",
            category = "maps",
            enabled = false,
            includeKeywords = listOf(),
            excludeKeywords = listOf(),
            allowOngoing = true,
            allowReply = false,
            allowMarkRead = false,
            allowMute = true,
            debounceSeconds = 8,
            respectQuietHours = false,
            destinationId = "dest-webhook"
        ),
        AppRuleConfig(
            name = "Gmail",
            packageName = "com.google.android.gm",
            category = "email",
            enabled = true,
            includeKeywords = listOf("invoice", "urgent", "tagihan", "otp", "penting"),
            excludeKeywords = listOf("promo", "diskon"),
            allowOngoing = false,
            allowReply = true,
            allowMarkRead = true,
            allowMute = true,
            debounceSeconds = 3,
            respectQuietHours = true,
            destinationId = "dest-telegram"
        )
    )

    val defaultDestinations: List<DestinationTarget> = listOf(
        DestinationTarget(
            id = "dest-webhook",
            name = "Webhook Utama",
            type = "webhook",
            enabled = true,
            endpointUrl = "https://contoh-server-anda.id/api/notifikasi",
            authHeader = "Bearer ganti-dengan-token-rahasia",
            telegramChatId = "",
            template = "[{category}] {app}\n{title}\n{text}\nWaktu: {time}"
        ),
        DestinationTarget(
            id = "dest-telegram",
            name = "Bot Telegram Pribadi",
            type = "telegram",
            enabled = true,
            endpointUrl = "https://api.telegram.org/bot<TOKEN_BOT>/sendMessage",
            authHeader = "",
            telegramChatId = "-1001234567890",
            template = "*{app}* ({category})\n{title}\n{text}"
        ),
        DestinationTarget(
            id = "dest-lan",
            name = "Komputer Rumah (LAN)",
            type = "local_lan",
            enabled = false,
            endpointUrl = "http://192.168.1.100:8080/notify",
            authHeader = "",
            telegramChatId = "",
            template = "{app} — {title}: {text}"
        ),
        DestinationTarget(
            id = "dest-local",
            name = "Arsip Lokal Perangkat",
            type = "local_only",
            enabled = true,
            endpointUrl = "local://room/notifications",
            authHeader = "",
            telegramChatId = "",
            template = "[{category}] {app}\n{title}\n{text}\nWaktu: {time}"
        )
    )

    fun isServiceEnabled(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_SERVICE_ENABLED, true)
    }

    fun setServiceEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_SERVICE_ENABLED, enabled).apply()
    }

    fun mutePackage(context: Context, packageName: String, durationMs: Long = 3_600_000L) {
        val until = System.currentTimeMillis() + durationMs
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putLong(MUTE_PREFIX + packageName, until).apply()
    }

    fun unmutePackage(context: Context, packageName: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().remove(MUTE_PREFIX + packageName).apply()
    }

    fun isPackageMuted(context: Context, packageName: String): Boolean {
        val until = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getLong(MUTE_PREFIX + packageName, 0L)
        return until > System.currentTimeMillis()
    }

    fun getPillSettings(context: Context): PillSettings {
        val p = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return PillSettings(
            idleWidthDp = p.getInt(KEY_PILL_WIDTH, 108),
            idleHeightDp = p.getInt(KEY_PILL_HEIGHT, 30),
            offsetYDp = p.getInt(KEY_PILL_OFFSET_Y, 8),
            offsetXDp = p.getInt(KEY_PILL_OFFSET_X, 0),
            maxExpandedWidthPercent = p.getInt(KEY_PILL_MAX_PCT, 92),
            expandDurationSec = p.getInt(KEY_PILL_EXPAND_SEC, 5),
            cornerRadiusDp = 24,
            showAppBadge = true,
            showProgressBar = true,
            borderGlow = true,
            tapToExpand = true,
            autoCollapse = true
        )
    }

    fun savePillSettings(context: Context, s: PillSettings) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_PILL_WIDTH, s.idleWidthDp)
            .putInt(KEY_PILL_HEIGHT, s.idleHeightDp)
            .putInt(KEY_PILL_OFFSET_Y, s.offsetYDp)
            .putInt(KEY_PILL_OFFSET_X, s.offsetXDp)
            .putInt(KEY_PILL_MAX_PCT, s.maxExpandedWidthPercent)
            .putInt(KEY_PILL_EXPAND_SEC, s.expandDurationSec)
            .apply()
    }

    fun findRule(packageName: String): AppRuleConfig? {
        return defaultRules.find { it.packageName == packageName }
    }

    fun findDestination(id: String): DestinationTarget? {
        return defaultDestinations.find { it.id == id && it.enabled }
            ?: defaultDestinations.find { it.enabled }
    }
}

package id.zulhanpedia.dotphill

import android.content.Context

object ConfigManager {
    private const val PREFS_NAME = "dotphill_prefs_v2"
    private const val KEY_SERVICE_ENABLED = "service_enabled"
    private const val KEY_INIT_DONE = "init_defaults_done"
    private const val KEY_ENABLED_PACKAGES = "enabled_packages_set"
    private const val KEY_PILL_WIDTH = "pill_idle_width_dp"
    private const val KEY_PILL_HEIGHT = "pill_idle_height_dp"
    private const val KEY_PILL_OFFSET_Y = "pill_offset_y_dp"
    private const val KEY_PILL_OFFSET_X = "pill_offset_x_dp"
    private const val KEY_PILL_EXPAND_SEC = "pill_expand_sec"
    private const val KEY_PILL_MAX_PCT = "pill_max_pct"
    private const val KEY_PILL_RADIUS = "pill_corner_radius_dp"
    private const val KEY_PILL_BADGE = "pill_show_badge"
    private const val KEY_PILL_BORDER = "pill_border_glow"
    private const val KEY_PILL_AUTOCOLLAPSE = "pill_auto_collapse"
    private const val MUTE_PREFIX = "mute_until_"
    private const val ACT_REPLY_PREFIX = "act_reply_"
    private const val ACT_READ_PREFIX = "act_read_"
    private const val ACT_MUTE_PREFIX = "act_mute_"
    private const val ACT_ONGOING_PREFIX = "act_ongoing_"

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

    private fun ensureDefaults(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_INIT_DONE, false)) {
            val enabledSet = defaultRules.filter { it.enabled }.map { it.packageName }.toSet()
            prefs.edit()
                .putStringSet(KEY_ENABLED_PACKAGES, enabledSet)
                .putBoolean(KEY_INIT_DONE, true)
                .commit()
        }
    }

    fun isServiceEnabled(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_SERVICE_ENABLED, true)
    }

    fun setServiceEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_SERVICE_ENABLED, enabled).commit()
    }

    fun getEnabledPackages(context: Context): Set<String> {
        ensureDefaults(context)
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getStringSet(KEY_ENABLED_PACKAGES, emptySet())
        return raw?.toSet() ?: emptySet()
    }

    fun isPackageEnabled(context: Context, packageName: String): Boolean {
        return getEnabledPackages(context).contains(packageName)
    }

    fun setPackageEnabled(context: Context, packageName: String, enabled: Boolean) {
        ensureDefaults(context)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val current = prefs.getStringSet(KEY_ENABLED_PACKAGES, emptySet())?.toMutableSet() ?: mutableSetOf()
        if (enabled) current.add(packageName) else current.remove(packageName)
        prefs.edit().putStringSet(KEY_ENABLED_PACKAGES, current).commit()
    }

    fun isReplyEnabled(context: Context, packageName: String): Boolean {
        val def = defaultRules.find { it.packageName == packageName }?.allowReply
            ?: (InstalledAppsRepository.inferCategory(packageName, "") == "chat")
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(ACT_REPLY_PREFIX + packageName, def)
    }

    fun setReplyEnabled(context: Context, packageName: String, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(ACT_REPLY_PREFIX + packageName, enabled).commit()
    }

    fun isMarkReadEnabled(context: Context, packageName: String): Boolean {
        val def = defaultRules.find { it.packageName == packageName }?.allowMarkRead
            ?: (InstalledAppsRepository.inferCategory(packageName, "") == "chat")
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(ACT_READ_PREFIX + packageName, def)
    }

    fun setMarkReadEnabled(context: Context, packageName: String, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(ACT_READ_PREFIX + packageName, enabled).commit()
    }

    fun isMuteActionEnabled(context: Context, packageName: String): Boolean {
        val def = defaultRules.find { it.packageName == packageName }?.allowMute ?: true
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(ACT_MUTE_PREFIX + packageName, def)
    }

    fun setMuteActionEnabled(context: Context, packageName: String, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(ACT_MUTE_PREFIX + packageName, enabled).commit()
    }

    fun isOngoingAllowed(context: Context, packageName: String): Boolean {
        val cat = InstalledAppsRepository.inferCategory(packageName, "")
        val def = defaultRules.find { it.packageName == packageName }?.allowOngoing
            ?: (cat == "media" || cat == "maps" || cat == "alarm")
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(ACT_ONGOING_PREFIX + packageName, def)
    }

    fun setOngoingAllowed(context: Context, packageName: String, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(ACT_ONGOING_PREFIX + packageName, enabled).commit()
    }

    fun getEffectiveRule(context: Context, packageName: String, fallbackName: String = packageName): AppRuleConfig {
        val base = defaultRules.find { it.packageName == packageName }
        val category = base?.category ?: InstalledAppsRepository.inferCategory(packageName, fallbackName)
        return AppRuleConfig(
            name = base?.name ?: fallbackName,
            packageName = packageName,
            category = category,
            enabled = isPackageEnabled(context, packageName),
            includeKeywords = base?.includeKeywords ?: emptyList(),
            excludeKeywords = base?.excludeKeywords ?: emptyList(),
            allowOngoing = isOngoingAllowed(context, packageName),
            allowReply = isReplyEnabled(context, packageName),
            allowMarkRead = isMarkReadEnabled(context, packageName),
            allowMute = isMuteActionEnabled(context, packageName),
            debounceSeconds = base?.debounceSeconds ?: 2,
            respectQuietHours = base?.respectQuietHours ?: (category != "alarm"),
            destinationId = base?.destinationId ?: (defaultDestinations.firstOrNull { it.enabled }?.id ?: "")
        )
    }

    fun mutePackage(context: Context, packageName: String, durationMs: Long = 3_600_000L) {
        val until = System.currentTimeMillis() + durationMs
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putLong(MUTE_PREFIX + packageName, until).commit()
    }

    fun unmutePackage(context: Context, packageName: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().remove(MUTE_PREFIX + packageName).commit()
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
            cornerRadiusDp = p.getInt(KEY_PILL_RADIUS, 24),
            showAppBadge = p.getBoolean(KEY_PILL_BADGE, true),
            showProgressBar = true,
            borderGlow = p.getBoolean(KEY_PILL_BORDER, true),
            tapToExpand = true,
            autoCollapse = p.getBoolean(KEY_PILL_AUTOCOLLAPSE, true)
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
            .putInt(KEY_PILL_RADIUS, s.cornerRadiusDp)
            .putBoolean(KEY_PILL_BADGE, s.showAppBadge)
            .putBoolean(KEY_PILL_BORDER, s.borderGlow)
            .putBoolean(KEY_PILL_AUTOCOLLAPSE, s.autoCollapse)
            .commit()
    }

    fun findDestination(id: String): DestinationTarget? {
        return defaultDestinations.find { it.id == id && it.enabled }
            ?: defaultDestinations.find { it.enabled }
    }
}

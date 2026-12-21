package id.zulhanpedia.dotphill

import android.content.Context

object ConfigManager {
    private const val PREFS_NAME = "dotphill_prefs_v3"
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

    const val QUIET_HOURS_ENABLED = false
    const val QUIET_HOURS_START = "23:00"
    const val QUIET_HOURS_END = "06:00"
    const val QUIET_HOURS_ALLOW_ALARM = true
    const val AUTO_START_ON_BOOT = true

    val defaultRules: List<AppRuleConfig> = listOf(
        AppRuleConfig("WhatsApp", "com.whatsapp", "chat", true, listOf(), listOf("sedang mencadangkan", "mengetik..."), false, true, true, true, 2, true, "dest-telegram"),
        AppRuleConfig("Telegram", "org.telegram.messenger", "chat", true, listOf(), listOf(), false, true, true, true, 2, true, "dest-webhook"),
        AppRuleConfig("Spotify", "com.spotify.music", "media", true, listOf(), listOf(), true, false, false, true, 5, true, "dest-webhook"),
        AppRuleConfig("YouTube Music", "com.google.android.apps.youtube.music", "media", false, listOf(), listOf(), true, false, false, true, 5, true, "dest-local"),
        AppRuleConfig("Jam & Alarm", "com.google.android.deskclock", "alarm", true, listOf(), listOf(), true, false, true, true, 0, false, "dest-telegram"),
        AppRuleConfig("Google Maps", "com.google.android.apps.maps", "maps", true, listOf(), listOf("unduh peta offline"), true, false, false, true, 8, false, "dest-webhook"),
        AppRuleConfig("Waze", "com.waze", "maps", false, listOf(), listOf(), true, false, false, true, 8, false, "dest-webhook"),
        AppRuleConfig("Gmail", "com.google.android.gm", "email", true, listOf("invoice", "urgent", "tagihan", "otp", "penting"), listOf("promo", "diskon"), false, true, true, true, 3, true, "dest-telegram")
    )

    val defaultDestinations: List<DestinationTarget> = listOf(
        DestinationTarget("dest-webhook", "Webhook Utama", "webhook", true, "https://contoh-server-anda.id/api/notifikasi", "Bearer ganti-dengan-token-rahasia", "", "[{category}] {app}\n{title}\n{text}\nWaktu: {time}"),
        DestinationTarget("dest-telegram", "Bot Telegram Pribadi", "telegram", true, "https://api.telegram.org/bot<TOKEN_BOT>/sendMessage", "", "-1001234567890", "*{app}* ({category})\n{title}\n{text}"),
        DestinationTarget("dest-lan", "Komputer Rumah (LAN)", "local_lan", false, "http://192.168.1.100:8080/notify", "", "", "{app} — {title}: {text}"),
        DestinationTarget("dest-local", "Arsip Lokal Perangkat", "local_only", true, "local://room/notifications", "", "", "[{category}] {app}\n{title}\n{text}\nWaktu: {time}")
    )

    private fun ensureDefaults(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_INIT_DONE, false)) {
            val enabledSet = defaultRules.filter { it.enabled }.map { it.packageName }.toSet()
            prefs.edit().putStringSet(KEY_ENABLED_PACKAGES, enabledSet).putBoolean(KEY_INIT_DONE, true).commit()
        }
    }

    fun isServiceEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getBoolean(KEY_SERVICE_ENABLED, true)

    fun setServiceEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putBoolean(KEY_SERVICE_ENABLED, enabled).commit()
    }

    fun getEnabledPackages(context: Context): Set<String> {
        ensureDefaults(context)
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getStringSet(KEY_ENABLED_PACKAGES, emptySet())?.toSet() ?: emptySet()
    }

    fun isPackageEnabled(context: Context, packageName: String): Boolean = getEnabledPackages(context).contains(packageName)

    fun setPackageEnabled(context: Context, packageName: String, enabled: Boolean) {
        ensureDefaults(context)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val current = prefs.getStringSet(KEY_ENABLED_PACKAGES, emptySet())?.toMutableSet() ?: mutableSetOf()
        if (enabled) current.add(packageName) else current.remove(packageName)
        prefs.edit().putStringSet(KEY_ENABLED_PACKAGES, current).commit()
    }

    fun isReplyEnabled(context: Context, pkg: String): Boolean {
        val def = defaultRules.find { it.packageName == pkg }?.allowReply ?: (InstalledAppsRepository.inferCategory(pkg, "") == "chat")
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getBoolean(ACT_REPLY_PREFIX + pkg, def)
    }

    fun setReplyEnabled(context: Context, pkg: String, v: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putBoolean(ACT_REPLY_PREFIX + pkg, v).commit()
    }

    fun isMarkReadEnabled(context: Context, pkg: String): Boolean {
        val def = defaultRules.find { it.packageName == pkg }?.allowMarkRead ?: (InstalledAppsRepository.inferCategory(pkg, "") == "chat")
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getBoolean(ACT_READ_PREFIX + pkg, def)
    }

    fun setMarkReadEnabled(context: Context, pkg: String, v: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putBoolean(ACT_READ_PREFIX + pkg, v).commit()
    }

    fun isMuteActionEnabled(context: Context, pkg: String): Boolean {
        val def = defaultRules.find { it.packageName == pkg }?.allowMute ?: true
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getBoolean(ACT_MUTE_PREFIX + pkg, def)
    }

    fun setMuteActionEnabled(context: Context, pkg: String, v: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putBoolean(ACT_MUTE_PREFIX + pkg, v).commit()
    }

    fun isOngoingAllowed(context: Context, pkg: String): Boolean {
        val cat = InstalledAppsRepository.inferCategory(pkg, "")
        val def = defaultRules.find { it.packageName == pkg }?.allowOngoing ?: (cat == "media" || cat == "maps" || cat == "alarm")
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getBoolean(ACT_ONGOING_PREFIX + pkg, def)
    }

    fun setOngoingAllowed(context: Context, pkg: String, v: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putBoolean(ACT_ONGOING_PREFIX + pkg, v).commit()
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
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putLong(MUTE_PREFIX + packageName, System.currentTimeMillis() + durationMs).commit()
    }

    fun unmutePackage(context: Context, packageName: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().remove(MUTE_PREFIX + packageName).commit()
    }

    fun isPackageMuted(context: Context, packageName: String): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getLong(MUTE_PREFIX + packageName, 0L) > System.currentTimeMillis()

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
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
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

    fun findDestination(id: String): DestinationTarget? =
        defaultDestinations.find { it.id == id && it.enabled } ?: defaultDestinations.find { it.enabled }
}

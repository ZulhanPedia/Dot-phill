package id.zulhanpedia.dotphill

import android.graphics.Bitmap

data class AppRuleConfig(
    val name: String,
    val packageName: String,
    val category: String,
    val enabled: Boolean,
    val includeKeywords: List<String>,
    val excludeKeywords: List<String>,
    val allowOngoing: Boolean,
    val allowReply: Boolean,
    val allowMarkRead: Boolean,
    val allowMute: Boolean,
    val debounceSeconds: Int,
    val respectQuietHours: Boolean,
    val destinationId: String
)

data class InstalledAppInfo(
    val name: String,
    val packageName: String,
    val icon: Bitmap?,
    val category: String
)

data class DestinationTarget(
    val id: String,
    val name: String,
    val type: String,
    val enabled: Boolean,
    val endpointUrl: String,
    val authHeader: String,
    val telegramChatId: String,
    val template: String
)

data class PillSettings(
    val idleWidthDp: Int = 108,
    val idleHeightDp: Int = 30,
    val offsetYDp: Int = 8,
    val offsetXDp: Int = 0,
    val maxExpandedWidthPercent: Int = 92,
    val expandDurationSec: Int = 5,
    val cornerRadiusDp: Int = 24,
    val showAppBadge: Boolean = true,
    val showProgressBar: Boolean = true,
    val borderGlow: Boolean = true,
    val tapToExpand: Boolean = true,
    val autoCollapse: Boolean = true
)

data class RelayPayload(
    val appName: String,
    val packageName: String,
    val category: String,
    val title: String,
    val text: String,
    val isOngoing: Boolean,
    val timestampIso: String,
    val timeLabel: String
)

data class MediaStatePayload(
    val appName: String,
    val packageName: String,
    val title: String,
    val artist: String,
    val positionMs: Long,
    val durationMs: Long,
    val isPlaying: Boolean
)

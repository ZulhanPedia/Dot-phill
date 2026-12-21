package id.zulhanpedia.dotphill

import android.app.Notification
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.ConcurrentHashMap

class BridgeNotificationListener : NotificationListenerService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lastSentMap = ConcurrentHashMap<String, Long>()
    private val clockFormatter = DateTimeFormatter.ofPattern("HH:mm:ss")

    override fun onListenerConnected() {
        super.onListenerConnected()
        if (ConfigManager.isServiceEnabled(applicationContext)) {
            PillOverlayService.start(applicationContext)
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        if (!ConfigManager.isServiceEnabled(applicationContext)) return

        val sourcePackage = sbn.packageName ?: return
        if (sourcePackage == packageName) return

        // Baca semua aplikasi yang diaktifkan lewat toggle ON/OFF di tab Aplikasi
        if (!ConfigManager.isPackageEnabled(applicationContext, sourcePackage)) return
        if (ConfigManager.isPackageMuted(applicationContext, sourcePackage)) return

        val label = try {
            val ai = packageManager.getApplicationInfo(sourcePackage, 0)
            packageManager.getApplicationLabel(ai).toString()
        } catch (_: Exception) {
            sourcePackage
        }

        val rule = ConfigManager.getEffectiveRule(applicationContext, sourcePackage, label)
        val notification = sbn.notification ?: return
        val extras = notification.extras

        NotificationActionStore.storeFromNotification(sourcePackage, notification)

        // Deteksi otomatis spektrum musik dari MediaSession
        val token = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            extras.getParcelable(Notification.EXTRA_MEDIA_SESSION, MediaSession.Token::class.java)
        } else {
            @Suppress("DEPRECATION")
            extras.getParcelable(Notification.EXTRA_MEDIA_SESSION) as? MediaSession.Token
        }
        if (token != null || rule.category == "media") {
            val controller = token?.let { MediaController(applicationContext, it) }
            val md = controller?.metadata
            val pb = controller?.playbackState
            val mediaTitle = md?.getString(MediaMetadata.METADATA_KEY_TITLE)
                ?: extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
            val mediaArtist = md?.getString(MediaMetadata.METADATA_KEY_ARTIST)
                ?: extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
            val duration = md?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 210_000L
            val position = pb?.position ?: 0L
            val isPlaying = pb == null || pb.state == PlaybackState.STATE_PLAYING

            if (mediaTitle.isNotBlank()) {
                PillOverlayService.updateMedia(
                    applicationContext,
                    MediaStatePayload(
                        appName = rule.name,
                        packageName = sourcePackage,
                        title = mediaTitle,
                        artist = mediaArtist,
                        positionMs = position.coerceAtLeast(0L),
                        durationMs = duration.coerceAtLeast(1000L),
                        isPlaying = isPlaying
                    )
                )
                return
            }
        }

        val isOngoing = sbn.isOngoing || (notification.flags and Notification.FLAG_ONGOING_EVENT) != 0
        if (isOngoing && !rule.allowOngoing) return

        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim()
        val shortText = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim()
        val text = if (!bigText.isNullOrEmpty()) bigText else shortText.orEmpty()
        if (title.isEmpty() && text.isEmpty()) return

        val combined = "$title $text".lowercase()
        if (rule.excludeKeywords.any { it.isNotBlank() && combined.contains(it.lowercase()) }) return
        if (rule.includeKeywords.isNotEmpty() && rule.includeKeywords.none { it.isNotBlank() && combined.contains(it.lowercase()) }) return

        if (ConfigManager.QUIET_HOURS_ENABLED && rule.respectQuietHours && isQuietHoursNow()) {
            val allowAlarm = rule.category == "alarm" && ConfigManager.QUIET_HOURS_ALLOW_ALARM
            if (!allowAlarm) return
        }

        val nowMs = System.currentTimeMillis()
        val lastMs = lastSentMap[sourcePackage] ?: 0L
        if (rule.debounceSeconds > 0 && (nowMs - lastMs) < (rule.debounceSeconds * 1000L)) return
        lastSentMap[sourcePackage] = nowMs

        val payload = RelayPayload(
            appName = rule.name,
            packageName = sourcePackage,
            category = rule.category,
            title = title.ifEmpty { rule.name },
            text = text,
            isOngoing = isOngoing,
            timestampIso = Instant.now().toString(),
            timeLabel = LocalTime.now().format(clockFormatter)
        )

        PillOverlayService.showNotification(applicationContext, payload)

        val destination = ConfigManager.findDestination(rule.destinationId)
        if (destination != null) {
            scope.launch { NotificationForwarder.send(destination, payload) }
        }
    }

    private fun isQuietHoursNow(): Boolean {
        return try {
            val now = LocalTime.now()
            val start = LocalTime.parse(ConfigManager.QUIET_HOURS_START)
            val end = LocalTime.parse(ConfigManager.QUIET_HOURS_END)
            if (start == end) false
            else if (start.isBefore(end)) !now.isBefore(start) && now.isBefore(end)
            else !now.isBefore(start) || now.isBefore(end)
        } catch (_: Exception) {
            false
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
    }
}

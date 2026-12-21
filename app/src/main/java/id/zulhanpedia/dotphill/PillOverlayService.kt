package id.zulhanpedia.dotphill

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.animation.OvershootInterpolator
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import kotlin.math.abs

class PillOverlayService : Service() {

    companion object {
        private const val CHANNEL_ID = "dotphill_overlay_channel"
        private const val TEST_CHANNEL_ID = "dotphill_test_channel"
        private const val NOTIFICATION_ID = 2001

        @Volatile
        var activeInstance: PillOverlayService? = null

        const val ACTION_START = "ACTION_START_PILL"
        const val ACTION_REFRESH = "ACTION_REFRESH_PILL"
        const val ACTION_SHOW_NOTIF = "ACTION_SHOW_NOTIF_PILL"
        const val ACTION_MEDIA_UPDATE = "ACTION_MEDIA_UPDATE_PILL"

        const val EXTRA_APP_NAME = "extra_app_name"
        const val EXTRA_PACKAGE = "extra_package"
        const val EXTRA_CATEGORY = "extra_category"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_TEXT = "extra_text"
        const val EXTRA_ONGOING = "extra_ongoing"
        const val EXTRA_HIGHLIGHT = "extra_highlight"
        const val EXTRA_MEDIA_ARTIST = "extra_media_artist"
        const val EXTRA_MEDIA_POS = "extra_media_pos"
        const val EXTRA_MEDIA_DUR = "extra_media_dur"
        const val EXTRA_MEDIA_PLAYING = "extra_media_playing"

        fun start(context: Context) {
            if (!Settings.canDrawOverlays(context)) return
            try {
                ContextCompat.startForegroundService(context, Intent(context, PillOverlayService::class.java).apply { action = ACTION_START })
            } catch (_: Exception) {}
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, PillOverlayService::class.java))
        }

        fun applyLiveGeometryNow(context: Context, settings: PillSettings, highlight: Boolean = true) {
            val inst = activeInstance
            if (inst != null) {
                inst.handler.post {
                    if (Settings.canDrawOverlays(inst)) {
                        inst.ensureOverlayCreated()
                        inst.applyGeometryInstant(settings, highlight)
                    }
                }
            } else if (Settings.canDrawOverlays(context)) {
                try {
                    ContextCompat.startForegroundService(
                        context,
                        Intent(context, PillOverlayService::class.java).apply {
                            action = ACTION_REFRESH
                            putExtra(EXTRA_HIGHLIGHT, highlight)
                        }
                    )
                } catch (_: Exception) {}
            }
        }

        fun toggleExpandPreview(context: Context) {
            val inst = activeInstance
            if (inst != null) {
                inst.handler.post {
                    inst.ensureOverlayCreated()
                    if (inst.isExpanded) inst.collapseToIdle()
                    else if (inst.isMediaMode && inst.activeMedia != null) inst.expandMediaPlayer()
                    else inst.expandWithNotification("Dot-phill", context.packageName, "chat", "Pratinjau Ukuran", "Geser Lebar Mengembang & Radius untuk menyesuaikan.", false, true)
                }
            } else {
                showNotification(context, RelayPayload("Dot-phill", context.packageName, "chat", "Pratinjau Ukuran", "Geser Lebar Mengembang & Radius untuk menyesuaikan.", false, "", "Sekarang"), true)
            }
        }

        fun showNotification(context: Context, payload: RelayPayload, forceActions: Boolean = false) {
            if (!Settings.canDrawOverlays(context)) {
                Toast.makeText(context, "Aktifkan izin Overlay dulu!", Toast.LENGTH_SHORT).show()
                return
            }
            val inst = activeInstance
            if (inst != null) {
                inst.handler.post {
                    inst.ensureOverlayCreated()
                    inst.expandWithNotification(payload.appName, payload.packageName, payload.category, payload.title, payload.text, payload.isOngoing, forceActions)
                }
                return
            }
            try {
                ContextCompat.startForegroundService(context, Intent(context, PillOverlayService::class.java).apply {
                    action = ACTION_SHOW_NOTIF
                    putExtra(EXTRA_APP_NAME, payload.appName)
                    putExtra(EXTRA_PACKAGE, payload.packageName)
                    putExtra(EXTRA_CATEGORY, payload.category)
                    putExtra(EXTRA_TITLE, payload.title)
                    putExtra(EXTRA_TEXT, payload.text)
                    putExtra(EXTRA_ONGOING, payload.isOngoing)
                    putExtra(EXTRA_HIGHLIGHT, forceActions)
                })
            } catch (_: Exception) {}
        }

        fun updateMedia(context: Context, media: MediaStatePayload, expandNow: Boolean = false) {
            if (!Settings.canDrawOverlays(context)) return
            val inst = activeInstance
            if (inst != null) {
                inst.handler.post {
                    inst.ensureOverlayCreated()
                    inst.handleMediaUpdate(media, expandNow)
                }
                return
            }
            try {
                ContextCompat.startForegroundService(context, Intent(context, PillOverlayService::class.java).apply {
                    action = ACTION_MEDIA_UPDATE
                    putExtra(EXTRA_APP_NAME, media.appName)
                    putExtra(EXTRA_PACKAGE, media.packageName)
                    putExtra(EXTRA_TITLE, media.title)
                    putExtra(EXTRA_MEDIA_ARTIST, media.artist)
                    putExtra(EXTRA_MEDIA_POS, media.positionMs)
                    putExtra(EXTRA_MEDIA_DUR, media.durationMs)
                    putExtra(EXTRA_MEDIA_PLAYING, media.isPlaying)
                    putExtra(EXTRA_HIGHLIGHT, expandNow)
                })
            } catch (_: Exception) {}
        }

        fun postSystemTestNotification(context: Context) {
            try {
                val nm = context.getSystemService(NotificationManager::class.java)
                nm.createNotificationChannel(NotificationChannel(TEST_CHANNEL_ID, context.getString(R.string.test_channel_name), NotificationManager.IMPORTANCE_HIGH))
                val notif = NotificationCompat.Builder(context, TEST_CHANNEL_ID)
                    .setSmallIcon(android.R.drawable.ic_dialog_info)
                    .setContentTitle("Dot-phill — Uji Notifikasi")
                    .setContentText("Pill kamera tengah aktif menampilkan pesan uji coba!")
                    .setAutoCancel(true)
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .build()
                nm.notify(9001, notif)
            } catch (_: Exception) {}
        }
    }

    private lateinit var windowManager: WindowManager
    private lateinit var layoutParams: WindowManager.LayoutParams
    private var rootContainer: FrameLayout? = null
    private var backgroundShape: GradientDrawable? = null

    private var compactMediaRow: LinearLayout? = null
    private var compactSpectrum: SpectrumView? = null
    private var expandedLayout: LinearLayout? = null
    private var metaView: TextView? = null
    private var titleView: TextView? = null
    private var bodyView: TextView? = null
    private var badgeView: TextView? = null

    private var actionRow: LinearLayout? = null
    private var btnReply: TextView? = null
    private var btnMarkRead: TextView? = null
    private var btnMute: TextView? = null
    private var replyRow: LinearLayout? = null
    private var replyInput: EditText? = null

    private var mediaPanel: LinearLayout? = null
    private var fullSpectrum: SpectrumView? = null
    private var mediaProgress: ProgressBar? = null
    private var mediaTimeText: TextView? = null
    private var btnPlayPause: TextView? = null

    private val handler = Handler(Looper.getMainLooper())
    private var collapseRunnable: Runnable? = null
    private var unhighlightRunnable: Runnable? = null
    private var currentAnimator: ValueAnimator? = null
    private var isExpanded = false
    private var isMediaMode = false
    private var isReplyOpen = false
    private var lastSourcePackage: String? = null
    private var activeMedia: MediaStatePayload? = null
    private var touchDownY = 0f

    private val mediaTickRunnable = object : Runnable {
        override fun run() {
            val m = activeMedia ?: return
            if (!m.isPlaying) return
            val nextPos = (m.positionMs + 1000L).coerceAtMost(m.durationMs.coerceAtLeast(1L))
            activeMedia = m.copy(positionMs = nextPos)
            updateMediaTimeUi()
            handler.postDelayed(this, 1000L)
        }
    }

    override fun onCreate() {
        super.onCreate()
        activeInstance = this
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        activeInstance = this
        startForegroundSafe()
        if (!Settings.canDrawOverlays(this)) return START_STICKY
        ensureOverlayCreated()

        when (intent?.action) {
            ACTION_REFRESH -> applyGeometryInstant(ConfigManager.getPillSettings(this), intent.getBooleanExtra(EXTRA_HIGHLIGHT, false))
            ACTION_MEDIA_UPDATE -> handleMediaUpdate(
                MediaStatePayload(
                    appName = intent.getStringExtra(EXTRA_APP_NAME).orEmpty().ifEmpty { "Musik" },
                    packageName = intent.getStringExtra(EXTRA_PACKAGE).orEmpty(),
                    title = intent.getStringExtra(EXTRA_TITLE).orEmpty().ifEmpty { "Memutar Lagu" },
                    artist = intent.getStringExtra(EXTRA_MEDIA_ARTIST).orEmpty(),
                    positionMs = intent.getLongExtra(EXTRA_MEDIA_POS, 0L),
                    durationMs = intent.getLongExtra(EXTRA_MEDIA_DUR, 180_000L),
                    isPlaying = intent.getBooleanExtra(EXTRA_MEDIA_PLAYING, true)
                ),
                intent.getBooleanExtra(EXTRA_HIGHLIGHT, false)
            )
            ACTION_SHOW_NOTIF -> expandWithNotification(
                appName = intent.getStringExtra(EXTRA_APP_NAME).orEmpty().ifEmpty { "Dot-phill" },
                pkg = intent.getStringExtra(EXTRA_PACKAGE).orEmpty(),
                category = intent.getStringExtra(EXTRA_CATEGORY).orEmpty(),
                title = intent.getStringExtra(EXTRA_TITLE).orEmpty(),
                text = intent.getStringExtra(EXTRA_TEXT).orEmpty(),
                ongoing = intent.getBooleanExtra(EXTRA_ONGOING, false),
                forceActions = intent.getBooleanExtra(EXTRA_HIGHLIGHT, false)
            )
        }
        return START_STICKY
    }

    private fun startForegroundSafe() {
        try {
            val n = buildForegroundNotification()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) startForeground(NOTIFICATION_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
            else startForeground(NOTIFICATION_ID, n)
        } catch (_: Exception) {}
    }

    private fun createNotificationChannel() {
        val manager = getSystemService(NotificationManager::class.java)
        val ch = NotificationChannel(CHANNEL_ID, getString(R.string.fg_channel_name), NotificationManager.IMPORTANCE_LOW).apply {
            description = getString(R.string.fg_channel_desc)
            setShowBadge(false)
        }
        manager.createNotificationChannel(ch)
    }

    private fun buildForegroundNotification(): Notification {
        val openIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(this, 0, openIntent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val activeCount = ConfigManager.getEnabledPackages(this).size
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_notify_sync)
            .setContentTitle(getString(R.string.app_name))
            .setContentText("Pill kamera aktif · $activeCount aplikasi dipantau")
            .setOngoing(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), resources.displayMetrics).toInt()

    private fun formatTime(ms: Long): String {
        val sec = (ms / 1000L).coerceAtLeast(0L)
        return String.format("%02d:%02d", sec / 60L, sec % 60L)
    }

    private fun dispatchMediaKey(keyCode: Int) {
        val audio = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
    }

    private fun setOverlayFocusable(focusable: Boolean) {
        val container = rootContainer ?: return
        layoutParams.flags = if (focusable) {
            layoutParams.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE.inv()
        } else {
            layoutParams.flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        }
        try { windowManager.updateViewLayout(container, layoutParams) } catch (_: Exception) {}
    }

    private fun actionChip(label: String, colorHex: String, onClick: () -> Unit): TextView =
        TextView(this).apply {
            text = label
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor(colorHex))
            setPadding(dp(15), dp(7), dp(15), dp(7))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                setColor(Color.parseColor("#182030"))
                setStroke(dp(1), Color.parseColor("#2A3548"))
                cornerRadius = dp(18).toFloat()
            }
            setOnClickListener { onClick() }
        }

    // Posisi Y aman saat pill mengembang: turun tepat di bawah status bar agar TIDAK tertindih jam/baterai!
    private fun expandedTopY(cfg: PillSettings): Int = dp((cfg.offsetYDp + 28).coerceAtLeast(36))

    private fun compactMusicWidthPx(cfg: PillSettings): Int = dp((cfg.idleWidthDp + 44).coerceAtLeast(cfg.idleWidthDp.coerceAtLeast(72)))

    @SuppressLint("ClickableViewAccessibility")
    private fun ensureOverlayCreated() {
        if (rootContainer != null) return
        val cfg = ConfigManager.getPillSettings(this)

        layoutParams = WindowManager.LayoutParams(
            dp(cfg.idleWidthDp),
            dp(cfg.idleHeightDp),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = dp(cfg.offsetXDp)
            y = dp(cfg.offsetYDp)
            layoutInDisplayCutoutMode =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                else WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }

        backgroundShape = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(Color.BLACK)
            cornerRadius = dp(cfg.idleHeightDp / 2).toFloat()
            if (cfg.borderGlow) setStroke(dp(1), Color.parseColor("#2A3446"))
        }

        val container = FrameLayout(this).apply {
            background = backgroundShape
            elevation = dp(14).toFloat()
            clipToOutline = true
            isClickable = true
            isFocusable = false
        }

        // Compact Music Spectrum Row (non-clickable agar klik selalu menembus ke container!)
        val cSpec = SpectrumView(this, barCount = 5).apply { isClickable = false; isFocusable = false }
        val cRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), 0, dp(10), 0)
            visibility = View.GONE
            isClickable = false
            isFocusable = false
            addView(TextView(context).apply {
                text = "♫"
                textSize = 12f
                setTextColor(Color.parseColor("#10B981"))
                isClickable = false
            })
            addView(View(context), LinearLayout.LayoutParams(0, 1, 1f))
            addView(cSpec, LinearLayout.LayoutParams(dp(24), dp(14)))
        }

        val expCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
            visibility = View.GONE
            alpha = 0f
        }

        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val badge = TextView(this).apply {
            setTextColor(Color.WHITE)
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#10B981"))
            }
        }
        headerRow.addView(badge, LinearLayout.LayoutParams(dp(40), dp(40)).apply { marginEnd = dp(12) })

        val textCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val meta = TextView(this).apply {
            setTextColor(Color.parseColor("#34D399"))
            textSize = 11f
            typeface = Typeface.DEFAULT_BOLD
            maxLines = 1
        }
        val title = TextView(this).apply {
            setTextColor(Color.WHITE)
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        val body = TextView(this).apply {
            setTextColor(Color.parseColor("#CBD5E1"))
            textSize = 12.5f
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
        }
        textCol.addView(meta)
        textCol.addView(title)
        textCol.addView(body)
        headerRow.addView(textCol, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        expCol.addView(headerRow)

        val actRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(12), 0, 0)
            visibility = View.GONE
        }
        val bReply = actionChip("Balas", "#FFFFFF") { openReplyBox() }
        val bRead = actionChip("Dibaca", "#34D399") {
            lastSourcePackage?.let { NotificationActionStore.triggerMarkAsRead(this, it) }
            Toast.makeText(this, "Ditandai sudah dibaca", Toast.LENGTH_SHORT).show()
            collapseToIdle()
        }
        val bMute = actionChip("Senyapkan", "#FBBF24") {
            lastSourcePackage?.let { if (it != packageName) ConfigManager.mutePackage(this, it, 3_600_000L) }
            Toast.makeText(this, "Aplikasi disenyapkan 1 jam", Toast.LENGTH_SHORT).show()
            collapseToIdle()
        }
        actRow.addView(bReply, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(8) })
        actRow.addView(bRead, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(8) })
        actRow.addView(bMute)
        expCol.addView(actRow)

        // Kolom Balas LEGA (tinggi 46dp, teks 14sp, tidak terpotong!)
        val rInput = EditText(this).apply {
            hint = "Tulis balasan cepat..."
            setHintTextColor(Color.parseColor("#64748B"))
            setTextColor(Color.WHITE)
            textSize = 14f
            minHeight = dp(46)
            setSingleLine(true)
            setPadding(dp(14), dp(10), dp(14), dp(10))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                setColor(Color.parseColor("#0F172A"))
                setStroke(dp(1), Color.parseColor("#334155"))
                cornerRadius = dp(14).toFloat()
            }
        }
        val sendBtn = Button(this).apply {
            text = "Kirim"
            textSize = 12.5f
            isAllCaps = false
            setTextColor(Color.parseColor("#042F1E"))
            backgroundTintList = android.content.res.ColorStateList.valueOf(Color.parseColor("#10B981"))
            setOnClickListener {
                val msg = rInput.text?.toString()?.trim().orEmpty()
                if (msg.isNotEmpty() && lastSourcePackage != null) {
                    val sent = NotificationActionStore.sendReply(this@PillOverlayService, lastSourcePackage!!, msg)
                    Toast.makeText(this@PillOverlayService, if (sent) "Balasan terkirim!" else "Balasan uji coba: $msg", Toast.LENGTH_SHORT).show()
                    rInput.setText("")
                }
                val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
                imm.hideSoftInputFromWindow(rInput.windowToken, 0)
                setOverlayFocusable(false)
                collapseToIdle()
            }
        }
        val rRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(10), 0, 0)
            visibility = View.GONE
            addView(rInput, LinearLayout.LayoutParams(0, dp(46), 1f).apply { marginEnd = dp(8) })
            addView(sendBtn, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(46)))
        }
        expCol.addView(rRow)

        val fSpec = SpectrumView(this, barCount = 16)
        val mProgress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progress = 35
            progressTintList = android.content.res.ColorStateList.valueOf(Color.parseColor("#10B981"))
        }
        val mTime = TextView(this).apply {
            setTextColor(Color.parseColor("#94A3B8"))
            textSize = 11.5f
            gravity = Gravity.CENTER_HORIZONTAL
        }
        val bPrev = actionChip("Prev", "#E2E8F0") { dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS) }
        val bPlay = actionChip("Jeda", "#FFFFFF") {
            dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
            activeMedia = activeMedia?.copy(isPlaying = !(activeMedia?.isPlaying ?: false))
            updateMediaTimeUi()
        }
        val bNext = actionChip("Next", "#E2E8F0") { dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT) }
        val mControls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, dp(10), 0, 0)
            addView(bPrev, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(10) })
            addView(bPlay, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(10) })
            addView(bNext)
        }
        val mPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(12), 0, 0)
            visibility = View.GONE
            addView(fSpec, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(30)))
            addView(mProgress, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(6)).apply { topMargin = dp(10) })
            addView(mTime, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(6) })
            addView(mControls)
        }
        expCol.addView(mPanel)

        container.addView(cRow, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        container.addView(expCol, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT))

        // OnClickListener terpisah supaya klik pada pill musik SELALU responsif!
        container.setOnClickListener {
            if (!isExpanded && isMediaMode && activeMedia != null) {
                expandMediaPlayer()
            } else if (isExpanded && isMediaMode) {
                collapseToIdle()
            } else if (!isExpanded) {
                expandWithNotification("Dot-phill", packageName, "chat", "Dot-phill Siaga", "Geser ke atas atau ketuk untuk menutup.", false, true)
            } else if (!isReplyOpen) {
                collapseToIdle()
            }
        }

        // Touch hanya meng-handle swipe ke atas untuk menutup cepat
        container.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> touchDownY = event.rawY
                MotionEvent.ACTION_UP -> {
                    val deltaY = touchDownY - event.rawY
                    if (deltaY > dp(28) && isExpanded) {
                        setOverlayFocusable(false)
                        collapseToIdle()
                        return@setOnTouchListener true
                    }
                }
            }
            false // biarkan OnClickListener selalu menerima event tap!
        }

        rootContainer = container
        compactMediaRow = cRow
        compactSpectrum = cSpec
        expandedLayout = expCol
        badgeView = badge
        metaView = meta
        titleView = title
        bodyView = body
        actionRow = actRow
        btnReply = bReply
        btnMarkRead = bRead
        btnMute = bMute
        replyRow = rRow
        replyInput = rInput
        mediaPanel = mPanel
        fullSpectrum = fSpec
        mediaProgress = mProgress
        mediaTimeText = mTime
        btnPlayPause = bPlay

        try {
            windowManager.addView(container, layoutParams)
        } catch (_: Exception) {
            rootContainer = null
        }
    }

    private fun openReplyBox() {
        val cfg = ConfigManager.getPillSettings(this)
        isReplyOpen = true
        collapseRunnable?.let { handler.removeCallbacks(it) }
        replyRow?.visibility = View.VISIBLE
        setOverlayFocusable(true)
        val screenWidth = resources.displayMetrics.widthPixels
        val targetWidth = (screenWidth * (cfg.maxExpandedWidthPercent.coerceIn(72, 98) / 100f)).toInt()
        animateSize(targetWidth, dp(224), expandedTopY(cfg), dp(cfg.cornerRadiusDp).toFloat(), true)
        handler.postDelayed({
            replyInput?.requestFocus()
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            imm.showSoftInput(replyInput, InputMethodManager.SHOW_IMPLICIT)
        }, 160L)
    }

    private fun applyGeometryInstant(cfg: PillSettings, highlight: Boolean) {
        val container = rootContainer ?: return
        currentAnimator?.cancel()
        layoutParams.x = dp(cfg.offsetXDp)

        if (!isExpanded) {
            layoutParams.y = dp(cfg.offsetYDp)
            layoutParams.width = if (isMediaMode && activeMedia?.isPlaying == true) compactMusicWidthPx(cfg) else dp(cfg.idleWidthDp)
            layoutParams.height = dp(cfg.idleHeightDp)
            backgroundShape?.cornerRadius = dp(cfg.idleHeightDp / 2).toFloat()
        } else {
            layoutParams.y = expandedTopY(cfg)
            val screenWidth = resources.displayMetrics.widthPixels
            layoutParams.width = (screenWidth * (cfg.maxExpandedWidthPercent.coerceIn(65, 98) / 100f)).toInt()
            backgroundShape?.cornerRadius = dp(cfg.cornerRadiusDp).toFloat()
        }

        if (highlight) {
            backgroundShape?.setStroke(dp(2), Color.parseColor("#10B981"))
            unhighlightRunnable?.let { handler.removeCallbacks(it) }
            unhighlightRunnable = Runnable {
                if (cfg.borderGlow) backgroundShape?.setStroke(dp(1), Color.parseColor("#2A3446"))
                else backgroundShape?.setStroke(0, Color.TRANSPARENT)
            }
            handler.postDelayed(unhighlightRunnable!!, 1200L)
        } else {
            if (cfg.borderGlow) backgroundShape?.setStroke(dp(1), Color.parseColor("#2A3446"))
            else backgroundShape?.setStroke(0, Color.TRANSPARENT)
        }

        try { windowManager.updateViewLayout(container, layoutParams) } catch (_: Exception) {}
    }

    private fun handleMediaUpdate(media: MediaStatePayload, expandNow: Boolean = false) {
        activeMedia = media
        isMediaMode = true
        lastSourcePackage = media.packageName
        handler.removeCallbacks(mediaTickRunnable)
        if (media.isPlaying) handler.postDelayed(mediaTickRunnable, 1000L)

        compactSpectrum?.setPlaying(media.isPlaying)
        fullSpectrum?.setPlaying(media.isPlaying)
        updateMediaTimeUi()

        if (expandNow || isExpanded) expandMediaPlayer() else showCompactMusicPill()
    }

    private fun updateMediaTimeUi() {
        val m = activeMedia ?: return
        val dur = m.durationMs.coerceAtLeast(1L)
        mediaProgress?.progress = ((m.positionMs * 100L) / dur).toInt().coerceIn(0, 100)
        mediaTimeText?.text = "${formatTime(m.positionMs)}  /  ${formatTime(dur)}"
        btnPlayPause?.text = if (m.isPlaying) "Jeda" else "Putar"
        compactSpectrum?.setPlaying(m.isPlaying)
        fullSpectrum?.setPlaying(m.isPlaying)
    }

    private fun showCompactMusicPill() {
        val cfg = ConfigManager.getPillSettings(this)
        isExpanded = false
        isReplyOpen = false
        mediaPanel?.visibility = View.GONE
        actionRow?.visibility = View.GONE
        replyRow?.visibility = View.GONE
        compactMediaRow?.visibility = View.VISIBLE
        compactMediaRow?.bringToFront()
        animateSize(compactMusicWidthPx(cfg), dp(cfg.idleHeightDp.coerceAtLeast(28)), dp(cfg.offsetYDp), dp(cfg.idleHeightDp / 2).toFloat(), false)
    }

    private fun expandMediaPlayer() {
        val media = activeMedia ?: return
        val cfg = ConfigManager.getPillSettings(this)
        isExpanded = true
        isMediaMode = true
        isReplyOpen = false
        collapseRunnable?.let { handler.removeCallbacks(it) }

        compactMediaRow?.visibility = View.GONE
        actionRow?.visibility = View.GONE
        replyRow?.visibility = View.GONE
        mediaPanel?.visibility = View.VISIBLE
        expandedLayout?.bringToFront()

        badgeView?.visibility = if (cfg.showAppBadge) View.VISIBLE else View.GONE
        badgeView?.text = "♫"
        metaView?.text = "${media.appName} · ${if (media.isPlaying) "Sedang diputar" else "Dijeda"}"
        titleView?.text = media.title
        bodyView?.text = media.artist
        updateMediaTimeUi()

        val targetWidth = (resources.displayMetrics.widthPixels * (cfg.maxExpandedWidthPercent.coerceIn(72, 98) / 100f)).toInt()
        animateSize(targetWidth, dp(224), expandedTopY(cfg), dp(cfg.cornerRadiusDp).toFloat(), true)
    }

    private fun expandWithNotification(
        appName: String,
        pkg: String,
        category: String,
        title: String,
        text: String,
        ongoing: Boolean,
        forceActions: Boolean = false
    ) {
        val cfg = ConfigManager.getPillSettings(this)
        val rule = ConfigManager.getEffectiveRule(this, pkg, appName)

        isExpanded = true
        isMediaMode = false
        isReplyOpen = false
        lastSourcePackage = pkg.ifEmpty { null }
        setOverlayFocusable(false)

        compactMediaRow?.visibility = View.GONE
        mediaPanel?.visibility = View.GONE
        replyRow?.visibility = View.GONE
        expandedLayout?.bringToFront()

        badgeView?.visibility = if (cfg.showAppBadge) View.VISIBLE else View.GONE
        metaView?.text = if (ongoing) "$appName · Ongoing" else appName
        titleView?.text = title.ifEmpty { appName }
        bodyView?.text = text
        badgeView?.text = when (category) {
            "chat" -> "CH"
            "alarm" -> "AL"
            "maps" -> "MP"
            "email" -> "@"
            else -> appName.take(1).uppercase()
        }

        val showReply = forceActions || rule.allowReply
        val showRead = forceActions || rule.allowMarkRead
        val showMute = forceActions || rule.allowMute

        btnReply?.visibility = if (showReply) View.VISIBLE else View.GONE
        btnMarkRead?.visibility = if (showRead) View.VISIBLE else View.GONE
        btnMute?.visibility = if (showMute) View.VISIBLE else View.GONE
        actionRow?.visibility = if (showReply || showRead || showMute) View.VISIBLE else View.GONE

        val screenWidth = resources.displayMetrics.widthPixels
        val targetWidth = (screenWidth * (cfg.maxExpandedWidthPercent.coerceIn(72, 98) / 100f)).toInt()
        val targetHeight = dp(if (showReply || showRead || showMute) 160 else 108)

        animateSize(targetWidth, targetHeight, expandedTopY(cfg), dp(cfg.cornerRadiusDp).toFloat(), true)

        collapseRunnable?.let { handler.removeCallbacks(it) }
        if (cfg.autoCollapse) {
            collapseRunnable = Runnable { collapseToIdle() }
            handler.postDelayed(collapseRunnable!!, cfg.expandDurationSec.coerceIn(2, 20) * 1000L)
        }
    }

    private fun collapseToIdle() {
        collapseRunnable?.let { handler.removeCallbacks(it) }
        isReplyOpen = false
        setOverlayFocusable(false)
        if (activeMedia != null && activeMedia?.isPlaying == true) {
            isMediaMode = true
            showCompactMusicPill()
            return
        }
        val cfg = ConfigManager.getPillSettings(this)
        isExpanded = false
        compactMediaRow?.visibility = View.GONE
        animateSize(dp(cfg.idleWidthDp), dp(cfg.idleHeightDp), dp(cfg.offsetYDp), dp(cfg.idleHeightDp / 2).toFloat(), false)
    }

    private fun animateSize(targetWidth: Int, targetHeight: Int, targetY: Int, targetRadiusPx: Float, expanding: Boolean) {
        val container = rootContainer ?: return
        currentAnimator?.cancel()
        val startW = layoutParams.width
        val startH = layoutParams.height
        val startY = layoutParams.y
        val startR = backgroundShape?.cornerRadius ?: targetRadiusPx

        expandedLayout?.animate()?.cancel()
        if (expanding) {
            expandedLayout?.visibility = View.VISIBLE
        } else {
            expandedLayout?.animate()?.alpha(0f)?.setDuration(100)?.withEndAction {
                if (!isExpanded) expandedLayout?.visibility = View.GONE
            }?.start()
        }

        currentAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = if (expanding) 380L else 260L
            interpolator = OvershootInterpolator(if (expanding) 0.75f else 0.25f)
            addUpdateListener { anim ->
                val f = anim.animatedValue as Float
                layoutParams.width = (startW + (targetWidth - startW) * f).toInt().coerceAtLeast(1)
                layoutParams.height = (startH + (targetHeight - startH) * f).toInt().coerceAtLeast(1)
                layoutParams.y = (startY + (targetY - startY) * f).toInt()
                backgroundShape?.cornerRadius = startR + (targetRadiusPx - startR) * f
                if (expanding) expandedLayout?.alpha = f.coerceIn(0f, 1f)
                try { windowManager.updateViewLayout(container, layoutParams) } catch (_: Exception) {}
            }
            start()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (activeInstance === this) activeInstance = null
        currentAnimator?.cancel()
        handler.removeCallbacks(mediaTickRunnable)
        collapseRunnable?.let { handler.removeCallbacks(it) }
        unhighlightRunnable?.let { handler.removeCallbacks(it) }
        rootContainer?.let { try { windowManager.removeView(it) } catch (_: Exception) {} }
        rootContainer = null
    }

    override fun onBind(intent: Intent?): IBinder? = null
}

package id.zulhanpedia.dotphill

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.time.Instant
import kotlin.math.roundToInt

private val BgCanvas = Color(0xFF07090D)
private val SurfaceCard = Color(0xFF0F141D)
private val SurfaceElevated = Color(0xFF151C28)
private val BorderSubtle = Color(0xFF1F2A3A)
private val AccentEmerald = Color(0xFF10B981)
private val AccentTeal = Color(0xFF2DD4BF)
private val AccentAmber = Color(0xFFF59E0B)
private val TextPrimary = Color(0xFFF8FAFC)
private val TextSecondary = Color(0xFF94A3B8)

private val DotPhillColorScheme = darkColorScheme(
    primary = AccentEmerald,
    onPrimary = Color(0xFF042F1E),
    secondary = AccentTeal,
    background = BgCanvas,
    surface = SurfaceCard,
    onBackground = TextPrimary,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = BorderSubtle
)

class MainActivity : ComponentActivity() {
    private val notifPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, true)
        window.statusBarColor = android.graphics.Color.parseColor("#07090D")
        window.navigationBarColor = android.graphics.Color.parseColor("#0B0F17")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (ConfigManager.isServiceEnabled(this) && Settings.canDrawOverlays(this)) {
            PillOverlayService.start(this)
        }

        setContent {
            MaterialTheme(colorScheme = DotPhillColorScheme) {
                Surface(modifier = Modifier.fillMaxSize(), color = BgCanvas) {
                    DotPhillApp(
                        context = this,
                        onOpenOverlaySettings = {
                            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                        },
                        onOpenListenerSettings = {
                            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                        },
                        onRequestBatteryExemption = {
                            try {
                                startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName")))
                            } catch (_: Exception) {
                                startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                            }
                        },
                        onOpenAppDetails = {
                            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
                        }
                    )
                }
            }
        }
    }
}

fun hasNotificationListenerAccess(context: Context): Boolean {
    val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
    val cn = ComponentName(context, BridgeNotificationListener::class.java)
    return flat?.contains(cn.flattenToString()) == true
}

fun isIgnoringBatteryOptimizations(context: Context): Boolean {
    val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    return pm.isIgnoringBatteryOptimizations(context.packageName)
}

@Composable
private fun DotPhillApp(
    context: Context,
    onOpenOverlaySettings: () -> Unit,
    onOpenListenerSettings: () -> Unit,
    onRequestBatteryExemption: () -> Unit,
    onOpenAppDetails: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var serviceEnabled by remember { mutableStateOf(ConfigManager.isServiceEnabled(context)) }
    var pillCfg by remember { mutableStateOf(ConfigManager.getPillSettings(context)) }
    var enabledPackages by remember { mutableStateOf(ConfigManager.getEnabledPackages(context)) }

    var overlayGranted by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    var listenerGranted by remember { mutableStateOf(hasNotificationListenerAccess(context)) }
    var batteryOk by remember { mutableStateOf(isIgnoringBatteryOptimizations(context)) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                overlayGranted = Settings.canDrawOverlays(context)
                listenerGranted = hasNotificationListenerAccess(context)
                batteryOk = isIgnoringBatteryOptimizations(context)
                enabledPackages = ConfigManager.getEnabledPackages(context)
                if (serviceEnabled && overlayGranted) PillOverlayService.start(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(
        containerColor = BgCanvas,
        bottomBar = {
            NavigationBar(containerColor = Color(0xFF0B0F17), tonalElevation = 0.dp) {
                val tabs = listOf(
                    Triple(0, "Beranda", R.drawable.ic_home),
                    Triple(1, "Ukuran", R.drawable.ic_tune),
                    Triple(2, "Aplikasi", R.drawable.ic_apps)
                )
                tabs.forEach { (idx, label, iconRes) ->
                    NavigationBarItem(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        icon = { Icon(painterResource(iconRes), contentDescription = label, modifier = Modifier.size(22.dp)) },
                        label = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.Medium) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color(0xFF042F1E),
                            selectedTextColor = AccentEmerald,
                            indicatorColor = AccentEmerald,
                            unselectedIconColor = TextSecondary,
                            unselectedTextColor = TextSecondary
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            when (selectedTab) {
                0 -> HomeTab(
                    context = context,
                    serviceEnabled = serviceEnabled,
                    overlayGranted = overlayGranted,
                    listenerGranted = listenerGranted,
                    batteryOk = batteryOk,
                    enabledCount = enabledPackages.size,
                    pillCfg = pillCfg,
                    onToggleService = { checked ->
                        serviceEnabled = checked
                        ConfigManager.setServiceEnabled(context, checked)
                        if (checked && overlayGranted) PillOverlayService.start(context)
                        else if (!checked) PillOverlayService.stop(context)
                    },
                    onOpenOverlaySettings = onOpenOverlaySettings,
                    onOpenListenerSettings = onOpenListenerSettings,
                    onRequestBatteryExemption = onRequestBatteryExemption,
                    onOpenAppDetails = onOpenAppDetails
                )
                1 -> SizeCalibrationTab(
                    context = context,
                    pillCfg = pillCfg,
                    overlayGranted = overlayGranted,
                    onChange = { updated ->
                        pillCfg = updated
                        ConfigManager.savePillSettings(context, updated)
                        PillOverlayService.applyLiveGeometryNow(context, updated, highlight = true)
                    },
                    onOpenOverlaySettings = onOpenOverlaySettings
                )
                2 -> InstalledAppsTab(
                    context = context,
                    enabledPackages = enabledPackages,
                    onTogglePackage = { pkgName, enabled ->
                        ConfigManager.setPackageEnabled(context, pkgName, enabled)
                        enabledPackages = ConfigManager.getEnabledPackages(context)
                    }
                )
            }
        }
    }
}

@Composable
private fun HomeTab(
    context: Context,
    serviceEnabled: Boolean,
    overlayGranted: Boolean,
    listenerGranted: Boolean,
    batteryOk: Boolean,
    enabledCount: Int,
    pillCfg: PillSettings,
    onToggleService: (Boolean) -> Unit,
    onOpenOverlaySettings: () -> Unit,
    onOpenListenerSettings: () -> Unit,
    onRequestBatteryExemption: () -> Unit,
    onOpenAppDetails: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp),
        contentPadding = PaddingValues(top = 18.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Dot-phill", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = TextPrimary, letterSpacing = (-0.5).sp)
                    Text("Overlay kamera · v2.1.0 · Android 12+", fontSize = 12.sp, color = TextSecondary)
                }
                val isReady = serviceEnabled && overlayGranted && listenerGranted
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .background(if (isReady) AccentEmerald.copy(alpha = 0.16f) else AccentAmber.copy(alpha = 0.16f))
                        .border(1.dp, if (isReady) AccentEmerald.copy(alpha = 0.4f) else AccentAmber.copy(alpha = 0.4f), RoundedCornerShape(99.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(if (isReady) "Siap" else "Perlu Izin", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = if (isReady) AccentEmerald else AccentAmber)
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = BorderStroke(1.dp, BorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Brush.verticalGradient(listOf(Color(0xFF141B27), Color(0xFF0A0E15)))),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(pillCfg.idleWidthDp.coerceIn(20, 220).dp)
                                .height(pillCfg.idleHeightDp.coerceIn(14, 48).dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(Color.Black)
                                .border(1.dp, Color(0xFF334155), RoundedCornerShape(99.dp))
                        ) {
                            Box(modifier = Modifier.size(8.dp).align(Alignment.Center).clip(CircleShape).background(Color(0xFF0C2233)))
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Layanan Pill Kamera", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                            Text("${pillCfg.idleWidthDp}×${pillCfg.idleHeightDp} dp · Y=${pillCfg.offsetYDp} · $enabledCount aplikasi aktif", fontSize = 12.sp, color = TextSecondary)
                        }
                        Switch(
                            checked = serviceEnabled,
                            onCheckedChange = onToggleService,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color(0xFF042F1E),
                                checkedTrackColor = AccentEmerald,
                                uncheckedThumbColor = TextSecondary,
                                uncheckedTrackColor = Color(0xFF1E293B)
                            )
                        )
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        if (!overlayGranted) {
                            Toast.makeText(context, "Beri izin Overlay dulu!", Toast.LENGTH_SHORT).show()
                            onOpenOverlaySettings()
                        } else {
                            PillOverlayService.showNotification(
                                context,
                                RelayPayload("WhatsApp", "com.whatsapp", "chat", "Uji Notifikasi Masuk", "Tekan Balas untuk mencoba kolom balasan yang lega.", false, Instant.now().toString(), "Sekarang"),
                                forceActions = true
                            )
                            PillOverlayService.postSystemTestNotification(context)
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentEmerald, contentColor = Color(0xFF042F1E)),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(painterResource(R.drawable.ic_bell), contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Uji Notif", fontWeight = FontWeight.SemiBold)
                }

                OutlinedButton(
                    onClick = {
                        if (!overlayGranted) {
                            Toast.makeText(context, "Beri izin Overlay dulu!", Toast.LENGTH_SHORT).show()
                            onOpenOverlaySettings()
                        } else {
                            PillOverlayService.updateMedia(
                                context,
                                MediaStatePayload("Spotify", "com.spotify.music", "Senja di Pelabuhan", "Efek Rumah Kaca", 102_000L, 255_000L, true),
                                expandNow = false
                            )
                            Toast.makeText(context, "Spektrum aktif — ketuk pill di atas!", Toast.LENGTH_SHORT).show()
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, BorderSubtle),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = SurfaceCard, contentColor = TextPrimary),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(painterResource(R.drawable.ic_music), contentDescription = null, modifier = Modifier.size(18.dp), tint = AccentTeal)
                    Spacer(Modifier.width(6.dp))
                    Text("Uji Musik", fontWeight = FontWeight.SemiBold)
                }
            }
        }

        item {
            Text("Status Izin Android 12+", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary, modifier = Modifier.padding(top = 6.dp))
        }

        item {
            PermissionRow(R.drawable.ic_layers, "Tampil di Atas Aplikasi Lain", if (overlayGranted) "Aktif — pill menutupi kamera tengah" else "Wajib agar pill muncul & Uji Notif berjalan", overlayGranted, onOpenOverlaySettings)
        }
        item {
            PermissionRow(R.drawable.ic_bell, "Akses Notifikasi Sistem", if (listenerGranted) "Aktif — siap menangkap pesan & musik" else "Ketuk untuk mengaktifkan Notification Listener", listenerGranted, onOpenListenerSettings)
        }
        item {
            PermissionRow(R.drawable.ic_battery, "Bebas Optimasi Baterai", if (batteryOk) "Tidak dibatasi — stabil di latar belakang" else "Disarankan agar pill tidak dimatikan OS", batteryOk, onRequestBatteryExemption)
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF111927)),
                border = BorderStroke(1.dp, BorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(14.dp).clickable { onOpenAppDetails() }, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Tips Pengguna Xiaomi / HyperOS", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = AccentTeal)
                        Spacer(Modifier.height(2.dp))
                        Text("Jika izin dibatasi atau pill tertutup, aktifkan 'Izinkan pengaturan terbatas' & 'Jendela pop-up latar belakang'.", fontSize = 11.sp, color = TextSecondary, lineHeight = 15.sp)
                    }
                    Spacer(Modifier.width(8.dp))
                    Icon(painterResource(R.drawable.ic_open), contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun PermissionRow(iconRes: Int, title: String, subtitle: String, granted: Boolean, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
        border = BorderStroke(1.dp, if (granted) AccentEmerald.copy(alpha = 0.25f) else BorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(if (granted) AccentEmerald.copy(alpha = 0.14f) else SurfaceElevated),
                contentAlignment = Alignment.Center
            ) {
                Icon(painterResource(iconRes), contentDescription = null, tint = if (granted) AccentEmerald else TextSecondary, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                Text(subtitle, fontSize = 11.5.sp, color = TextSecondary, maxLines = 2)
            }
            Spacer(Modifier.width(8.dp))
            Icon(painterResource(if (granted) R.drawable.ic_check else R.drawable.ic_chevron), contentDescription = null, tint = if (granted) AccentEmerald else AccentAmber, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
private fun SizeCalibrationTab(
    context: Context,
    pillCfg: PillSettings,
    overlayGranted: Boolean,
    onChange: (PillSettings) -> Unit,
    onOpenOverlaySettings: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp),
        contentPadding = PaddingValues(top = 18.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Ukuran & Posisi Real-Time", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Text("Lebar bisa diperkecil hingga 20 dp (titik kamera). Perubahan tampil saat itu juga.", fontSize = 12.sp, color = TextSecondary)
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val presets = listOf(
                    "Titik" to pillCfg.copy(idleWidthDp = 36, idleHeightDp = 24, offsetXDp = 0),
                    "Ringkas" to pillCfg.copy(idleWidthDp = 76, idleHeightDp = 26, offsetXDp = 0),
                    "Lebar" to pillCfg.copy(idleWidthDp = 136, idleHeightDp = 30, offsetXDp = 0)
                )
                presets.forEach { (label, presetCfg) ->
                    OutlinedButton(
                        onClick = { onChange(presetCfg) },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BorderSubtle),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = SurfaceCard, contentColor = TextPrimary),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) { Text(label, fontSize = 12.sp, fontWeight = FontWeight.Medium) }
                }
            }
        }

        item {
            Button(
                onClick = { if (!overlayGranted) onOpenOverlaySettings() else PillOverlayService.toggleExpandPreview(context) },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AccentEmerald, contentColor = Color(0xFF042F1E)),
                modifier = Modifier.fillMaxWidth().height(46.dp)
            ) { Text("Kembangkan / Kecilkan Pratinjau Pill", fontWeight = FontWeight.SemiBold) }
        }

        item {
            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = SurfaceCard), border = BorderStroke(1.dp, BorderSubtle), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    LiveSlider("Lebar Idle", "${pillCfg.idleWidthDp} dp", pillCfg.idleWidthDp.toFloat(), 20f..240f) { onChange(pillCfg.copy(idleWidthDp = it.roundToInt())) }
                    LiveSlider("Tinggi Idle", "${pillCfg.idleHeightDp} dp", pillCfg.idleHeightDp.toFloat(), 14f..56f) { onChange(pillCfg.copy(idleHeightDp = it.roundToInt())) }
                    LiveSlider("Posisi Vertikal (Y)", "${pillCfg.offsetYDp} dp", pillCfg.offsetYDp.toFloat(), 0f..64f) { onChange(pillCfg.copy(offsetYDp = it.roundToInt())) }
                    LiveSlider("Geser Horizontal (X)", "${pillCfg.offsetXDp} dp", pillCfg.offsetXDp.toFloat(), -80f..80f) { onChange(pillCfg.copy(offsetXDp = it.roundToInt())) }
                    LiveSlider("Lebar Mengembang", "${pillCfg.maxExpandedWidthPercent}% layar", pillCfg.maxExpandedWidthPercent.toFloat(), 65f..98f) { onChange(pillCfg.copy(maxExpandedWidthPercent = it.roundToInt())) }
                    LiveSlider("Radius Sudut", "${pillCfg.cornerRadiusDp} dp", pillCfg.cornerRadiusDp.toFloat(), 8f..36f) { onChange(pillCfg.copy(cornerRadiusDp = it.roundToInt())) }
                    LiveSlider("Durasi Tampil", "${pillCfg.expandDurationSec} dtk", pillCfg.expandDurationSec.toFloat(), 2f..15f) { onChange(pillCfg.copy(expandDurationSec = it.roundToInt())) }
                }
            }
        }

        item {
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = SurfaceCard), border = BorderStroke(1.dp, BorderSubtle), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    ToggleRow("Garis tepi tipis OLED", pillCfg.borderGlow) { onChange(pillCfg.copy(borderGlow = it)) }
                    ToggleRow("Tampilkan ikon kategori", pillCfg.showAppBadge) { onChange(pillCfg.copy(showAppBadge = it)) }
                    ToggleRow("Kecilkan otomatis", pillCfg.autoCollapse) { onChange(pillCfg.copy(autoCollapse = it)) }
                }
            }
        }
    }
}

@Composable
private fun LiveSlider(label: String, valueText: String, value: Float, range: ClosedFloatingPointRange<Float>, onValueChange: (Float) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
            Text(valueText, fontSize = 12.sp, fontFamily = FontFamily.Monospace, color = AccentTeal)
        }
        Slider(value = value, onValueChange = onValueChange, valueRange = range, colors = SliderDefaults.colors(thumbColor = AccentEmerald, activeTrackColor = AccentEmerald, inactiveTrackColor = Color(0xFF1E293B)))
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 13.5.sp, color = TextPrimary)
        Switch(checked = checked, onCheckedChange = onCheckedChange, colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF042F1E), checkedTrackColor = AccentEmerald, uncheckedThumbColor = TextSecondary, uncheckedTrackColor = Color(0xFF1E293B)))
    }
}

@Composable
private fun InstalledAppsTab(context: Context, enabledPackages: Set<String>, onTogglePackage: (String, Boolean) -> Unit) {
    var apps by remember { mutableStateOf<List<InstalledAppInfo>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var search by remember { mutableStateOf("") }
    var filterMode by remember { mutableIntStateOf(0) }
    var expandedPkg by remember { mutableStateOf<String?>(null) }
    var actionVersion by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        loading = true
        apps = InstalledAppsRepository.loadLaunchableApps(context)
        loading = false
    }

    val filtered = remember(apps, search, filterMode, enabledPackages) {
        val q = search.trim().lowercase()
        apps.filter { app ->
            val enabled = enabledPackages.contains(app.packageName)
            val matchFilter = when (filterMode) { 1 -> enabled; 2 -> !enabled; else -> true }
            matchFilter && (q.isEmpty() || app.name.lowercase().contains(q) || app.packageName.lowercase().contains(q))
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(16.dp))
        Text("Aplikasi Terpasang", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
        Text("${enabledPackages.size} aktif dari ${apps.size} aplikasi di HP ini", fontSize = 12.sp, color = TextSecondary)
        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = { Text("Cari nama atau package...", color = TextSecondary, fontSize = 13.sp) },
            leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp)) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = SurfaceCard, unfocusedContainerColor = SurfaceCard, focusedBorderColor = AccentEmerald, unfocusedBorderColor = BorderSubtle, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Semua", "Aktif", "Nonaktif").forEachIndexed { idx, label ->
                FilterChip(
                    selected = filterMode == idx,
                    onClick = { filterMode = idx },
                    label = { Text(label, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = AccentEmerald.copy(alpha = 0.2f), selectedLabelColor = AccentEmerald, containerColor = SurfaceCard, labelColor = TextSecondary),
                    border = FilterChipDefaults.filterChipBorder(enabled = true, selected = filterMode == idx, borderColor = BorderSubtle, selectedBorderColor = AccentEmerald.copy(alpha = 0.5f))
                )
            }
        }
        Spacer(Modifier.height(8.dp))

        if (loading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = AccentEmerald)
                    Spacer(Modifier.height(12.dp))
                    Text("Membaca aplikasi terpasang...", fontSize = 13.sp, color = TextSecondary)
                }
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filtered, key = { it.packageName }) { app ->
                    val isEnabled = enabledPackages.contains(app.packageName)
                    val isExpanded = expandedPkg == app.packageName
                    val isMuted = remember(actionVersion, app.packageName) { ConfigManager.isPackageMuted(context, app.packageName) }

                    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = SurfaceCard), border = BorderStroke(1.dp, if (isEnabled) AccentEmerald.copy(alpha = 0.35f) else BorderSubtle), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable { expandedPkg = if (isExpanded) null else app.packageName }.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (app.icon != null) {
                                    Image(bitmap = app.icon.asImageBitmap(), contentDescription = app.name, modifier = Modifier.size(40.dp).clip(RoundedCornerShape(11.dp)))
                                } else {
                                    Box(modifier = Modifier.size(40.dp).clip(RoundedCornerShape(11.dp)).background(SurfaceElevated), contentAlignment = Alignment.Center) {
                                        Text(app.name.take(1).uppercase(), fontWeight = FontWeight.Bold, color = AccentTeal)
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(app.name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                                        if (isMuted) { Spacer(Modifier.width(6.dp)); Text("Senyap", fontSize = 10.sp, color = AccentAmber, fontWeight = FontWeight.SemiBold) }
                                    }
                                    Text(app.packageName, fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Spacer(Modifier.width(8.dp))
                                Switch(checked = isEnabled, onCheckedChange = { onTogglePackage(app.packageName, it) }, colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF042F1E), checkedTrackColor = AccentEmerald, uncheckedThumbColor = TextSecondary, uncheckedTrackColor = Color(0xFF1E293B)))
                            }

                            AnimatedVisibility(visible = isExpanded) {
                                Column(modifier = Modifier.fillMaxWidth().background(Color(0xFF0B0F17)).padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Pengaturan Aksi Cepat pada Pill:", fontSize = 11.sp, color = TextSecondary, fontWeight = FontWeight.Medium)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        val rep = remember(actionVersion) { ConfigManager.isReplyEnabled(context, app.packageName) }
                                        val rd = remember(actionVersion) { ConfigManager.isMarkReadEnabled(context, app.packageName) }
                                        val mt = remember(actionVersion) { ConfigManager.isMuteActionEnabled(context, app.packageName) }
                                        val og = remember(actionVersion) { ConfigManager.isOngoingAllowed(context, app.packageName) }
                                        FilterChip(selected = rep, onClick = { ConfigManager.setReplyEnabled(context, app.packageName, !rep); actionVersion++ }, label = { Text("Balas", fontSize = 11.sp) })
                                        FilterChip(selected = rd, onClick = { ConfigManager.setMarkReadEnabled(context, app.packageName, !rd); actionVersion++ }, label = { Text("Dibaca", fontSize = 11.sp) })
                                        FilterChip(selected = mt, onClick = { ConfigManager.setMuteActionEnabled(context, app.packageName, !mt); actionVersion++ }, label = { Text("Mute", fontSize = 11.sp) })
                                        FilterChip(selected = og, onClick = { ConfigManager.setOngoingAllowed(context, app.packageName, !og); actionVersion++ }, label = { Text("Ongoing", fontSize = 11.sp) })
                                    }
                                    if (isMuted) {
                                        TextButton(onClick = { ConfigManager.unmutePackage(context, app.packageName); actionVersion++ }) {
                                            Icon(painterResource(R.drawable.ic_volume), contentDescription = null, modifier = Modifier.size(16.dp), tint = AccentEmerald)
                                            Spacer(Modifier.width(6.dp))
                                            Text("Bunyikan Kembali", color = AccentEmerald, fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

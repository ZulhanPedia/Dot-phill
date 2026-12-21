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

// Palet Light Mode minimalis bergaya Swiss Hardware (tanpa AI slop)
private val BgCanvas = Color(0xFFF7F8FA)
private val SurfaceCard = Color(0xFFFFFFFF)
private val SurfaceMuted = Color(0xFFF1F3F5)
private val SurfaceTrack = Color(0xFFECEFF3)
private val BorderSubtle = Color(0xFFE5E7EB)
private val BorderStrong = Color(0xFFD1D5DB)
private val DividerHairline = Color(0xFFEEF0F3)
private val InkPrimary = Color(0xFF111318)
private val InkSecondary = Color(0xFF64748B)
private val InkTertiary = Color(0xFF94A3B8)
private val AccentTeal = Color(0xFF0F766E)
private val AccentAmber = Color(0xFFB45309)

private val DotPhillLightScheme = lightColorScheme(
    primary = InkPrimary,
    onPrimary = Color.White,
    secondary = AccentTeal,
    onSecondary = Color.White,
    background = BgCanvas,
    surface = SurfaceCard,
    onBackground = InkPrimary,
    onSurface = InkPrimary,
    surfaceVariant = SurfaceMuted,
    onSurfaceVariant = InkSecondary,
    outline = BorderSubtle
)

class MainActivity : ComponentActivity() {
    private val notifPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, true)
        window.statusBarColor = android.graphics.Color.parseColor("#F7F8FA")
        window.navigationBarColor = android.graphics.Color.parseColor("#FFFFFF")
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = true
            isAppearanceLightNavigationBars = true
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (ConfigManager.isServiceEnabled(this) && Settings.canDrawOverlays(this)) {
            PillOverlayService.start(this)
        }

        setContent {
            MaterialTheme(colorScheme = DotPhillLightScheme) {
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
            Column(modifier = Modifier.fillMaxWidth().background(SurfaceCard)) {
                HorizontalDivider(thickness = 1.dp, color = BorderSubtle)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val tabs = listOf(
                        Triple(0, "Beranda", R.drawable.ic_home),
                        Triple(1, "Ukuran", R.drawable.ic_tune),
                        Triple(2, "Aplikasi", R.drawable.ic_apps)
                    )
                    tabs.forEach { (idx, label, iconRes) ->
                        val active = selectedTab == idx
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedTab = idx },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                painterResource(iconRes),
                                contentDescription = label,
                                tint = if (active) InkPrimary else InkTertiary,
                                modifier = Modifier.size(21.dp)
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                label,
                                fontSize = 11.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (active) InkPrimary else InkTertiary
                            )
                        }
                    }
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
private fun CleanSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = InkPrimary,
            checkedBorderColor = InkPrimary,
            uncheckedThumbColor = Color.White,
            uncheckedTrackColor = Color(0xFFD1D5DB),
            uncheckedBorderColor = Color(0xFFD1D5DB)
        )
    )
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
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 24.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Header bersih: tanpa badge "Siap", tanpa label "Android 12+" atau versi teknis
        item {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    "Dot-phill",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = InkPrimary,
                    letterSpacing = (-0.7).sp
                )
                Text(
                    "Notifikasi dan musik di kamera depan",
                    fontSize = 13.5.sp,
                    color = InkSecondary
                )
            }
        }

        // Kartu utama tunggal: pratinjau fisik pill + sakelar layanan
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = BorderStroke(1.dp, BorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(74.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(SurfaceMuted)
                            .padding(horizontal = 18.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "09:41",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = InkTertiary
                            )
                            Text(
                                "100%",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = InkTertiary
                            )
                        }
                        Box(
                            modifier = Modifier
                                .width(pillCfg.idleWidthDp.coerceIn(20, 220).dp)
                                .height(pillCfg.idleHeightDp.coerceIn(14, 48).dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(InkPrimary)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .align(Alignment.Center)
                                    .clip(CircleShape)
                                    .background(Color(0xFF263140))
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                "Pill kamera",
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = InkPrimary
                            )
                            Text(
                                "${pillCfg.idleWidthDp} × ${pillCfg.idleHeightDp} dp · $enabledCount aplikasi aktif",
                                fontSize = 12.5.sp,
                                color = InkSecondary
                            )
                        }
                        CleanSwitch(checked = serviceEnabled, onCheckedChange = onToggleService)
                    }
                }
            }
        }

        // Dua tombol uji cepat: satu aksi utama solid + satu aksi sekunder outline
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        if (!overlayGranted) {
                            Toast.makeText(context, "Aktifkan izin tampil di atas aplikasi dulu", Toast.LENGTH_SHORT).show()
                            onOpenOverlaySettings()
                        } else {
                            PillOverlayService.showNotification(
                                context,
                                RelayPayload("WhatsApp", "com.whatsapp", "chat", "Uji Pesan Masuk", "Ketuk Balas untuk mencoba kolom ketik.", false, Instant.now().toString(), "Sekarang"),
                                forceActions = true
                            )
                            PillOverlayService.postSystemTestNotification(context)
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = InkPrimary, contentColor = Color.White),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(painterResource(R.drawable.ic_bell), contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(7.dp))
                    Text("Uji Notif", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }

                OutlinedButton(
                    onClick = {
                        if (!overlayGranted) {
                            Toast.makeText(context, "Aktifkan izin tampil di atas aplikasi dulu", Toast.LENGTH_SHORT).show()
                            onOpenOverlaySettings()
                        } else {
                            PillOverlayService.updateMedia(
                                context,
                                MediaStatePayload("Spotify", "com.spotify.music", "Senja di Pelabuhan", "Efek Rumah Kaca", 102_000L, 255_000L, true),
                                expandNow = false
                            )
                            Toast.makeText(context, "Ketuk pill musik di atas untuk membuka pemutar", Toast.LENGTH_SHORT).show()
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, BorderStrong),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = SurfaceCard, contentColor = InkPrimary),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(painterResource(R.drawable.ic_music), contentDescription = null, modifier = Modifier.size(17.dp), tint = InkPrimary)
                    Spacer(Modifier.width(7.dp))
                    Text("Uji Musik", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Daftar izin terpadu dalam satu permukaan bersih dengan garis tipis
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Izin",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = InkSecondary,
                    modifier = Modifier.padding(start = 2.dp, top = 4.dp)
                )
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                    border = BorderStroke(1.dp, BorderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        PermissionListRow(
                            iconRes = R.drawable.ic_layers,
                            title = "Tampil di atas aplikasi",
                            subtitle = "Menampilkan pill di sekitar kamera",
                            granted = overlayGranted,
                            onClick = onOpenOverlaySettings
                        )
                        HorizontalDivider(thickness = 1.dp, color = DividerHairline, modifier = Modifier.padding(start = 52.dp))
                        PermissionListRow(
                            iconRes = R.drawable.ic_bell,
                            title = "Akses notifikasi",
                            subtitle = "Membaca pesan masuk dan musik",
                            granted = listenerGranted,
                            onClick = onOpenListenerSettings
                        )
                        HorizontalDivider(thickness = 1.dp, color = DividerHairline, modifier = Modifier.padding(start = 52.dp))
                        PermissionListRow(
                            iconRes = R.drawable.ic_battery,
                            title = "Baterai tidak dibatasi",
                            subtitle = "Menjaga layanan tetap aktif",
                            granted = batteryOk,
                            onClick = onRequestBatteryExemption
                        )
                    }
                }
            }
        }

        // Tautan pengaturan Xiaomi/HyperOS yang tenang tanpa kotak mencolok
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onOpenAppDetails() }
                    .padding(horizontal = 4.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "Info aplikasi & latar belakang",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = InkPrimary
                    )
                    Text(
                        "Buka jika izin dibatasi atau jendela pop-up tertahan",
                        fontSize = 12.sp,
                        color = InkSecondary
                    )
                }
                Spacer(Modifier.width(12.dp))
                Icon(
                    painterResource(R.drawable.ic_open),
                    contentDescription = null,
                    tint = InkTertiary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun PermissionListRow(
    iconRes: Int,
    title: String,
    subtitle: String,
    granted: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painterResource(iconRes),
            contentDescription = null,
            tint = if (granted) InkPrimary else InkTertiary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = InkPrimary)
            Text(subtitle, fontSize = 12.sp, color = InkSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(10.dp))
        if (granted) {
            Text("Aktif", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = AccentTeal)
        } else {
            Icon(
                painterResource(R.drawable.ic_chevron),
                contentDescription = null,
                tint = AccentAmber,
                modifier = Modifier.size(20.dp)
            )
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
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 24.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("Ukuran & Posisi", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = InkPrimary, letterSpacing = (-0.6).sp)
                Text("Perubahan tampil langsung di layar atas", fontSize = 13.5.sp, color = InkSecondary)
            }
        }

        // Kontrol tersegmentasi minimalis untuk preset lebar pill
        item {
            val presets = listOf(
                Triple("Titik", 36, pillCfg.copy(idleWidthDp = 36, idleHeightDp = 24, offsetXDp = 0)),
                Triple("Ringkas", 76, pillCfg.copy(idleWidthDp = 76, idleHeightDp = 26, offsetXDp = 0)),
                Triple("Lebar", 136, pillCfg.copy(idleWidthDp = 136, idleHeightDp = 30, offsetXDp = 0))
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(SurfaceTrack)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                presets.forEach { (label, w, presetCfg) ->
                    val selected = pillCfg.idleWidthDp == w
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (selected) SurfaceCard else Color.Transparent)
                            .clickable { onChange(presetCfg) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            label,
                            fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (selected) InkPrimary else InkSecondary
                        )
                    }
                }
            }
        }

        item {
            Button(
                onClick = { if (!overlayGranted) onOpenOverlaySettings() else PillOverlayService.toggleExpandPreview(context) },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = InkPrimary, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth().height(46.dp)
            ) {
                Text("Kembangkan atau kecilkan pratinjau", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = BorderStroke(1.dp, BorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    LiveSlider("Lebar", "${pillCfg.idleWidthDp} dp", pillCfg.idleWidthDp.toFloat(), 20f..240f) { onChange(pillCfg.copy(idleWidthDp = it.roundToInt())) }
                    LiveSlider("Tinggi", "${pillCfg.idleHeightDp} dp", pillCfg.idleHeightDp.toFloat(), 14f..56f) { onChange(pillCfg.copy(idleHeightDp = it.roundToInt())) }
                    LiveSlider("Posisi vertikal (Y)", "${pillCfg.offsetYDp} dp", pillCfg.offsetYDp.toFloat(), 0f..64f) { onChange(pillCfg.copy(offsetYDp = it.roundToInt())) }
                    LiveSlider("Geser horizontal (X)", "${pillCfg.offsetXDp} dp", pillCfg.offsetXDp.toFloat(), -80f..80f) { onChange(pillCfg.copy(offsetXDp = it.roundToInt())) }
                    LiveSlider("Lebar saat mengembang", "${pillCfg.maxExpandedWidthPercent}%", pillCfg.maxExpandedWidthPercent.toFloat(), 65f..98f) { onChange(pillCfg.copy(maxExpandedWidthPercent = it.roundToInt())) }
                    LiveSlider("Radius sudut", "${pillCfg.cornerRadiusDp} dp", pillCfg.cornerRadiusDp.toFloat(), 8f..36f) { onChange(pillCfg.copy(cornerRadiusDp = it.roundToInt())) }
                    LiveSlider("Durasi tampil", "${pillCfg.expandDurationSec} dtk", pillCfg.expandDurationSec.toFloat(), 2f..15f) { onChange(pillCfg.copy(expandDurationSec = it.roundToInt())) }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                border = BorderStroke(1.dp, BorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    ToggleRow("Garis tepi tipis", pillCfg.borderGlow) { onChange(pillCfg.copy(borderGlow = it)) }
                    HorizontalDivider(thickness = 1.dp, color = DividerHairline, modifier = Modifier.padding(horizontal = 16.dp))
                    ToggleRow("Ikon kategori", pillCfg.showAppBadge) { onChange(pillCfg.copy(showAppBadge = it)) }
                    HorizontalDivider(thickness = 1.dp, color = DividerHairline, modifier = Modifier.padding(horizontal = 16.dp))
                    ToggleRow("Kecilkan otomatis", pillCfg.autoCollapse) { onChange(pillCfg.copy(autoCollapse = it)) }
                }
            }
        }
    }
}

@Composable
private fun LiveSlider(label: String, valueText: String, value: Float, range: ClosedFloatingPointRange<Float>, onValueChange: (Float) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(label, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, color = InkPrimary)
            Text(valueText, fontSize = 12.sp, fontFamily = FontFamily.Monospace, color = InkSecondary)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = InkPrimary,
                activeTrackColor = InkPrimary,
                inactiveTrackColor = BorderSubtle
            )
        )
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = InkPrimary)
        CleanSwitch(checked = checked, onCheckedChange = onCheckedChange)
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

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(24.dp))
        Text("Aplikasi", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = InkPrimary, letterSpacing = (-0.6).sp)
        Text("${enabledPackages.size} aktif dari ${apps.size} terpasang", fontSize = 13.sp, color = InkSecondary)
        Spacer(Modifier.height(14.dp))

        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = { Text("Cari aplikasi...", color = InkTertiary, fontSize = 13.5.sp) },
            leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null, tint = InkTertiary, modifier = Modifier.size(18.dp)) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = SurfaceCard,
                unfocusedContainerColor = SurfaceCard,
                focusedBorderColor = InkPrimary,
                unfocusedBorderColor = BorderSubtle,
                focusedTextColor = InkPrimary,
                unfocusedTextColor = InkPrimary,
                cursorColor = InkPrimary
            ),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(SurfaceTrack)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf("Semua", "Aktif", "Nonaktif").forEachIndexed { idx, label ->
                val selected = filterMode == idx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (selected) SurfaceCard else Color.Transparent)
                        .clickable { filterMode = idx },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        label,
                        fontSize = 12.5.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (selected) InkPrimary else InkSecondary
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        if (loading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = InkPrimary, strokeWidth = 2.dp)
                    Spacer(Modifier.height(12.dp))
                    Text("Memuat daftar aplikasi...", fontSize = 13.sp, color = InkSecondary)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { it.packageName }) { app ->
                    val isEnabled = enabledPackages.contains(app.packageName)
                    val isExpanded = expandedPkg == app.packageName
                    val isMuted = remember(actionVersion, app.packageName) { ConfigManager.isPackageMuted(context, app.packageName) }

                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                        border = BorderStroke(1.dp, if (isEnabled) BorderStrong else BorderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { expandedPkg = if (isExpanded) null else app.packageName }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (app.icon != null) {
                                    Image(
                                        bitmap = app.icon.asImageBitmap(),
                                        contentDescription = app.name,
                                        modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp))
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).background(SurfaceMuted),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(app.name.take(1).uppercase(), fontWeight = FontWeight.SemiBold, color = InkPrimary)
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            app.name,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = InkPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (isMuted) {
                                            Spacer(Modifier.width(6.dp))
                                            Text("· Senyap", fontSize = 11.sp, color = AccentAmber, fontWeight = FontWeight.Medium)
                                        }
                                    }
                                    Text(
                                        app.packageName,
                                        fontSize = 11.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = InkTertiary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                CleanSwitch(checked = isEnabled, onCheckedChange = { onTogglePackage(app.packageName, it) })
                            }

                            AnimatedVisibility(visible = isExpanded) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(BgCanvas)
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text("Aksi cepat pada pill", fontSize = 11.5.sp, color = InkSecondary, fontWeight = FontWeight.Medium)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                        val rep = remember(actionVersion) { ConfigManager.isReplyEnabled(context, app.packageName) }
                                        val rd = remember(actionVersion) { ConfigManager.isMarkReadEnabled(context, app.packageName) }
                                        val mt = remember(actionVersion) { ConfigManager.isMuteActionEnabled(context, app.packageName) }
                                        val og = remember(actionVersion) { ConfigManager.isOngoingAllowed(context, app.packageName) }
                                        ActionToggleButton("Balas", rep) { ConfigManager.setReplyEnabled(context, app.packageName, !rep); actionVersion++ }
                                        ActionToggleButton("Dibaca", rd) { ConfigManager.setMarkReadEnabled(context, app.packageName, !rd); actionVersion++ }
                                        ActionToggleButton("Mute", mt) { ConfigManager.setMuteActionEnabled(context, app.packageName, !mt); actionVersion++ }
                                        ActionToggleButton("Ongoing", og) { ConfigManager.setOngoingAllowed(context, app.packageName, !og); actionVersion++ }
                                    }
                                    if (isMuted) {
                                        TextButton(
                                            onClick = { ConfigManager.unmutePackage(context, app.packageName); actionVersion++ },
                                            contentPadding = PaddingValues(0.dp)
                                        ) {
                                            Icon(painterResource(R.drawable.ic_volume), contentDescription = null, modifier = Modifier.size(16.dp), tint = AccentTeal)
                                            Spacer(Modifier.width(6.dp))
                                            Text("Bunyikan kembali", color = AccentTeal, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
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

@Composable
private fun RowScope.ActionToggleButton(label: String, active: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .weight(1f)
            .height(34.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (active) InkPrimary else SurfaceCard)
            .border(1.dp, if (active) InkPrimary else BorderSubtle, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            color = if (active) Color.White else InkSecondary
        )
    }
}

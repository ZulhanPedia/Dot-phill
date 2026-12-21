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
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.Instant

class MainActivity : ComponentActivity() {
    private val notifPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (ConfigManager.isServiceEnabled(this) && Settings.canDrawOverlays(this)) {
            PillOverlayService.start(this)
        }

        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    DotPhillDashboard(
                        context = this,
                        onOpenOverlaySettings = {
                            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                        },
                        onOpenListenerSettings = {
                            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                        },
                        onRequestBatteryExemption = {
                            startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName")))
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
fun DotPhillDashboard(
    context: Context,
    onOpenOverlaySettings: () -> Unit,
    onOpenListenerSettings: () -> Unit,
    onRequestBatteryExemption: () -> Unit
) {
    var serviceEnabled by remember { mutableStateOf(ConfigManager.isServiceEnabled(context)) }
    var pillCfg by remember { mutableStateOf(ConfigManager.getPillSettings(context)) }
    val overlayGranted = Settings.canDrawOverlays(context)
    val listenerGranted = hasNotificationListenerAccess(context)
    val batteryOk = isIgnoringBatteryOptimizations(context)

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Dot-phill", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("Overlay kamera · Balas / Dibaca / Senyapkan · Spektrum musik", style = MaterialTheme.typography.bodySmall)
        }
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Layanan Pill Kamera", fontWeight = FontWeight.SemiBold)
                        Text(if (serviceEnabled) "Aktif" else "Dijeda", style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(
                        checked = serviceEnabled,
                        onCheckedChange = {
                            serviceEnabled = it
                            ConfigManager.setServiceEnabled(context, it)
                            if (it && overlayGranted) PillOverlayService.start(context)
                            else PillOverlayService.stop(context)
                        }
                    )
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onOpenOverlaySettings, modifier = Modifier.fillMaxWidth()) {
                    Text(if (overlayGranted) "Izin Overlay Aktif" else "1. Izinkan Tampil di Atas Aplikasi")
                }
                Button(onClick = onOpenListenerSettings, modifier = Modifier.fillMaxWidth()) {
                    Text(if (listenerGranted) "Akses Notifikasi Aktif" else "2. Beri Akses Notifikasi")
                }
                OutlinedButton(onClick = onRequestBatteryExemption, modifier = Modifier.fillMaxWidth()) {
                    Text(if (batteryOk) "Baterai Tidak Dibatasi" else "3. Bebaskan Optimasi Baterai")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        modifier = Modifier.weight(1f),
                        onClick = {
                            if (overlayGranted) {
                                PillOverlayService.showNotification(
                                    context,
                                    RelayPayload("WhatsApp", "com.whatsapp", "chat", "Uji Balas Cepat", "Pesan contoh untuk menu Balas, Dibaca, dan Senyapkan.", false, Instant.now().toString(), "Sekarang")
                                )
                            } else onOpenOverlaySettings()
                        }
                    ) { Text("Uji Notif") }
                    FilledTonalButton(
                        modifier = Modifier.weight(1f),
                        onClick = {
                            if (overlayGranted) {
                                PillOverlayService.updateMedia(
                                    context,
                                    MediaStatePayload("Spotify", "com.spotify.music", "Senja di Pelabuhan", "Efek Rumah Kaca", 102_000L, 255_000L, true)
                                )
                            } else onOpenOverlaySettings()
                        }
                    ) { Text("Uji Musik") }
                }
            }
        }
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Kalibrasi Posisi Kamera", fontWeight = FontWeight.SemiBold)
                    Text("Lebar Idle: ${pillCfg.idleWidthDp} dp", style = MaterialTheme.typography.bodySmall)
                    Slider(value = pillCfg.idleWidthDp.toFloat(), onValueChange = {
                        pillCfg = pillCfg.copy(idleWidthDp = it.toInt())
                        ConfigManager.savePillSettings(context, pillCfg)
                        if (overlayGranted) PillOverlayService.refreshLayout(context)
                    }, valueRange = 40f..180f)
                    Text("Posisi Y: ${pillCfg.offsetYDp} dp", style = MaterialTheme.typography.bodySmall)
                    Slider(value = pillCfg.offsetYDp.toFloat(), onValueChange = {
                        pillCfg = pillCfg.copy(offsetYDp = it.toInt())
                        ConfigManager.savePillSettings(context, pillCfg)
                        if (overlayGranted) PillOverlayService.refreshLayout(context)
                    }, valueRange = 0f..36f)
                }
            }
        }
        items(ConfigManager.defaultRules) { rule ->
            val muted = ConfigManager.isPackageMuted(context, rule.packageName)
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${rule.name} · ${if (rule.enabled) "Aktif" else "Nonaktif"}", fontWeight = FontWeight.Medium)
                        Text("${rule.packageName} · ${if (rule.allowReply) "Balas " else ""}${if (rule.allowMarkRead) "Dibaca " else ""}${if (rule.allowMute) "Senyapkan" else ""}", style = MaterialTheme.typography.bodySmall)
                    }
                    if (muted) {
                        TextButton(onClick = { ConfigManager.unmutePackage(context, rule.packageName) }) { Text("Bunyikan") }
                    }
                }
            }
        }
    }
}

package id.zulhanpedia.dotphill

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object InstalledAppsRepository {
    private var cachedApps: List<InstalledAppInfo>? = null

    fun inferCategory(packageName: String, appName: String): String {
        val p = packageName.lowercase()
        val n = appName.lowercase()
        return when {
            p.contains("whatsapp") || p.contains("telegram") || p.contains("discord") ||
                p.contains("line") || p.contains("signal") || p.contains("messenger") ||
                p.contains("mms") || n.contains("pesan") || n.contains("chat") -> "chat"
            p.contains("spotify") || p.contains("music") || p.contains("vlc") ||
                p.contains("joox") || p.contains("deezer") || p.contains("soundcloud") ||
                p.contains("podcast") || n.contains("musik") || n.contains("audio") -> "media"
            p.contains("clock") || p.contains("alarm") || n.contains("jam") || n.contains("alarm") -> "alarm"
            p.contains("maps") || p.contains("waze") || p.contains("gojek") || p.contains("grab") -> "maps"
            p.contains("gm") || p.contains("mail") || p.contains("outlook") -> "email"
            else -> "custom"
        }
    }

    private fun drawableToBitmap(drawable: Drawable, sizePx: Int = 96): Bitmap? {
        return try {
            if (drawable is BitmapDrawable && drawable.bitmap != null) {
                Bitmap.createScaledBitmap(drawable.bitmap, sizePx, sizePx, true)
            } else {
                val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bmp)
                drawable.setBounds(0, 0, canvas.width, canvas.height)
                drawable.draw(canvas)
                bmp
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun loadLaunchableApps(context: Context, forceRefresh: Boolean = false): List<InstalledAppInfo> {
        if (!forceRefresh && cachedApps != null) return cachedApps!!

        return withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val intent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            val resolveList = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(intent, android.content.pm.PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(intent, 0)
            }

            val seen = HashSet<String>()
            val result = ArrayList<InstalledAppInfo>()

            for (ri in resolveList) {
                val pkgName = ri.activityInfo?.packageName ?: continue
                if (pkgName == context.packageName || !seen.add(pkgName)) continue
                val label = ri.loadLabel(pm)?.toString()?.trim().orEmpty().ifEmpty { pkgName }
                val icon = try {
                    drawableToBitmap(ri.loadIcon(pm))
                } catch (_: Exception) {
                    null
                }
                result.add(
                    InstalledAppInfo(
                        name = label,
                        packageName = pkgName,
                        icon = icon,
                        category = inferCategory(pkgName, label)
                    )
                )
            }

            val sorted = result.sortedWith(
                compareByDescending<InstalledAppInfo> { ConfigManager.isPackageEnabled(context, it.packageName) }
                    .thenBy { it.name.lowercase() }
            )
            cachedApps = sorted
            sorted
        }
    }
}

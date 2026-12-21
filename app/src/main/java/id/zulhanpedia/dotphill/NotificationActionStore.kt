package id.zulhanpedia.dotphill

import android.app.Notification
import android.app.RemoteInput
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import java.util.concurrent.ConcurrentHashMap

data class StoredNotifActions(
    val replyAction: Notification.Action? = null,
    val markReadAction: Notification.Action? = null
)

object NotificationActionStore {
    private const val TAG = "DotPhillActions"
    private val map = ConcurrentHashMap<String, StoredNotifActions>()

    fun storeFromNotification(packageName: String, notification: Notification) {
        val actions = notification.actions ?: run {
            map.remove(packageName)
            return
        }

        var reply: Notification.Action? = null
        var markRead: Notification.Action? = null

        for (action in actions) {
            val remoteInputs = action.remoteInputs
            if (reply == null && remoteInputs != null && remoteInputs.isNotEmpty()) {
                reply = action
            }
            val label = action.title?.toString()?.lowercase().orEmpty()
            if (markRead == null && (
                    label.contains("read") ||
                    label.contains("dibaca") ||
                    label.contains("tandai") ||
                    label.contains("mark")
                )
            ) {
                markRead = action
            }
        }

        map[packageName] = StoredNotifActions(replyAction = reply, markReadAction = markRead)
    }

    fun sendReply(context: Context, packageName: String, text: String): Boolean {
        val action = map[packageName]?.replyAction ?: return false
        val remoteInputs = action.remoteInputs ?: return false
        if (remoteInputs.isEmpty() || text.isBlank()) return false

        return try {
            val intent = Intent()
            val bundle = Bundle()
            for (input in remoteInputs) {
                bundle.putCharSequence(input.resultKey, text)
            }
            RemoteInput.addResultsToIntent(remoteInputs, intent, bundle)
            action.actionIntent.send(context, 0, intent)
            Log.i(TAG, "Balasan terkirim ke $packageName")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Gagal membalas ke $packageName: ${e.message}")
            false
        }
    }

    fun triggerMarkAsRead(context: Context, packageName: String): Boolean {
        val action = map[packageName]?.markReadAction ?: return false
        return try {
            action.actionIntent.send(context, 0, Intent())
            Log.i(TAG, "Tandai sudah dibaca dikirim ke $packageName")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Gagal menandai dibaca untuk $packageName: ${e.message}")
            false
        }
    }
}

package id.zulhanpedia.dotphill

import android.app.Notification
import android.app.RemoteInput
import android.content.Context
import android.content.Intent
import android.os.Bundle
import java.util.concurrent.ConcurrentHashMap

data class StoredNotifActions(
    val replyAction: Notification.Action? = null,
    val markReadAction: Notification.Action? = null
)

object NotificationActionStore {
    private val map = ConcurrentHashMap<String, StoredNotifActions>()

    fun storeFromNotification(packageName: String, notification: Notification) {
        val actions = notification.actions ?: run { map.remove(packageName); return }
        var reply: Notification.Action? = null
        var markRead: Notification.Action? = null

        for (action in actions) {
            val remoteInputs = action.remoteInputs
            if (reply == null && remoteInputs != null && remoteInputs.isNotEmpty()) reply = action
            val label = action.title?.toString()?.lowercase().orEmpty()
            if (markRead == null && (label.contains("read") || label.contains("dibaca") || label.contains("tandai") || label.contains("mark"))) {
                markRead = action
            }
        }
        map[packageName] = StoredNotifActions(reply, markRead)
    }

    fun sendReply(context: Context, packageName: String, text: String): Boolean {
        val action = map[packageName]?.replyAction ?: return false
        val remoteInputs = action.remoteInputs ?: return false
        if (remoteInputs.isEmpty() || text.isBlank()) return false
        return try {
            val intent = Intent()
            val bundle = Bundle()
            for (input in remoteInputs) bundle.putCharSequence(input.resultKey, text)
            RemoteInput.addResultsToIntent(remoteInputs, intent, bundle)
            action.actionIntent.send(context, 0, intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun triggerMarkAsRead(context: Context, packageName: String): Boolean {
        val action = map[packageName]?.markReadAction ?: return false
        return try {
            action.actionIntent.send(context, 0, Intent())
            true
        } catch (_: Exception) {
            false
        }
    }
}

package com.geekhub.peekscope.services

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * 通知监听演示：用户开启「通知使用权」后，本服务能读到其他 App 推送的标题与正文。
 * 验证码、余额变动、聊天摘要都会出现在系统通知里——这正是恶意 App 盯上这项权限的原因。
 */
class NotificationCaptureService : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        active = true
    }

    override fun onListenerDisconnected() {
        active = false
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName == packageName) return
        val extras = sbn.notification.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        if (title.isEmpty() && text.isEmpty()) return
        CaptureStore.addNotification(sbn.packageName, title, text)
    }

    companion object {
        @Volatile
        var active: Boolean = false
    }
}

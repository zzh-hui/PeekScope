package com.geekhub.peekscope.services

import java.util.Collections

/** 所有演示捕获的数据只存在于进程内存中，不写文件、不联网。 */
object CaptureStore {

    data class CapturedNotification(
        val pkg: String,
        val title: String,
        val text: String,
        val time: String
    )

    /** 通知监听服务最近捕获的通知（不含本应用自身） */
    val notifications = Collections.synchronizedList(mutableListOf<CapturedNotification>())

    /** 无障碍服务最近读到的屏幕文字 */
    val screenText = Collections.synchronizedList(mutableListOf<String>())

    fun addNotification(pkg: String, title: String, text: String) {
        val time = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault())
            .format(java.util.Date())
        synchronized(notifications) {
            notifications.add(0, CapturedNotification(pkg, title, text, time))
            while (notifications.size > 12) notifications.removeAt(notifications.lastIndex)
        }
    }

    fun addScreenText(text: String) {
        val clean = text.trim().replace(Regex("\\s+"), " ")
        if (clean.length < 2 || clean.length > 120) return
        synchronized(screenText) {
            if (screenText.firstOrNull() == clean) return
            screenText.add(0, clean)
            while (screenText.size > 20) screenText.removeAt(screenText.lastIndex)
        }
    }

    fun clear() {
        notifications.clear()
        screenText.clear()
    }
}

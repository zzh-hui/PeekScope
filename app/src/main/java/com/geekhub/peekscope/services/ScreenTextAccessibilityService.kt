package com.geekhub.peekscope.services

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * 无障碍读取演示：用户手动开启后，服务能读到其他界面上的每一个文字节点。
 * 恶意 App 用同样的手法读取密码框内容、自动点击授权按钮——这也是它最危险的地方。
 */
class ScreenTextAccessibilityService : AccessibilityService() {

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.packageName == packageName) return
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED &&
            event.eventType != AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED &&
            event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
        ) return

        val root = rootInActiveWindow ?: return
        try {
            var count = 0
            walk(root) { text ->
                CaptureStore.addScreenText(text)
                count++
                count < 12
            }
        } catch (_: Throwable) {
        }
    }

    private fun walk(node: AccessibilityNodeInfo?, visit: (String) -> Boolean) {
        if (node == null || !visit(node.text?.toString().orEmpty())) return
        for (i in 0 until node.childCount) {
            walk(node.getChild(i), visit)
        }
    }

    override fun onInterrupt() {}

    override fun onServiceConnected() {
        super.onServiceConnected()
        active = true
    }

    override fun onDestroy() {
        active = false
        super.onDestroy()
    }

    companion object {
        @Volatile
        var active: Boolean = false
    }
}

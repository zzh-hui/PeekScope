package com.geekhub.peekscope.providers

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import com.geekhub.peekscope.model.SpecialCard

/** 特殊权限：没有标准运行时弹窗，必须去系统「特殊应用权限」页面手动开启。 */
object SpecialProviders {

    private const val PKG = "com.geekhub.peekscope"

    fun all(): List<SpecialCard> = listOf(
        SpecialCard(
            "悬浮窗", "overlay",
            "盖在其他 App 之上绘制。恶意 App 用它做透明层劫持或伪造登录页。",
            { Settings.canDrawOverlays(app()) },
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            "设置 → 应用 → 特殊应用权限 → 显示在其他应用上层"
        ),
        SpecialCard(
            "通知使用权", "bell",
            "读取所有 App 的通知正文。验证码、余额、聊天摘要都会经过这里。",
            { enabledListeners().contains(PKG) },
            Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS,
            "设置 → 应用 → 特殊应用权限 → 通知使用权"
        ),
        SpecialCard(
            "无障碍服务", "accessibility",
            "读取屏幕上的每一个文字节点并模拟点击。安卓生态里危害最高的权限之一。",
            { enabledAccessibility().contains(PKG) },
            Settings.ACTION_ACCESSIBILITY_SETTINGS,
            "设置 → 无障碍 → 已下载的服务"
        ),
        SpecialCard(
            "安装未知应用", "install",
            "允许 App 自行安装 APK。恶意软件用它下载并静默安装第二阶段载荷。",
            { Build.VERSION.SDK_INT < 26 || app().packageManager.canRequestPackageInstalls() },
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            "设置 → 应用 → 特殊应用权限 → 安装未知应用"
        ),
        SpecialCard(
            "精确闹钟", "alarm",
            "在指定时刻精确唤醒。可用于按时间规律触发骚扰或隐蔽行为。",
            { Build.VERSION.SDK_INT < 31 || app().getSystemService(AlarmManager::class.java).canScheduleExactAlarms() },
            Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
            "设置 → 应用 → 特殊应用权限 → 闹钟和提醒"
        ),
        SpecialCard(
            "所有文件访问", "file",
            "绕过分区存储读取整个文件系统，包括其他 App 的私有目录外的全部文件。",
            { Build.VERSION.SDK_INT < 30 || Environment.isExternalStorageManager() },
            Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
            "设置 → 应用 → 特殊应用权限 → 所有文件访问权限"
        ),
        SpecialCard(
            "应用使用情况", "monitor",
            "读取你打开了哪些 App、用了多久。可用于推断作息、投放钓鱼时机。",
            { hasUsageStats() },
            Settings.ACTION_USAGE_ACCESS_SETTINGS,
            "设置 → 应用 → 特殊应用权限 → 使用情况访问权限"
        ),
        SpecialCard(
            "勿扰模式修改", "bell",
            "更改勿扰规则，可让某些通知静音、让另一些通知更容易被漏看。",
            { app().getSystemService(NotificationManager::class.java).isNotificationPolicyAccessGranted },
            Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS,
            "设置 → 应用 → 特殊应用权限 → 勿扰权限"
        )
    )

    fun settingIntent(ctx: Context, action: String): Intent {
        val intent = Intent(action)
        if (action in listOf(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION
            )) intent.data = Uri.parse("package:$PKG")
        return intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    private fun app(): Context =
        com.geekhub.peekscope.PeekScopeApp.instance

    private fun enabledListeners(): String =
        Settings.Secure.getString(app().contentResolver, "enabled_notification_listeners").orEmpty()

    private fun enabledAccessibility(): String =
        Settings.Secure.getString(app().contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty()

    private fun hasUsageStats(): Boolean = try {
        val ops = app().getSystemService(AppOpsManager::class.java)
        val mode = if (Build.VERSION.SDK_INT >= 29)
            ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), PKG)
        else
            ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), PKG)
        mode == AppOpsManager.MODE_ALLOWED
    } catch (_: Throwable) { false }
}

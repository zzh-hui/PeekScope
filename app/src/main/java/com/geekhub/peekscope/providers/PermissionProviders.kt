package com.geekhub.peekscope.providers

import android.Manifest
import android.content.Context
import android.database.Cursor
import android.provider.CalendarContract
import android.provider.CallLog
import android.provider.ContactsContract
import android.provider.MediaStore
import android.provider.Telephony
import com.geekhub.peekscope.model.SignalCard
import com.geekhub.peekscope.model.SignalItem

/** 「需要权限」区块：授权后真实读取（用户点「授权查看」→ 系统弹窗 → 回调刷新） */
object PermissionProviders {

    fun all(): List<SignalCard> = listOf(
        location(), camera(), microphone(), contacts(), sms(),
        callLog(), calendar(), photos(), installedApps()
    )

    /* 精确位置 */
    private fun location() = SignalCard(
        "精确位置", "📍",
        "授权后立刻能拿到 GPS 坐标。天气 App 为什么要精确位置？你现在知道它能精确到米了。",
        Manifest.permission.ACCESS_FINE_LOCATION
    ) { ctx ->
        try {
            val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as android.location.LocationManager
            val last = listOf(
                android.location.LocationManager.GPS_PROVIDER,
                android.location.LocationManager.NETWORK_PROVIDER,
                android.location.LocationManager.PASSIVE_PROVIDER
            ).firstNotNullOfOrNull { lm.getLastKnownLocation(it) }
            if (last == null) listOf(
                SignalItem("位置", "暂无缓存位置", "拿到权限后 App 可以随时请求实时定位。")
            ) else listOf(
                SignalItem("纬度 / 经度", "%.5f, %.5f".format(last.latitude, last.longitude), "精确到小数点后5位 ≈ 1米级。"),
                SignalItem("精度半径", "±${last.accuracy.toInt()} 米"),
                SignalItem("定位来源", last.provider ?: "未知"),
                SignalItem("定位时间", java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US).format(java.util.Date(last.time)))
            )
        } catch (e: Exception) {
            listOf(SignalItem("读取失败", e.message ?: "未知错误"))
        }
    }

    /* 相机 */
    private fun camera() = SignalCard(
        "相机", "📷",
        "授权后 App 不需要亮屏就能逐帧采集。扫码软件拿它扫码，也可能拿它截帧——详见底部「危险权限滥用警示区」。",
        Manifest.permission.CAMERA
    ) { ctx ->
        val granted = ctx.checkSelfPermission(Manifest.permission.CAMERA) ==
                android.content.pm.PackageManager.PERMISSION_GRANTED
        val cams = android.hardware.camera2.CameraManager::class.java
        val cm = ctx.getSystemService(Context.CAMERA_SERVICE) as android.hardware.camera2.CameraManager
        val ids = cm.cameraIdList
        listOf(
            SignalItem("授权状态", if (granted) "已授权 ✓" else "未授权"),
            SignalItem("可用摄像头", "${ids.size} 颗（${ids.joinToString()}）", "授权后 App 可以逐帧拿到画面，无需屏幕亮起。"),
            SignalItem("滥用提示", "扫码 ≠ 只扫码", "对着人脸截帧、拍摄周围环境，技术上与扫码毫无区别。")
        )
    }

    /* 麦克风 */
    private fun microphone() = SignalCard(
        "麦克风", "🎤",
        "授权后可以录音。你以为只在使用时开启，但历史上多次出现过「静默录音做声纹分析」的真实案例。",
        Manifest.permission.RECORD_AUDIO
    ) { ctx ->
        val granted = ctx.checkSelfPermission(Manifest.permission.RECORD_AUDIO) ==
                android.content.pm.PackageManager.PERMISSION_GRANTED
        listOf(
            SignalItem("授权状态", if (granted) "已授权 ✓" else "未授权"),
            SignalItem("授权后能做什么", "任意录音", "Android 12+ 有录音指示灯（隐私面板），但之前的版本没有。")
        )
    }

    /* 通讯录 */
    private fun contacts() = SignalCard(
        "通讯录", "👥",
        "「推荐好友」功能的代价可能是整本通讯录上传。你的联系人名单是他们社交图谱的原材料。",
        Manifest.permission.READ_CONTACTS
    ) { ctx ->
        var count = 0
        var sample = ""
        try {
            val c: Cursor? = ctx.contentResolver.query(
                ContactsContract.Contacts.CONTENT_URI, null, null, null, null)
            c?.use {
                count = it.count
                if (it.moveToFirst()) sample = it.getString(it.getColumnIndexOrThrow(ContactsContract.Contacts.DISPLAY_NAME)) ?: ""
            }
        } catch (_: Exception) {}
        listOf(
            SignalItem("联系人总数", "$count 位", "整本通讯录一次读完，毫秒级。"),
            if (sample.isNotEmpty()) SignalItem("首条样例", sample, "你妈的号码、你的债主，全都在里面。")
            else SignalItem("样例", "无联系人")
        )
    }

    /* 短信 */
    private fun sms() = SignalCard(
        "短信", "💬",
        "短信里有银行验证码、余额通知、快递地址——全都可被一次性读取。这就是恶意 App 盯上短信权限的原因。",
        Manifest.permission.READ_SMS
    ) { ctx ->
        var count = 0
        try {
            ctx.contentResolver.query(Telephony.Sms.CONTENT_URI, null, null, null, null)?.use { count = it.count }
        } catch (_: Exception) {}
        listOf(
            SignalItem("短信总数", "$count 条", "授权后可全部读取，包括已删除前的记录。"),
            SignalItem("高危内容", "验证码 / 银行通知", "读取验证码 = 接管你的账号体系。")
        )
    }

    /* 通话记录 */
    private fun callLog() = SignalCard(
        "通话记录", "📞",
        "谁给你打电话、几点打的、聊了多久——你的社交关系网和作息时间全在这。",
        Manifest.permission.READ_CALL_LOG
    ) { ctx ->
        var count = 0
        var last = "无记录"
        try {
            ctx.contentResolver.query(CallLog.Calls.CONTENT_URI, null, null, null, null)?.use { c ->
                count = c.count
                if (c.moveToFirst()) {
                    val num = c.getString(c.getColumnIndexOrThrow(CallLog.Calls.NUMBER)) ?: ""
                    val dur = c.getInt(c.getColumnIndexOrThrow(CallLog.Calls.DURATION))
                    last = "$num · 时长 ${dur} 秒"
                }
            }
        } catch (_: Exception) {}
        listOf(
            SignalItem("通话记录数", "$count 条"),
            SignalItem("最近一条", last, "号码 + 频率 + 时长 = 关系图谱与作息分析。")
        )
    }

    /* 日历 */
    private fun calendar() = SignalCard(
        "日历", "📅",
        "你的日程表暴露行程：几点开会、在哪见谁、去医院还是去机场。",
        Manifest.permission.READ_CALENDAR
    ) { ctx ->
        var count = 0
        try {
            ctx.contentResolver.query(CalendarContract.Events.CONTENT_URI, null, null, null, null)?.use { count = it.count }
        } catch (_: Exception) {}
        listOf(
            SignalItem("日历事件数", "$count 条", "事件标题、时间、地点、参与人，一次全拿。")
        )
    }

    /* 照片 */
    private fun photos() = SignalCard(
        "照片图库", "🖼️",
        "相册 = 你的生活流水账。照片 EXIF 里还有拍摄地点和时间。",
        if (android.os.Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_IMAGES
        else Manifest.permission.READ_EXTERNAL_STORAGE
    ) { ctx ->
        var count = 0
        try {
            val uri = if (android.os.Build.VERSION.SDK_INT >= 33) MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                      else MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            ctx.contentResolver.query(uri, null, null, null, null)?.use { count = it.count }
        } catch (_: Exception) {}
        listOf(
            SignalItem("照片数量", "$count 张", "批量扫描时可以连 EXIF（含 GPS）一起读。"),
            SignalItem("滥用提示", "「清理大师」最爱", "打着清理缓存名义扫描全盘相册是常见套路。")
        )
    }

    /* 已安装应用 */
    private fun installedApps() = SignalCard(
        "已安装应用列表", "📦",
        "你装了什么 App，就是你的兴趣、消费力与生活习惯清单。Android 11 起连「探测别的 App」都要专门授权了。",
        "QUERY_ALL_PACKAGES"
    ) { ctx ->
        val pm = ctx.packageManager
        val apps = pm.getInstalledApplications(0)
        val userApps = apps.filter { it.packageName != "com.geekhub.peekscope" && pm.getApplicationLabel(it).isNotEmpty() }
        listOf(
            SignalItem("应用总数", "${userApps.size} 个", "系统 + 用户应用全部枚举，无需用户确认。"),
            SignalItem("画像价值", "极高", "购物类=消费力、健康类=身体状况、约会类=情感状态。"),
            SignalItem("本机样例", userApps.take(5).joinToString { pm.getApplicationLabel(it).toString() }, "仅展示前 5 个，实际全部可读。")
        )
    }
}

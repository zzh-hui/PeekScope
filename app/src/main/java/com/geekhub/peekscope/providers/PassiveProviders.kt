package com.geekhub.peekscope.providers

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.SystemClock
import android.provider.Settings
import android.view.WindowManager
import com.geekhub.peekscope.model.SignalCard
import com.geekhub.peekscope.model.SignalItem
import java.net.NetworkInterface
import java.text.SimpleDateFormat
import java.util.Collections
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object PassiveProviders {

    private fun fmtBytes(b: Long): String = when {
        b >= 1L shl 30 -> "%.1f GB".format(b.toDouble() / (1L shl 30))
        b >= 1L shl 20 -> "%.1f MB".format(b.toDouble() / (1L shl 20))
        else -> "$b B"
    }

    fun all(): List<SignalCard> = listOf(
        deviceIdentity(), systemInfo(), screenInfo(), localeInfo(),
        batteryInfo(), storageInfo(), sensorList(), networkLocal(),
        clipboardInfo(), uptimeInfo(), hardwareFeatures(), displayPrefs()
    )

    /* 1. 设备标识 */
    private fun deviceIdentity() = SignalCard(
        "设备标识", "device",
        "ANDROID_ID 是大多数 App 做设备唯一标识的首选：卸载重装不变，恢复出厂才重置。加上品牌型号，你几乎就是「独一无二」的。",
    ) { ctx ->
        val androidId = Settings.Secure.getString(ctx.contentResolver, Settings.Secure.ANDROID_ID) ?: "不可用"
        listOf(
            SignalItem("ANDROID_ID", androidId, "卸载重装不会变，恢复出厂设置才会重置。跨应用设备跟踪的核心。"),
            SignalItem("品牌 / 制造商", "${Build.BRAND} / ${Build.MANUFACTURER}"),
            SignalItem("型号", Build.MODEL, "与其它信号组合可唯一锁定机型。"),
            SignalItem("设备代号", "${Build.DEVICE} · ${Build.PRODUCT}"),
            SignalItem("固件指纹", Build.FINGERPRINT.take(56) + "…", "包含系统版本与编译时间的完整指纹串。"),
            SignalItem("支持的 CPU 架构", Build.SUPPORTED_ABIS.joinToString()),
            SignalItem("固件编译时间", SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(Build.TIME)))
        )
    }

    /* 2. 系统信息 */
    private fun systemInfo() = SignalCard(
        "系统信息", "chip",
        "系统版本、内核、CPU 与内存构成硬件画像——广告网络用它判断你的消费能力。",
    ) { ctx ->
        val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
        val mem = android.app.ActivityManager.MemoryInfo()
        am.getMemoryInfo(mem)
        val soc = if (Build.VERSION.SDK_INT >= 31) Build.SOC_MODEL else "此系统版本未提供"
        listOf(
            SignalItem("Android 版本", "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})", "还在收安全更新的旧系统本身就是特征。"),
            SignalItem("内核版本", System.getProperty("os.version") ?: "未知", "与固件组合后极其独特。"),
            SignalItem("CPU 核心数", "${Runtime.getRuntime().availableProcessors()} 核"),
            SignalItem("处理器", "${Build.HARDWARE} · $soc"),
            SignalItem("总内存", fmtBytes(mem.totalMem), "内存档位是消费能力的直接信号。"),
            SignalItem("安全补丁级别", Build.VERSION.SECURITY_PATCH ?: "未知")
        )
    }

    /* 3. 屏幕显示 */
    private fun screenInfo() = SignalCard(
        "屏幕显示", "screen",
        "分辨率 × 密度 × 刷新率的组合，能把你的手机档次直接暴露给广告商。",
    ) { ctx ->
        val dm = ctx.resources.displayMetrics
        val display = (ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager).defaultDisplay
        listOf(
            SignalItem("分辨率", "${dm.widthPixels} × ${dm.heightPixels} px"),
            SignalItem("像素密度", "${dm.densityDpi} dpi (${dm.density}x)", "密度档位是区分设备档次的关键特征。"),
            SignalItem("屏幕刷新率", "${display.refreshRate.toInt()} Hz", "90/120Hz 屏幕即高端机的信号。")
        )
    }

    /* 4. 区域与语言 */
    private fun localeInfo() = SignalCard(
        "区域与语言", "globe",
        "时区 + 语言 + 地区的组合，不用定位权限也能推断出你住在哪。",
    ) { ctx ->
        val tags = android.os.LocaleList.getDefault().toLanguageTags()
        listOf(
            SignalItem("语言 / 地区", Locale.getDefault().toString(), "结合时区即可精确到城市级别。"),
            SignalItem("时区", TimeZone.getDefault().id, "时间精度 + 地区语言，居住地基本锁定。"),
            SignalItem("系统语言列表", tags.take(40), "你装过的输入法语言都在这。"),
            SignalItem("时间制式", if (android.text.format.DateFormat.is24HourFormat(ctx)) "24 小时制" else "12 小时制")
        )
    }

    /* 5. 电池与电源 */
    private fun batteryInfo() = SignalCard(
        "电池与电源", "battery",
        "电量百分比是极好的短周期指纹：几台设备同时在线，电量变化曲线可以对齐到同一个人。",
    ) { ctx ->
        val i = ctx.registerReceiver(null, android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED))
        if (i == null) return@SignalCard listOf(SignalItem("状态", "暂时读不到"))
        val level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        val status = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val plugged = i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
        listOf(
            SignalItem("电量", "${if (scale > 0) level * 100 / scale else 0}%"),
            SignalItem("充电状态", when (status) {
                BatteryManager.BATTERY_STATUS_CHARGING -> "充电中"
                BatteryManager.BATTERY_STATUS_FULL -> "已充满"
                BatteryManager.BATTERY_STATUS_DISCHARGING -> "放电中"
                else -> "未知"
            }),
            SignalItem("供电方式", when (plugged) {
                BatteryManager.BATTERY_PLUGGED_USB -> "USB"
                BatteryManager.BATTERY_PLUGGED_AC -> "电源适配器"
                BatteryManager.BATTERY_PLUGGED_WIRELESS -> "无线充电"
                else -> "电池供电"
            }, "连着电脑 = 大概率刚连过调试。")
        )
    }

    /* 6. 存储 */
    private fun storageInfo() = SignalCard(
        "存储空间", "storage",
        "总容量几乎不变、剩余量缓慢变化——是稳定的长周期指纹成分。",
    ) { ctx ->
        val stat = StatFs(Environment.getDataDirectory().path)
        listOf(
            SignalItem("内部存储总容量", fmtBytes(stat.totalBytes), "128/256/512GB 档位暴露手机价格段。"),
            SignalItem("剩余空间", fmtBytes(stat.availableBytes), "随使用习惯缓慢变化，可做时间对齐。"),
            SignalItem("App 私有目录", ctx.filesDir.absolutePath, "路径含安装用户 ID，也是一种设备特征。")
        )
    }

    /* 7. 传感器清单 */
    private fun sensorList() = SignalCard(
        "传感器清单", "sensor",
        "读传感器原始数据完全不需要权限！清单里有没有气压计、有几颗辅助传感器，都在缩小你的设备范围。",
    ) { ctx ->
        val sm = ctx.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensors = sm.getSensorList(Sensor.TYPE_ALL)
        buildList {
            add(SignalItem("传感器总数", "${sensors.size} 个", "无需任何权限即可完整枚举。"))
            sensors.take(8).forEach {
                add(SignalItem(it.name, it.vendor, if (it.isWakeUpSensor) "可唤醒传感器" else null))
            }
            if (sensors.size > 8) add(SignalItem("…以及另外 ${sensors.size - 8} 个", "详见系统传感器设置"))
        }
    }

    /* 8. 本地网络 */
    private fun networkLocal() = SignalCard(
        "本地网络接口", "network",
        "不申请任何权限就能读到本机 IP。局域网 IP 暴露你在哪个网段；出现虚拟网卡说明你可能开着 VPN。",
    ) { _ ->
        val out = mutableListOf<SignalItem>()
        var failure: String? = null

        fun collect(name: String, ni: NetworkInterface, label: String?) {
            val ips = Collections.list(ni.inetAddresses)
                .filter { !it.isLoopbackAddress }
                .joinToString("  ") { it.hostAddress ?: "" }
            if (ips.isNotEmpty()) out.add(SignalItem(name, ips, label))
        }

        try {
            val all = NetworkInterface.getNetworkInterfaces()
            if (all != null) {
                for (ni in Collections.list(all)) {
                    try {
                        if (!ni.isUp || ni.isLoopback) continue
                        collect(ni.name, ni, when {
                            ni.isVirtual -> "虚拟网卡：你可能正在使用 VPN"
                            ni.name.startsWith("wlan") -> "Wi-Fi 接口，局域网 IP"
                            ni.name.startsWith("rmnet") || ni.name.startsWith("ccmni") -> "蜂窝数据接口"
                            else -> null
                        })
                    } catch (_: Throwable) {
                        // 单个网卡读取失败不影响其它网卡
                    }
                }
            }
        } catch (t: Throwable) {
            failure = t.javaClass.simpleName + (t.message?.let { ": $it" } ?: "")
        }

        // 兜底：部分系统/ROM 会限制枚举，改按常见接口名逐个查
        if (out.isEmpty()) {
            for (name in listOf("wlan0", "wlan1", "rmnet0", "rmnet_data0", "eth0", "tun0")) {
                try {
                    val ni = NetworkInterface.getByName(name) ?: continue
                    if (!ni.isUp) continue
                    collect("$name（按名称查询）", ni, "系统未返回完整列表时的兜底结果")
                } catch (_: Throwable) {
                }
            }
        }

        if (out.isEmpty()) {
            out.add(SignalItem(
                "未读取到可用接口",
                "系统没有返回任何网卡地址",
                "常见于飞行模式、仅 VPN 环境，或部分 ROM 对第三方应用限制了网卡枚举。这不代表应用具备联网能力。"
            ))
            failure?.let {
                out.add(SignalItem("枚举异常", it, "异常已被捕获，不影响其它卡片，也不会上传任何内容。"))
            }
        }
        out
    }

    /* 9. 剪贴板 */
    private fun clipboardInfo() = SignalCard(
        "剪贴板", "clipboard",
        "Android 10 之前后台 App 也能读你的剪贴板；现在虽限制到前台焦点窗口，但「你复制了什么」依然高价值——比如刚粘贴的收货地址。",
    ) { ctx ->
        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
        val desc = cm.primaryClipDescription
        val types = (0 until (desc?.mimeTypeCount ?: 0)).mapNotNull { desc?.getMimeType(it) }
        listOf(
            SignalItem("剪贴板状态", if (cm.hasPrimaryClip()) "有内容（${types.size} 种格式）" else "空"),
            SignalItem("内容类型", if (types.isEmpty()) "-" else types.joinToString(), "文本/链接/图片可被分类识别。"),
            SignalItem("历史行为", "Android 10+ 后台不可读", "iOS 任何读取都会弹「粘贴自」横幅，安卓没有这层提示。")
        )
    }

    /* 10. 运行时间 */
    private fun uptimeInfo() = SignalCard(
        "开机与运行时间", "clock",
        "「上次开机时间」是个很稳的指纹锚点——重启之前，它精确对应你一次具体的开机操作。",
    ) { _ ->
        val elapsed = SystemClock.elapsedRealtime()
        val boot = System.currentTimeMillis() - elapsed
        val bootStr = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(boot))
        listOf(
            SignalItem("本次开机时刻", bootStr, "由运行时间倒推，无需任何权限。"),
            SignalItem("已运行", "${elapsed / 3600000} 小时 ${(elapsed / 60000) % 60} 分钟", "重启习惯也是一种行为特征。")
        )
    }

    /* 11. 硬件特性 */
    private fun hardwareFeatures() = SignalCard(
        "硬件能力清单", "puzzle",
        "有没有 NFC、指纹、几颗摄像头、支不支持 5G——不需要权限就能问一遍。设备档次画像直接成型。",
    ) { ctx ->
        val pm = ctx.packageManager
        listOf(
            SignalItem("NFC", yes(pm.hasSystemFeature(android.content.pm.PackageManager.FEATURE_NFC))),
            SignalItem("指纹识别", yes(pm.hasSystemFeature(android.content.pm.PackageManager.FEATURE_FINGERPRINT))),
            SignalItem("摄像头", yes(pm.hasSystemFeature(android.content.pm.PackageManager.FEATURE_CAMERA_ANY)), "前后摄组合是机型特征。"),
            SignalItem("蓝牙", yes(pm.hasSystemFeature(android.content.pm.PackageManager.FEATURE_BLUETOOTH))),
            SignalItem("5G 通信", yes(pm.hasSystemFeature("android.hardware.telecom.5g")))
        )
    }

    /* 12. 显示偏好 */
    private fun displayPrefs() = SignalCard(
        "显示与交互偏好", "sliders",
        "字体大小、动画缩放这类「无障碍偏好」可以无权限读取——个性化的设置组合特别容易形成独特指纹。",
    ) { ctx ->
        val font = Settings.System.getFloat(ctx.contentResolver, Settings.System.FONT_SCALE, 1f)
        val anim = Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        listOf(
            SignalItem("字体缩放", "${(font * 100).toInt()}%", "非标准值组合让指纹更独特。"),
            SignalItem("动画缩放", "${anim}x", "关闭动画是「极客/省电用户」的特征。")
        )
    }

    private fun yes(b: Boolean) = if (b) "支持 " else "不支持 "
}

package com.geekhub.peekscope.providers

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.webkit.WebView
import com.geekhub.peekscope.model.SignalCard
import com.geekhub.peekscope.model.SignalItem

/** 「高级旁路」区块：不依赖传统权限、但一样能采集敏感信息的公开手段 */
object AdvancedProviders {

    fun all(): List<SignalCard> = listOf(
        webViewFingerprint(), installedAppProbing(), androidIdPersistence(),
        packageInstallerInfo(), timezoneConsistency()
    )

    /* WebView 指纹 */
    private fun webViewFingerprint() = SignalCard(
        "WebView 浏览器指纹", "monitor",
        "内嵌网页（WebView）里的 User-Agent 会完整暴露设备型号和系统版本——嵌着网页的 App 就是这么被识别的。",
    ) { ctx ->
        return@SignalCard try {
            val ua = android.webkit.WebSettings.getDefaultUserAgent(ctx)
            val ver = WebView.getCurrentWebViewPackage()?.versionName
            listOf(
                SignalItem("User-Agent", ua.take(70) + "…", "详细到设备型号与浏览器内核版本，网页即指纹。"),
                SignalItem("WebView 版本", ver ?: "未知"),
                SignalItem("风险", "广告 SDK 常借 WebView 采集", "App 里嵌一段网页，指纹就顺走了。")
            )
        } catch (e: Throwable) {
            listOf(SignalItem("读取失败", "本设备未启用 WebView：${e.message ?: ""}"))
        }
    }

    /* 安装包探测 */
    private fun installedAppProbing() = SignalCard(
        "热门 App 探测", "apps",
        "逐个试探「能否打开某 App 的专属链接」，就能在你未授权的情况下推断出装了哪些 App。试试你的手机能被猜中几个？",
    ) { ctx ->
        val targets = mapOf(
            "微信" to "com.tencent.mm", "支付宝" to "com.eg.android.AlipayGphone",
            "淘宝" to "com.taobao.taobao", "抖音" to "com.ss.android.ugc.aweme",
            "快手" to "com.smile.gifmaker", "腾讯视频" to "com.tencent.qqlive",
            "哔哩哔哩" to "tv.danmaku.bili", "知乎" to "com.zhihu.android",
            "小红书" to "com.xingin.xhs", "网易云音乐" to "com.netease.cloudmusic"
        )
        val pm = ctx.packageManager
        val found = targets.filter { (_, pkg) ->
            try { pm.getPackageInfo(pkg, 0); true } catch (_: Exception) { false }
        }
        listOf(
            SignalItem("探测到", "${found.size} / ${targets.size} 个：${if (found.isEmpty()) "（都没装）" else found.keys.joinToString()}",
                "这种探测不需要任何特殊权限，属于公开 API 的旁路手段。"),
            SignalItem("画像推论", "清单越准，广告越懂你", "甚至能推断收入水平（装了几个金融 App）。")
        )
    }

    /* ANDROID_ID 持久性 */
    private fun androidIdPersistence() = SignalCard(
        "标识符的持久性", "shield",
        "同一个 ANDROID_ID 在卸载重装后依然不变（仅恢复出厂才重置）——对比 iOS 的 IDFA/vendor ID，安卓跟踪更容易。",
    ) { ctx ->
        val id = android.provider.Settings.Secure.getString(
            ctx.contentResolver, android.provider.Settings.Secure.ANDROID_ID) ?: "不可用"
        listOf(
            SignalItem("你的 ANDROID_ID", id),
            SignalItem("卸载重装后", "不变（对同一签名的应用稳定）", "这就是设备指纹的「锚」。"),
            SignalItem("恢复出厂后", "才会重置", "绝大多数用户永远不会恢复出厂。")
        )
    }

    /* 安装来源 */
    private fun packageInstallerInfo() = SignalCard(
        "App 安装来源", "file",
        "每个 App 都能查到「自己是从哪个商店装的」——侧载用户是特殊画像群体（更容易推送高风险广告）。",
    ) { ctx ->
        val installer = if (Build.VERSION.SDK_INT >= 30)
            ctx.packageManager.getInstallSourceInfo(ctx.packageName).installingPackageName ?: "侧载"
        else @Suppress("DEPRECATION") ctx.packageManager.getInstallerPackageName(ctx.packageName) ?: "侧载"
        listOf(
            SignalItem("本应用安装来源", installer),
            SignalItem("可推断", "商店用户 vs 侧载用户", "广告定价都不一样。")
        )
    }

    /* 时区一致性 */
    private fun timezoneConsistency() = SignalCard(
        "时间一致性反欺骗", "clock",
        "系统时间、时区、NTP 校准的差异能戳穿「虚拟定位」——反欺诈引擎就是拿这些做交叉验证的。",
    ) { ctx ->
        val tz = java.util.TimeZone.getDefault()
        listOf(
            SignalItem("时区偏移", "GMT${if (tz.rawOffset >= 0) "+" else ""}${tz.rawOffset / 3600000}"),
            SignalItem("夏令时", if (tz.useDaylightTime()) "使用中" else "不使用"),
            SignalItem("系统时钟", java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss:SSS", java.util.Locale.US).format(java.util.Date(System.currentTimeMillis())),
                "毫秒级精度的时间差是反指纹的重要战场。")
        )
    }
}

package com.geekhub.peekscope.model

import android.content.Context

/** 单条信号：读到的真实值 + 为什么这条信息重要 */
data class SignalItem(
    val name: String,
    val value: String,
    val note: String? = null
)

/** 一张信号卡片（一个可展开的信息类别）。icon 为矢量图标 key，不使用 Emoji。 */
data class SignalCard(
    val title: String,
    val icon: String,
    val summary: String,
    /** 非空 = 需要用户授权后才能读取（运行时权限） */
    val permission: String? = null,
    /** 真实读取器：返回本机实际读到的数据 */
    val loader: (Context) -> List<SignalItem>
)

/** 特殊权限卡：状态检查 + 跳转设置页，不走标准运行时弹窗 */
data class SpecialCard(
    val title: String,
    val icon: String,
    val summary: String,
    val granted: () -> Boolean,
    val settingAction: String,
    val hint: String
)

/** 危险权限滥用案例（教育内容，展示"合法权限被拿去干别的"的手法） */
data class AbuseCase(
    val icon: String,
    val permission: String,
    val pretend: String,   // 用户以为的用途
    val abuse: String,     // 实际滥用的手法
    val checkTip: String   // 自查方法
)

/** 区块定义 */
object Sections {
    const val PASSIVE = "01  被动信号 · 无需任何权限"
    const val PASSIVE_SUB = "任何 App 装上就能静默读取，系统不提示也不询问。这是设备指纹的原材料。"
    const val NEED_PERM = "02  需要权限 · 授权后读取"
    const val NEED_PERM_SUB = "点「授权查看」会真实弹出系统权限框。一次授权究竟交出多少，亲眼看看。"
    const val SPECIAL = "03  特殊权限 · 设置页手动开启"
    const val SPECIAL_SUB = "悬浮窗、通知使用权、无障碍……这些权限没有标准弹窗，必须去「特殊应用权限」里开，危险程度也最高。"
    const val ADVANCED = "04  高级旁路 · 公开 API 的隐藏玩法"
    const val ADVANCED_SUB = "不需要传统意义的权限，一样能采集到敏感信息。"
    const val DEMO = "05  实战演示区 · 亲手触发一次"
    const val DEMO_SUB = "这里的每个按钮都会真的调用对应能力：抓取通知、读取屏幕文字、录音音量、悬浮窗……全部只在本机显示，不存储、不上传。"
    const val DANGER = "06  危险权限滥用警示区"
    const val DANGER_SUB = "申请理由合法 ≠ 使用合法。扫码软件拿到相机权限后，可能对着你的脸截帧——下面是真实世界常见的滥用手法的还原。"
}

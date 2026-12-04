package com.geekhub.peekscope.model

import android.content.Context

/** 单条信号：读到的真实值 + 为什么这条信息重要 */
data class SignalItem(
    val name: String,
    val value: String,
    val note: String? = null
)

/** 一张信号卡片（一个可展开的信息类别） */
data class SignalCard(
    val title: String,
    val icon: String,
    val summary: String,
    /** 非空 = 需要用户授权后才能读取（运行时权限） */
    val permission: String? = null,
    /** 真实读取器：返回本机实际读到的数据 */
    val loader: (Context) -> List<SignalItem>
)

/** 危险权限滥用案例（教育内容，展示"合法权限被拿去干别的"的手法） */
data class AbuseCase(
    val icon: String,
    val permission: String,
    val pretend: String,   // 用户以为的用途
    val abuse: String,     // 实际滥用的手法
    val checkTip: String   // 自查方法
)

/** 四大区块定义 */
object Sections {
    const val PASSIVE = "被动信号 · 无需任何权限"
    const val PASSIVE_SUB = "任何 App 都能静默读取，系统不会提示、也不询问你。这是设备指纹的原材料。"
    const val NEED_PERM = "需要权限 · 授权后才能读取"
    const val NEED_PERM_SUB = "这些信息会触发系统弹窗。授权之后 App 能拿到什么？点「授权查看」亲身体验一次。"
    const val ADVANCED = "高级旁路 · 公开 API 的隐藏玩法"
    const val ADVANCED_SUB = "不需要传统意义的权限，但一样能采集到敏感信息。"
    const val DANGER = "危险权限滥用警示区 · 权限拿到手之后，它还干了什么？"
    const val DANGER_SUB = "权限申请理由是「扫二维码」，实际却对着你的脸截帧——下面是真实世界常见的滥用手法的还原。申请理由合法 ≠ 使用合法。"
}

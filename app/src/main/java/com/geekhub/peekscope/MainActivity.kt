package com.geekhub.peekscope

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.geekhub.peekscope.data.AbuseCases
import com.geekhub.peekscope.model.AbuseCase
import com.geekhub.peekscope.model.Sections
import com.geekhub.peekscope.model.SignalCard
import com.geekhub.peekscope.providers.AdvancedProviders
import com.geekhub.peekscope.providers.PassiveProviders
import com.geekhub.peekscope.providers.PermissionProviders

class MainActivity : AppCompatActivity() {

    private lateinit var root: LinearLayout
    private val permLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { refreshPermissionCards() }
    private val permCards = mutableListOf<SignalCard>()
    private val permContent = mutableListOf<LinearLayout>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        root = findViewById(R.id.rootList)

        addIntro()
        addSection(Sections.PASSIVE, Sections.PASSIVE_SUB, R.color.passive)
        PassiveProviders.all().forEach { addSignalCard(it) }
        addSection(Sections.NEED_PERM, Sections.NEED_PERM_SUB, R.color.needperm)
        PermissionProviders.all().forEach { addSignalCard(it) }
        addSection(Sections.ADVANCED, Sections.ADVANCED_SUB, R.color.advanced)
        AdvancedProviders.all().forEach { addSignalCard(it) }
        addSection(Sections.DANGER, Sections.DANGER_SUB, R.color.danger)
        AbuseCases.all().forEach { addAbuseCard(it) }
        addFooter(AbuseCases.footer())
        addPrivacyPledge()
    }

    /* ---------- 顶部简介 ---------- */
    private fun addIntro() {
        val title = TextView(this).apply {
            text = getString(R.string.intro_title)
            textSize = 24f; setTypeface(null, Typeface.BOLD)
            setTextColor(ContextCompat.getColor(this@MainActivity, R.color.text_main))
            setPadding(dp(4), dp(4), dp(4), dp(10))
        }
        val body = TextView(this).apply {
            text = getString(R.string.intro_body)
            textSize = 14f; setLineSpacing(dp(3).toFloat(), 1f)
            setTextColor(ContextCompat.getColor(this@MainActivity, R.color.text_sub))
            setPadding(dp(4), 0, dp(4), dp(12))
        }
        root.addView(title); root.addView(body)
    }

    /* ---------- 分组标题 ---------- */
    private fun addSection(title: String, sub: String, colorRes: Int) {
        val c = ContextCompat.getColor(this, colorRes)
        val band = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                setColor(argb(c, 0x18)); cornerRadius = dp(14).toFloat()
            }
            setPadding(dp(16), dp(14), dp(16), dp(14))
        }
        band.addView(TextView(this).apply {
            text = title; textSize = 17f; setTypeface(null, Typeface.BOLD); setTextColor(c)
        })
        band.addView(TextView(this).apply {
            text = sub; textSize = 12.5f; setTextColor(ContextCompat.getColor(this@MainActivity, R.color.text_sub))
            setPadding(0, dp(4), 0, 0)
        })
        val wrap = LinearLayout(this).apply { setPadding(0, dp(14), 0, dp(4)) }
        wrap.addView(band)
        root.addView(wrap)
    }

    /* ---------- 信号卡片 ---------- */
    private fun addSignalCard(card: SignalCard) {
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; visibility = View.GONE
        }
        val isPerm = card.permission != null
        val chevron = TextView(this).apply { text = "▾"; textSize = 16f }

        val titleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
        }
        titleRow.addView(TextView(this).apply {
            text = card.icon; textSize = 20f; setPadding(0, 0, dp(10), 0)
        })
        titleRow.addView(TextView(this).apply {
            text = card.title; textSize = 16f; setTypeface(null, Typeface.BOLD)
            setTextColor(ContextCompat.getColor(this@MainActivity, R.color.text_main))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        titleRow.addView(chevron)

        val summary = TextView(this).apply {
            text = card.summary; textSize = 12.5f
            setTextColor(ContextCompat.getColor(this@MainActivity, R.color.text_sub))
            setPadding(0, dp(6), 0, 0)
        }

        val cardView = com.google.android.material.card.MaterialCardView(this).apply {
            radius = dp(14).toFloat()
            cardElevation = dp(2).toFloat()
            setCardBackgroundColor(ContextCompat.getColor(this@MainActivity, R.color.card_bg))
            setContentPadding(dp(16), dp(14), dp(16), dp(14))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, 0, dp(10)) }
        }
        val inner = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        inner.addView(titleRow); inner.addView(summary); inner.addView(content)
        cardView.addView(inner)

        if (isPerm) {
            permCards.add(card); permContent.add(content)
            val status = TextView(this).apply {
                textSize = 13f; setPadding(0, dp(8), 0, 0)
            }
            content.addView(status)
            val btn = Button(this).apply {
                text = if (isGranted(card.permission!!)) "已授权 · 点开查看" else "授权查看"
                textSize = 13f
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, dp(8), 0, 0) }
            }
            btn.setOnClickListener {
                if (isGranted(card.permission!!)) fillPerm(card, content)
                else permLauncher.launch(arrayOf(card.permission))
            }
            content.addView(btn)
            updatePermStatus(card, content)
        }

        var expanded = false
        cardView.setOnClickListener {
            expanded = !expanded
            content.visibility = if (expanded) View.VISIBLE else View.GONE
            chevron.text = if (expanded) "▴" else "▾"
            if (expanded && !isPerm) fill(card, content)          // 被动/高级：展开时实时读取
            if (expanded && isPerm && isGranted(card.permission!!)) fillPerm(card, content)
        }
        root.addView(cardView)
    }

    /* ---------- 危险滥用卡片 ---------- */
    private fun addAbuseCard(a: AbuseCase) {
        val cardView = com.google.android.material.card.MaterialCardView(this).apply {
            radius = dp(14).toFloat(); cardElevation = dp(2).toFloat()
            strokeColor = ContextCompat.getColor(this@MainActivity, R.color.danger)
            strokeWidth = dp(1)
            setCardBackgroundColor(ContextCompat.getColor(this@MainActivity, R.color.danger_soft))
            setContentPadding(dp(16), dp(14), dp(16), dp(14))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, 0, dp(10)) }
        }
        val inner = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        val titleRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        titleRow.addView(TextView(this).apply { text = a.icon; textSize = 20f; setPadding(0, 0, dp(10), 0) })
        titleRow.addView(TextView(this).apply {
            text = a.permission; textSize = 16f; setTypeface(null, Typeface.BOLD)
            setTextColor(ContextCompat.getColor(this@MainActivity, R.color.danger))
        })
        inner.addView(titleRow)

        inner.addView(kv("你以为是：", a.pretend))
        inner.addView(kv("实际可能：", a.abuse, bold = false, color = R.color.danger))
        inner.addView(kv("自查方法：", a.checkTip, color = R.color.passive))
        cardView.addView(inner)
        root.addView(cardView)
    }

    private fun kv(label: String, value: String, bold: Boolean = true, color: Int = R.color.text_main): TextView =
        TextView(this).apply {
            text = if (bold) "$label $value" else "$label\n$value"
            textSize = 13f; setLineSpacing(dp(2).toFloat(), 1f)
            setTextColor(ContextCompat.getColor(this@MainActivity, color))
            if (bold) setTypeface(null, Typeface.BOLD)
            setPadding(0, dp(8), 0, 0)
        }

    /* ---------- 底部 ---------- */
    private fun addFooter(text: String) {
        root.addView(TextView(this).apply {
            setText(text); textSize = 12f
            setTextColor(ContextCompat.getColor(this@MainActivity, R.color.text_sub))
            setPadding(dp(4), dp(16), dp(4), 0)
        })
    }

    private fun addPrivacyPledge() {
        val card = com.google.android.material.card.MaterialCardView(this).apply {
            radius = dp(14).toFloat(); cardElevation = 0f
            setCardBackgroundColor(0xFFEEF6EF.toInt())
            setContentPadding(dp(16), dp(14), dp(16), dp(14))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, dp(20), 0, 0) }
        }
        card.addView(TextView(this).apply {
            text = getString(R.string.privacy_pledge); textSize = 12.5f
            setLineSpacing(dp(2).toFloat(), 1f)
            setTextColor(0xFF1B5E20.toInt())
        })
        root.addView(card)
    }

    /* ---------- 权限辅助 ---------- */
    private fun isGranted(perm: String): Boolean = when (perm) {
        "QUERY_ALL_PACKAGES" -> true   // 安装时自动生效的特殊权限
        else -> ContextCompat.checkSelfPermission(this, perm) == PackageManager.PERMISSION_GRANTED
    }

    private fun refreshPermissionCards() {
        permCards.zip(permContent).forEach { (c, v) -> updatePermStatus(c, v); fillPerm(c, v) }
    }

    private fun updatePermStatus(card: SignalCard, content: LinearLayout) {
        val s = content.getChildAt(0) as? TextView ?: return
        s.text = "当前状态：${if (isGranted(card.permission!!)) "已授权 ✓" else "未授权"}"
        s.setTextColor(ContextCompat.getColor(this,
            if (isGranted(card.permission!!)) R.color.passive else R.color.text_sub))
    }

    private fun fillPerm(card: SignalCard, content: LinearLayout) {
        // 移除旧的填充内容（保留 status 和 button）
        while (content.childCount > 2) content.removeViewAt(2)
        card.loader(this).forEach { content.addView(itemView(it)) }
    }

    private fun fill(card: SignalCard, content: LinearLayout) {
        content.removeAllViews()
        try {
            val items = card.loader(this)
            if (items.isEmpty()) {
                content.addView(itemView(com.geekhub.peekscope.model.SignalItem(
                    "暂无数据", "这一项在当前设备上没有返回内容",
                    "可能是系统限制或当前状态为空，其它卡片不受影响。"
                )))
            } else {
                items.forEach { content.addView(itemView(it)) }
            }
        } catch (t: Throwable) {
            content.addView(itemView(com.geekhub.peekscope.model.SignalItem(
                "读取失败", t.javaClass.simpleName + ": " + (t.message ?: "未知错误"),
                "异常已被捕获，应用不会崩溃，也不会上传任何内容。"
            )))
        }
    }

    /* ---------- 信号条目视图 ---------- */
    private fun itemView(item: com.geekhub.peekscope.model.SignalItem): View {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                setColor(ContextCompat.getColor(this@MainActivity, R.color.value_bg))
                cornerRadius = dp(10).toFloat()
            }
            setPadding(dp(12), dp(8), dp(12), dp(8))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, dp(8), 0, 0) }
        }
        box.addView(TextView(this).apply {
            text = "${item.name}:  ${item.value}"; textSize = 13.5f
            setTextColor(ContextCompat.getColor(this@MainActivity, R.color.text_main))
            setTypeface(null, Typeface.BOLD)
        })
        item.note?.let {
            box.addView(TextView(this).apply {
                text = "· $it"; textSize = 11.5f
                setTextColor(ContextCompat.getColor(this@MainActivity, R.color.text_sub))
                setPadding(0, dp(3), 0, 0)
            })
        }
        return box
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
    private fun argb(color: Int, alpha: Int) = android.graphics.Color.argb(alpha,
        android.graphics.Color.red(color), android.graphics.Color.green(color), android.graphics.Color.blue(color))
}

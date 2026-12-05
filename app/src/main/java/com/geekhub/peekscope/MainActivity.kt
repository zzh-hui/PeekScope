package com.geekhub.peekscope

import android.Manifest
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.database.Cursor
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.provider.CallLog
import android.provider.ContactsContract
import android.provider.Settings
import android.provider.Telephony
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.geekhub.peekscope.data.AbuseCases
import com.geekhub.peekscope.model.AbuseCase
import com.geekhub.peekscope.model.Sections
import com.geekhub.peekscope.model.SignalCard
import com.geekhub.peekscope.model.SignalItem
import com.geekhub.peekscope.model.SpecialCard
import com.geekhub.peekscope.providers.AdvancedProviders
import com.geekhub.peekscope.providers.PassiveProviders
import com.geekhub.peekscope.providers.PermissionProviders
import com.geekhub.peekscope.providers.SpecialProviders
import com.geekhub.peekscope.services.CaptureStore
import com.geekhub.peekscope.services.NotificationCaptureService
import com.geekhub.peekscope.services.OverlayDemoService
import com.geekhub.peekscope.services.ScreenTextAccessibilityService
import com.geekhub.peekscope.ui.AudioMeter
import com.geekhub.peekscope.ui.IconBadgeView

class MainActivity : AppCompatActivity() {

    private lateinit var root: LinearLayout
    private lateinit var audioMeter: AudioMeter

    private val permLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { refreshPermissionCards() }

    private val permCards = mutableListOf<SignalCard>()
    private val permContent = mutableListOf<LinearLayout>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        root = findViewById(R.id.rootList)
        audioMeter = AudioMeter(this) { level -> runOnUiThread { onAudioLevel(level) } }

        addHeader()
        addSection(Sections.PASSIVE, Sections.PASSIVE_SUB, R.color.passive)
        PassiveProviders.all().forEach { addSignalCard(it, R.color.passive) }

        addSection(Sections.NEED_PERM, Sections.NEED_PERM_SUB, R.color.needperm)
        PermissionProviders.all().forEach { addSignalCard(it, R.color.needperm) }

        addSection(Sections.SPECIAL, Sections.SPECIAL_SUB, R.color.danger)
        SpecialProviders.all().forEach { addSpecialCard(it) }

        addSection(Sections.ADVANCED, Sections.ADVANCED_SUB, R.color.advanced)
        AdvancedProviders.all().forEach { addSignalCard(it, R.color.advanced) }

        addSection(Sections.DEMO, Sections.DEMO_SUB, R.color.demo)
        addDemoCards()

        addSection(Sections.DANGER, Sections.DANGER_SUB, R.color.danger)
        AbuseCases.all().forEach { addAbuseCard(it) }
        addFooter(AbuseCases.footer())
        addPrivacyPledge()
    }

    override fun onDestroy() {
        audioMeter.stop()
        super.onDestroy()
    }

    /* ---------- 顶部 ---------- */
    private fun addHeader() {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                setColor(ContextCompat.getColor(this@MainActivity, R.color.header_bg))
                cornerRadius = dp(18).toFloat()
            }
            setPadding(dp(18), dp(20), dp(18), dp(18))
        }
        box.addView(IconBadgeView(this).apply {
            key = "eye"; tint = Color.WHITE
            layoutParams = LinearLayout.LayoutParams(dp(46), dp(46))
        })
        box.addView(TextView(this).apply {
            text = "窥镜 PeekScope"
            textSize = 26f; setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE); setPadding(0, dp(12), 0, 0)
        })
        box.addView(TextView(this).apply {
            text = "安卓隐私透视镜 · 2.0.0"
            textSize = 13f; setTextColor(0xFFC7D2FE.toInt())
            setPadding(0, dp(2), 0, 0)
        })
        box.addView(TextView(this).apply {
            text = getString(R.string.intro_body)
            textSize = 13.5f; setLineSpacing(dp(3).toFloat(), 1f)
            setTextColor(0xFFE0E7FF.toInt()); setPadding(0, dp(14), 0, 0)
        })
        root.addView(box)
    }

    /* ---------- 分组标题 ---------- */
    private fun addSection(title: String, sub: String, colorRes: Int) {
        val c = ContextCompat.getColor(this, colorRes)
        val band = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                setColor(argb(c, 0x14)); cornerRadius = dp(14).toFloat()
            }
            setPadding(dp(16), dp(14), dp(16), dp(14))
        }
        band.addView(TextView(this).apply {
            text = title; textSize = 16.5f; setTypeface(null, Typeface.BOLD); setTextColor(c)
        })
        band.addView(TextView(this).apply {
            text = sub; textSize = 12.5f
            setTextColor(ContextCompat.getColor(this@MainActivity, R.color.text_sub))
            setPadding(0, dp(4), 0, 0)
        })
        root.addView(LinearLayout(this).apply {
            setPadding(0, dp(16), 0, dp(4)); addView(band)
        })
    }

    /* ---------- 信号卡片 ---------- */
    private fun addSignalCard(card: SignalCard, colorRes: Int) {
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; visibility = View.GONE
        }
        val isPerm = card.permission != null
        val chevron = TextView(this).apply { text = "+"; textSize = 18f }

        val titleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
        }
        titleRow.addView(IconBadgeView(this).apply {
            key = card.icon
            tint = ContextCompat.getColor(this@MainActivity, colorRes)
            layoutParams = LinearLayout.LayoutParams(dp(38), dp(38)).apply { setMargins(0, 0, dp(12), 0) }
        })
        titleRow.addView(TextView(this).apply {
            text = card.title; textSize = 15.5f; setTypeface(null, Typeface.BOLD)
            setTextColor(ContextCompat.getColor(this@MainActivity, R.color.text_main))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        titleRow.addView(chevron)

        val summary = TextView(this).apply {
            text = card.summary; textSize = 12.5f
            setTextColor(ContextCompat.getColor(this@MainActivity, R.color.text_sub))
            setPadding(dp(50), dp(6), 0, 0)
        }

        val cardView = baseCard().apply {
            strokeColor = argb(ContextCompat.getColor(this@MainActivity, colorRes), 0x22)
            strokeWidth = dp(1)
        }
        val inner = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        inner.addView(titleRow); inner.addView(summary); inner.addView(content)
        cardView.addView(inner)

        if (isPerm) {
            permCards.add(card); permContent.add(content)
            content.addView(TextView(this).apply { textSize = 12.5f; setPadding(dp(8), dp(8), 0, 0) })
            val btn = Button(this).apply {
                text = if (isGranted(card.permission!!)) "已授权 · 点开查看" else "授权查看"
                textSize = 13f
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
            chevron.text = if (expanded) "−" else "+"
            if (expanded && !isPerm) fill(card, content)
            if (expanded && isPerm && isGranted(card.permission!!)) fillPerm(card, content)
        }
        root.addView(cardView)
    }

    /* ---------- 特殊权限卡片 ---------- */
    private fun addSpecialCard(s: SpecialCard) {
        val card = baseCard().apply {
            strokeColor = ContextCompat.getColor(this@MainActivity, R.color.danger)
            strokeWidth = dp(1)
        }
        val inner = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        row.addView(IconBadgeView(this).apply {
            key = s.icon; tint = ContextCompat.getColor(this@MainActivity, R.color.danger)
            layoutParams = LinearLayout.LayoutParams(dp(38), dp(38)).apply { setMargins(0, 0, dp(12), 0) }
        })
        row.addView(TextView(this).apply {
            text = s.title; textSize = 15.5f; setTypeface(null, Typeface.BOLD)
            setTextColor(ContextCompat.getColor(this@MainActivity, R.color.text_main))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        inner.addView(row)
        inner.addView(TextView(this).apply {
            text = s.summary; textSize = 12.5f; setPadding(dp(50), dp(6), 0, 0)
            setTextColor(ContextCompat.getColor(this@MainActivity, R.color.text_sub))
        })
        val status = TextView(this).apply { textSize = 12.5f; setPadding(dp(50), dp(8), 0, 0) }
        inner.addView(status)
        val go = Button(this).apply { text = "去设置页查看 / 开启"; textSize = 13f }
        go.setOnClickListener {
            try { startActivity(SpecialProviders.settingIntent(this@MainActivity, s.settingAction)) }
            catch (_: Throwable) { Toast.makeText(this@MainActivity, s.hint, Toast.LENGTH_LONG).show() }
        }
        inner.addView(go)
        fun refresh() {
            val on = s.granted()
            status.text = if (on) "当前状态：已开启" else "当前状态：未开启"
            status.setTextColor(ContextCompat.getColor(this@MainActivity,
                if (on) R.color.passive else R.color.danger))
        }
        refresh()
        card.addView(inner)
        root.addView(card)
    }

    /* ---------- 实战演示卡片 ---------- */
    private fun addDemoCards() {
        addDemoCard("通知监听", "bell", "开启「通知使用权」后，点下方按钮读取刚捕获的其他 App 通知正文。") { out ->
            val btn = Button(this).apply { text = "读取捕获的通知"; textSize = 13f }
            btn.setOnClickListener {
                if (!notificationAccessGranted()) {
                    startActivity(SpecialProviders.settingIntent(this, Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                } else {
                    fillResults(out, CaptureStore.notifications.map {
                        SignalItem("${it.time} ${it.pkg}", it.title, it.text)
                    }, "还没有捕获到通知。现在去别的 App 收一条验证码，再回来点这个按钮。")
                }
            }
            out.addView(btn)
        }

        addDemoCard("屏幕文字抓取", "accessibility", "开启无障碍服务后，App 能读取当前界面的文字节点——包括你以为安全的输入框。") { out ->
            val btn = Button(this).apply { text = "读取已抓取的屏幕文字"; textSize = 13f }
            btn.setOnClickListener {
                if (!accessibilityGranted()) {
                    startActivity(SpecialProviders.settingIntent(this, Settings.ACTION_ACCESSIBILITY_SETTINGS))
                } else {
                    fillResults(out, CaptureStore.screenText.mapIndexed { i, t ->
                        SignalItem("#${i + 1}", t, null)
                    }, "还没读到文字。开启后切到别的 App 看一段文字，再回来点按钮。")
                }
            }
            out.addView(btn)
        }

        addDemoCard("悬浮窗钓鱼", "overlay", "拿到悬浮窗权限后，App 可以盖住任何界面。这里生成一个带演示标记的假登录框。") { out ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            row.addView(Button(this).apply {
                text = "弹出假登录框"; textSize = 13f
                setOnClickListener {
                    if (!Settings.canDrawOverlays(this@MainActivity)) {
                        startActivity(SpecialProviders.settingIntent(this@MainActivity, Settings.ACTION_MANAGE_OVERLAY_PERMISSION))
                    } else startService(Intent(this@MainActivity, OverlayDemoService::class.java))
                }
            })
            row.addView(Button(this).apply {
                text = "关闭"; textSize = 13f
                setOnClickListener {
                    stopService(Intent(this@MainActivity, OverlayDemoService::class.java))
                }
            })
            out.addView(row)
            out.addView(TextView(this).apply {
                text = "演示框明确标注了「隐私演示」，不保存、不上传任何输入。真实攻击不会给你这个标记。"
                textSize = 12f; setPadding(0, dp(8), 0, 0)
                setTextColor(ContextCompat.getColor(this@MainActivity, R.color.text_sub))
            })
        }

        addDemoCard("麦克风实时音量", "wave", "授权后立刻读取麦克风振幅。你看到的数字，恶意 App 同样能拿到——而且不必让你知道。") { out ->
            if (!isGranted(Manifest.permission.RECORD_AUDIO)) {
                out.addView(Button(this).apply {
                    text = "授权麦克风"; textSize = 13f
                    setOnClickListener { permLauncher.launch(arrayOf(Manifest.permission.RECORD_AUDIO)) }
                })
            } else {
                val bar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply { max = 100 }
                val label = TextView(this).apply { text = "当前音量：0%"; textSize = 13f; setPadding(0, dp(6), 0, 0) }
                val btn = Button(this).apply { text = "开始监听"; textSize = 13f }
                btn.setOnClickListener {
                    if (audioMeter.isRunning) { audioMeter.stop(); btn.text = "开始监听" }
                    else {
                        if (audioMeter.start()) btn.text = "停止监听"
                        else Toast.makeText(this, "请先授权麦克风", Toast.LENGTH_SHORT).show()
                    }
                }
                out.addView(btn); out.addView(bar); out.addView(label)
                audioBars = Pair(bar, label)
            }
        }

        addDemoCard("短信验证码读取", "sms", "读取最近三条短信。银行验证码就长这样——拿到它就能接管你的账号。") { out ->
            val btn = Button(this).apply { text = "读取最近三条短信"; textSize = 13f }
            btn.setOnClickListener {
                if (!isGranted(Manifest.permission.READ_SMS)) {
                    permLauncher.launch(arrayOf(Manifest.permission.READ_SMS))
                } else {
                    val items = mutableListOf<SignalItem>()
                    try {
                        contentResolver.query(Telephony.Sms.CONTENT_URI,
                            arrayOf("address", "body", "date"), null, null, "date DESC")?.use { c ->
                            var n = 0
                            while (c.moveToNext() && n < 3) {
                                items.add(SignalItem(c.getString(0), c.getString(1), "读取时间：" + java.text.DateFormat.getDateTimeInstance().format(java.util.Date(c.getLong(2)))))
                                n++
                            }
                        }
                    } catch (e: Throwable) { items.add(SignalItem("读取失败", e.message ?: "未知错误")) }
                    fillResults(out, items, "本机没有短信，或系统限制了读取。")
                }
            }
            out.addView(btn)
        }

        addDemoCard("关系图谱：通讯录 + 通话记录", "contacts", "把联系人和通话记录并排看：谁、什么时候、聊了多久，关系网一目了然。") { out ->
            val btn = Button(this).apply { text = "生成关系样例"; textSize = 13f }
            btn.setOnClickListener {
                val items = mutableListOf<SignalItem>()
                try {
                    contentResolver.query(ContactsContract.Contacts.CONTENT_URI, null, null, null, null)?.use { c ->
                        var n = 0
                        while (c.moveToNext() && n < 3) {
                            items.add(SignalItem("联系人", c.getString(c.getColumnIndexOrThrow(ContactsContract.Contacts.DISPLAY_NAME)) ?: "", null))
                            n++
                        }
                    }
                    contentResolver.query(CallLog.Calls.CONTENT_URI, null, null, null, "date DESC")?.use { c ->
                        var n = 0
                        while (c.moveToNext() && n < 3) {
                            val num = c.getString(c.getColumnIndexOrThrow(CallLog.Calls.NUMBER)) ?: ""
                            val dur = c.getInt(c.getColumnIndexOrThrow(CallLog.Calls.DURATION))
                            items.add(SignalItem("通话", "$num · ${dur} 秒", null))
                            n++
                        }
                    }
                } catch (e: Throwable) { items.add(SignalItem("读取失败", e.message ?: "需要通讯录与通话记录权限")) }
                if (!isGranted(Manifest.permission.READ_CONTACTS) || !isGranted(Manifest.permission.READ_CALL_LOG)) {
                    permLauncher.launch(arrayOf(Manifest.permission.READ_CONTACTS, Manifest.permission.READ_CALL_LOG))
                } else fillResults(out, items, "暂无通讯录或通话记录。")
            }
            out.addView(btn)
        }

        addDemoCard("剪贴板内容", "clipboard", "你复制的收货地址、验证码、密码，都可能被前台 App 直接读走。") { out ->
            val btn = Button(this).apply { text = "读取剪贴板"; textSize = 13f }
            btn.setOnClickListener {
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val value = try { cm.primaryClip?.getItemAt(0)?.text?.toString().orEmpty() } catch (_: Throwable) { "" }
                fillResults(out, listOf(SignalItem("当前剪贴板", value.ifEmpty { "空 / 系统拒绝读取" },
                    "Android 10+ 仅前台应用可读，但你的 App 在前台时它照样能读到。")), "无内容")
            }
            out.addView(btn)
        }
    }

    private fun addDemoCard(title: String, iconKey: String, summary: String, build: (LinearLayout) -> Unit) {
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; visibility = View.GONE }
        val card = baseCard().apply {
            strokeColor = argb(ContextCompat.getColor(this@MainActivity, R.color.demo), 0x55)
            strokeWidth = dp(1)
        }
        val inner = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        row.addView(IconBadgeView(this).apply {
            key = iconKey; tint = ContextCompat.getColor(this@MainActivity, R.color.demo)
            layoutParams = LinearLayout.LayoutParams(dp(38), dp(38)).apply { setMargins(0, 0, dp(12), 0) }
        })
        row.addView(TextView(this).apply {
            text = title; textSize = 15.5f; setTypeface(null, Typeface.BOLD)
            setTextColor(ContextCompat.getColor(this@MainActivity, R.color.text_main))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        val mark = TextView(this).apply { text = "+"; textSize = 18f }
        row.addView(mark)
        inner.addView(row)
        inner.addView(TextView(this).apply {
            text = summary; textSize = 12.5f; setPadding(dp(50), dp(6), 0, 0)
            setTextColor(ContextCompat.getColor(this@MainActivity, R.color.text_sub))
        })
        inner.addView(content)
        card.addView(inner)

        var expanded = false
        card.setOnClickListener {
            expanded = !expanded
            content.visibility = if (expanded) View.VISIBLE else View.GONE
            mark.text = if (expanded) "−" else "+"
            if (expanded && content.childCount == 0) build(content)
        }
        root.addView(card)
    }

    private fun fillResults(out: LinearLayout, items: List<SignalItem>, emptyText: String) {
        while (out.childCount > 1) out.removeViewAt(1)
        if (items.isEmpty()) {
            out.addView(TextView(this).apply {
                text = emptyText; textSize = 12.5f; setPadding(dp(8), dp(10), 0, 0)
                setTextColor(ContextCompat.getColor(this@MainActivity, R.color.text_sub))
            })
        } else items.forEach { out.addView(itemView(it)) }
    }

    /* ---------- 危险滥用卡片 ---------- */
    private fun addAbuseCard(a: AbuseCase) {
        val card = baseCard().apply {
            strokeColor = ContextCompat.getColor(this@MainActivity, R.color.danger)
            strokeWidth = dp(1)
            setCardBackgroundColor(ContextCompat.getColor(this@MainActivity, R.color.danger_soft))
        }
        val inner = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        row.addView(IconBadgeView(this).apply {
            key = a.icon; tint = ContextCompat.getColor(this@MainActivity, R.color.danger)
            layoutParams = LinearLayout.LayoutParams(dp(38), dp(38)).apply { setMargins(0, 0, dp(12), 0) }
        })
        row.addView(TextView(this).apply {
            text = a.permission; textSize = 15.5f; setTypeface(null, Typeface.BOLD)
            setTextColor(ContextCompat.getColor(this@MainActivity, R.color.danger))
        })
        inner.addView(row)
        inner.addView(kv("你以为是：", a.pretend))
        inner.addView(kv("实际可能：", a.abuse, bold = false, color = R.color.danger))
        inner.addView(kv("自查方法：", a.checkTip, color = R.color.passive))
        card.addView(inner)
        root.addView(card)
    }

    private fun kv(label: String, value: String, bold: Boolean = true, color: Int = R.color.text_main): TextView =
        TextView(this).apply {
            text = if (bold) "$label $value" else "$label\n$value"
            textSize = 13f; setLineSpacing(dp(2).toFloat(), 1f)
            setTextColor(ContextCompat.getColor(this@MainActivity, color))
            if (bold) setTypeface(null, Typeface.BOLD)
            setPadding(dp(50), dp(8), 0, 0)
        }

    /* ---------- 底部 ---------- */
    private fun addFooter(text: String) {
        root.addView(TextView(this).apply {
            this.text = text; textSize = 12f
            setTextColor(ContextCompat.getColor(this@MainActivity, R.color.text_sub))
            setPadding(dp(4), dp(16), dp(4), 0)
        })
    }

    private fun addPrivacyPledge() {
        val card = baseCard().apply {
            setCardBackgroundColor(ContextCompat.getColor(this@MainActivity, R.color.pledge_bg))
            strokeColor = ContextCompat.getColor(this@MainActivity, R.color.passive)
            strokeWidth = dp(1)
        }
        card.addView(TextView(this).apply {
            text = getString(R.string.privacy_pledge); textSize = 12.5f
            setLineSpacing(dp(2).toFloat(), 1f)
            setTextColor(ContextCompat.getColor(this@MainActivity, R.color.pledge_text))
        })
        root.addView(card)
    }

    private fun baseCard() = com.google.android.material.card.MaterialCardView(this).apply {
        radius = dp(14).toFloat(); cardElevation = dp(1).toFloat()
        setCardBackgroundColor(ContextCompat.getColor(this@MainActivity, R.color.card_bg))
        setContentPadding(dp(14), dp(14), dp(14), dp(14))
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { setMargins(0, 0, 0, dp(10)) }
    }

    /* ---------- 权限辅助 ---------- */
    private fun isGranted(perm: String): Boolean = when (perm) {
        "QUERY_ALL_PACKAGES" -> true
        else -> ContextCompat.checkSelfPermission(this, perm) == PackageManager.PERMISSION_GRANTED
    }

    private fun notificationAccessGranted(): Boolean =
        Settings.Secure.getString(contentResolver, "enabled_notification_listeners").orEmpty().contains(packageName)

    private fun accessibilityGranted(): Boolean =
        Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty().contains(packageName)

    private fun refreshPermissionCards() {
        permCards.zip(permContent).forEach { (c, v) -> updatePermStatus(c, v); fillPerm(c, v) }
    }

    private fun updatePermStatus(card: SignalCard, content: LinearLayout) {
        val s = content.getChildAt(0) as? TextView ?: return
        s.text = "当前状态：${if (isGranted(card.permission!!)) "已授权" else "未授权"}"
        s.setTextColor(ContextCompat.getColor(this,
            if (isGranted(card.permission!!)) R.color.passive else R.color.text_sub))
    }

    private fun fillPerm(card: SignalCard, content: LinearLayout) {
        while (content.childCount > 2) content.removeViewAt(2)
        try {
            val items = card.loader(this)
            if (items.isEmpty()) content.addView(itemView(SignalItem("暂无数据", "当前设备没有返回内容", null)))
            else items.forEach { content.addView(itemView(it)) }
        } catch (t: Throwable) {
            content.addView(itemView(SignalItem("读取失败", t.javaClass.simpleName + ": " + (t.message ?: ""), null)))
        }
    }

    private fun fill(card: SignalCard, content: LinearLayout) {
        content.removeAllViews()
        try {
            val items = card.loader(this)
            if (items.isEmpty()) content.addView(itemView(SignalItem("暂无数据", "当前设备没有返回内容", null)))
            else items.forEach { content.addView(itemView(it)) }
        } catch (t: Throwable) {
            content.addView(itemView(SignalItem("读取失败", t.javaClass.simpleName + ": " + (t.message ?: ""), null)))
        }
    }

    private var audioBars: Pair<ProgressBar, TextView>? = null
    private fun onAudioLevel(level: Int) {
        audioBars?.let { (bar, label) ->
            bar.progress = level
            label.text = "当前音量：$level%"
        }
    }

    /* ---------- 信号条目视图 ---------- */
    private fun itemView(item: SignalItem): View {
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
            text = item.name; textSize = 11.5f
            setTextColor(ContextCompat.getColor(this@MainActivity, R.color.text_sub))
        })
        box.addView(TextView(this).apply {
            text = item.value; textSize = 13.5f
            setTextColor(ContextCompat.getColor(this@MainActivity, R.color.text_main))
            setTypeface(null, Typeface.BOLD); setPadding(0, dp(2), 0, 0)
        })
        item.note?.let {
            box.addView(TextView(this).apply {
                text = it; textSize = 11.5f
                setTextColor(ContextCompat.getColor(this@MainActivity, R.color.text_sub))
                setPadding(0, dp(3), 0, 0)
            })
        }
        return box
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
    private fun argb(color: Int, alpha: Int) = Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))
}

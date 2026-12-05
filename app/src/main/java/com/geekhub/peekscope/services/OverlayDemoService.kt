package com.geekhub.peekscope.services

import android.annotation.SuppressLint
import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import android.text.InputType

/**
 * 悬浮窗钓鱼演示：拿到 SYSTEM_ALERT_WINDOW 后，App 可以在任何其他 App 之上绘制。
 * 这里故意显示一个带「演示」标记的假登录框，点击登录只弹提示，不保存、不上传任何输入。
 */
class OverlayDemoService : Service() {

    private var overlay: View? = null

    override fun onBind(intent: Intent?): IBinder? = null

    @SuppressLint("InflateParams")
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_CLOSE) { stopSelf(); return START_NOT_STICKY }
        if (!Settings.canDrawOverlays(this)) { stopSelf(); return START_NOT_STICKY }
        if (overlay != null) return START_STICKY

        val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val density = resources.displayMetrics.density
        fun dp(v: Int) = (v * density).toInt()

        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#FFF8F8"))
                cornerRadius = dp(16).toFloat()
                setStroke(dp(2), Color.parseColor("#DC2626"))
            }
            setPadding(dp(20), dp(18), dp(20), dp(18))
        }

        panel.addView(TextView(this).apply {
            text = "隐私演示 · 假登录框"
            textSize = 18f
            setTextColor(Color.parseColor("#B91C1C"))
            setTypeface(null, android.graphics.Typeface.BOLD)
        })
        panel.addView(TextView(this).apply {
            text = "悬浮窗权限可以让 App 盖住任何界面。真实攻击会把它伪装成银行或微信的登录页。\n本演示不会保存、不会上传你输入的任何内容。"
            textSize = 13f
            setTextColor(Color.parseColor("#4B5563"))
            setPadding(0, dp(8), 0, dp(12))
        })

        val account = EditText(this).apply { hint = "账号（演示用，请勿输入真实密码）"; textSize = 14f }
        val password = EditText(this).apply { hint = "密码（演示用，请勿输入真实密码）"; textSize = 14f; inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD }
        panel.addView(account); panel.addView(password)

        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(12), 0, 0) }
        row.addView(Button(this).apply {
            text = "模拟登录"; textSize = 13f
            setOnClickListener {Toast.makeText(this@OverlayDemoService, "演示：真实攻击此刻就会把输入内容上传；本演示不会读取或保存", Toast.LENGTH_LONG).show()}
        })
        row.addView(Button(this).apply {
            text = "关闭"; textSize = 13f
            setOnClickListener { stopSelf() }
        })
        panel.addView(row)

        val params = WindowManager.LayoutParams(
            dp(320), WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            android.graphics.PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = dp(80)
        }
        wm.addView(panel, params)
        overlay = panel
        return START_STICKY
    }

    override fun onDestroy() {
        overlay?.let {
            try { (getSystemService(WINDOW_SERVICE) as WindowManager).removeView(it) } catch (_: Throwable) {}
        }
        overlay = null
        super.onDestroy()
    }

    companion object {
        const val ACTION_CLOSE = "com.geekhub.peekscope.CLOSE_OVERLAY"
    }
}

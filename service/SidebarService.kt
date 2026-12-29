package com.gameboost.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.IBinder
import android.provider.Settings
import android.view.*
import android.widget.*
import com.gameboost.data.AppSettings
import com.gameboost.engine.ChargingEngine
import com.gameboost.engine.NetworkEngine
import com.gameboost.shizuku.ShizukuManager
import kotlinx.coroutines.*

class SidebarService : Service() {
    private var wm: WindowManager? = null
    private var view: View? = null
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        if (!Settings.canDrawOverlays(this)) { stopSelf(); return }
        wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        addSidebar()
    }

    private fun addSidebar() {
        val ctx = this
        val root = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xCC000000.toInt())
            setPadding(16, 16, 16, 16)
        }

        val title = TextView(ctx).apply {
            text = "⚡ GameBoost"
            setTextColor(0xFFFFFFFF.toInt())
            textSize = 14f
            setPadding(0, 0, 0, 8)
        }
        root.addView(title)

        fun btn(label: String, onClick: () -> Unit) {
            val b = Button(ctx).apply {
                text = label
                textSize = 12f
                setOnClickListener { onClick() }
            }
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 4 }
            root.addView(b, lp)
        }

        btn("🎮 Performance Mode") {
            ShizukuManager.run("cmd game set --mode 1")
        }
        btn("❄ AI Cooling: Toggle") {
            AppSettings.setCooling(ctx, !AppSettings.isCooling(ctx))
        }
        btn("🔌 Bypass Charge: Toggle") {
            val v = !AppSettings.isBypass(ctx)
            AppSettings.setBypass(ctx, v)
            if (v) ChargingEngine.enable() else ChargingEngine.disable()
        }
        btn("🌐 Fast DNS: Toggle") {
            val v = !AppSettings.isDnsFast(ctx)
            AppSettings.setDnsFast(ctx, v)
            if (v) NetworkEngine.enableFastDns() else NetworkEngine.disableFastDns()
        }
        btn("📶 Ping test") {
            scope.launch {
                val ms = NetworkEngine.pingShell()
                Toast.makeText(ctx, "Ping: $ms ms", Toast.LENGTH_SHORT).show()
            }
        }
        btn("❌ Close Sidebar") { stopSelf() }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 32; y = 200
        }

        // drag
        root.setOnTouchListener(object : View.OnTouchListener {
            var initX = 0; var initY = 0; var touchX = 0f; var touchY = 0f
            override fun onTouch(v: View?, e: MotionEvent): Boolean {
                when (e.action) {
                    MotionEvent.ACTION_DOWN -> {
                        initX = params.x; initY = params.y
                        touchX = e.rawX; touchY = e.rawY
                    }
                    MotionEvent.ACTION_MOVE -> {
                        params.x = initX + (e.rawX - touchX).toInt()
                        params.y = initY + (e.rawY - touchY).toInt()
                        wm?.updateViewLayout(view, params)
                    }
                    else -> return true
                }
                return true
            }
        })

        view = root
        wm?.addView(root, params)
    }

    override fun onDestroy() {
        view?.let { wm?.removeView(it) }
        scope.cancel()
        super.onDestroy()
    }
}

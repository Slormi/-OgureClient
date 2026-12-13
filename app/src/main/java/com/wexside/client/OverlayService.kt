package com.wexside.client

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Foreground-сервис с тремя плавающими окнами:
 *  1. Armor HUD (перетаскивается пальцем)
 *  2. Меню клиента (скрыто, открывается пузырём "W", тянется за верхнюю полоску)
 *  3. Пузырь "W" (тап = показать/скрыть меню, перетаскивается)
 */
class OverlayService : Service() {

    companion object {
        const val ACTION_STOP = "com.wexside.client.STOP"
        private const val CHANNEL = "wexside_overlay"
        private const val NOTIF_ID = 1
    }

    private lateinit var wm: WindowManager
    private val owner = OverlayOwner()
    private val vm = ClientViewModel()
    private val views = mutableListOf<View>()
    private var menuFrame: View? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        owner.start()
        FakeDataProvider.start()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startAsForeground() // обязательно сразу после startForegroundService
        if (intent?.action == ACTION_STOP || !Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (views.isEmpty()) {
            addHud()
            addMenu()
            addBubble()
            ClientRepository.update { it.copy(overlayRunning = true) }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        views.forEach { runCatching { wm.removeView(it) } }
        views.clear()
        owner.stop()
        ClientRepository.update { it.copy(overlayRunning = false) }
        super.onDestroy()
    }

    // ---------- окна ----------

    private fun addHud() {
        val lp = params(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, dp(12), dp(12))
        val frame = DragFrame(this, wm, lp, Int.MAX_VALUE)
        frame.addView(composeView {
            val s by vm.state.collectAsState()
            ArmorHud(s.armor)
        })
        wm.addView(frame, lp)
        views += frame
    }

    private fun addMenu() {
        val dm = resources.displayMetrics
        val w = minOf(dp(540), (dm.widthPixels * 0.92f).toInt())
        val h = minOf(dp(320), (dm.heightPixels * 0.9f).toInt())
        val lp = params(w, h, (dm.widthPixels - w) / 2, (dm.heightPixels - h) / 2)
        val frame = DragFrame(this, wm, lp, dp(28)) // тянуть можно только за верхнюю полоску
        frame.addView(composeView {
            MenuScreen(vm, Modifier.fillMaxSize(), onClose = { toggleMenu() })
        })
        frame.visibility = View.GONE
        wm.addView(frame, lp)
        views += frame
        menuFrame = frame
    }

    private fun addBubble() {
        val lp = params(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, dp(12), dp(120))
        val frame = DragFrame(this, wm, lp, Int.MAX_VALUE)
        frame.addView(composeView {
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(Purple).clickable { toggleMenu() },
                contentAlignment = Alignment.Center
            ) { Txt("W", 18, Color.White, FontWeight.Bold) }
        })
        wm.addView(frame, lp)
        views += frame
    }

    private fun toggleMenu() {
        menuFrame?.let { it.visibility = if (it.visibility == View.VISIBLE) View.GONE else View.VISIBLE }
    }

    // ---------- helpers ----------

    private fun composeView(content: @androidx.compose.runtime.Composable () -> Unit) = ComposeView(this).apply {
        setViewTreeLifecycleOwner(owner)
        setViewTreeSavedStateRegistryOwner(owner)
        setViewTreeViewModelStoreOwner(owner)
        setContent(content)
    }

    private fun params(w: Int, h: Int, x: Int, y: Int) = WindowManager.LayoutParams(
        w, h,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
        PixelFormat.TRANSLUCENT
    ).apply {
        gravity = Gravity.TOP or Gravity.START
        this.x = x
        this.y = y
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).roundToInt()

    private fun startAsForeground() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "Wexside overlay", NotificationManager.IMPORTANCE_LOW)
        )
        val stopPi = PendingIntent.getService(
            this, 0,
            Intent(this, OverlayService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE
        )
        @Suppress("DEPRECATION")
        val n = Notification.Builder(this, CHANNEL)
            .setContentTitle("Wexside Client (demo)")
            .setContentText("Overlay is running")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Stop", stopPi)
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, n)
        }
    }
}

/** Lifecycle/SavedState/ViewModelStore для ComposeView вне Activity. */
private class OverlayOwner : LifecycleOwner, SavedStateRegistryOwner, ViewModelStoreOwner {
    private val registry = LifecycleRegistry(this)
    private val controller = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle get() = registry
    override val savedStateRegistry: SavedStateRegistry get() = controller.savedStateRegistry
    override val viewModelStore = ViewModelStore()

    fun start() {
        controller.performAttach()
        controller.performRestore(null)
        registry.currentState = Lifecycle.State.RESUMED
    }

    fun stop() {
        registry.currentState = Lifecycle.State.DESTROYED
        viewModelStore.clear()
    }
}

/**
 * Контейнер окна: перехватывает движение пальца и двигает окно по rawX/rawY.
 * handlePx — высота зоны, за которую можно тянуть (Int.MAX_VALUE = всё окно).
 * Обычные тапы доходят до Compose-контента.
 */
private class DragFrame(
    ctx: Context,
    private val wm: WindowManager,
    private val lp: WindowManager.LayoutParams,
    private val handlePx: Int
) : FrameLayout(ctx) {

    private val slop = ViewConfiguration.get(ctx).scaledTouchSlop
    private var downX = 0f
    private var downY = 0f
    private var startX = 0
    private var startY = 0
    private var inHandle = false
    private var dragging = false

    override fun onInterceptTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = e.rawX; downY = e.rawY
                startX = lp.x; startY = lp.y
                inHandle = e.y <= handlePx
                dragging = false
            }
            MotionEvent.ACTION_MOVE -> {
                if (inHandle && !dragging && hypot(e.rawX - downX, e.rawY - downY) > slop) dragging = true
            }
        }
        return dragging
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (!dragging) return false
        when (e.actionMasked) {
            MotionEvent.ACTION_MOVE -> {
                lp.x = startX + (e.rawX - downX).roundToInt()
                lp.y = startY + (e.rawY - downY).roundToInt()
                wm.updateViewLayout(this, lp)
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> dragging = false
        }
        return true
    }
}

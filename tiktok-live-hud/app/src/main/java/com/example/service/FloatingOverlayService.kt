package com.example.service

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.core.app.NotificationCompat
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.MainActivity
import com.example.R
import com.example.stream.TikTokLiveManager
import com.example.ui.overlay.FloatingHudView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel

class FloatingOverlayService : Service() {

    private var windowManager: WindowManager? = null
    private var overlayComposeView: ComposeView? = null
    private var lifecycleOwner: OverlayLifecycleOwner? = null
    private val serviceScope = CoroutineScope(Dispatchers.Main)

    private lateinit var liveManager: TikTokLiveManager

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        liveManager = TikTokLiveManager.getInstance(this)
        startForegroundWithNotification()
        showOverlayView()
    }

    private fun startForegroundWithNotification() {
        val channelId = "tiktok_live_hud_channel"
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "TikTok Live HUD Overlay",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Активне плаваюче вікно статистики стріму TikTok"
            }
            notificationManager.createNotificationChannel(channel)
        }

        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification: Notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("TikTok Live HUD активний")
            .setContentText("Панель стріму відображається поверх екрана")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()

        startForeground(1001, notification)
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun showOverlayView() {
        if (overlayComposeView != null) return

        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager

        val layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            },
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 40
            y = 200
        }

        val owner = OverlayLifecycleOwner()
        owner.onCreate()
        owner.onStart()
        owner.onResume()
        lifecycleOwner = owner

        var savedX = 40
        var savedY = 200

        val composeView = ComposeView(this).apply {
            setViewTreeLifecycleOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)

            setContent {
                val streamState by liveManager.streamState.collectAsState()
                val settings by liveManager.settings.collectAsState()

                androidx.compose.runtime.LaunchedEffect(streamState.specialEffectState.stage) {
                    if (streamState.specialEffectState.stage != com.example.model.SpecialEffectStage.IDLE) {
                        layoutParams.width = WindowManager.LayoutParams.MATCH_PARENT
                        layoutParams.height = WindowManager.LayoutParams.MATCH_PARENT
                        layoutParams.x = 0
                        layoutParams.y = 0
                    } else {
                        layoutParams.width = WindowManager.LayoutParams.WRAP_CONTENT
                        layoutParams.height = WindowManager.LayoutParams.WRAP_CONTENT
                        layoutParams.x = savedX
                        layoutParams.y = savedY
                    }
                    try {
                        windowManager?.updateViewLayout(this@apply, layoutParams)
                    } catch (_: Exception) {}
                }

                androidx.compose.foundation.layout.Box {
                    FloatingHudView(
                        streamState = streamState,
                        settings = settings,
                        onToggleMute = { liveManager.toggleSoundMute() },
                        onSimulateRose = {
                            liveManager.onGiftReceived(
                                senderName = "Глядач_Лайв",
                                giftName = "Роза 🌹",
                                count = 1,
                                diamonds = 1
                            )
                        },
                        onSimulateLikes = { count ->
                            liveManager.onLikesReceived(count)
                        },
                        onOpenCustomization = {
                            val appIntent = Intent(context, MainActivity::class.java).apply {
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                                putExtra("open_settings", true)
                            }
                            context.startActivity(appIntent)
                        },
                        onCloseHud = {
                            stopSelf()
                        }
                    )

                    // Epic Special Gift Effect (Alarm + Sonic Boom + 1-min Whiteout Camera)
                    if (streamState.specialEffectState.stage != com.example.model.SpecialEffectStage.IDLE) {
                        com.example.ui.overlay.SpecialEffectOverlayView(
                            effectState = streamState.specialEffectState,
                            onCancelEffect = { liveManager.cancelSpecialEffect() }
                        )
                    }
                }
            }
        }

        // Enable dragging of the floating overlay across the screen
        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        var isDragging = false

        composeView.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = layoutParams.x
                    initialY = layoutParams.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    isDragging = false
                    false
                }
                MotionEvent.ACTION_MOVE -> {
                    val deltaX = (event.rawX - initialTouchX).toInt()
                    val deltaY = (event.rawY - initialTouchY).toInt()
                    if (Math.abs(deltaX) > 10 || Math.abs(deltaY) > 10) {
                        isDragging = true
                        layoutParams.x = initialX + deltaX
                        layoutParams.y = initialY + deltaY
                        savedX = layoutParams.x
                        savedY = layoutParams.y
                        try {
                            windowManager?.updateViewLayout(composeView, layoutParams)
                        } catch (_: Exception) {}
                    }
                    isDragging
                }
                else -> false
            }
        }

        try {
            windowManager?.addView(composeView, layoutParams)
            overlayComposeView = composeView
        } catch (e: Exception) {
            e.printStackTrace()
            stopSelf()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
        lifecycleOwner?.onPause()
        lifecycleOwner?.onStop()
        lifecycleOwner?.onDestroy()

        overlayComposeView?.let {
            try {
                windowManager?.removeView(it)
            } catch (_: Exception) {}
        }
        overlayComposeView = null
    }

    companion object {
        fun start(context: Context) {
            val intent = Intent(context, FloatingOverlayService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, FloatingOverlayService::class.java)
            context.stopService(intent)
        }
    }
}

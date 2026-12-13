package com.nexoraradar.ai.service

import android.annotation.SuppressLint
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.nexoraradar.ai.MainActivity
import com.nexoraradar.ai.NexoraApplication
import com.nexoraradar.ai.R
import com.nexoraradar.ai.domain.model.AnalysisResult
import com.nexoraradar.ai.domain.model.Classification
import com.nexoraradar.ai.domain.model.RadarState
import com.nexoraradar.ai.ui.components.CircularAiRadar
import com.nexoraradar.ai.ui.theme.CyanGlow
import com.nexoraradar.ai.ui.theme.NavyGlass
import com.nexoraradar.ai.ui.theme.PurpleGlow
import com.nexoraradar.ai.ui.theme.SignalBearish
import com.nexoraradar.ai.ui.theme.SignalBullish
import com.nexoraradar.ai.ui.theme.SignalSideways
import com.nexoraradar.ai.ui.theme.SignalWait
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Foreground Overlay Service displaying the compact 180dp x 230dp Floating AI Assistant.
 * Supports: Drag, Minimize, Expand, Close, Restore, Lock Position, Hide/Show.
 * Complies with Android 14+ foregroundServiceType="specialUse" and SYSTEM_ALERT_WINDOW checks.
 */
class FloatingRadarOverlayService : LifecycleService(), SavedStateRegistryOwner {

    companion object {
        const val ACTION_START = "com.nexoraradar.ai.action.START_OVERLAY"
        const val ACTION_STOP = "com.nexoraradar.ai.action.STOP_OVERLAY"
        const val ACTION_TOGGLE_HIDE = "com.nexoraradar.ai.action.TOGGLE_HIDE"
        const val EXTRA_OPEN_ANALYSIS = "open_detailed_analysis"
        private const val NOTIFICATION_ID = 4109

        fun start(context: Context) {
            if (!Settings.canDrawOverlays(context)) return
            val intent = Intent(context, FloatingRadarOverlayService::class.java).apply {
                action = ACTION_START
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, FloatingRadarOverlayService::class.java))
        }
    }

    private val savedStateController = SavedStateRegistryController.create(this)
    override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var windowManager: WindowManager
    private var overlayView: ComposeView? = null
    private lateinit var layoutParams: WindowManager.LayoutParams

    override fun onCreate() {
        super.onCreate()
        savedStateController.performRestore(null)
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        startForegroundCompat()
        attachOverlayWindow()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        when (intent?.action) {
            ACTION_STOP -> {
                serviceScope.launch {
                    (application as NexoraApplication).container.preferencesRepository
                        .updateFloatingState(enabled = false)
                }
                stopSelf()
            }
            ACTION_TOGGLE_HIDE -> {
                serviceScope.launch {
                    val prefs = (application as NexoraApplication).container.preferencesRepository
                    prefs.updateFloatingState(hidden = false)
                }
            }
        }
        return START_STICKY
    }

    private fun startForegroundCompat() {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, FloatingRadarOverlayService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE
        )

        val notification: Notification = NotificationCompat.Builder(this, NexoraApplication.CHANNEL_OVERLAY_SERVICE)
            .setContentTitle(getString(R.string.notification_service_title))
            .setContentText(getString(R.string.notification_service_body))
            .setSmallIcon(R.drawable.ic_nexora_radar)
            .setContentIntent(openAppIntent)
            .addAction(0, "Close Overlay", stopIntent)
            .setOngoing(true)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachOverlayWindow() {
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }

        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 48
            y = 220
        }

        val app = application as NexoraApplication
        var isLocked = false

        serviceScope.launch {
            app.container.preferencesRepository.settingsFlow.collect { settings ->
                isLocked = settings.floatingLocked
            }
        }

        val view = ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@FloatingRadarOverlayService)
            setViewTreeSavedStateRegistryOwner(this@FloatingRadarOverlayService)

            var initialX = 0
            var initialY = 0
            var touchX = 0f
            var touchY = 0f

            setOnTouchListener { _, event ->
                if (isLocked) return@setOnTouchListener false
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        initialX = layoutParams.x
                        initialY = layoutParams.y
                        touchX = event.rawX
                        touchY = event.rawY
                        false
                    }
                    MotionEvent.ACTION_MOVE -> {
                        layoutParams.x = initialX + (event.rawX - touchX).toInt()
                        layoutParams.y = initialY + (event.rawY - touchY).toInt()
                        windowManager.updateViewLayout(this, layoutParams)
                        true
                    }
                    else -> false
                }
            }

            setContent {
                val settings by app.container.preferencesRepository.settingsFlow.collectAsState(
                    initial = com.nexoraradar.ai.data.local.UserSettings()
                )
                val analysis by app.container.repository.latestResult.collectAsState(initial = null)

                if (settings.floatingHidden) {
                    // Compact restore pill tab when hidden
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(NavyGlass.copy(alpha = 0.85f))
                            .border(1.dp, CyanGlow, CircleShape)
                            .clickable {
                                serviceScope.launch {
                                    app.container.preferencesRepository.updateFloatingState(hidden = false)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        CircularAiRadar(
                            state = analysis?.radarState ?: RadarState.IDLE,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                } else if (settings.floatingMinimized) {
                    // Minimized 70dp Circular AI Radar bubble
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .alpha(settings.floatingOpacityPct / 100f)
                            .clip(CircleShape)
                            .background(NavyGlass)
                            .border(1.5.dp, CyanGlow, CircleShape)
                            .clickable {
                                serviceScope.launch {
                                    app.container.preferencesRepository.updateFloatingState(minimized = false)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        CircularAiRadar(
                            state = analysis?.radarState ?: RadarState.IDLE,
                            modifier = Modifier.size(66.dp)
                        )
                    }
                } else {
                    FloatingPanelContent(
                        analysis = analysis,
                        selectedSymbol = settings.selectedSymbol,
                        timeframeCode = settings.selectedTimeframe.code,
                        isLocked = settings.floatingLocked,
                        opacity = settings.floatingOpacityPct / 100f,
                        onOpenDetails = {
                            val intent = Intent(this@FloatingRadarOverlayService, MainActivity::class.java).apply {
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                                putExtra(EXTRA_OPEN_ANALYSIS, true)
                            }
                            startActivity(intent)
                        },
                        onToggleLock = {
                            serviceScope.launch {
                                app.container.preferencesRepository.updateFloatingState(locked = !settings.floatingLocked)
                            }
                        },
                        onMinimize = {
                            serviceScope.launch {
                                app.container.preferencesRepository.updateFloatingState(minimized = true)
                            }
                        },
                        onHide = {
                            serviceScope.launch {
                                app.container.preferencesRepository.updateFloatingState(hidden = true)
                            }
                        },
                        onClose = {
                            serviceScope.launch {
                                app.container.preferencesRepository.updateFloatingState(enabled = false)
                                stopSelf()
                            }
                        }
                    )
                }
            }
        }

        overlayView = view
        windowManager.addView(view, layoutParams)
    }

    override fun onDestroy() {
        overlayView?.let {
            runCatching { windowManager.removeView(it) }
        }
        overlayView = null
        serviceScope.cancel()
        super.onDestroy()
    }
}

@Composable
private fun FloatingPanelContent(
    analysis: AnalysisResult?,
    selectedSymbol: String,
    timeframeCode: String,
    isLocked: Boolean,
    opacity: Float,
    onOpenDetails: () -> Unit,
    onToggleLock: () -> Unit,
    onMinimize: () -> Unit,
    onHide: () -> Unit,
    onClose: () -> Unit
) {
    val classification = analysis?.classification ?: Classification.WAIT
    val radarState = analysis?.radarState ?: RadarState.ANALYZING
    val signalColor = when (classification) {
        Classification.BULLISH -> SignalBullish
        Classification.BEARISH -> SignalBearish
        Classification.SIDEWAYS -> SignalSideways
        Classification.WAIT -> SignalWait
    }
    val timeText = analysis?.analysisCompletedTimestampMs?.let {
        SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(it))
    } ?: "--:--:--"

    Column(
        modifier = Modifier
            .width(180.dp)
            .height(230.dp)
            .alpha(opacity)
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xEB081126), Color(0xF2040814))
                )
            )
            .border(
                width = 1.25.dp,
                brush = Brush.linearGradient(listOf(CyanGlow, PurpleGlow)),
                shape = RoundedCornerShape(20.dp)
            )
            .clickable { onOpenDetails() }
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Control Strip (Lock, Hide, Minimize, Close)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "NEXORA RADAR AI",
                color = CyanGlow,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                IconButton(onClick = onToggleLock, modifier = Modifier.size(20.dp)) {
                    Icon(
                        imageVector = if (isLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                        contentDescription = "Lock",
                        tint = if (isLocked) PurpleGlow else Color(0xFF94A3B8),
                        modifier = Modifier.size(12.dp)
                    )
                }
                IconButton(onClick = onHide, modifier = Modifier.size(20.dp)) {
                    Icon(Icons.Default.VisibilityOff, "Hide", tint = Color(0xFF94A3B8), modifier = Modifier.size(12.dp))
                }
                IconButton(onClick = onMinimize, modifier = Modifier.size(20.dp)) {
                    Icon(Icons.Default.Remove, "Minimize", tint = Color(0xFF94A3B8), modifier = Modifier.size(12.dp))
                }
                IconButton(onClick = onClose, modifier = Modifier.size(20.dp)) {
                    Icon(Icons.Default.Close, "Close", tint = Color(0xFFF87171), modifier = Modifier.size(12.dp))
                }
            }
        }

        // 70dp Circular AI Radar
        CircularAiRadar(
            state = radarState,
            modifier = Modifier.size(70.dp)
        )

        // Classification Output
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (radarState == RadarState.ANALYZING) "ANALYZING..." else classification.name,
                color = if (radarState == RadarState.ANALYZING) CyanGlow else signalColor,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "$selectedSymbol  ·  $timeframeCode",
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        // Data Status & Last Analysis Timestamp
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = analysis?.feedType?.name ?: "CHECKING",
                color = Color(0xFF94A3B8),
                fontSize = 9.sp
            )
            Text(
                text = timeText,
                color = Color(0xFFCBD5E1),
                fontSize = 9.sp
            )
        }
    }
}

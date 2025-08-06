package com.example.splitruner

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.view.*
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.*
import java.util.concurrent.TimeUnit
import kotlin.math.abs

class FloatingStopwatchService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var floatingView: View
    private lateinit var timerTextView: TextView
    private lateinit var params: WindowManager.LayoutParams
    private lateinit var splitsContainer: LinearLayout

    private val job = SupervisorJob()
    private val scope = CoroutineScope(Dispatchers.Default + job)
    private var timerJob: Job? = null // Referência para a corrotina do timer
    private var startTime: Long = 0
    private var isTimerStarted = false

    private var milestones: List<Milestone> = emptyList()
    private var currentMilestoneIndex: Int = 0

    private val NOTIFICATION_CHANNEL_ID = "StopwatchChannel"
    private val NOTIFICATION_ID = 1

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        startAsForeground()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.hasExtra("MILESTONE_LIST") == true) {
            val receivedMilestones = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableArrayListExtra("MILESTONE_LIST", Milestone::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableArrayListExtra("MILESTONE_LIST")
            }
            this.milestones = receivedMilestones ?: emptyList()

            if (!::floatingView.isInitialized) {
                setupFloatingView()
                setupTouchListener()
            }
            populateMilestoneList()
        }
        return START_NOT_STICKY
    }

    private fun startAsForeground() {
        // ... (código da notificação sem alterações)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(NOTIFICATION_CHANNEL_ID, "Cronômetro", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
        val notification: Notification = NotificationCompat.Builder(this, NOTIFICATION_CHANNEL_ID)
            .setContentTitle("MyLiveSplit Ativo")
            .setSmallIcon(R.mipmap.ic_launcher)
            .build()
        startForeground(NOTIFICATION_ID, notification)
    }

    private fun setupFloatingView() {
        floatingView = LayoutInflater.from(this).inflate(R.layout.floating_widget_layout, null)
        val layoutFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else WindowManager.LayoutParams.TYPE_PHONE
        params = WindowManager.LayoutParams(WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT, layoutFlag, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT)
        params.gravity = Gravity.TOP or Gravity.START
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        windowManager.addView(floatingView, params)
        timerTextView = floatingView.findViewById(R.id.tvTimer)
        splitsContainer = floatingView.findViewById(R.id.llSplitsContainer)

        // NOVO: Configura o clique do botão de reset
        val resetButton = floatingView.findViewById<ImageButton>(R.id.btnReset)
        resetButton.setOnClickListener {
            resetRun()
        }
    }

    // NOVO: Função completa para resetar a corrida
    private fun resetRun() {
        // Para o timer
        isTimerStarted = false
        timerJob?.cancel()

        // Reseta as variáveis
        currentMilestoneIndex = 0
        timerTextView.text = "00:00.00"

        // Limpa os tempos e destaques da lista de splits
        for (i in 0 until splitsContainer.childCount) {
            val splitView = splitsContainer.getChildAt(i)
            val timeView = splitView.findViewById<TextView>(R.id.tvSplitTime)
            timeView.text = "--:--.--"
            splitView.setBackgroundColor(Color.TRANSPARENT)
        }
    }

    private fun populateMilestoneList() {
        // ... (código sem alterações)
        splitsContainer.removeAllViews()
        milestones.forEach { milestone ->
            val splitView = LayoutInflater.from(this).inflate(R.layout.floating_split_item, splitsContainer, false)
            val imageView = splitView.findViewById<ImageView>(R.id.ivSplitMilestoneImage)
            val nameView = splitView.findViewById<TextView>(R.id.tvSplitMilestoneName)

            nameView.text = milestone.name
            if (!milestone.imageUri.isNullOrEmpty()) {
                imageView.setImageURI(Uri.parse(milestone.imageUri))
            } else {
                imageView.setImageResource(R.mipmap.ic_launcher)
            }
            splitsContainer.addView(splitView)
        }
    }

    private fun setupTouchListener() {
        // ... (código sem alterações)
        var initialX = 0; var initialY = 0
        var initialTouchX = 0f; var initialTouchY = 0f

        floatingView.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x; initialY = params.y
                    initialTouchX = event.rawX; initialTouchY = event.rawY
                    return@setOnTouchListener true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = initialX + (event.rawX - initialTouchX).toInt()
                    params.y = initialY + (event.rawY - initialTouchY).toInt()
                    windowManager.updateViewLayout(floatingView, params)
                    return@setOnTouchListener true
                }
                MotionEvent.ACTION_UP -> {
                    if (abs(event.rawX - initialTouchX) < 5 && abs(event.rawY - initialTouchY) < 5) {
                        if (!isTimerStarted) {
                            startStopwatch()
                        } else {
                            saveNextSplitTime()
                        }
                    }
                    return@setOnTouchListener true
                }
            }
            return@setOnTouchListener false
        }
    }

    private fun saveNextSplitTime() {
        // ... (código sem alterações)
        if (currentMilestoneIndex >= splitsContainer.childCount) return

        val splitTime = timerTextView.text.toString()
        val splitView = splitsContainer.getChildAt(currentMilestoneIndex)
        val timeView = splitView.findViewById<TextView>(R.id.tvSplitTime)

        splitView.setBackgroundColor(Color.parseColor("#55FFFFFF"))
        timeView.text = splitTime

        if (currentMilestoneIndex > 0) {
            val previousSplitView = splitsContainer.getChildAt(currentMilestoneIndex - 1)
            previousSplitView.setBackgroundColor(Color.TRANSPARENT)
        }
        currentMilestoneIndex++
    }

    private fun startStopwatch() {
        startTime = System.currentTimeMillis()
        isTimerStarted = true
        // MUDANÇA: Guardamos a referência da corrotina para poder cancelá-la
        timerJob = scope.launch {
            while (isTimerStarted) {
                val elapsedMillis = System.currentTimeMillis() - startTime
                withContext(Dispatchers.Main) {
                    timerTextView.text = formatTime(elapsedMillis)
                }
                delay(100)
            }
        }
    }

    private fun formatTime(millis: Long): String {
        // ... (código sem alterações)
        val minutes = TimeUnit.MILLISECONDS.toMinutes(millis); val seconds = TimeUnit.MILLISECONDS.toSeconds(millis) % 60
        val hundredths = (millis / 10) % 100
        return String.format("%02d:%02d.%02d", minutes, seconds, hundredths)
    }

    override fun onDestroy() {
        // ... (código sem alterações)
        super.onDestroy()
        isTimerStarted = false
        job.cancel()
        if (::floatingView.isInitialized) {
            windowManager.removeView(floatingView)
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
    }
}
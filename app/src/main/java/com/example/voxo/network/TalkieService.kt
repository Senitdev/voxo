package com.example.voxo.network

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.wifi.WifiManager
import android.os.Binder
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class TalkieService : Service() {
    private var wakeLock: PowerManager.WakeLock? = null
    private var wifiLock: WifiManager.WifiLock? = null
    private val serviceJob = SupervisorJob()
    private val serviceScope = CoroutineScope(Dispatchers.Main + serviceJob)

    val audioNetworkManager by lazy { AudioNetworkManager(this) }
    private val NOTIFICATION_ID = 101
    private val CHANNEL_ID = "talkie_service_channel"

    inner class TalkieBinder : Binder() {
        fun getService(): TalkieService = this@TalkieService
    }

    private val binder = TalkieBinder()

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    // --- LE CHANGEMENT MAJEUR EST ICI ---
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            "START_SERVICE" -> {
                val myPhone = intent.getStringExtra("MY_PHONE") ?: ""
                val targetPhone = intent.getStringExtra("TARGET_PHONE") ?: ""
                startForegroundService(myPhone, targetPhone)
            }
            "STOP_SERVICE"  -> shutdownService()
        }
        return START_NOT_STICKY
    }

    private fun startForegroundService(myPhone: String, targetPhone: String) {
        // Sécurité : évite de relancer les verrous si le service tourne déjà
        if (wakeLock?.isHeld == true) return

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Talkie-Walkie Actif")
            .setContentText("En attente de messages vocaux...")
            .setSmallIcon(android.R.drawable.stat_notify_chat)
            .setOngoing(true)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "TalkieWalkie::WakeLock").apply {
            acquire(30 * 60 * 1000L) // Garde le CPU éveillé
        }

        val wifiManager = getSystemService(Context.WIFI_SERVICE) as WifiManager
        wifiLock = wifiManager.createWifiLock(WifiManager.WIFI_MODE_FULL_HIGH_PERF, "TalkieWalkie::WifiLock").apply {
            acquire() // Garde le Wi-Fi performant
        }

        // On lance la connexion réseau au serveur Go
        audioNetworkManager.connect(myPhone,targetPhone)
        //audioNetworkManager.connect("772237911","785178303")
    }

    // Cette méthode éteint proprement l'application sans laisser de fuites
    private fun shutdownService() {
        audioNetworkManager.disconnect()

        if (wakeLock?.isHeld == true) wakeLock?.release()
        if (wifiLock?.isHeld == true) wifiLock?.release()
        wakeLock = null
        wifiLock = null

        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Service de Talkie-Walkie",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        // Sécurité ultime au cas où l'application est balayée (swipe-close)
        audioNetworkManager.disconnect()
        if (wakeLock?.isHeld == true) wakeLock?.release()
        if (wifiLock?.isHeld == true) wifiLock?.release()
        serviceJob.cancel()
        super.onDestroy()
    }
}
package com.example.berfin_nu

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.os.PowerManager

class TransferForegroundService : Service() {
  companion object {
    const val CHANNEL_ID = "berfin_transfer"
    const val NOTIF_ID = 40423

    private const val EXTRA_TITLE = "title"
    private const val EXTRA_BODY = "body"

    fun start(ctx: Context, title: String?, body: String?) {
      val i = Intent(ctx, TransferForegroundService::class.java)
      if (!title.isNullOrBlank()) {
        i.putExtra(EXTRA_TITLE, title)
      }
      if (!body.isNullOrBlank()) {
        i.putExtra(EXTRA_BODY, body)
      }
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        ctx.startForegroundService(i)
      } else {
        ctx.startService(i)
      }
    }

    fun stop(ctx: Context) {
      val i = Intent(ctx, TransferForegroundService::class.java)
      ctx.stopService(i)
    }
  }

  private var wakeLock: PowerManager.WakeLock? = null

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    ensureChannel()
    val title = intent?.getStringExtra(EXTRA_TITLE)?.trim().takeUnless { it.isNullOrEmpty() } ?: "Transferring"
    val body = intent?.getStringExtra(EXTRA_BODY)?.trim().takeUnless { it.isNullOrEmpty() } ?: "File transfer in progress"
    try {
      startForeground(NOTIF_ID, buildNotification(title, body))
    } catch (_: Throwable) {
      try {
        stopSelf()
      } catch (_: Throwable) {}
      return START_NOT_STICKY
    }
    acquireWakeLock()
    return START_STICKY
  }

  private fun ensureChannel() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val existing = nm.getNotificationChannel(CHANNEL_ID)
    if (existing != null) return
    val ch = NotificationChannel(CHANNEL_ID, "Transfers", NotificationManager.IMPORTANCE_MIN)
    ch.description = "Keep file transfers running"
    ch.setShowBadge(false)
    nm.createNotificationChannel(ch)
  }

  private fun buildNotification(title: String, body: String): Notification {
    val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      Notification.Builder(this, CHANNEL_ID)
    } else {
      Notification.Builder(this)
    }

    return builder
      .setContentTitle(title)
      .setContentText(body)
      .setSmallIcon(android.R.drawable.stat_sys_download)
      .setOngoing(true)
      .build()
  }

  private fun acquireWakeLock() {
    if (wakeLock?.isHeld == true) return
    try {
      val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
      val wl = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "berfin:transfer")
      wl.setReferenceCounted(false)
      wl.acquire()
      wakeLock = wl
    } catch (_: Throwable) {}
  }

  private fun releaseWakeLock() {
    try {
      wakeLock?.let {
        if (it.isHeld) {
          it.release()
        }
      }
    } catch (_: Throwable) {}
    wakeLock = null
  }

  override fun onDestroy() {
    try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        stopForeground(STOP_FOREGROUND_REMOVE)
      } else {
        @Suppress("DEPRECATION")
        stopForeground(true)
      }
    } catch (_: Throwable) {}
    releaseWakeLock()
    super.onDestroy()
  }
}

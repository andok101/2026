package com.example.berfin_nu

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder

class CallForegroundService : Service() {
  companion object {
    const val CHANNEL_ID = "berfin_call"
    const val NOTIF_ID = 40422

    fun start(ctx: Context) {
      val i = Intent(ctx, CallForegroundService::class.java)
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        ctx.startForegroundService(i)
      } else {
        ctx.startService(i)
      }
    }

    fun stop(ctx: Context) {
      val i = Intent(ctx, CallForegroundService::class.java)
      ctx.stopService(i)
    }
  }

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    ensureChannel()
    startForeground(NOTIF_ID, buildNotification())
    return START_STICKY
  }

  private fun ensureChannel() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val existing = nm.getNotificationChannel(CHANNEL_ID)
    if (existing != null) return
    val ch = NotificationChannel(CHANNEL_ID, "Call", NotificationManager.IMPORTANCE_LOW)
    ch.description = "Keep call audio active"
    ch.setShowBadge(false)
    nm.createNotificationChannel(ch)
  }

  private fun buildNotification(): Notification {
    val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      Notification.Builder(this, CHANNEL_ID)
    } else {
      Notification.Builder(this)
    }

    return builder
      .setContentTitle("Call")
      .setContentText("Call in progress")
      .setSmallIcon(android.R.drawable.stat_sys_phone_call)
      .setOngoing(true)
      .build()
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
    super.onDestroy()
  }
}

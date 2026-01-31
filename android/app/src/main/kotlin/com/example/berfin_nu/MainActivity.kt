package com.example.berfin_nu

import android.os.Build
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.view.WindowManager
import io.flutter.embedding.android.FlutterActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.MethodChannel

class MainActivity : FlutterActivity() {
  private val channelName = "berfin_nu/app"

  private fun setCallLockscreenEnabled(enabled: Boolean) {
    try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
        setShowWhenLocked(enabled)
        setTurnScreenOn(enabled)
      }
    } catch (_: Throwable) {}

    try {
      if (enabled) {
        window.addFlags(
          WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
            WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
            WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
        )
      } else {
        window.clearFlags(
          WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
            WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
            WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
        )
      }
    } catch (_: Throwable) {}
  }

  override fun configureFlutterEngine(flutterEngine: FlutterEngine) {
    super.configureFlutterEngine(flutterEngine)

    MethodChannel(flutterEngine.dartExecutor.binaryMessenger, channelName).setMethodCallHandler { call, result ->
      if (call.method == "setTransferService") {
        val args = call.arguments
        var enabled = false
        var title: String? = null
        var body: String? = null
        if (args is Map<*, *>) {
          enabled = (args["enabled"] as? Boolean) == true
          title = args["title"] as? String
          body = args["body"] as? String
        }
        try {
          if (enabled) {
            TransferForegroundService.start(applicationContext, title, body)
          } else {
            TransferForegroundService.stop(applicationContext)
          }
        } catch (_: Throwable) {}
        result.success(true)
        return@setMethodCallHandler
      }

      if (call.method == "setCallService") {
        val args = call.arguments
        var enabled = false
        if (args is Map<*, *>) {
          enabled = (args["enabled"] as? Boolean) == true
        }
        try {
          if (enabled) {
            CallForegroundService.start(applicationContext)
          } else {
            CallForegroundService.stop(applicationContext)
          }
        } catch (_: Throwable) {}
        result.success(true)
        return@setMethodCallHandler
      }

      if (call.method == "setOnlineService") {
        val args = call.arguments
        var enabled = false
        if (args is Map<*, *>) {
          enabled = (args["enabled"] as? Boolean) == true
        }
        try {
          if (enabled) {
            OnlineForegroundService.start(applicationContext)
          } else {
            OnlineForegroundService.stop(applicationContext)
          }
        } catch (_: Throwable) {}
        result.success(true)
        return@setMethodCallHandler
      }

      if (call.method == "setCallLockscreen") {
        val args = call.arguments
        var enabled = false
        if (args is Map<*, *>) {
          enabled = (args["enabled"] as? Boolean) == true
        }
        try {
          runOnUiThread {
            setCallLockscreenEnabled(enabled)
          }
        } catch (_: Throwable) {
          try {
            setCallLockscreenEnabled(enabled)
          } catch (_: Throwable) {}
        }
        result.success(true)
        return@setMethodCallHandler
      }

      if (call.method == "bringToFrontForCall") {
        try {
          val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
          val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
          val interactive = pm?.isInteractive == true
          val locked = km?.isKeyguardLocked == true
          if (interactive && !locked) {
            val intent = Intent(this, MainActivity::class.java)
            intent.addFlags(
              Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
            )
            startActivity(intent)
          }
        } catch (_: Throwable) {}
        result.success(true)
        return@setMethodCallHandler
      }
      result.notImplemented()
    }
  }
}

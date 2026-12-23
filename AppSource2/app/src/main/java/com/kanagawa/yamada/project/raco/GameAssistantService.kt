/*
 * Project Raco - Performance and Gaming Optimization Suite
 * Copyright (C) 2026 Kanagawa Yamada <albert.wesley.dion@gmail.com>
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package com.kanagawa.yamada.project.raco

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper

class GameAssistantService : Service() {
    private var gameSpaceOverlay: RacoGameAssistant? = null

    private val sharedPrefs by lazy {
        getSharedPreferences("raco_app_config", Context.MODE_PRIVATE)
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        promoteToForeground()
        Handler(Looper.getMainLooper()).post {
            gameSpaceOverlay = RacoGameAssistant(this).also {
                try {
                    it.preload()
                } catch (e: Exception) {
                    // Overlay permission may not be granted yet; show() will retry.
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.getStringExtra("action") == "hide") {
            sharedPrefs.edit().remove("last_overlay_package").apply()
            Handler(Looper.getMainLooper()).post {
                gameSpaceOverlay?.hide()
            }
            return START_STICKY
        }

        var pkg = intent?.getStringExtra("package") ?: ""
        if (intent == null) {
            // The system can restart a sticky service without the original intent.
            pkg = sharedPrefs.getString("last_overlay_package", "") ?: ""
        } else if (pkg.isNotEmpty()) {
            sharedPrefs.edit().putString("last_overlay_package", pkg).apply()
        }
        if (pkg.isNotEmpty()) {
            Handler(Looper.getMainLooper()).post {
                if (gameSpaceOverlay == null) {
                    gameSpaceOverlay = RacoGameAssistant(this)
                }
                try {
                    gameSpaceOverlay?.show(pkg)
                } catch (e: Exception) {
                    // Overlay permission may not be granted yet.
                }
            }
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        gameSpaceOverlay?.release()
    }

    private fun promoteToForeground() {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun buildNotification(): Notification {
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }
        return builder
            .setContentTitle("Project Raco Game Assistant")
            .setContentText("In-game overlay is active")
            .setSmallIcon(android.R.drawable.ic_menu_manage)
            .setOngoing(true)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Game Assistant",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Keeps the Game Assistant overlay alive"
                setShowBadge(false)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    companion object {
        private const val CHANNEL_ID = "raco_game_assistant"
        private const val NOTIFICATION_ID = 1
    }
}

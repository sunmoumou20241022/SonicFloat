package com.sonicfloat

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.WindowManager
import android.opengl.GLSurfaceView

class FloatingVisualizerService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var floatingView: GLSurfaceView
    private lateinit var renderer: VisualizerRenderer
    private lateinit var audioAnalyzer: AudioAnalyzer

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        startForeground(1, createNotification())

        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        // 创建 OpenGL 渲染器
        renderer = VisualizerRenderer()

        // 创建音频分析器
        audioAnalyzer = AudioAnalyzer(this)
        audioAnalyzer.start()

        // 创建悬浮窗 View
        floatingView = GLSurfaceView(this)
        floatingView.setEGLContextClientVersion(3)
        floatingView.setEGLConfigChooser(8, 8, 8, 8, 16, 0)
        floatingView.setRenderer(renderer)
        floatingView.renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY

        // 把频谱数据传给渲染器
        audioAnalyzer.onDataUpdate = { spectrum, beat ->
            renderer.updateAudioData(spectrum, beat)
        }

        // 添加悬浮窗
        val params = WindowManager.LayoutParams(
            300,  // 宽度
            300,  // 高度
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        )
        params.gravity = Gravity.TOP or Gravity.LEFT
        params.x = 100
        params.y = 100

        windowManager.addView(floatingView, params)
    }

    override fun onDestroy() {
        super.onDestroy()
        audioAnalyzer.stop()
        windowManager.removeView(floatingView)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                "sonic_float",
                "SonicFloat 服务",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun createNotification(): Notification {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, "sonic_float")
                .setContentTitle("SonicFloat")
                .setContentText("音乐可视化正在运行")
                .setSmallIcon(android.R.drawable.ic_media_play)
                .build()
        } else {
            Notification.Builder(this)
                .setContentTitle("SonicFloat")
                .setContentText("音乐可视化正在运行")
                .setSmallIcon(android.R.drawable.ic_media_play)
                .build()
        }
    }
}

package com.sonicfloat

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat

class MainActivity : ComponentActivity() {

    private var isServiceRunning = mutableStateOf(false)

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            startFloatingService()
        } else {
            Toast.makeText(this, "需要录音权限才能读取音频频谱", Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MainScreen(
                        isRunning = isServiceRunning.value,
                        onStart = { checkPermissionsAndStart() },
                        onStop = { stopFloatingService() },
                        onOpenOverlaySettings = { openOverlaySettings() }
                    )
                }
            }
        }
    }

    private fun checkPermissionsAndStart() {
        // 1. 检查悬浮窗权限
        if (!Settings.canDrawOverlays(this)) {
            openOverlaySettings()
            Toast.makeText(this, "请先开启悬浮窗权限", Toast.LENGTH_LONG).show()
            return
        }

        // 2. 检查录音权限
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            return
        }

        // 3. 权限都有，启动服务
        startFloatingService()
    }

    private fun startFloatingService() {
        val intent = Intent(this, FloatingVisualizerService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
        isServiceRunning.value = true
        Toast.makeText(this, "SonicFloat 已启动", Toast.LENGTH_SHORT).show()
    }

    private fun stopFloatingService() {
        val intent = Intent(this, FloatingVisualizerService::class.java)
        stopService(intent)
        isServiceRunning.value = false
        Toast.makeText(this, "SonicFloat 已停止", Toast.LENGTH_SHORT).show()
    }

    private fun openOverlaySettings() {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:$packageName")
        )
        startActivity(intent)
    }
}

@Composable
fun MainScreen(
    isRunning: Boolean,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onOpenOverlaySettings: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "🎵 SonicFloat",
            style = MaterialTheme.typography.headlineLarge
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "音乐节拍悬浮窗可视化",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "打开网易云音乐播放音乐，悬浮窗会跟着节拍跳动",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(32.dp))

        Button(
            onClick = onOpenOverlaySettings,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("开启悬浮窗权限")
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = if (isRunning) onStop else onStart,
            modifier = Modifier.fillMaxWidth(),
            colors = if (isRunning) {
                ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error
                )
            } else {
                ButtonDefaults.buttonColors()
            }
        ) {
            Text(if (isRunning) "停止" else "启动")
        }

        if (isRunning) {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "✅ 正在运行 — 打开网易云音乐试试",
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

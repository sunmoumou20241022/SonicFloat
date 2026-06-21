# SonicFloat 🎵

> 音乐节拍悬浮窗可视化 — 在网易云音乐播放音乐时，悬浮窗跟着节拍跳动

## 原理

```
网易云音乐播放音乐（音质无损）
    ↓
Android 系统音频输出
    ↓
AudioRecord 读取音频频谱
    ↓
OpenGL ES 渲染视觉效果
    ↓
悬浮窗覆盖在网易云上方
```

## 使用方法

1. 安装 APK
2. 打开 App → 开启悬浮窗权限 → 点击"启动"
3. 打开网易云音乐播放歌曲
4. 悬浮窗会跟着节拍跳动

## 权限说明

| 权限 | 用途 |
|------|------|
| SYSTEM_ALERT_WINDOW | 显示悬浮窗 |
| RECORD_AUDIO | 读取音频频谱 |
| FOREGROUND_SERVICE | 保持服务运行 |

## 技术栈

- Kotlin + Android SDK
- OpenGL ES 3.0（Fragment Shader）
- AudioRecord API
- Jetpack Compose

## 构建

```bash
./gradlew assembleDebug
```

APK 位置：`app/build/outputs/apk/debug/app-debug.apk`

## License

MIT

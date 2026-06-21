package com.sonicfloat

import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlin.math.sqrt

/**
 * 音频分析器：读取系统音频，计算 FFT 频谱，检测节拍
 */
class AudioAnalyzer(private val context: Context) {

    private val sampleRate = 44100
    private val bufferSize = AudioRecord.getMinBufferSize(
        sampleRate,
        AudioFormat.CHANNEL_IN_MONO,
        AudioFormat.ENCODING_PCM_16BIT
    )
    private var audioRecord: AudioRecord? = null
    private var isRunning = false
    private var thread: Thread? = null

    // 节拍检测状态
    private var bassEnergy = 0f
    private var bassHistory = FloatArray(30)  // 约0.5秒的历史
    private var historyIndex = 0

    /** 频谱数据 + 节拍回调 */
    var onDataUpdate: ((spectrum: FloatArray, beat: Boolean) -> Unit)? = null

    fun start() {
        if (isRunning) return

        try {
            audioRecord = AudioRecord(
                MediaRecorder.AudioSource.DEFAULT,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferSize
            )

            if (audioRecord?.state != AudioRecord.STATE_INITIALIZED) {
                // AudioRecord 初始化失败，用模拟数据
                startSimulated()
                return
            }

            audioRecord?.startRecording()
            isRunning = true

            thread = Thread {
                val buffer = ShortArray(bufferSize / 2)
                while (isRunning) {
                    val read = audioRecord?.read(buffer, 0, buffer.size) ?: 0
                    if (read > 0) {
                        // 转换为浮点数
                        val samples = FloatArray(read) { buffer[it] / 32768f }
                        // 计算 FFT
                        val spectrum = fft(samples)
                        // 检测节拍
                        val beat = detectBeat(spectrum)
                        // 回调
                        onDataUpdate?.invoke(spectrum, beat)
                    }
                    Thread.sleep(16)  // ~60fps
                }
            }
            thread?.start()
        } catch (e: SecurityException) {
            // 没有录音权限，用模拟数据
            startSimulated()
        }
    }

    fun stop() {
        isRunning = false
        thread?.interrupt()
        thread = null
        try {
            audioRecord?.stop()
            audioRecord?.release()
        } catch (_: Exception) {}
        audioRecord = null
    }

    /**
     * 简易 FFT（Cooley-Tukey）
     * 输入时域采样，输出频谱幅度（只取前半）
     */
    private fun fft(samples: FloatArray): FloatArray {
        val n = samples.size
        val spectrum = FloatArray(n / 2)

        // 简化版：用 DFT 计算前 64 个频率 bin（足够做可视化）
        val bins = minOf(64, spectrum.size)
        for (k in 0 until bins) {
            var real = 0f
            var imag = 0f
            for (i in 0 until n) {
                val angle = 2f * Math.PI.toFloat() * k * i / n
                real += samples[i] * kotlin.math.cos(angle)
                imag -= samples[i] * kotlin.math.sin(angle)
            }
            spectrum[k] = sqrt(real * real + imag * imag) / n
        }

        return spectrum
    }

    /**
     * 节拍检测：低频能量突变
     */
    private fun detectBeat(spectrum: FloatArray): Boolean {
        // 计算低频能量（前8个bin，约0-350Hz）
        var energy = 0f
        val bassBins = minOf(8, spectrum.size)
        for (i in 0 until bassBins) {
            energy += spectrum[i] * spectrum[i]
        }
        energy = sqrt(energy)

        // 平滑
        bassEnergy = bassEnergy * 0.9f + energy * 0.1f

        // 更新历史
        bassHistory[historyIndex % bassHistory.size] = bassEnergy
        historyIndex++

        // 计算历史平均
        var avg = 0f
        for (v in bassHistory) avg += v
        avg /= bassHistory.size

        // 当前能量 > 1.5倍平均 → 判定为节拍
        return bassEnergy > avg * 1.5f && bassEnergy > 0.01f
    }

    /**
     * 模拟数据模式（没有录音权限时用）
     * 生成正弦波模拟频谱，让可视化效果能展示
     */
    private fun startSimulated() {
        isRunning = true
        thread = Thread {
            var t = 0f
            while (isRunning) {
                val spectrum = FloatArray(64) { i ->
                    (kotlin.math.sin(t * (1 + i * 0.3f)) * 0.5f + 0.5f) *
                    (1f / (1 + i * 0.1f))  // 高频衰减
                }
                val beat = kotlin.math.sin(t * 2f) > 0.8f
                onDataUpdate?.invoke(spectrum, beat)
                t += 0.05f
                Thread.sleep(16)
            }
        }
        thread?.start()
    }
}

package com.sonicfloat

import android.opengl.GLES30
import android.opengl.GLSurfaceView
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer

/**
 * OpenGL ES 渲染器：音频驱动的3D视觉效果
 */
class VisualizerRenderer : GLSurfaceView.Renderer {

    private var program = 0
    private var spectrumBuffer = FloatArray(64)
    private var isBeat = false
    private var time = 0f
    private var lastTime = System.nanoTime()

    // Shader uniform locations
    private var timeHandle = 0
    private var spectrumHandle = 0
    private var beatHandle = 0
    private var resolutionHandle = 0

    fun updateAudioData(spectrum: FloatArray, beat: Boolean) {
        spectrumBuffer = spectrum
        isBeat = beat
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        // 编译 Shader
        val vertexShader = loadShader(GLES30.GL_VERTEX_SHADER, VERTEX_SHADER)
        val fragmentShader = loadShader(GLES30.GL_FRAGMENT_SHADER, FRAGMENT_SHADER)

        program = GLES30.glCreateProgram()
        GLES30.glAttachShader(program, vertexShader)
        GLES30.glAttachShader(program, fragmentShader)
        GLES30.glLinkProgram(program)

        // 获取 uniform 位置
        timeHandle = GLES30.glGetUniformLocation(program, "uTime")
        spectrumHandle = GLES30.glGetUniformLocation(program, "uSpectrum")
        beatHandle = GLES30.glGetUniformLocation(program, "uBeat")
        resolutionHandle = GLES30.glGetUniformLocation(program, "uResolution")

        // 创建全屏四边形顶点
        val vertices = floatArrayOf(
            -1f, -1f,
             1f, -1f,
            -1f,  1f,
             1f,  1f
        )
        val buffer = ByteBuffer.allocateDirect(vertices.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
        buffer.put(vertices)
        buffer.position(0)

        val vbo = IntArray(1)
        GLES30.glGenBuffers(1, vbo, 0)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbo[0])
        GLES30.glBufferData(
            GLES30.GL_ARRAY_BUFFER,
            vertices.size * 4,
            buffer,
            GLES30.GL_STATIC_DRAW
        )

        val posHandle = GLES30.glGetAttribLocation(program, "aPosition")
        GLES30.glEnableVertexAttribArray(posHandle)
        GLES30.glVertexAttribPointer(posHandle, 2, GLES30.GL_FLOAT, false, 0, 0)

        GLES30.glClearColor(0f, 0f, 0f, 0.7f)
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES30.glViewport(0, 0, width, height)
    }

    override fun onDrawFrame(gl: GL10?) {
        // 更新时间
        val now = System.nanoTime()
        val delta = (now - lastTime) / 1_000_000_000f
        lastTime = now
        time += delta

        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT)
        GLES30.glUseProgram(program)

        // 传入 uniform
        GLES30.glUniform1f(timeHandle, time)
        GLES30.glUniform1f(beatHandle, if (isBeat) 1f else 0f)

        // 传入频谱数据（最多64个）
        val spec = FloatArray(64)
        for (i in 0 until minOf(64, spectrumBuffer.size)) {
            spec[i] = spectrumBuffer[i]
        }
        GLES30.glUniform1fv(spectrumHandle, 64, spec, 0)
        GLES30.glUniform2f(resolutionHandle, 300f, 300f)

        // 画全屏四边形
        GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4)
    }

    private fun loadShader(type: Int, shaderCode: String): Int {
        val shader = GLES30.glCreateShader(type)
        GLES30.glShaderSource(shader, shaderCode)
        GLES30.glCompileShader(shader)
        return shader
    }

    companion object {
        private const val VERTEX_SHADER = """
            attribute vec2 aPosition;
            void main() {
                gl_Position = vec4(aPosition, 0.0, 1.0);
            }
        """

        private const val FRAGMENT_SHADER = """
            precision highp float;

            uniform float uTime;
            uniform float uSpectrum[64];
            uniform float uBeat;
            uniform vec2 uResolution;

            // 海浪地形效果
            float wave(vec2 uv, float freq, float amp, float speed) {
                float bass = uSpectrum[0] * 8.0;
                return sin(uv.x * freq + uTime * speed) * amp * (1.0 + bass)
                     + cos(uv.y * freq * 0.7 + uTime * speed * 0.8) * amp * 0.5 * (1.0 + bass);
            }

            void main() {
                vec2 uv = (gl_FragCoord.xy - uResolution * 0.5) / min(uResolution.x, uResolution.y);

                // 海浪高度
                float h = 0.0;
                for (int i = 0; i < 8; i++) {
                    float fi = float(i);
                    float specVal = uSpectrum[i * 4] * 5.0;
                    h += wave(uv, 3.0 + fi * 2.0, 0.05 + specVal * 0.03, 1.0 + fi * 0.5);
                }

                // 节拍脉冲
                h += uBeat * 0.15 * sin(length(uv) * 10.0 - uTime * 5.0);

                // 颜色：基于高度 + 频谱
                vec3 deepBlue = vec3(0.05, 0.1, 0.3);
                vec3 cyan = vec3(0.0, 0.8, 1.0);
                vec3 purple = vec3(0.6, 0.2, 1.0);
                vec3 white = vec3(1.0, 1.0, 1.0);

                float t = h * 3.0 + 0.5;
                vec3 col = mix(deepBlue, cyan, smoothstep(0.0, 0.5, t));
                col = mix(col, purple, smoothstep(0.5, 0.8, t));
                col = mix(col, white, smoothstep(0.9, 1.0, t) * uBeat);

                // 边缘暗化
                float vignette = 1.0 - length(uv) * 0.8;
                col *= vignette;

                // 背景透明
                float alpha = smoothstep(0.0, 0.05, vignette) * 0.85;

                gl_FragColor = vec4(col, alpha);
            }
        """
    }
}

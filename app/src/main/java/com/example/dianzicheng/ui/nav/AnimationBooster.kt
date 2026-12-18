package com.example.dianzicheng.ui.nav

import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.PerformanceHintManager
import android.os.Process
import android.view.Choreographer
import android.view.Window

/**
 * 转场动画提帧器（参考示范项目 Megurine）。
 *
 * 页面一镜到底转场期间，通过 PerformanceHintManager 向系统声明「需要高帧率」，
 * 并在支持的机型上临时把 Window 刷新率拉到屏幕最大值（120Hz/144Hz），
 * 让共享元素/缩放/模糊动画保持丝滑。转场结束自动恢复，不影响常态功耗。
 *
 * 所有 API 都有版本判断和 try-catch，低版本/不支持机型静默降级为普通帧率。
 */
object AnimationBooster {
    private const val STANDARD = 0
    private const val ELEVATED = 1
    private const val CRITICAL = 2

    private var manager: PerformanceHintManager? = null
    private var session: PerformanceHintManager.Session? = null
    private var targetNanos = 16_666_666L
    private var boostUntil = 0L
    private var level = STANDARD
    private var active = false

    private var window: Window? = null
    private var maxRefreshRate = 120f

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!active) return
            val current = session
            if (current != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val factor = when (level) {
                    CRITICAL -> 1.75f
                    ELEVATED -> 1.5f
                    else -> 1.25f
                }
                runCatching { current.reportActualWorkDuration((targetNanos * factor).toLong()) }
            }
            if (System.nanoTime() < boostUntil) {
                Choreographer.getInstance().postFrameCallback(this)
            } else {
                runCatching { current?.close() }
                session = null
                active = false
                resetFrameRate()
            }
        }
    }

    fun initialize(context: Context, window: Window? = null) {
        this.window = window
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            manager = context.getSystemService(PerformanceHintManager::class.java)
            val rate = manager?.preferredUpdateRateNanos ?: 0L
            if (rate > 0L) targetNanos = rate
        }
        val dm = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
        val fromDisplays = dm?.displays?.maxOfOrNull { it.refreshRate }?.takeIf { it > 0f }
        maxRefreshRate = (fromDisplays ?: 0f).coerceAtLeast(120f)
    }

    fun elevated(durationMs: Long = 600L) = boost(ELEVATED, durationMs)

    private fun boost(requestedLevel: Int, durationMs: Long) {
        val now = System.nanoTime()
        val until = now + durationMs * 1_000_000L
        if (active) {
            if (requestedLevel >= level) {
                level = requestedLevel
                boostUntil = maxOf(boostUntil, until)
            }
            return
        }
        level = requestedLevel
        boostUntil = until
        applyFrameRate()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && manager != null) {
            session = runCatching {
                manager?.createHintSession(intArrayOf(Process.myTid()), targetNanos)
            }.getOrNull()
        }
        active = true
        Choreographer.getInstance().postFrameCallback(frameCallback)
    }

    private fun applyFrameRate() {
        val w = window ?: return
        runCatching {
            val params = w.attributes
            val field = params.javaClass.getDeclaredField("frameRate")
            field.isAccessible = true
            field.setFloat(params, maxRefreshRate)
            w.attributes = params
        }
    }

    private fun resetFrameRate() {
        val w = window ?: return
        runCatching {
            val params = w.attributes
            val field = params.javaClass.getDeclaredField("frameRate")
            field.isAccessible = true
            field.setFloat(params, 0f)
            w.attributes = params
        }
    }
}

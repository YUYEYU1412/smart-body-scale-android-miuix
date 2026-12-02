package com.example.dianzicheng.domain

/**
 * 首页体重数字的刷新速度偏好。
 *
 * - NORMAL（正常）：数字按 0.01kg 步进跳变、无补间动画，一格一格跳、不花眼。
 * - FAST（快速）：恢复最初的刷新方式——每帧跟随实时体重 + tween 补间动画，数字连续滚动。
 *
 * 仅影响展示，不影响称重算法、采样与落库精度。
 */
enum class RefreshSpeed(val label: String) {
    NORMAL("正常"),
    FAST("快速");

    companion object {
        fun fromId(id: String?): RefreshSpeed = if (id == "FAST") FAST else NORMAL
    }
}

package com.kavya.assistant

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent

class KavyaAccessibilityService : AccessibilityService() {

    companion object {
        var instance: KavyaAccessibilityService? = null
            private set
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
    }

    override fun onInterrupt() {
    }

    private fun isPrismaActive(): Boolean {
        val root = rootInActiveWindow ?: return false
        return root.packageName.toString()
            .contains("prisma", ignoreCase = true)
    }

    fun tap(x: Float, y: Float): Boolean {
        if (!isPrismaActive()) return false

        val path = Path().apply {
            moveTo(x, y)
        }

        val gesture = GestureDescription.Builder()
            .addStroke(
                GestureDescription.StrokeDescription(
                    path, 0, 100
                )
            ).build()

        return dispatchGesture(gesture, null, null)
    }

    fun swipe(
        x1: Float,
        y1: Float,
        x2: Float,
        y2: Float,
        duration: Long = 500
    ): Boolean {
        if (!isPrismaActive()) return false

        val path = Path().apply {
            moveTo(x1, y1)
            lineTo(x2, y2)
        }

        val gesture = GestureDescription.Builder()
            .addStroke(
                GestureDescription.StrokeDescription(
                    path, 0, duration
                )
            ).build()

        return dispatchGesture(gesture, null, null)
    }

    fun readScreen(): String {
        if (!isPrismaActive()) return ""

        val root = rootInActiveWindow ?: return ""
        val result = StringBuilder()

        fun scan(node: android.view.accessibility.AccessibilityNodeInfo) {
            node.text?.let {
                result.append(it).append("\n")
            }

            node.contentDescription?.let {
                result.append(it).append("\n")
            }

            for (i in 0 until node.childCount) {
                node.getChild(i)?.let { scan(it) }
            }
        }

        scan(root)
        return result.toString()
    }

    override fun onDestroy() {
        instance = null
        super.onDestroy()
    }
}

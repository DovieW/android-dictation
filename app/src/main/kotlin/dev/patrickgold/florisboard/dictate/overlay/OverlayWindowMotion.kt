package dev.patrickgold.florisboard.dictate.overlay

import android.animation.ValueAnimator
import android.view.View
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator

/** Keeps a disappearing window on screen briefly after it has stopped taking input. */
internal class OverlayWindowMotion(private val windowManager: WindowManager) {
    private data class Exit(val content: View, val accessibility: Int)

    private val exits = mutableMapOf<View, Exit>()
    private val easing = DecelerateInterpolator()
    var allowed = true
        set(value) {
            field = value
            if (!value) exits.toMap().forEach { (view, exit) -> remove(view, exit) }
        }

    private val enabled get() = allowed && ValueAnimator.areAnimatorsEnabled()

    fun show(window: View, params: WindowManager.LayoutParams, content: View = window, slide: Boolean = true) {
        val exiting = exits.remove(window)
        if (exiting == null) {
            content.alpha = if (enabled) 0f else 1f
            content.translationY = if (enabled && slide) travel(content) else 0f
            content.scaleX = 1f
            content.scaleY = 1f
            windowManager.addView(window, params)
        } else {
            exiting.content.animate().cancel()
            window.importantForAccessibility = exiting.accessibility
            try {
                windowManager.updateViewLayout(window, params)
            } catch (e: IllegalArgumentException) {
                remove(window, exiting)
                throw e
            }
        }
        if (enabled) {
            content.animate().alpha(1f).translationY(0f)
                .setStartDelay(0).setDuration(170).setInterpolator(easing).start()
        } else {
            content.alpha = 1f
            content.translationY = 0f
        }
    }

    fun hide(window: View, content: View = window, slide: Boolean = true) {
        if (window in exits) return
        val params = window.layoutParams as? WindowManager.LayoutParams
        val exit = Exit(content, window.importantForAccessibility)
        if (!enabled || !window.isAttachedToWindow || params == null || content.alpha == 0f) {
            remove(window, exit)
            return
        }
        val retiring = WindowManager.LayoutParams().apply {
            copyFrom(params)
            flags = flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        }
        if (runCatching { windowManager.updateViewLayout(window, retiring) }.isFailure) {
            remove(window, exit)
            return
        }
        exits[window] = exit
        window.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        content.animate().cancel()
        content.animate().alpha(0f).translationY(if (slide) travel(content) else 0f)
            .setStartDelay(0).setDuration(120).setInterpolator(easing)
            .withEndAction { if (exits[window] === exit) remove(window, exit) }
            .start()
    }

    fun press(content: View, pressed: Boolean, scale: Float = 0.91f) {
        if (!enabled) {
            if (!pressed) {
                content.scaleX = 1f
                content.scaleY = 1f
            }
            return
        }
        val size = if (pressed) scale else 1f
        content.animate().scaleX(size).scaleY(size)
            .setStartDelay(0).setDuration(if (pressed) 75 else 140).setInterpolator(easing).start()
    }

    fun pulse(content: View) {
        if (!enabled) return
        content.scaleX = 0.9f
        content.scaleY = 0.9f
        press(content, pressed = false)
    }

    private fun remove(window: View, exit: Exit) {
        exits.remove(window)
        exit.content.animate().cancel()
        runCatching { windowManager.removeView(window) }
        window.importantForAccessibility = exit.accessibility
    }

    private fun travel(view: View) = 5f * view.resources.displayMetrics.density
}

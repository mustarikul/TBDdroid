package com.torrentbd.app.ui

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View

/**
 * The app's small mechanical haptic vocabulary, layered on top of the platform constants.
 * Everything stays opt-in to the system "Touch feedback" setting: we never pass
 * FLAG_IGNORE_GLOBAL_SETTING, so turning haptics off in Android really turns them off.
 *
 *  - tick:      light selection / filter toggle
 *  - detent:    crisp mechanical step (tabs, pager settle, pull detents)
 *  - threshold: firmer bump when a gesture arms or disarms
 *  - confirm:   an action was accepted (download, refresh, scroll-to-top)
 *  - reject:    an error or blocked action
 * Constants missing on older platforms fall back to their closest older equivalent.
 */
internal fun View.tickHaptic() {
    performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
}

internal fun View.detentHaptic() {
    performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
}

internal fun View.toggleHaptic() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        performHapticFeedback(HapticFeedbackConstants.SEGMENT_TICK)
    } else {
        tickHaptic()
    }
}

internal fun View.thresholdActivateHaptic() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        performHapticFeedback(HapticFeedbackConstants.GESTURE_THRESHOLD_ACTIVATE)
    } else {
        confirmHaptic()
    }
}

internal fun View.thresholdDeactivateHaptic() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        performHapticFeedback(HapticFeedbackConstants.GESTURE_THRESHOLD_DEACTIVATE)
    } else {
        detentHaptic()
    }
}

internal fun View.gestureStartHaptic() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        performHapticFeedback(HapticFeedbackConstants.GESTURE_START)
    } else {
        detentHaptic()
    }
}

internal fun View.gestureEndHaptic() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        performHapticFeedback(HapticFeedbackConstants.GESTURE_END)
    } else {
        tickHaptic()
    }
}

internal fun View.confirmHaptic() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        performHapticFeedback(HapticFeedbackConstants.CONFIRM)
    } else {
        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    }
}

internal fun View.rejectHaptic() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        performHapticFeedback(HapticFeedbackConstants.REJECT)
    } else {
        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    }
}

internal fun View.longPressHaptic() {
    performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
}

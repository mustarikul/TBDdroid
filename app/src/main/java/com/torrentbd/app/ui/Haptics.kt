package com.torrentbd.app.ui

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View

/**
 * Haptic vocabulary used by the pull gesture and the scroll-to-top action. The constants
 * are picked per platform level so the feedback stays a crisp mechanical tick instead of
 * falling back to the almost imperceptible clock tick.
 */
internal fun View.detentHaptic() {
    performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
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

internal fun View.confirmHaptic() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        performHapticFeedback(HapticFeedbackConstants.CONFIRM)
    } else {
        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    }
}

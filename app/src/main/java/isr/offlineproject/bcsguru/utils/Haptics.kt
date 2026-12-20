package isr.offlineproject.bcsguru.utils

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.CompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType

/**
 * App-wide haptics master switch, provided at each screen root from the user's
 * Settings toggle (`userSettings.hapticFeedback`). Components read it instead of
 * threading a `Boolean` through every call site; screens that never provide it
 * keep the default ON, so a component can never fire haptics behind the toggle
 * once its screen provides the real value.
 */
val LocalHapticsEnabled = staticCompositionLocalOf { true }

/**
 * Distinct haptic tap feedback for right vs wrong exam answers.
 *
 * On Android 11+ it uses the proper Confirm (light tick) / Reject (error buzz)
 * effects; older devices fall back to a short tick vs a strong buzz so the
 * distinction still reads. Used by the exam screens — the buzz never reveals
 * WHICH option was correct, it only confirms the tap registered, so it works
 * even in exam modes that don't show the answer.
 */
fun performAnswerHaptic(view: View, isRight: Boolean) {
    view.performHapticFeedback(
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (isRight) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.REJECT
        } else {
            if (isRight) HapticFeedbackConstants.CLOCK_TICK else HapticFeedbackConstants.LONG_PRESS
        }
    )
}

/**
 * Light confirmation tick for neutral taps (story navigation, opening the
 * viewer). No-op when haptics are disabled in settings.
 */
fun HapticFeedback.performLightTick(enabled: Boolean) {
    if (enabled) performHapticFeedback(HapticFeedbackType.TextHandleMove)
}

/**
 * Slightly stronger tick for "state-change" interactions such as pausing a
 * story (press-and-hold) or closing the viewer. No-op when haptics are off.
 */
fun HapticFeedback.performActionTick(enabled: Boolean) {
    if (enabled) performHapticFeedback(HapticFeedbackType.LongPress)
}



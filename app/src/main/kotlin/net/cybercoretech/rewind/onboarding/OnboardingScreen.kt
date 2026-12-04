// Adapted from Ghostdeck 34bb178:app/src/main/kotlin/net/cybercoretech/ghostdeck/onboarding/OnboardingScreen.kt
package net.cybercoretech.rewind.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import net.cybercoretech.rewind.theme.PanelStyle
import net.cybercoretech.rewind.theme.ui.RewindTheme
import net.cybercoretech.rewind.theme.ui.controlColor
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.cybercoretech.rewind.R

private enum class Step { HOME, LISTENER, DONE }

/**
 * First run: offer to become the home screen, offer notification previews, then explain the pages. Each of the
 * first two steps can be skipped, and is not shown at all when its permission is already in place. Nothing is
 * requested until the user taps a step's button.
 *
 * [onRequestHomeRole] starts the role prompt and calls its argument when it is answered. [onFinish] is "Done".
 */
@Composable
fun OnboardingScreen(
    isHomeRoleHeld: () -> Boolean,
    isListenerEnabled: () -> Boolean,
    onRequestHomeRole: (onResult: () -> Unit) -> Unit,
    onOpenListenerSettings: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val homeHeld = rememberOnResume(isHomeRoleHeld)
    val listenerOn = rememberOnResume(isListenerEnabled)
    // Which steps exist is decided once, so granting one mid-way does not shuffle the screen.
    val steps = remember { Step.entries.filter { (it != Step.HOME || !homeHeld.value) && (it != Step.LISTENER || !listenerOn.value) } }
    var saved by rememberSaveable { mutableStateOf(Step.HOME) }
    val step = steps.firstOrNull { it.ordinal >= saved.ordinal } ?: Step.DONE
    fun next() { saved = steps.firstOrNull { it.ordinal > step.ordinal } ?: Step.DONE }

    // Back steps to the previous step; on the first one it is swallowed (this screen is the whole launcher).
    BackHandler {
        steps.lastOrNull { it.ordinal < step.ordinal }?.let { saved = it }
    }

    // Coming back from system settings with access granted: show it as granted and move on.
    LaunchedEffect(step, listenerOn.value) { if (step == Step.LISTENER && listenerOn.value) next() }

    Column(
        modifier.fillMaxSize().testTag("onboarding-screen").background(RewindTheme.current.tokens.surface)
            // Settle touches here so nothing underneath reacts.
            .pointerInput(Unit) { detectTapGestures { } }
            .statusBarsPadding().navigationBarsPadding()
            .verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        when (step) {
            Step.HOME -> {
                Title(R.string.onboarding_home_title)
                Body(stringResource(R.string.onboarding_home_body))
                Button(stringResource(R.string.onboarding_home_action), "onboarding-action", filled = true) {
                    onRequestHomeRole { homeHeld.value = isHomeRoleHeld(); next() }
                }
                Button(stringResource(R.string.onboarding_skip), "onboarding-skip", filled = false, onClick = ::next)
            }
            Step.LISTENER -> {
                Title(R.string.onboarding_listener_title)
                Body(stringResource(R.string.onboarding_listener_body))
                Button(stringResource(R.string.onboarding_listener_action), "onboarding-action", filled = true, onClick = onOpenListenerSettings)
                Button(stringResource(R.string.onboarding_skip), "onboarding-skip", filled = false, onClick = ::next)
            }
            Step.DONE -> {
                Title(R.string.onboarding_done_title)
                Body(stringResource(R.string.onboarding_done_list))
                Body(stringResource(R.string.onboarding_done_grid))
                Body(stringResource(R.string.onboarding_done_drawer))
                Body(stringResource(R.string.onboarding_done_settings))
                if (homeHeld.value) Body(stringResource(R.string.onboarding_home_on), Modifier.testTag("onboarding-home-on"), RewindTheme.current.tokens.controlColor())
                if (listenerOn.value) Body(stringResource(R.string.onboarding_listener_on), Modifier.testTag("onboarding-granted"), RewindTheme.current.tokens.controlColor())
                Button(stringResource(R.string.onboarding_done), "onboarding-action", filled = true, onClick = onFinish)
            }
        }
    }
}

/** Text on the onboarding surface: the pack's sheet text colour. */
private val surfaceText: Color @Composable get() = RewindTheme.current.tokens.surfaceText

@Composable
private fun Title(text: Int) {
    Text(
        stringResource(text), Modifier.semantics { heading() }.testTag("onboarding-title"),
        color = surfaceText, fontFamily = RewindTheme.current.display, fontWeight = FontWeight.SemiBold, fontSize = 28.sp,
    )
}

@Composable
private fun Body(text: String, modifier: Modifier = Modifier, color: Color = surfaceText.copy(alpha = 0.85f)) {
    Text(text, modifier, color = color, fontSize = 16.sp, lineHeight = 23.sp)
}

@Composable
private fun Button(label: String, tag: String, filled: Boolean, onClick: () -> Unit) {
    // Same corner logic as PackPanel: square under Beveled, rounded otherwise.
    val shape = if (RewindTheme.current.pack.surface.panel == PanelStyle.BEVEL) RectangleShape else RoundedCornerShape(16.dp)
    Box(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag(tag)
            .then(if (filled) Modifier.background(surfaceText, shape) else Modifier.border(1.dp, surfaceText.copy(alpha = 0.5f), shape))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = if (filled) RewindTheme.current.tokens.surface else surfaceText, fontSize = 16.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
    }
}

package net.cybercoretech.rewind.onboarding

import android.content.Context
import android.provider.Settings
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.Lifecycle
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import net.cybercoretech.rewind.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h800dp") // Robolectric's SDK ceiling; a tall screen so every row is on it
class OnboardingTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val ctx: Context = ApplicationProvider.getApplicationContext()

    // Everything the screen can ask of the platform is recorded; nothing may fire before the user asks.
    private val requests = mutableListOf<String>()
    private var homeHeld = false
    private var listenerOn = false
    private var finished = 0
    private var roleResult: (() -> Unit)? = null

    @Before fun animationsOff() {
        Settings.Global.putFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
    }

    private fun show() = rule.setContent {
        OnboardingScreen(
            isHomeRoleHeld = { homeHeld },
            isListenerEnabled = { listenerOn },
            onRequestHomeRole = { requests += "home-role"; roleResult = it },
            onOpenListenerSettings = { requests += "listener" },
            onFinish = { finished++ },
        )
    }

    /** Leaves and returns to the activity, as coming back from system settings does. */
    private fun resumeActivity() {
        val scenario = rule.activityRule.scenario
        scenario.moveToState(Lifecycle.State.STARTED)
        scenario.moveToState(Lifecycle.State.RESUMED)
        rule.waitForIdle()
    }

    @Test fun showsUntilOnboarded() {
        show()
        rule.onNodeWithText(ctx.getString(R.string.onboarding_home_title)).assertExists()
        assertEquals(emptyList<String>(), requests)
        assertEquals(0, finished)
        rule.onNodeWithTag("onboarding-title").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        rule.onNodeWithTag("onboarding-action").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Role))
    }

    @Test fun skipAllStillFinishes() {
        show()
        rule.onNodeWithTag("onboarding-skip").performClick()
        rule.onNodeWithText(ctx.getString(R.string.onboarding_listener_title)).assertExists()
        rule.onNodeWithText(ctx.getString(R.string.onboarding_listener_body)).assertExists()
        rule.onNodeWithTag("onboarding-skip").performClick()
        rule.onNodeWithText(ctx.getString(R.string.onboarding_done_title)).assertExists()
        assertEquals(0, finished)
        rule.onNodeWithTag("onboarding-action").performClick()
        assertEquals(1, finished)
        assertEquals(emptyList<String>(), requests)
    }

    @Test fun homeRoleStepHiddenWhenHeld() {
        homeHeld = true
        show()
        rule.onNodeWithText(ctx.getString(R.string.onboarding_home_title)).assertDoesNotExist()
        rule.onNodeWithText(ctx.getString(R.string.onboarding_listener_title)).assertExists()
    }

    @Test fun listenerStepHiddenWhenGranted() {
        homeHeld = true
        listenerOn = true
        show()
        rule.onNodeWithText(ctx.getString(R.string.onboarding_listener_title)).assertDoesNotExist()
        rule.onNodeWithText(ctx.getString(R.string.onboarding_done_title)).assertExists()
    }

    @Test fun homeRoleResultMovesOnAndRechecks() {
        show()
        rule.onNodeWithTag("onboarding-action").performClick()
        assertEquals(listOf("home-role"), requests)
        rule.onNodeWithText(ctx.getString(R.string.onboarding_home_title)).assertExists()
        rule.runOnIdle { homeHeld = true; roleResult!!() }
        rule.onNodeWithText(ctx.getString(R.string.onboarding_listener_title)).assertExists()
    }

    @Test fun listenerButtonOpensSettingsThenGrantedMovesOn() {
        homeHeld = true
        show()
        rule.onNodeWithTag("onboarding-action").performClick()
        assertEquals(listOf("listener"), requests)
        rule.onNodeWithText(ctx.getString(R.string.onboarding_listener_title)).assertExists()
        rule.runOnIdle { listenerOn = true }
        resumeActivity()
        rule.onNodeWithText(ctx.getString(R.string.onboarding_done_title)).assertExists()
        rule.onNodeWithTag("onboarding-granted").assertExists()
    }

    @Test fun finalStepExplainsThePagesAndFinishes() {
        homeHeld = true
        listenerOn = true
        show()
        for (id in listOf(R.string.onboarding_done_list, R.string.onboarding_done_grid, R.string.onboarding_done_drawer, R.string.onboarding_done_settings)) {
            rule.onNodeWithText(ctx.getString(id)).assertExists()
        }
        rule.onNodeWithText(ctx.getString(R.string.onboarding_done)).performClick()
        assertTrue(finished == 1)
        assertFalse(requests.isNotEmpty())
    }

    private fun back() {
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
    }

    @Test fun backGoesToThePreviousStepAndIsSwallowedOnTheFirst() {
        show()
        back() // first step: swallowed
        rule.onNodeWithText(ctx.getString(R.string.onboarding_home_title)).assertExists()
        rule.onNodeWithTag("onboarding-skip").performClick()
        rule.onNodeWithText(ctx.getString(R.string.onboarding_listener_title)).assertExists()
        back()
        rule.onNodeWithText(ctx.getString(R.string.onboarding_home_title)).assertExists()
        rule.onNodeWithTag("onboarding-skip").performClick()
        rule.onNodeWithTag("onboarding-skip").performClick()
        rule.onNodeWithText(ctx.getString(R.string.onboarding_done_title)).assertExists()
        back()
        rule.onNodeWithText(ctx.getString(R.string.onboarding_listener_title)).assertExists()
        var finishing = true
        rule.activityRule.scenario.onActivity { finishing = it.isFinishing }
        assertFalse(finishing)
    }
}

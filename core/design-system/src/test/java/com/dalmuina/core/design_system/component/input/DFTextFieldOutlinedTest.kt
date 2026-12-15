package com.dalmuina.core.design_system.component.input

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The host owns [NameHolder.name] and never writes typed text back to it, so the field only sees
 * external values through the `name` parameter. This mirrors a ViewModel whose echo arrives late.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DFTextFieldOutlinedTest {
    @get:Rule
    val composeRule = createComposeRule()

    private class NameHolder {
        var name by mutableStateOf("")
    }

    @Test
    fun whenFocusedAndStaleNameArrives_fieldKeepsTypedText() {
        val holder = NameHolder()
        composeRule.setContent {
            DFTextFieldOutlined(name = holder.name, onNameChanged = {})
        }
        val field = composeRule.onNode(hasSetTextAction())

        field.performClick()
        field.assertIsFocused()
        field.performTextInput("a")
        field.performTextInput("b")
        field.assertTextEquals("ab")

        // Stale echo of the first keystroke arrives after the user already typed "b".
        composeRule.runOnIdle { holder.name = "a" }
        composeRule.waitForIdle()

        field.assertTextEquals("ab")
    }

    @Test
    fun whenTextExceedsMaxLength_fieldRejectsIt() {
        composeRule.setContent {
            DFTextFieldOutlined(name = "", onNameChanged = {}, maxLength = 5)
        }
        val field = composeRule.onNode(hasSetTextAction())

        field.performTextInput("abcde")
        field.performTextInput("f")

        field.assertTextEquals("abcde")
    }

    @Test
    fun whenSavedTextIsLongerThanMaxLength_itCanBeShortenedButNotLengthened() {
        composeRule.setContent {
            DFTextFieldOutlined(name = "abcdefgh", onNameChanged = {}, maxLength = 5)
        }
        val field = composeRule.onNode(hasSetTextAction())

        field.performTextReplacement("abcdefg")
        field.assertTextEquals("abcdefg")

        field.performTextReplacement("abcdefgh")
        field.assertTextEquals("abcdefg")
    }

    @Test
    fun whenSavedTextIsLongerThanMaxLength_aShorterTextStillOverTheLimitIsAccepted() {
        composeRule.setContent {
            DFTextFieldOutlined(name = "abcdefgh", onNameChanged = {}, maxLength = 5)
        }
        val field = composeRule.onNode(hasSetTextAction())

        field.performTextReplacement("abcdef")

        field.assertTextEquals("abcdef")
    }

    @Test
    fun whenSavedTextIsLongerThanMaxLength_aSameLengthReplacementIsRejected() {
        composeRule.setContent {
            DFTextFieldOutlined(name = "abcdefgh", onNameChanged = {}, maxLength = 5)
        }
        val field = composeRule.onNode(hasSetTextAction())

        field.performTextReplacement("vwxyzabc")

        field.assertTextEquals("abcdefgh")
    }

    @Test
    fun whenUnfocusedAndNameChangesExternally_fieldShowsExternalName() {
        val holder = NameHolder()
        composeRule.setContent {
            DFTextFieldOutlined(name = holder.name, onNameChanged = {})
        }

        composeRule.runOnIdle { holder.name = "Morning" }
        composeRule.waitForIdle()

        composeRule.onNode(hasSetTextAction()).assertTextEquals("Morning")
    }
}

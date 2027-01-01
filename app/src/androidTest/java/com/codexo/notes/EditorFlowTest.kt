package com.codexo.notes

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.input.key.Key
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.codexo.notes.ui.MainActivity
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class EditorFlowTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val noteTitle = "Trip ${System.currentTimeMillis()}"
    private val title get() = compose.onNode(hasSetTextAction() and hasContentDescription("Title"))
    private val body get() = compose.onNode(hasSetTextAction() and hasContentDescription("Write in Markdown…"))

    @Test
    fun writePreviewTickDeleteAndUndo() {
        compose.onNodeWithContentDescription("New note").performClick()
        compose.waitUntilExactlyOneExists(hasSetTextAction() and hasContentDescription("Title"))
        title.performTextInput(noteTitle)
        title.performKeyInput { pressKey(Key.Enter) }
        body.assertIsFocused()
        title.assertTextContains(noteTitle)

        // A button pressed from the title works on the note and moves there.
        title.performClick()
        compose.onNodeWithContentDescription("Checklist").performScrollTo().performClick()
        body.assertIsFocused()
        body.performTextInput("socks")
        body.performTextInput("\n")
        compose.onNodeWithContentDescription("Bold").performScrollTo().performClick()
        body.performTextInput("hat")
        body.assertTextContains("- [ ] socks\n- [ ] **hat**")

        compose.onNodeWithText("Preview").performClick()
        val hat = hasContentDescription("hat") and isToggleable()
        compose.waitUntilExactlyOneExists(hat)
        compose.onNode(hat).assertIsOff().performClick()
        compose.waitUntil { runCatching { compose.onNode(hat).assertIsOn() }.isSuccess }
        compose.onNodeWithText("Edit").performClick()
        body.assertTextContains("- [ ] socks\n- [x] **hat**")

        compose.activityRule.scenario.recreate()
        compose.waitUntilExactlyOneExists(hasSetTextAction() and hasText("- [ ] socks\n- [x] **hat**"))

        // Leaving at once must still save.
        compose.onNodeWithContentDescription("Back").performClick()
        compose.waitUntilExactlyOneExists(hasText(noteTitle))

        deleteNote()
        compose.onNodeWithText("Undo").performClick()
        compose.waitUntilExactlyOneExists(hasText(noteTitle))
        deleteNote()
    }

    private fun deleteNote() {
        compose.onNodeWithText(noteTitle).performClick()
        compose.waitUntilExactlyOneExists(hasText("Preview"))
        compose.onNodeWithContentDescription("More options").performClick()
        compose.onNodeWithText("Delete").performClick()
        compose.waitUntilExactlyOneExists(hasText("Undo"))
        compose.waitUntilDoesNotExist(hasText(noteTitle))
    }
}

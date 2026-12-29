package io.trtc.liveexample

import android.widget.Button
import android.widget.SeekBar
import androidx.core.view.isVisible
import androidx.test.core.app.ActivityScenario
import io.trtc.liveexample.App.MainActivity
import io.trtc.liveexample.Common.UI.CommentPanelView
import io.trtc.liveexample.Common.UI.ExampleScreen
import io.trtc.liveexample.Common.UI.GiftPanelView
import io.trtc.liveexample.Common.UI.LabeledSliderView
import io.trtc.liveexample.Common.UI.LiveListView
import io.trtc.liveexample.Common.UI.showButtonState
import org.junit.Assert.*
import org.junit.Test

class CommonControlsTest {
    private fun withScreen(block: (ExampleScreen) -> Unit) {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val screen = ExampleScreen(activity.layoutInflater, R.string.home_title) {}
                activity.setContentView(screen.root)
                block(screen)
            }
        }
    }

    @Test
    fun invalidLiveIdShowsFeedbackAndValidInputClearsIt() = withScreen { screen ->
        screen.liveID.setText("id?bad")
        assertNull(screen.validatedLiveID())
        val feedback = screen.root.findViewById<android.widget.TextView>(R.id.message)
        assertTrue(feedback.isVisible)
        screen.liveID.setText("  live_15 ")
        assertEquals("live_15", screen.validatedLiveID())
        assertFalse(feedback.isVisible)
    }

    @Test
    fun readOnlyRoomIdAndBusyButtonDoNotAcceptInput() = withScreen { screen ->
        screen.showReadOnlyLiveID("live_test")
        screen.entryButton.showButtonState(R.string.start_live_connecting, enabled = false)
        assertNull(screen.liveID.keyListener)
        assertTrue(screen.liveID.contentDescription.contains("live_test"))
        assertFalse(screen.entryButton.isEnabled)
    }

    @Test
    fun sliderDoesNotWriteBackSdkValues() = withScreen { screen ->
        var changes = 0
        val slider = LabeledSliderView(screen.controls, R.string.audio_volume) { changes++ }
        slider.show(65, enabled = false)
        val seek = screen.root.findViewById<SeekBar>(R.id.slider)
        assertEquals(65, seek.progress)
        assertFalse(seek.isEnabled)
        assertNotNull(seek.contentDescription)
        assertEquals(0, changes)
    }

    @Test
    fun commentSuccessKeepsTheNextDraftAndFailurePreservesTheCurrentDraft() = withScreen { screen ->
        val panel = CommentPanelView(screen) {}
        val draft = screen.root.findViewById<android.widget.EditText>(R.id.draft)
        val send = screen.root.findViewById<Button>(R.id.send)
        draft.setText("first")
        panel.showSending()
        assertFalse(send.isEnabled)
        draft.setText("next")
        panel.finishSending("first")
        assertEquals("next", draft.text.toString())
        panel.finishSending()
        assertEquals("next", draft.text.toString())
        panel.setMuted(true)
        assertFalse(send.isEnabled)
        panel.setMuted(false)
        panel.finishSending("next")
        assertTrue(draft.text.isEmpty())
        assertTrue(send.isEnabled)
    }

    @Test
    fun failedListRequestCanRetryWithoutLosingTheNextPageAction() = withScreen { screen ->
        var action = ""
        val list = LiveListView(screen, { action = "refresh" }, { action = "more" })
        list.showLoading()
        list.showFailure("failed") { action = "retry" }
        val button = screen.controls.getChildAt(0) as Button
        button.performClick()
        assertEquals("retry", action)
        list.showRooms(listOf(LiveListView.Row("room", "name", "host")), hasMore = true, refresh = false)
        button.performClick()
        assertEquals("more", action)
        list.showRooms(emptyList(), hasMore = false, refresh = true)
        assertFalse(button.isVisible)
    }

    @Test
    fun giftCatalogRejectsMissingOrUnavailableSelection() = withScreen { screen ->
        var sent = ""
        val panel = GiftPanelView(screen, { sent = it }, {})
        val first = GiftPanelView.Item("1", "A", "basic")
        val next = GiftPanelView.Item("2", "B", "basic")
        val send = screen.controls.getChildAt(1) as Button
        panel.showCatalog(listOf(first), sending = true)
        assertFalse(send.isEnabled)
        panel.showCatalog(listOf(next), sending = false)
        send.performClick()
        assertEquals("2", sent)
        panel.showCatalog(emptyList(), sending = false)
        assertFalse(send.isVisible)
    }
}

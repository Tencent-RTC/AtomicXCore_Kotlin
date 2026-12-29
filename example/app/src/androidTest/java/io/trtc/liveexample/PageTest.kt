package io.trtc.liveexample

import android.content.ComponentName
import android.content.Intent
import android.view.View
import android.widget.EditText
import android.widget.TextView
import androidx.core.view.isVisible
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import io.trtc.liveexample.Advanced.Gift.GiftActivity
import io.trtc.liveexample.App.ExampleList.ExampleCatalog
import io.trtc.liveexample.App.MainActivity
import io.trtc.liveexample.App.Page
import io.trtc.liveexample.Common.liveIdError
import org.junit.Assert.*
import org.junit.Test

class PageTest {
    @Test
    fun loginTrimsInputAndBlocksInvalidAccounts() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val session = activity.session
                check(session.state.value.page == Page.LOGIN) { "Use an isolated test install with no saved login." }
                val user = activity.findViewById<EditText>(R.id.userId)
                val previous = session.userId
                try {
                    user.setText("  invalid id  ")
                    assertEquals("invalid id", session.userId)
                    activity.findViewById<View>(R.id.submit).performClick()
                    assertEquals(R.string.login_invalid_user_id, session.state.value.error?.message)
                    assertFalse(session.state.value.busy)
                    user.text.clear()
                    assertEquals("", session.userId)
                } finally {
                    user.setText(previous)
                }
            }
        }
    }

    @Test
    fun catalogMatchesIOSOrderAndHasSixteenDistinctDestinations() {
        assertEquals(listOf("pusher", "list", "player", "seats", "apply"), ExampleCatalog.basic.map { it.id })
        val advanced = listOf(
            "coHost", "battle", "devices", "beauty", "effects", "music", "comments", "likes", "gifts",
            "audience", "statistics",
        )
        assertEquals(advanced, ExampleCatalog.advanced.map { it.id })
        assertEquals(16, ExampleCatalog.entries.map { it.destination }.distinct().size)
    }

    @Test
    fun allFeaturesAndGiftHostArePrivateRegisteredActivities() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val destinations = ExampleCatalog.entries.map { it.destination } + GiftActivity.Host::class.java
        for (destination in destinations) {
            val name = ComponentName(context, destination)
            val info = context.packageManager.getActivityInfo(name, 0)
            assertTrue(info.enabled)
            assertFalse(info.exported)
            assertNotNull(Intent(context, destination).resolveActivity(context.packageManager))
        }
    }

    @Test
    fun liveIdsAreLimitedByUtf8BytesAndCannotIncludeQueryParameters() {
        assertEquals(R.string.common_invalid_live_id, liveIdError(" "))
        assertNull(liveIdError("界".repeat(16)))
        assertNull(liveIdError("a".repeat(48)))
        assertEquals(R.string.common_invalid_live_id, liveIdError("界".repeat(16) + "a"))
        assertEquals(R.string.common_invalid_live_id_question_mark, liveIdError("live_1?test"))
    }

    @Test
    fun appDoesNotOpenAnExampleWithoutALogin() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                assertEquals(Page.LOGIN, activity.session.state.value.page)
                activity.coordinator.openExample(ExampleCatalog.START_LIVE)
                assertTrue(activity.findViewById<TextView>(R.id.userId).isVisible)
                assertFalse(activity.isFinishing)
            }
        }
    }
}

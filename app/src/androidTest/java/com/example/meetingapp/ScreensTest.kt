package com.example.meetingai

import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.view.View
import android.widget.EditText
import android.widget.ListView
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.meetingai.data.MeetingDatabase
import com.example.meetingai.data.Session
import com.example.meetingai.data.Summary
import com.example.meetingai.ui.HistoryActivity
import com.example.meetingai.ui.MainActivity
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Historique sans serveur et rotation. À lancer sur un émulateur : la session est modifiée. */
@RunWith(AndroidJUnit4::class)
class ScreensTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val session = Session(context)
    private val oldServer = session.server
    private val oldToken = session.token

    @Before
    fun prepare() {
        session.server = "http://127.0.0.1:1" // aucun serveur à cette adresse
        session.token = "test"
        save(listOf(Summary(1, "Budget", "01/12/2026 09:00"), Summary(2, "Lancement", "02/12/2026 10:00")))
    }

    @After
    fun restore() {
        save(emptyList())
        session.server = oldServer
        session.token = oldToken
    }

    @Test
    fun historyWorksOffline() {
        ActivityScenario.launch(HistoryActivity::class.java).use { scenario ->
            waitUntil(scenario) {
                it.findViewById<View>(R.id.offlineLabel).visibility == View.VISIBLE &&
                    it.findViewById<ListView>(R.id.list).count == 2
            }
            scenario.onActivity {
                it.findViewById<EditText>(R.id.query).setText("budget")
                it.findViewById<View>(R.id.searchButton).performClick()
            }
            waitUntil(scenario) { it.findViewById<ListView>(R.id.list).count == 1 }
        }
    }

    @Test
    fun logoutClearsSavedMeetings() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { it.findViewById<View>(R.id.logoutButton).performClick() }
        }
        val database = MeetingDatabase(context)
        assertEquals(emptyList<Summary>(), database.all())
        database.close()
    }

    @Test
    fun rotationKeepsText() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity {
                it.findViewById<EditText>(R.id.transcript).setText("Texte de la réunion")
                it.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            }
            waitUntil(scenario) {
                it.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
            }
            scenario.onActivity {
                val text = it.findViewById<EditText>(R.id.transcript)
                val record = it.findViewById<View>(R.id.recordToggle)
                assertEquals("Texte de la réunion", text.text.toString())
                val textX = IntArray(2).also(text::getLocationOnScreen)[0]
                val recordX = IntArray(2).also(record::getLocationOnScreen)[0]
                assertTrue("La transcription est à droite", textX > recordX)
            }
        }
    }

    private fun save(meetings: List<Summary>) {
        val database = MeetingDatabase(context)
        database.save(meetings)
        database.close()
    }

    /** Attend au plus 10 secondes que l'écran soit dans l'état voulu. */
    private fun <A : android.app.Activity> waitUntil(
        scenario: ActivityScenario<A>,
        condition: (A) -> Boolean,
    ) {
        repeat(100) {
            var ready = false
            scenario.onActivity { ready = condition(it) }
            if (ready) return
            Thread.sleep(100)
        }
        throw AssertionError("L'écran n'est pas dans l'état attendu après 10 secondes")
    }
}

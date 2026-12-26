package com.example.meetingai

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.meetingai.data.MeetingDatabase
import com.example.meetingai.data.Summary
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** La copie locale des réunions, testée sur une base en mémoire. */
@RunWith(AndroidJUnit4::class)
class MeetingDatabaseTest {
    private lateinit var database: MeetingDatabase

    private val old = Summary(1, "Réunion d'équipe", "01/12/2026 09:00")
    private val recent = Summary(2, "Lancement", "02/12/2026 10:00")

    @Before
    fun open() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = MeetingDatabase(context, null)
    }

    @After
    fun close() = database.close()

    @Test
    fun emptyAtFirst() = assertEquals(emptyList<Summary>(), database.all())

    @Test
    fun mostRecentFirst() {
        database.save(listOf(old, recent))
        assertEquals(listOf(recent, old), database.all())
    }

    @Test
    fun saveReplacesOldList() {
        database.save(listOf(old, recent))
        database.save(listOf(recent))
        assertEquals(listOf(recent), database.all())
    }

    @Test
    fun failedSaveKeepsOldList() {
        database.save(listOf(old))
        assertThrows(Exception::class.java) { database.save(listOf(recent, recent)) }
        assertEquals(listOf(old), database.all())
    }

    @Test
    fun clearRemovesEverything() {
        database.save(listOf(old, recent))
        database.clear()
        assertEquals(emptyList<Summary>(), database.all())
    }
}

package com.example.meetingai.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/** Copie locale de la liste des réunions, lue quand le serveur ne répond pas. */
class MeetingDatabase(context: Context, name: String? = "meetings.db") :
    SQLiteOpenHelper(context, name, null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE meetings (id INTEGER PRIMARY KEY, title TEXT NOT NULL, date TEXT NOT NULL)"
        )
    }

    /** Simple copie du serveur : on peut la recréer sans rien perdre. */
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS meetings")
        onCreate(db)
    }

    /** Remplace toute la copie ; la transaction garde l'ancienne en cas d'erreur. */
    fun save(meetings: List<Summary>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("meetings", null, null)
            for (meeting in meetings) {
                val values = ContentValues()
                values.put("id", meeting.id)
                values.put("title", meeting.title)
                values.put("date", meeting.date)
                db.insertOrThrow("meetings", null, values)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    /** Les réunions enregistrées, la plus récente d'abord. */
    fun all(): List<Summary> {
        val meetings = mutableListOf<Summary>()
        val cursor = readableDatabase.rawQuery(
            "SELECT id, title, date FROM meetings ORDER BY id DESC", null
        )
        while (cursor.moveToNext()) {
            meetings.add(Summary(cursor.getInt(0), cursor.getString(1), cursor.getString(2)))
        }
        cursor.close()
        return meetings
    }

    fun clear() {
        writableDatabase.delete("meetings", null, null)
    }
}

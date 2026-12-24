package com.panoplia.core.database

import androidx.room.testing.MigrationTestHelper
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MigrationTest {

    private val dbName = "migration-test.db"

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        PanopliaDatabase::class.java,
    )

    @Test
    fun migrate1To2_conservaLosDatos() {
        helper.createDatabase(dbName, 1).apply {
            execSQL("INSERT INTO verses (id, reference, text, version, category, armor_piece_id, created_at) VALUES (1, 'Juan 3:16', 'Porque de tal manera…', 'RVR1960', 'PROMISE', 'shield_of_faith', 0)")
            execSQL("INSERT INTO cards (id, verse_id, stage, due_date, interval_days, ease_factor, repetitions, lapses) VALUES (1, 1, 'REVIEW', 20000, 3, 2.5, 1, 0)")
            execSQL("INSERT INTO reading_logs (id, date, passage, minutes, note) VALUES (1, 20000, 'Juan 3', 10, NULL)")
            close()
        }

        val db = helper.runMigrationsAndValidate(dbName, 2, true, *PanopliaMigrations.ALL)

        db.query("SELECT verse_id, stage, learned_at FROM cards").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals(1L, c.getLong(0))
            assertEquals("REVIEW", c.getString(1))
            assertTrue(c.isNull(2))
        }
        db.query("SELECT COUNT(*) FROM reading_logs").use { c ->
            c.moveToFirst()
            assertEquals(1, c.getInt(0))
        }
        db.query("SELECT COUNT(*) FROM settings").use { c ->
            c.moveToFirst()
            assertEquals(0, c.getInt(0))
        }
    }

    @Test
    fun migrate2To3_conservaLosAjustesConRecordatorioApagado() {
        helper.createDatabase(dbName, 2).apply {
            execSQL("INSERT INTO settings (id, bible_version, plan_type, plan_book_id, plan_start_date, weekly_goal_default, onboarding_completed) VALUES (1, 'NVI', 'BOOK', 43, 20000, 4, 1)")
            close()
        }

        val db = helper.runMigrationsAndValidate(dbName, 3, true, *PanopliaMigrations.ALL)

        db.query("SELECT bible_version, weekly_goal_default, reminder_enabled, reminder_minute_of_day, reminder_habit FROM settings").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("NVI", c.getString(0))
            assertEquals(4, c.getInt(1))
            assertEquals(0, c.getInt(2))
            assertEquals(420, c.getInt(3))
            assertEquals("", c.getString(4))
        }
    }

    @Test
    fun migrate3To4_conservaLosAjustesYCreaTablasVacias() {
        helper.createDatabase(dbName, 3).apply {
            execSQL("INSERT INTO settings (id, bible_version, plan_type, weekly_goal_default, onboarding_completed, reminder_enabled, reminder_minute_of_day, reminder_habit) VALUES (1, 'NVI', 'FREE', 4, 1, 1, 360, 'Café')")
            close()
        }

        val db = helper.runMigrationsAndValidate(dbName, 4, true, *PanopliaMigrations.ALL)

        db.query("SELECT reminder_minute_of_day FROM settings").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals(360, c.getInt(0))
        }
        for (table in listOf("prayer_logs", "monk_mode", "block_rules", "emergency_exits")) {
            db.query("SELECT COUNT(*) FROM $table").use { c ->
                c.moveToFirst()
                assertEquals(table, 0, c.getInt(0))
            }
        }
    }

    @Test
    fun migrate4To5_conservaEventosYCreaReglasDeVida() {
        helper.createDatabase(dbName, 4).apply {
            execSQL("INSERT INTO progress_events (id, date, type, minutes, created_at) VALUES (1, 20000, 'prayer_logged', 10, 0)")
            close()
        }

        val db = helper.runMigrationsAndValidate(dbName, 5, true, *PanopliaMigrations.ALL)

        db.query("SELECT minutes, kept_count, on_time FROM progress_events").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals(10, c.getInt(0))
            assertTrue(c.isNull(1))
            assertTrue(c.isNull(2))
        }
        for (table in listOf("life_rules", "rule_checks")) {
            db.query("SELECT COUNT(*) FROM $table").use { c ->
                c.moveToFirst()
                assertEquals(table, 0, c.getInt(0))
            }
        }
    }

    @Test
    fun migrate5To6_conservaReglasYCreaDiarioDeOracion() {
        helper.createDatabase(dbName, 5).apply {
            execSQL("INSERT INTO life_rules (id, text, active, position, created_at) VALUES (1, 'No mentir', 1, 0, 0)")
            close()
        }

        val db = helper.runMigrationsAndValidate(dbName, 6, true, *PanopliaMigrations.ALL)

        db.query("SELECT text FROM life_rules").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("No mentir", c.getString(0))
        }
        for (table in listOf("prayer_requests", "gratitude_entries")) {
            db.query("SELECT COUNT(*) FROM $table").use { c ->
                c.moveToFirst()
                assertEquals(table, 0, c.getInt(0))
            }
        }
    }

    @Test
    fun migrate6To7_conservaPeticionesYCreaSemanas() {
        helper.createDatabase(dbName, 6).apply {
            execSQL("INSERT INTO prayer_requests (id, text, created_on, archived) VALUES (1, 'Familia', 20000, 0)")
            close()
        }

        val db = helper.runMigrationsAndValidate(dbName, 7, true, *PanopliaMigrations.ALL)

        db.query("SELECT text FROM prayer_requests").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("Familia", c.getString(0))
        }
        db.query("SELECT COUNT(*) FROM weekly_entries").use { c ->
            c.moveToFirst()
            assertEquals(0, c.getInt(0))
        }
    }

    @Test
    fun migrate7To8_conservaReglasYCreaTablasDeBloqueo() {
        helper.createDatabase(dbName, 7).apply {
            execSQL("INSERT INTO block_rules (id, package_name, app_name, start_minute, end_minute, days_mask, enabled) VALUES (1, 'a.b', 'A', 540, 1080, 127, 1)")
            close()
        }

        val db = helper.runMigrationsAndValidate(dbName, 8, true, *PanopliaMigrations.ALL)

        db.query("SELECT app_name FROM block_rules").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("A", c.getString(0))
        }
        for (table in listOf("site_rules", "focus_sessions", "block_attempts")) {
            db.query("SELECT COUNT(*) FROM $table").use { c ->
                c.moveToFirst()
                assertEquals(table, 0, c.getInt(0))
            }
        }
    }

    @Test
    fun migrate8To9_conservaAjustesConRecordatorioNocturnoApagado() {
        helper.createDatabase(dbName, 8).apply {
            execSQL("INSERT INTO settings (id, bible_version, plan_type, plan_book_id, plan_start_date, weekly_goal_default, onboarding_completed, reminder_enabled, reminder_minute_of_day, reminder_habit) VALUES (1, 'NVI', 'FREE', NULL, NULL, 3, 1, 1, 400, 'Café')")
            close()
        }

        val db = helper.runMigrationsAndValidate(dbName, 9, true, *PanopliaMigrations.ALL)

        db.query("SELECT reminder_enabled, reminder_minute_of_day, evening_reminder_enabled, evening_reminder_minute_of_day FROM settings").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals(1, c.getInt(0))
            assertEquals(400, c.getInt(1))
            assertEquals(0, c.getInt(2))
            assertEquals(1260, c.getInt(3))
        }
        db.query("SELECT COUNT(*) FROM planned_verses").use { c ->
            c.moveToFirst()
            assertEquals(0, c.getInt(0))
        }
    }
}

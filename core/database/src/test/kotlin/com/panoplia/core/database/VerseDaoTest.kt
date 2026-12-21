package com.panoplia.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.panoplia.core.database.repository.RoomVerseRepository
import com.panoplia.core.model.CardStage
import com.panoplia.core.model.Verse
import com.panoplia.core.model.VerseCategory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
class VerseDaoTest {

    private lateinit var db: PanopliaDatabase
    private lateinit var repository: RoomVerseRepository
    private val today = LocalDate.of(2026, 1, 10)

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, PanopliaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = RoomVerseRepository(db.verseDao())
    }

    @After
    fun tearDown() = db.close()

    private fun verse(ref: String) = Verse(
        reference = ref,
        text = "Texto de prueba",
        version = "Personal",
        category = VerseCategory.PROMISE,
    )

    @Test
    fun addVerse_creaUnaTarjetaNueva() = runTest {
        val id = repository.addVerse(verse("Josué 1:9"))
        val card = repository.observeCard(id).first()!!
        assertEquals(CardStage.NEW, card.stage)
        assertNull(card.dueDate)
        assertEquals(VerseCategory.PROMISE, repository.getVerse(id)!!.category)
    }

    @Test
    fun dueCount_cuentaSoloTarjetasVencidas() = runTest {
        val a = repository.addVerse(verse("Salmo 23:1"))
        val b = repository.addVerse(verse("Juan 3:16"))
        repository.addVerse(verse("Romanos 8:28")) // queda NEW, sin vencimiento

        val cardA = repository.observeCard(a).first()!!
        val cardB = repository.observeCard(b).first()!!
        repository.updateCard(cardA.copy(stage = CardStage.REVIEW, dueDate = today))
        repository.updateCard(cardB.copy(stage = CardStage.REVIEW, dueDate = today.plusDays(2)))

        assertEquals(1, repository.observeDueCount(today).first())
        assertEquals(2, repository.observeDueCount(today.plusDays(2)).first())
    }

    @Test
    fun deleteVerse_borraSuTarjeta() = runTest {
        val id = repository.addVerse(verse("Efesios 6:11"))
        repository.deleteVerse(id)
        assertNull(repository.observeCard(id).first())
    }
}

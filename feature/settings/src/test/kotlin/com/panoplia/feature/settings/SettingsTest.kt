package com.panoplia.feature.settings

import com.panoplia.core.model.ReadingPlanConfig
import com.panoplia.core.model.ReadingPlanType
import com.panoplia.core.model.repository.InvalidBackupException
import com.panoplia.core.testing.FakeLifeRuleRepository
import com.panoplia.core.testing.FakeBackupRepository
import com.panoplia.core.testing.FakeSettingsRepository
import com.panoplia.core.testing.FakeWeeklyGoalRepository
import com.panoplia.core.testing.FixedTimeProvider
import com.panoplia.core.testing.MainDispatcherRule
import com.panoplia.domain.srs.NewVersePolicy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class SettingsTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val today = LocalDate.of(2026, 12, 17) // jueves
    private val monday = LocalDate.of(2026, 12, 14)
    private val settings = FakeSettingsRepository()
    private val goals = FakeWeeklyGoalRepository()
    private val backup = FakeBackupRepository()
    private val time = FixedTimeProvider(today)

    private fun settingsVm() = SettingsViewModel(settings, goals, backup, NewVersePolicy(), time)

    @Test
    fun `cambiar de plan lo reinicia desde hoy`() = runTest {
        val vm = settingsVm()
        vm.selectPlanType(ReadingPlanType.BOOK)
        assertEquals(ReadingPlanConfig(ReadingPlanType.BOOK, bookId = 43, startDate = today), settings.state.value.readingPlan)
        vm.selectBook(49)
        assertEquals(49, settings.state.value.readingPlan.bookId)
        vm.selectPlanType(ReadingPlanType.ONE_YEAR)
        assertEquals(ReadingPlanConfig(ReadingPlanType.ONE_YEAR, null, today), settings.state.value.readingPlan)
    }

    @Test
    fun `elegir el mismo plan no lo reinicia`() = runTest {
        val start = today.minusDays(30)
        settings.state.value = settings.state.value.copy(readingPlan = ReadingPlanConfig(ReadingPlanType.ONE_YEAR, startDate = start))
        val vm = settingsVm()
        vm.selectPlanType(ReadingPlanType.ONE_YEAR)
        assertEquals(start, settings.state.value.readingPlan.startDate)
        vm.restartPlan()
        assertEquals(today, settings.state.value.readingPlan.startDate)
    }

    @Test
    fun `la meta semanal se limita y se guarda para esta semana y por defecto`() = runTest {
        val vm = settingsVm()
        vm.setWeeklyGoal(9)
        assertEquals(5, settings.state.value.weeklyGoalDefault)
        assertEquals(5, goals.targets.value[monday])
        assertEquals(5, vm.state.value.weeklyGoal)
    }

    @Test
    fun `al cambiar de semana se muestra y se edita la meta nueva`() = runTest {
        val vm = settingsVm()
        vm.setWeeklyGoal(4)
        goals.setTarget(monday.plusWeeks(1), 1)
        time.date = monday.plusWeeks(1)
        assertEquals(1, vm.state.value.weeklyGoal)
        vm.setWeeklyGoal(3)
        assertEquals(4, goals.targets.value[monday])
        assertEquals(3, goals.targets.value[monday.plusWeeks(1)])
    }

    @Test
    fun `el recordatorio guarda estado, hora y habito y conserva la hora al apagarlo`() = runTest {
        val vm = settingsVm()
        vm.setReminderEnabled(true)
        vm.setReminderTime(LocalTime.of(6, 15))
        vm.setReminderHabit("Después\ndel café" + "x".repeat(100))
        vm.setReminderEnabled(false)
        val saved = vm.state.value.settings.reminder
        assertEquals(false, saved.enabled)
        assertEquals(LocalTime.of(6, 15), saved.time)
        assertTrue(saved.habit.startsWith("Después del café"))
        assertEquals(60, saved.habit.length)
    }

    @Test
    fun `importar pide confirmacion y luego restaura`() = runTest {
        val vm = settingsVm()
        vm.requestImport("{json}")
        assertEquals("{json}", vm.state.value.pendingImport)
        assertNull(backup.imported)
        vm.confirmImport()
        assertEquals("{json}", backup.imported)
        assertEquals(BackupMessage.IMPORTED, vm.state.value.message)
        vm.onMessageShown()
        assertNull(vm.state.value.message)
    }

    @Test
    fun `un respaldo invalido se informa`() = runTest {
        backup.importError = InvalidBackupException("mal")
        val vm = settingsVm()
        vm.requestImport("x")
        vm.confirmImport()
        assertEquals(BackupMessage.IMPORT_INVALID, vm.state.value.message)
        vm.requestImport(null)
        assertEquals(BackupMessage.IMPORT_FAILED, vm.state.value.message)
    }

    @Test
    fun `cancelar la importacion no toca los datos`() = runTest {
        val vm = settingsVm()
        vm.requestImport("x")
        vm.cancelImport()
        assertNull(vm.state.value.pendingImport)
        assertNull(backup.imported)
    }

    @Test
    fun `el flujo de primera vez guarda plan y meta y se marca completado`() = runTest {
        val rules = FakeLifeRuleRepository()
        val vm = OnboardingViewModel(settings, goals, rules, NewVersePolicy(), time)
        vm.next()
        assertEquals(OnboardingStep.PLAN, vm.state.value.step)
        vm.selectPlanType(ReadingPlanType.ONE_YEAR)
        vm.next()
        vm.setWeeklyGoal(3)
        vm.next()
        assertEquals(OnboardingStep.RULES, vm.state.value.step)
        vm.setRule(0, " No mentir ")
        vm.setRule(2, "Dormir temprano")
        vm.finish()

        assertEquals(listOf("No mentir", "Dormir temprano"), rules.rules.value.map { it.text })

        assertTrue(vm.state.value.finished)
        val saved = settings.state.value
        assertTrue(saved.onboardingCompleted)
        assertEquals(ReadingPlanType.ONE_YEAR, saved.readingPlan.type)
        assertEquals(today, saved.readingPlan.startDate)
        assertEquals(3, saved.weeklyGoalDefault)
        assertEquals(3, goals.targets.value[monday])
    }
}

package com.panoplia.feature.liferules

import app.cash.turbine.test
import com.panoplia.core.model.LifeRule
import com.panoplia.core.model.event.ProgressEvent
import com.panoplia.core.testing.FakeLifeRuleRepository
import com.panoplia.core.testing.FakeProgressEventRepository
import com.panoplia.core.testing.FakeProgressEventSink
import com.panoplia.core.testing.FixedTimeProvider
import com.panoplia.core.testing.TestDispatcherProvider
import com.panoplia.core.testing.MainDispatcherRule
import com.panoplia.domain.progression.LevelCurve
import com.panoplia.domain.progression.ObserveArmorStatus
import com.panoplia.domain.progression.XpCalculator
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

class LifeRulesTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val today = LocalDate.of(2026, 12, 22)
    private val time = FixedTimeProvider(today)
    private val repo = FakeLifeRuleRepository()
    private val sink = FakeProgressEventSink()
    private val armor = ObserveArmorStatus(FakeProgressEventRepository(), XpCalculator(), LevelCurve(), time, TestDispatcherProvider())

    @Test
    fun `se anaden, editan y quitan reglas con un maximo de cinco`() = runTest {
        val vm = LifeRulesViewModel(repo)
        vm.state.test {
            awaitItem()
            repeat(LifeRule.MAX_ACTIVE + 1) { i ->
                vm.onNewTextChange("Regla $i")
                vm.add()
            }
            var state = expectMostRecentItem()
            assertEquals(LifeRule.MAX_ACTIVE, state.rules.size)
            assertFalse(state.canAdd)

            vm.startEditing(state.rules.first())
            vm.onEditingTextChange("No mentir")
            vm.saveEditing()
            vm.remove(state.rules.last().id)
            state = expectMostRecentItem()
            assertEquals("No mentir", state.rules.first().text)
            assertEquals(LifeRule.MAX_ACTIVE - 1, state.rules.size)
            assertTrue(state.canAdd)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `el check-in guarda lo marcado y emite el evento`() = runTest {
        val a = repo.saveRule(LifeRule(text = "A"))
        val b = repo.saveRule(LifeRule(text = "B"))
        val vm = CheckInViewModel(repo, sink, armor, time)
        vm.state.test {
            var state = awaitItem()
            if (state.loading) state = awaitItem()
            assertFalse(state.checkedIn)
            vm.toggle(a)
            state = expectMostRecentItem()
            assertEquals(1, state.keptCount)
            vm.save()
            state = expectMostRecentItem()
            assertTrue(state.checkedIn)
            assertFalse(state.dirty)
            assertTrue(state.justSaved)
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(mapOf(a to true, b to false), repo.observeChecks(today).first())
        assertEquals(listOf(ProgressEvent.LifeRulesCheckedIn(today, kept = 1, total = 2)), sink.events)
    }

    @Test
    fun `un check-in guardado se puede corregir`() = runTest {
        val a = repo.saveRule(LifeRule(text = "A"))
        repo.saveChecks(today, mapOf(a to true))
        val vm = CheckInViewModel(repo, sink, armor, time)
        vm.state.test {
            var state = awaitItem()
            if (state.loading) state = awaitItem()
            assertTrue(state.checkedIn)
            assertEquals(true, state.kept[a])
            vm.toggle(a)
            assertTrue(expectMostRecentItem().dirty)
            vm.save()
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(mapOf(a to false), repo.observeChecks(today).first())
        assertEquals(ProgressEvent.LifeRulesCheckedIn(today, kept = 0, total = 1), sink.events.last())
    }
}

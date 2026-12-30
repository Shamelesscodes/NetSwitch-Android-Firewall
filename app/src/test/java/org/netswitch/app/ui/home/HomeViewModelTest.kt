package org.netswitch.app.ui.home

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.netswitch.app.discovery.AppCatalog
import org.netswitch.app.discovery.InstalledApp
import org.netswitch.app.rules.RuleRepository
import org.netswitch.app.rules.Rules
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {
    private val apps = MutableStateFlow(listOf(
        InstalledApp("alpha", "A", false),
        InstalledApp("beta", "B", true),
    ))
    private val catalog = object : AppCatalog { override val apps = this@HomeViewModelTest.apps }
    private val store = object : RuleRepository {
        override val rules = MutableStateFlow(Rules())
        var fail = false
        override suspend fun update(transform: (Rules) -> Rules) {
            if (fail) throw IOException()
            rules.update(transform)
        }
    }

    @Before fun setup() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @After fun cleanup() = Dispatchers.resetMain()

    @Test
    fun selectionIsLimitedToCurrentResultsAndBulkEditPreservesOtherNetwork() = runTest {
        val model = HomeViewModel(catalog, store)
        assertTrue(model.uiState.value.loading)
        backgroundScope.launch { model.uiState.collect() }
        runCurrent()
        assertFalse(model.uiState.value.loading)
        model.change(setOf("beta"), mobile = false)
        model.selectAll()
        runCurrent()
        assertEquals(2, model.uiState.value.selected.size)
        model.filter(Filter.System)
        runCurrent()
        assertTrue(model.uiState.value.selected.isEmpty())
        model.selectAll()
        runCurrent()
        model.applySelection(false, null)
        runCurrent()
        assertEquals(setOf("beta"), store.rules.value.wifiDenied)
        assertEquals(setOf("beta"), store.rules.value.mobileDenied)
        assertTrue(model.uiState.value.selected.isEmpty())
    }

    @Test
    fun additionsUpdatesRemovalsAndSearchAreReactive() = runTest {
        val model = HomeViewModel(catalog, store)
        backgroundScope.launch { model.uiState.collect() }
        runCurrent()
        model.select("alpha")
        runCurrent()
        apps.value = listOf(InstalledApp("beta", "Renamed", true), InstalledApp("new", "New", false))
        runCurrent()
        assertTrue(model.uiState.value.selected.isEmpty())
        assertEquals(2, model.uiState.value.apps.size)
        model.search("rename")
        runCurrent()
        assertEquals("beta", model.uiState.value.apps.single().packageName)
        model.search("missing")
        runCurrent()
        assertTrue(model.uiState.value.apps.isEmpty())
    }

    @Test
    fun retryRestoresCatalogAndFailedWriteDoesNotPublishChanges() = runTest {
        var first = true
        val unstable = object : AppCatalog {
            override val apps = flow {
                if (first) {
                    first = false
                    throw IOException()
                }
                emit(this@HomeViewModelTest.apps.value)
            }
        }
        val model = HomeViewModel(unstable, store)
        backgroundScope.launch { model.uiState.collect() }
        runCurrent()
        assertTrue(model.uiState.value.failed)
        model.retry()
        runCurrent()
        assertFalse(model.uiState.value.failed)
        store.fail = true
        model.change(setOf("alpha"), false, false)
        runCurrent()
        assertTrue(model.controls.value.saveFailed)
        assertTrue(model.uiState.value.rules.fullyBlocked.isEmpty())
        store.fail = false
        model.change(setOf("alpha"), false, false)
        runCurrent()
        assertFalse(model.controls.value.saveFailed)
        assertEquals(setOf("alpha"), model.uiState.value.rules.fullyBlocked)
    }
}

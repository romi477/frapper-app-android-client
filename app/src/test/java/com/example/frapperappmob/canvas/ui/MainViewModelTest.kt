package com.example.frapperappmob.canvas.ui

import com.example.frapperappmob.phrases.domain.QueryMode
import com.example.frapperappmob.testing.TestApp
import com.example.frapperappmob.testing.waitFor
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class MainViewModelTest {
    private var code = 200
    private val requests = CountDownLatch(1)
    private val release = CountDownLatch(1)
    private val phrase = """{"id":1,"target":"a b","translate":"c d","target_tag":"a","target_mask":"10","translate_mask":"10"}"""
    private val app = TestApp {
        requests.countDown()
        release.await(5, TimeUnit.SECONDS)
        code to "[$phrase]"
    }
    private val dispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        app.close()
    }

    @Test
    fun resultOfAQueryStartedBeforeResetDoesNotFillTheFreshCanvases() = runTest(dispatcher) {
        val vm = MainViewModel(app.settings, app.phrases)
        vm.onModeChange(QueryMode.COUNT)
        vm.onRun()
        assertTrue(requests.await(5, TimeUnit.SECONDS))

        vm.onResetAll()
        release.countDown()

        val st = waitFor { vm.state.first { !it.running } }
        assertTrue(st.canvases.all { it.batches.isEmpty() })
    }

    @Test
    fun switchingCanvasKeepsModeAndQuery() = runTest(dispatcher) {
        val vm = MainViewModel(app.settings, app.phrases)
        vm.onModeChange(QueryMode.TAIL)
        vm.onQueryChange("200:10")
        vm.onCanvasChange(2)
        assertEquals(2, vm.state.value.active)
        assertEquals(QueryMode.TAIL, vm.state.value.mode)
        assertEquals("200:10", vm.state.value.query)
    }

    @Test
    fun unauthorizedBlocksQueriesAndDropsTheBatch() = runTest(dispatcher) {
        code = 401
        release.countDown()
        val vm = MainViewModel(app.settings, app.phrases)
        vm.onRun()

        val st = waitFor { vm.state.first { it.authRejected && !it.running } }
        assertEquals(0, st.canvas.batches.size)
        assertFalse(st.canRun)

        vm.onRun()
        assertEquals(0, vm.state.value.canvas.batches.size)
    }
}

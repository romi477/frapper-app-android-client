package com.example.frapperappmob.settings.ui

import com.example.frapperappmob.core.network.ApiConfig
import com.example.frapperappmob.testing.TestApp
import com.example.frapperappmob.testing.waitFor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class SettingsViewModelTest {
    private var statsCode = 401
    private val app = TestApp { statsCode to """{"pl":{"count":3,"max_id":3},"en":{"count":1,"max_id":1}}""" }
    private val dispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        app.close()
    }

    @Test
    fun saveKeepsNothingUntilTheServerAcceptsTheLogin() = runTest(dispatcher) {
        val vm = SettingsViewModel(firstRun = true, app.settings, app.phrases)
        vm.onBaseUrlChange("https://frapper.example.com/")
        vm.onUsernameChange("reader")
        vm.onPasswordChange("wrong")

        vm.onSave()
        waitFor { vm.state.first { it.status == ConnectionStatus.WrongCredentials } }
        assertNull(app.settings.settings.filterNotNull().first().connection)
        assertNull(vm.state.value.event)

        statsCode = 200
        vm.onPasswordChange("right")
        vm.onSave()
        waitFor { vm.state.first { it.event == SettingsEvent.Saved } }
        val saved = waitFor { app.settings.settings.first { it?.connection != null } }
        assertEquals(ApiConfig("https://frapper.example.com", "reader", "right"), saved?.connection)
    }
}

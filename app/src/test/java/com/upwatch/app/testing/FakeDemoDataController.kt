package com.upwatch.app.testing

import com.upwatch.app.data.repository.DemoDataController
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Pengisi data demo palsu buat unit test SettingsViewModel (jalur sukses/gagal/sibuk). */
class FakeDemoDataController : DemoDataController {

    var seedResult: List<Long> = listOf(1L, 2L, 3L)
    var deleteResult: Int = 3
    var seedCalls: Int = 0
        private set
    var deleteCalls: Int = 0
        private set
    var failure: Throwable? = null
    var gate: CompletableDeferred<Unit>? = null
    private val demoActive = MutableStateFlow(false)
    override val securityDemoActive: StateFlow<Boolean> = demoActive

    /** Atur status data demo langsung dari test layar keamanan. */
    fun setSecurityDemoActive(active: Boolean) {
        demoActive.value = active
    }

    override suspend fun seedDemoData(nowMillis: Long): List<Long> {
        seedCalls++
        gate?.await()
        failure?.let { throw it }
        demoActive.value = true
        return seedResult
    }

    override suspend fun deleteDemoData(): Int {
        deleteCalls++
        gate?.await()
        failure?.let { throw it }
        demoActive.value = false
        return deleteResult
    }
}

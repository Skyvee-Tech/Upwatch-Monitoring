package com.upwatch.app.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** Kontrak penyimpanan ID monitor demo; interface supaya DemoDataSeeder bisa dites tanpa DataStore. */
interface DemoIdStore {
    suspend fun getIds(): Set<Long>
    suspend fun saveIds(ids: Set<Long>)

    /** True selama data demo (termasuk dataset keamanan demo) aktif. */
    val securityDemoActive: Flow<Boolean>

    suspend fun saveSecurityDemoActive(active: Boolean)
}

// DataStore cuma dibuat sekali per proses (delegate top-level), file terpisah dari settings nanti.
private val Context.demoDataStore: DataStore<Preferences> by preferencesDataStore(name = "demo_data")
private val DEMO_MONITOR_IDS = stringSetPreferencesKey("demo_monitor_ids")
private val SECURITY_DEMO_ACTIVE = booleanPreferencesKey("security_demo_active")

/** Simpan ID monitor demo sebagai string set di Preferences DataStore. */
class PreferencesDemoIdStore(private val dataStore: DataStore<Preferences>) : DemoIdStore {

    override suspend fun getIds(): Set<Long> =
        dataStore.data.first()[DEMO_MONITOR_IDS].orEmpty().mapNotNull { it.toLongOrNull() }.toSet()

    override suspend fun saveIds(ids: Set<Long>) {
        dataStore.edit { preferences ->
            if (ids.isEmpty()) {
                preferences.remove(DEMO_MONITOR_IDS)
            } else {
                preferences[DEMO_MONITOR_IDS] = ids.map { it.toString() }.toSet()
            }
        }
    }

    override val securityDemoActive: Flow<Boolean> =
        dataStore.data.map { it[SECURITY_DEMO_ACTIVE] ?: false }

    override suspend fun saveSecurityDemoActive(active: Boolean) {
        dataStore.edit { preferences ->
            if (active) preferences[SECURITY_DEMO_ACTIVE] = true else preferences.remove(SECURITY_DEMO_ACTIVE)
        }
    }
}

/** Dipanggil modul Hilt; `applicationContext` biar nggak nyimpen referensi Activity. */
fun createDemoIdStore(context: Context): DemoIdStore =
    PreferencesDemoIdStore(context.applicationContext.demoDataStore)

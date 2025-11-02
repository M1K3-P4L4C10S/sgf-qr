package com.example.app_gestionlotefarmaceutico.data.auth

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.authDataStore: DataStore<Preferences> by preferencesDataStore(name = "auth_prefs")

class AuthDataStore(context: Context) {

    private val appContext = context.applicationContext

    companion object {
        private val KEY_NOMBRE = stringPreferencesKey("nombre")
        private val KEY_ROL = stringPreferencesKey("rol")
    }

    suspend fun setNombre(nombre: String) {
        appContext.authDataStore.edit { it[KEY_NOMBRE] = nombre }
    }

    suspend fun setUserRole(rol: String) {
        appContext.authDataStore.edit { it[KEY_ROL] = rol }
    }

    suspend fun getNombre(): String? =
        appContext.authDataStore.data.map { it[KEY_NOMBRE] }.first()

    suspend fun getUserRole(): String? =
        appContext.authDataStore.data.map { it[KEY_ROL] }.first()

    suspend fun clear() {
        appContext.authDataStore.edit { it.clear() }
    }
}

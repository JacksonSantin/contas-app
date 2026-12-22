package br.com.contas.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore("config")

class Prefs(private val context: Context) {
    companion object {
        val ATIVAS = booleanPreferencesKey("notificacoes_ativas")
        val HORA = intPreferencesKey("hora_notificacao")
    }

    val ativas: Flow<Boolean> = context.dataStore.data.map { it[ATIVAS] ?: true }
    val hora: Flow<Int> = context.dataStore.data.map { it[HORA] ?: 9 }

    suspend fun setAtivas(v: Boolean) { context.dataStore.edit { it[ATIVAS] = v } }
    suspend fun setHora(v: Int) { context.dataStore.edit { it[HORA] = v } }
}

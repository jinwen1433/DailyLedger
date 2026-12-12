package com.jw.dailyledger.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface SettingsStore {
    val settings: Flow<AppSettings>

    suspend fun setCurrency(currency: LedgerCurrency)

    suspend fun setShowDecimals(showDecimals: Boolean)
}

private val Context.ledgerSettingsDataStore by preferencesDataStore(name = "ledger-settings")

class DataStoreSettingsStore(
    private val context: Context,
) : SettingsStore {
    override val settings: Flow<AppSettings> =
        context.ledgerSettingsDataStore.data.map { preferences ->
            val currency = preferences[CURRENCY]
                ?.let { value -> LedgerCurrency.entries.firstOrNull { it.code == value } }
            AppSettings(
                currency = currency,
                showDecimals = preferences[SHOW_DECIMALS] ?: false,
            )
        }

    override suspend fun setCurrency(currency: LedgerCurrency) {
        context.ledgerSettingsDataStore.edit { preferences ->
            preferences[CURRENCY] = currency.code
        }
    }

    override suspend fun setShowDecimals(showDecimals: Boolean) {
        context.ledgerSettingsDataStore.edit { preferences ->
            preferences[SHOW_DECIMALS] = showDecimals
        }
    }

    private companion object {
        val CURRENCY = stringPreferencesKey("currency")
        val SHOW_DECIMALS = booleanPreferencesKey("show_decimals")
    }
}

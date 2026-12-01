package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.pharmacyDataStore: DataStore<Preferences> by preferencesDataStore(name = "pharmacy_settings")

data class PharmacySettings(
    val pharmacyName: String = "RxLedger Pharmacy BD",
    val currencySymbol: String = "৳",
    val defaultMarkupPercent: Double = 25.0
)

class SettingsDataStore(private val context: Context) {
    private object Keys {
        val PHARMACY_NAME = stringPreferencesKey("pharmacy_name")
        val CURRENCY_SYMBOL = stringPreferencesKey("currency_symbol")
        val DEFAULT_MARKUP = doublePreferencesKey("default_markup")
    }

    val settingsFlow: Flow<PharmacySettings> = context.pharmacyDataStore.data.map { prefs ->
        PharmacySettings(
            pharmacyName = prefs[Keys.PHARMACY_NAME] ?: "RxLedger Pharmacy BD",
            currencySymbol = prefs[Keys.CURRENCY_SYMBOL] ?: "৳",
            defaultMarkupPercent = prefs[Keys.DEFAULT_MARKUP] ?: 25.0
        )
    }

    suspend fun updateCurrency(symbol: String) {
        context.pharmacyDataStore.edit { it[Keys.CURRENCY_SYMBOL] = symbol }
    }

    suspend fun updatePharmacyName(name: String) {
        val trimmed = name.trim()
        if (trimmed.isNotEmpty()) {
            context.pharmacyDataStore.edit { it[Keys.PHARMACY_NAME] = trimmed }
        }
    }

    suspend fun updateDefaultMarkup(markup: Double) {
        context.pharmacyDataStore.edit { it[Keys.DEFAULT_MARKUP] = markup.coerceIn(0.0, 500.0) }
    }
}

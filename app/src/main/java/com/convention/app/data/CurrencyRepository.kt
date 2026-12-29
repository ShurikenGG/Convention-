package com.convention.app.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Currencies supported by the app. [DA] is the default (Algerian dinar). */
enum class AppCurrency(val code: String, val symbol: String, val label: String) {
    DA("DA", "DA", "DA — Algerian Dinar"),
    EUR("EUR", "€", "€ — Euro"),
    USD("USD", "$", "$ — US Dollar");

    /** Short text shown in the top-bar selector, e.g. `DA`, `€`, `$`. */
    val shortLabel: String get() = if (this == DA) code else symbol

    companion object {
        fun fromCode(code: String?): AppCurrency =
            entries.firstOrNull { it.code == code } ?: DA
    }
}

private val Context.dataStore by preferencesDataStore(name = "convention_settings")

class CurrencyRepository(private val context: Context) {

    private val currencyKey = stringPreferencesKey("currency")

    /** Emits the stored currency, defaulting to [AppCurrency.DA]. */
    val currencyFlow: Flow<AppCurrency> = context.dataStore.data.map { prefs ->
        AppCurrency.fromCode(prefs[currencyKey])
    }

    suspend fun setCurrency(currency: AppCurrency) {
        context.dataStore.edit { prefs ->
            prefs[currencyKey] = currency.code
        }
    }
}

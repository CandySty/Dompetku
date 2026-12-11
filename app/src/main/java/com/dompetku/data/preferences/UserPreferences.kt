package com.dompetku.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.security.MessageDigest

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "dompetku_prefs")

enum class DateFormatOption(val pattern: String, val label: String) {
    DD_MMM_YYYY("dd MMM yyyy", "11 Des 2026"),
    DD_MM_YYYY("dd/MM/yyyy", "11/12/2026"),
    YYYY_MM_DD("yyyy-MM-dd", "2026-12-11")
}

enum class CurrencyFormatOption(val label: String) {
    RP_DOT("Rp1.000.000"),
    RP_SPACE("Rp 1.000.000")
}

data class UserSettingsState(
    val isDarkMode: Boolean = true,
    val dateFormat: DateFormatOption = DateFormatOption.DD_MMM_YYYY,
    val currencyFormat: CurrencyFormatOption = CurrencyFormatOption.RP_DOT,
    val pinHash: String? = null
) {
    val isPinEnabled: Boolean get() = !pinHash.isNullOrBlank()
}

class UserPreferences(private val context: Context) {
    private object Keys {
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val DATE_FORMAT = stringPreferencesKey("date_format")
        val CURRENCY_FORMAT = stringPreferencesKey("currency_format")
        val PIN_HASH = stringPreferencesKey("pin_hash")
    }

    val settingsFlow: Flow<UserSettingsState> = context.dataStore.data.map { prefs ->
        val darkMode = prefs[Keys.DARK_MODE] ?: true // Default Dark Mode
        val dateFormat = runCatching {
            DateFormatOption.valueOf(prefs[Keys.DATE_FORMAT] ?: DateFormatOption.DD_MMM_YYYY.name)
        }.getOrDefault(DateFormatOption.DD_MMM_YYYY)
        val currencyFormat = runCatching {
            CurrencyFormatOption.valueOf(prefs[Keys.CURRENCY_FORMAT] ?: CurrencyFormatOption.RP_DOT.name)
        }.getOrDefault(CurrencyFormatOption.RP_DOT)
        val pinHash = prefs[Keys.PIN_HASH]

        UserSettingsState(
            isDarkMode = darkMode,
            dateFormat = dateFormat,
            currencyFormat = currencyFormat,
            pinHash = pinHash
        )
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun setDateFormat(option: DateFormatOption) {
        context.dataStore.edit { it[Keys.DATE_FORMAT] = option.name }
    }

    suspend fun setCurrencyFormat(option: CurrencyFormatOption) {
        context.dataStore.edit { it[Keys.CURRENCY_FORMAT] = option.name }
    }

    suspend fun setPin(pin: String?) {
        context.dataStore.edit { prefs ->
            if (pin.isNullOrBlank()) {
                prefs.remove(Keys.PIN_HASH)
            } else {
                prefs[Keys.PIN_HASH] = hashPin(pin)
            }
        }
    }

    fun verifyPin(input: String, storedHash: String?): Boolean {
        if (storedHash.isNullOrBlank()) return true
        return hashPin(input) == storedHash
    }

    private fun hashPin(pin: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(pin.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}

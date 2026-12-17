package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "truckkhata_prefs")

data class LocalAppSettings(
  val language: AppLanguage = AppLanguage.EN,
  val largeText: Boolean = false,
  val pinCode: String = "",
  val activeMode: String = "OWNER",
  val biometricEnabled: Boolean = false,
  val onboardingCompleted: Boolean = false
)

class PreferencesManager(context: Context) {
  private val appContext = context.applicationContext

  private object Keys {
    val LANGUAGE = stringPreferencesKey("language")
    val LARGE_TEXT = booleanPreferencesKey("large_text")
    val PIN_CODE = stringPreferencesKey("pin_code")
    val ACTIVE_MODE = stringPreferencesKey("active_mode")
    val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
    val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
  }

  val settingsFlow: Flow<LocalAppSettings> = appContext.dataStore.data.map { prefs ->
    LocalAppSettings(
      language = AppLanguage.fromCode(prefs[Keys.LANGUAGE]),
      largeText = prefs[Keys.LARGE_TEXT] ?: false,
      pinCode = prefs[Keys.PIN_CODE] ?: "",
      activeMode = prefs[Keys.ACTIVE_MODE] ?: "OWNER",
      biometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: false,
      onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false
    )
  }

  suspend fun setLanguage(language: AppLanguage) {
    appContext.dataStore.edit { it[Keys.LANGUAGE] = language.code }
  }

  suspend fun setLargeText(enabled: Boolean) {
    appContext.dataStore.edit { it[Keys.LARGE_TEXT] = enabled }
  }

  suspend fun setPinCode(pin: String) {
    appContext.dataStore.edit { it[Keys.PIN_CODE] = pin }
  }

  suspend fun setActiveMode(mode: String) {
    appContext.dataStore.edit { it[Keys.ACTIVE_MODE] = mode }
  }

  suspend fun setBiometricEnabled(enabled: Boolean) {
    appContext.dataStore.edit { it[Keys.BIOMETRIC_ENABLED] = enabled }
  }

  suspend fun setOnboardingCompleted(completed: Boolean) {
    appContext.dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
  }
}

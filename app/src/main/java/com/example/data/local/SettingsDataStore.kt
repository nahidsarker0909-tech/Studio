package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppSettings
import com.example.data.model.SmsSendMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "rent_ledger_settings")

interface SettingsSource {
    val settingsFlow: Flow<AppSettings>
    suspend fun updateSettings(transform: (AppSettings) -> AppSettings)
}

class SettingsDataStore(private val context: Context) : SettingsSource {

    private object Keys {
        val BUILDING_NAME = stringPreferencesKey("building_name")
        val IS_BANGLA = booleanPreferencesKey("is_bangla")
        val SMS_MODE = stringPreferencesKey("preferred_sms_mode")
        val AUTO_PROMPT_SMS = booleanPreferencesKey("auto_prompt_sms_on_payment")
        val CONFIRMATION_TEMPLATE = stringPreferencesKey("confirmation_template")
        val DUE_TEMPLATE = stringPreferencesKey("due_reminder_template")
        val MONTH_START_TEMPLATE = stringPreferencesKey("month_start_template")
    }

    override val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        val defaults = AppSettings()
        val mode = enumValues<SmsSendMode>().firstOrNull {
            it.name == prefs[Keys.SMS_MODE]
        } ?: defaults.preferredSmsMode

        AppSettings(
            buildingName = prefs[Keys.BUILDING_NAME] ?: defaults.buildingName,
            isBangla = prefs[Keys.IS_BANGLA] ?: defaults.isBangla,
            preferredSmsMode = mode,
            autoPromptSmsOnPayment = prefs[Keys.AUTO_PROMPT_SMS] ?: defaults.autoPromptSmsOnPayment,
            confirmationTemplate = prefs[Keys.CONFIRMATION_TEMPLATE] ?: defaults.confirmationTemplate,
            dueReminderTemplate = prefs[Keys.DUE_TEMPLATE] ?: defaults.dueReminderTemplate,
            monthStartTemplate = prefs[Keys.MONTH_START_TEMPLATE] ?: defaults.monthStartTemplate
        )
    }

    override suspend fun updateSettings(transform: (AppSettings) -> AppSettings) {
        context.dataStore.edit { prefs ->
            val defaults = AppSettings()
            val currentMode = enumValues<SmsSendMode>().firstOrNull {
                it.name == prefs[Keys.SMS_MODE]
            } ?: defaults.preferredSmsMode
            val current = AppSettings(
                buildingName = prefs[Keys.BUILDING_NAME] ?: defaults.buildingName,
                isBangla = prefs[Keys.IS_BANGLA] ?: defaults.isBangla,
                preferredSmsMode = currentMode,
                autoPromptSmsOnPayment = prefs[Keys.AUTO_PROMPT_SMS] ?: defaults.autoPromptSmsOnPayment,
                confirmationTemplate = prefs[Keys.CONFIRMATION_TEMPLATE] ?: defaults.confirmationTemplate,
                dueReminderTemplate = prefs[Keys.DUE_TEMPLATE] ?: defaults.dueReminderTemplate,
                monthStartTemplate = prefs[Keys.MONTH_START_TEMPLATE] ?: defaults.monthStartTemplate
            )
            val updated = transform(current)
            prefs[Keys.BUILDING_NAME] = updated.buildingName
            prefs[Keys.IS_BANGLA] = updated.isBangla
            prefs[Keys.SMS_MODE] = updated.preferredSmsMode.name
            prefs[Keys.AUTO_PROMPT_SMS] = updated.autoPromptSmsOnPayment
            prefs[Keys.CONFIRMATION_TEMPLATE] = updated.confirmationTemplate
            prefs[Keys.DUE_TEMPLATE] = updated.dueReminderTemplate
            prefs[Keys.MONTH_START_TEMPLATE] = updated.monthStartTemplate
        }
    }
}

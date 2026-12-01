package com.crossdrivemissions.crossdrive.core.onboarding

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.onboardingDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "crossdrive_onboarding",
)

interface OnboardingStore {
    suspend fun isCompleted(): Boolean

    suspend fun markCompleted()
}

class DataStoreOnboardingStore(
    private val appContext: Context,
) : OnboardingStore {
    override suspend fun isCompleted(): Boolean =
        appContext.onboardingDataStore.data
            .map { prefs -> prefs[KEY_ONBOARDING_DONE] ?: false }
            .first()

    override suspend fun markCompleted() {
        appContext.onboardingDataStore.edit { prefs ->
            prefs[KEY_ONBOARDING_DONE] = true
        }
    }

    private companion object {
        val KEY_ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
    }
}

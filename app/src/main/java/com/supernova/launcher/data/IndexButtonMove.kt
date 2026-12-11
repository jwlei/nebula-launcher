package com.supernova.launcher.data

import androidx.datastore.core.DataMigration
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.supernova.launcher.ui.DrawerIndexButton
import com.supernova.launcher.ui.DrawerSearchShow

// Nebula: the Search by index button moved from the tab bar's row into the
// drawer's search row, which now says whether it shows (drawerSearchShow).
// A store that had the button on keeps it, beside the field.
object IndexButtonMove : DataMigration<Preferences> {

    private val BUTTON = stringPreferencesKey("drawer_index_button")
    private val SHOW = stringPreferencesKey("drawer_search_show")

    fun hadButton(values: Preferences): Boolean =
        SHOW !in values && values[BUTTON]?.let { it.uppercase() != DrawerIndexButton.OFF.name } == true

    override suspend fun shouldMigrate(currentData: Preferences): Boolean = hadButton(currentData)

    override suspend fun migrate(currentData: Preferences): Preferences =
        currentData.toMutablePreferences().apply { this[SHOW] = DrawerSearchShow.BOTH.name }

    override suspend fun cleanUp() = Unit
}

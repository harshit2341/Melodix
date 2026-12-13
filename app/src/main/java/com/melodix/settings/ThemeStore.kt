package com.melodix.settings
import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map
private val Context.melodixThemeStore by preferencesDataStore("melodix_theme")
class ThemeStore(private val context:Context) {
    companion object { val BUILT_IN_THEMES=listOf("Retro Vintage","AMOLED Dark","Minimal White","Luxury Gold","Nature Green","Synthwave","Ocean Blue") }
    private val key=stringPreferencesKey("selected_theme")
    val selectedTheme=context.melodixThemeStore.data.map { it[key] ?: "Luxury Gold" }
    suspend fun setTheme(name:String) { context.melodixThemeStore.edit { it[key]=name.takeIf { it in BUILT_IN_THEMES } ?: "Luxury Gold" } }
}
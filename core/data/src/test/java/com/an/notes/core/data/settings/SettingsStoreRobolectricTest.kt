package com.an.notes.core.data.settings

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.an.notes.core.common.settings.AccentTheme
import com.an.notes.core.common.settings.AppLanguage
import com.an.notes.core.common.settings.BottomDockStyle
import com.an.notes.core.common.settings.NoteFont
import com.an.notes.core.common.settings.NotesViewMode
import com.an.notes.core.common.settings.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SettingsStoreRobolectricTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("vnotes_settings", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test
    fun defaults_areSystemCustomPaletteBeVietnamProAndGrid() {
        val store = SettingsStore(context)
        assertEquals(ThemeMode.SYSTEM, store.themeMode.value)
        assertFalse(store.dynamicColor.value)
        assertEquals(AppLanguage.SYSTEM, store.language.value)
        assertEquals(NoteFont.BE_VIETNAM_PRO, store.defaultFont.value)
        assertEquals(NotesViewMode.GRID, store.viewMode.value)
        assertEquals(BottomDockStyle.CLASSIC, store.bottomDockStyle.value)
        assertEquals(AccentTheme.DEFAULT, store.accentTheme.value)
    }

    @Test
    fun setters_updateFlowsAndPersistAcrossInstances() {
        val first = SettingsStore(context)
        first.setThemeMode(ThemeMode.DARK)
        first.setDynamicColor(true)
        first.setLanguage(AppLanguage.VIETNAMESE)
        first.setDefaultFont(NoteFont.PATRICK_HAND)
        first.setViewMode(NotesViewMode.LIST)
        first.setBottomDockStyle(BottomDockStyle.FLOATING_DOCK)
        first.setAccentTheme(AccentTheme.OCEAN)

        assertEquals(ThemeMode.DARK, first.themeMode.value)
        assertTrue(first.dynamicColor.value)
        assertEquals(AppLanguage.VIETNAMESE, first.language.value)
        assertEquals(NoteFont.PATRICK_HAND, first.defaultFont.value)
        assertEquals(NotesViewMode.LIST, first.viewMode.value)
        assertEquals(BottomDockStyle.FLOATING_DOCK, first.bottomDockStyle.value)
        assertEquals(AccentTheme.OCEAN, first.accentTheme.value)

        val reloaded = SettingsStore(context)
        assertEquals(ThemeMode.DARK, reloaded.themeMode.value)
        assertTrue(reloaded.dynamicColor.value)
        assertEquals(AppLanguage.VIETNAMESE, reloaded.language.value)
        assertEquals(NoteFont.PATRICK_HAND, reloaded.defaultFont.value)
        assertEquals(NotesViewMode.LIST, reloaded.viewMode.value)
        assertEquals(BottomDockStyle.FLOATING_DOCK, reloaded.bottomDockStyle.value)
        assertEquals(AccentTheme.OCEAN, reloaded.accentTheme.value)
    }
}

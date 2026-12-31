package com.an.notes.core.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.an.notes.core.common.settings.AppStyle
import com.an.notes.core.common.settings.PaperPattern
import com.an.notes.core.common.settings.RepeatMode
import com.an.notes.core.data.reminder.ReminderScheduler
import com.an.notes.core.data.settings.SettingsStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OfflineSuiteDataTest {

    @Test
    fun nextTriggerMillis_handlesAllRepeatModes() {
        val base = Calendar.getInstance().apply {
            set(2026, Calendar.JANUARY, 10, 9, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        assertNull(ReminderScheduler.nextTriggerMillis(base, RepeatMode.NONE))

        val daily = ReminderScheduler.nextTriggerMillis(base, RepeatMode.DAILY)
        assertNotNull(daily)
        assertEquals(24L * 60L * 60L * 1000L, daily!! - base)

        val weekly = ReminderScheduler.nextTriggerMillis(base, RepeatMode.WEEKLY)
        assertNotNull(weekly)
        assertEquals(7L * 24L * 60L * 60L * 1000L, weekly!! - base)

        val monthly = ReminderScheduler.nextTriggerMillis(base, RepeatMode.MONTHLY)
        assertNotNull(monthly)
        assertTrue(monthly!! > weekly)
    }

    @Test
    fun settingsStore_persistsNotebookStylePaperPatternAndAppLock() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = SettingsStore(context)

        store.setAppStyle(AppStyle.NOTEBOOK)
        store.setPaperPattern(PaperPattern.DOTTED)
        store.setAppLockEnabled(true)

        val reloaded = SettingsStore(context)
        assertEquals(AppStyle.NOTEBOOK, reloaded.appStyle.value)
        assertEquals(PaperPattern.DOTTED, reloaded.paperPattern.value)
        assertTrue(reloaded.appLockEnabled.value)
    }
}

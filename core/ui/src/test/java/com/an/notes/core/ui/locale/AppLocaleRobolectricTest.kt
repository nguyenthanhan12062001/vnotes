package com.an.notes.core.ui.locale

import android.content.Context
import android.content.ContextWrapper
import androidx.activity.OnBackPressedDispatcherOwner
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.fragment.app.FragmentActivity
import androidx.test.core.app.ApplicationProvider
import com.an.notes.core.common.settings.AppLanguage
import com.an.notes.core.ui.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AppLocaleRobolectricTest {

    @Test
    fun localeFor_returnsExpectedLocaleOrNullForSystem() {
        assertNull(AppLocale.localeFor(AppLanguage.SYSTEM))
        assertEquals("en", AppLocale.localeFor(AppLanguage.ENGLISH)?.language)
        assertEquals("vi", AppLocale.localeFor(AppLanguage.VIETNAMESE)?.language)
    }

    @Test
    fun contextFor_returnsSameContextForSystem() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertSame(context, AppLocale.contextFor(context, AppLanguage.SYSTEM))
    }

    @Test
    fun string_resolvesEnglishAndVietnameseResources() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Settings", AppLocale.string(context, AppLanguage.ENGLISH, R.string.action_settings))
        assertEquals("Cài đặt", AppLocale.string(context, AppLanguage.VIETNAMESE, R.string.action_settings))
        assertEquals("Save", AppLocale.string(context, AppLanguage.ENGLISH, R.string.action_save))
        assertEquals("Lưu", AppLocale.string(context, AppLanguage.VIETNAMESE, R.string.action_save))
    }

    @Test
    fun wrapContext_preservesActivityOwnersAndLocalizesResources() {
        val activity = Robolectric.buildActivity(FragmentActivity::class.java).create().get()
        val config = AppLocale.configurationFor(activity, AppLocale.localeFor(AppLanguage.VIETNAMESE)!!)
        val wrapped = AppLocale.wrapContext(activity, config)

        assertEquals("Cài đặt", wrapped.resources.getString(R.string.action_settings))
        assertTrue(wrapped is ContextWrapper)

        var current: Context? = wrapped
        var foundRegistryOwner: ActivityResultRegistryOwner? = null
        var foundBackOwner: OnBackPressedDispatcherOwner? = null
        while (current is ContextWrapper) {
            if (current is ActivityResultRegistryOwner && foundRegistryOwner == null) {
                foundRegistryOwner = current
            }
            if (current is OnBackPressedDispatcherOwner && foundBackOwner == null) {
                foundBackOwner = current
            }
            current = current.baseContext
        }
        assertSame(activity, foundRegistryOwner)
        assertSame(activity, foundBackOwner)
    }
}

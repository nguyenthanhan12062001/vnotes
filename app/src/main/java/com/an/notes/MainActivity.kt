package com.an.notes

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.an.notes.core.common.settings.ThemeMode
import com.an.notes.core.ui.locale.ProvideAppLocale
import com.an.notes.core.ui.theme.NotesTheme
import com.an.notes.di.AppContainer
import com.an.notes.feature.editor.EditorScreen
import com.an.notes.feature.editor.EditorViewModel
import com.an.notes.feature.notes.NotesScreen
import com.an.notes.feature.notes.NotesViewModel
import com.an.notes.feature.settings.AboutScreen
import com.an.notes.feature.settings.SettingsScreen
import com.an.notes.feature.settings.SettingsViewModel
import com.an.notes.reminder.ReminderWorker
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Activity duy nhất của app.
 *
 * Kế thừa FragmentActivity vì BiometricPrompt yêu cầu FragmentActivity.
 * Không có intent-filter nào ngoài MAIN/LAUNCHER, nên Intent duy nhất mà Activity
 * này nhận được là từ PendingIntent nội bộ của [ReminderWorker].
 *
 * Bảo mật: extra từ Intent chỉ được dùng như một note id đã kiểm tra (> 0),
 * không bao giờ dùng làm nội dung, đường dẫn hay URL; giá trị sau khi đọc bị xoá
 * khỏi Intent để không bị xử lý lại khi Activity được tạo lại.
 */
class MainActivity : FragmentActivity() {

    private val pendingNoteId = MutableStateFlow<Long?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        consumeReminderIntent(intent)
        val container = (application as NotesApp).container
        setContent {
            val target by pendingNoteId.collectAsStateWithLifecycle()
            VNotesApp(
                container = container,
                pendingNoteId = target,
                onPendingNoteConsumed = { pendingNoteId.value = null },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeReminderIntent(intent)
    }

    /** Chỉ đọc note id; mọi giá trị không hợp lệ bị bỏ qua (fail-closed). */
    private fun consumeReminderIntent(intent: Intent?) {
        val raw = intent?.getLongExtra(ReminderWorker.EXTRA_NOTE_ID, 0L) ?: 0L
        intent?.removeExtra(ReminderWorker.EXTRA_NOTE_ID)
        if (raw > 0L) {
            pendingNoteId.value = raw
        }
    }
}

private object Routes {
    const val NOTES = "notes"
    const val SETTINGS = "settings"
    const val ABOUT = "about"
    const val EDITOR = "editor/{noteId}"
    const val ARG_NOTE_ID = "noteId"

    fun editor(noteId: Long): String = "editor/$noteId"
}

@Composable
private fun VNotesApp(
    container: AppContainer,
    pendingNoteId: Long?,
    onPendingConsumed: () -> Unit,
) {
    val themeMode by container.settings.themeMode.collectAsStateWithLifecycle()
    val dynamicColor by container.settings.dynamicColor.collectAsStateWithLifecycle()
    val language by container.settings.language.collectAsStateWithLifecycle()

    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val context = LocalContext.current

    // Đổi ngôn ngữ thì cập nhật luôn tên/mô tả notification channel.
    LaunchedEffect(language) {
        (context.applicationContext as? NotesApp)?.syncNotificationChannel()
    }

    ProvideAppLocale(language = language) {
        NotesTheme(darkTheme = darkTheme, dynamicColor = dynamicColor) {
            val navController = rememberNavController()

            // Mở ghi chú từ thông báo nhắc hẹn. Chỉ nhận id > 0, id không tồn tại
            // được EditorViewModel xử lý bằng thông báo "không tìm thấy ghi chú".
            LaunchedEffect(pendingNoteId) {
                val id = pendingNoteId
                if (id != null && id > 0L) {
                    navController.navigate(Routes.editor(id)) { launchSingleTop = true }
                    onPendingConsumed()
                }
            }

            NavHost(
                navController = navController,
                startDestination = Routes.NOTES,
                modifier = Modifier,
            ) {
                composable(Routes.NOTES) {
                    val factory = remember {
                        viewModelFactory {
                            initializer {
                                NotesViewModel(container.repository, container.reminders)
                            }
                        }
                    }
                    val vm: NotesViewModel = viewModel(factory = factory)
                    val state by vm.state.collectAsStateWithLifecycle()
                    val tags by vm.tags.collectAsStateWithLifecycle()

                    NotesScreen(
                        state = state,
                        tags = tags,
                        onQuery = vm::setQuery,
                        onFilter = vm::setFilter,
                        onSort = vm::setSort,
                        onTagFilter = vm::setTagFilter,
                        onFavoritesOnly = vm::setFavoritesOnly,
                        onOpen = { noteId -> navController.navigate(Routes.editor(noteId)) },
                        onNew = { navController.navigate(Routes.editor(0L)) },
                        onAction = vm::onAction,
                        onEmptyTrash = vm::emptyTrash,
                        onSettings = { navController.navigate(Routes.SETTINGS) },
                    )
                }

                composable(
                    route = Routes.EDITOR,
                    arguments = listOf(
                        navArgument(Routes.ARG_NOTE_ID) {
                            type = NavType.LongType
                            defaultValue = 0L
                        },
                    ),
                ) { entry ->
                    val noteId = entry.arguments?.getLong(Routes.ARG_NOTE_ID) ?: 0L
                    val factory = remember(noteId) {
                        viewModelFactory {
                            initializer {
                                EditorViewModel(
                                    repository = container.repository,
                                    crypto = container.crypto,
                                    reminders = container.reminders,
                                    noteId = noteId,
                                )
                            }
                        }
                    }
                    val vm: EditorViewModel = viewModel(key = "editor-$noteId", factory = factory)

                    EditorScreen(
                        vm = vm,
                        onBack = { navController.backToNotes() },
                    )
                }

                composable(Routes.SETTINGS) {
                    val factory = remember {
                        viewModelFactory {
                            initializer {
                                SettingsViewModel(container.repository, container.settings)
                            }
                        }
                    }
                    val vm: SettingsViewModel = viewModel(factory = factory)

                    SettingsScreen(
                        vm = vm,
                        onBack = { navController.backToNotes() },
                        onAbout = { navController.navigate(Routes.ABOUT) { launchSingleTop = true } },
                    )
                }

                composable(Routes.ABOUT) {
                    AboutScreen(onBack = { navController.backToNotes() })
                }
            }
        }
    }
}

private fun androidx.navigation.NavController.backToNotes() {
    if (!popBackStack()) {
        navigate(Routes.NOTES)
    }
}

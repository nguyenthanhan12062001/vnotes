package com.an.notes

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import com.an.notes.core.common.settings.NotesViewMode
import com.an.notes.core.common.settings.ThemeMode
import com.an.notes.core.data.db.NoteEntity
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

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.an.notes.core.data.security.BiometricGate
import com.an.notes.widget.VNotesWidgetProvider

class MainActivity : FragmentActivity() {

    private val pendingNoteId = MutableStateFlow<Long?>(null)
    private val pendingQuickAction = MutableStateFlow<String?>(null)
    private val appUnlocked = MutableStateFlow(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        consumeIntent(intent)
        val container = (application as NotesApp).container
        appUnlocked.value = !container.settings.appLockEnabled.value
        setContent {
            val target by pendingNoteId.collectAsStateWithLifecycle()
            val quickAction by pendingQuickAction.collectAsStateWithLifecycle()
            val unlocked by appUnlocked.collectAsStateWithLifecycle()
            VNotesApp(
                container = container,
                pendingNoteId = target,
                pendingQuickAction = quickAction,
                appUnlocked = unlocked,
                onPendingConsumed = { pendingNoteId.value = null },
                onQuickActionConsumed = { pendingQuickAction.value = null },
                onAppUnlocked = { appUnlocked.value = true },
            )
        }
    }

    override fun onStop() {
        super.onStop()
        val container = (application as NotesApp).container
        if (container.settings.appLockEnabled.value && !isChangingConfigurations) {
            appUnlocked.value = false
        }
        VNotesWidgetProvider.requestRefresh(this)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeIntent(intent)
    }

    private fun consumeIntent(intent: Intent?) {
        val raw = intent?.getLongExtra(ReminderWorker.EXTRA_NOTE_ID, 0L) ?: 0L
        intent?.removeExtra(ReminderWorker.EXTRA_NOTE_ID)
        if (raw > 0L) {
            pendingNoteId.value = raw
        }
        val action = intent?.getStringExtra(VNotesWidgetProvider.EXTRA_QUICK_ACTION)
        intent?.removeExtra(VNotesWidgetProvider.EXTRA_QUICK_ACTION)
        if (!action.isNullOrBlank()) {
            pendingQuickAction.value = action
        }
    }
}

private object Routes {
    const val NOTES = "notes"
    const val SETTINGS = "settings"
    const val ABOUT = "about"
    const val EDITOR = "editor/{noteId}?type={type}&templateId={templateId}"
    const val ARG_NOTE_ID = "noteId"
    const val ARG_TYPE = "type"
    const val ARG_TEMPLATE_ID = "templateId"

    fun editor(
        noteId: Long,
        type: String = NoteEntity.TYPE_TEXT,
        templateId: Long = 0L,
    ): String = "editor/$noteId?type=$type&templateId=$templateId"
}

@Composable
private fun VNotesApp(
    container: AppContainer,
    pendingNoteId: Long?,
    pendingQuickAction: String?,
    appUnlocked: Boolean,
    onPendingConsumed: () -> Unit,
    onQuickActionConsumed: () -> Unit,
    onAppUnlocked: () -> Unit,
) {
    val themeMode by container.settings.themeMode.collectAsStateWithLifecycle()
    val dynamicColor by container.settings.dynamicColor.collectAsStateWithLifecycle()
    val language by container.settings.language.collectAsStateWithLifecycle()
    val defaultFont by container.settings.defaultFont.collectAsStateWithLifecycle()
    val viewMode by container.settings.viewMode.collectAsStateWithLifecycle()
    val appStyle by container.settings.appStyle.collectAsStateWithLifecycle()
    val paperPattern by container.settings.paperPattern.collectAsStateWithLifecycle()
    val appLockEnabled by container.settings.appLockEnabled.collectAsStateWithLifecycle()

    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val context = LocalContext.current

    LaunchedEffect(language) {
        (context.applicationContext as? NotesApp)?.syncNotificationChannel()
    }

    ProvideAppLocale(language = language) {
        NotesTheme(
            darkTheme = darkTheme,
            dynamicColor = dynamicColor,
            defaultFont = defaultFont,
            appStyle = appStyle,
            paperPattern = paperPattern,
        ) {
            if (appLockEnabled && !appUnlocked) {
                AppLockOverlay(onUnlocked = onAppUnlocked)
                return@NotesTheme
            }

            val navController = rememberNavController()

            LaunchedEffect(pendingNoteId) {
                val id = pendingNoteId
                if (id != null && id > 0L) {
                    navController.navigate(Routes.editor(id)) { launchSingleTop = true }
                    onPendingConsumed()
                }
            }

            LaunchedEffect(pendingQuickAction) {
                when (pendingQuickAction) {
                    VNotesWidgetProvider.ACTION_NEW_NOTE -> {
                        navController.navigate(Routes.editor(0L)) { launchSingleTop = true }
                        onQuickActionConsumed()
                    }
                    VNotesWidgetProvider.ACTION_NEW_CHECKLIST -> {
                        navController.navigate(Routes.editor(0L, NoteEntity.TYPE_CHECKLIST)) { launchSingleTop = true }
                        onQuickActionConsumed()
                    }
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
                    val notebooks by vm.notebooks.collectAsStateWithLifecycle()
                    val templates by vm.templates.collectAsStateWithLifecycle()

                    NotesScreen(
                        state = state,
                        tags = tags,
                        notebooks = notebooks,
                        templates = templates,
                        viewMode = viewMode,
                        onToggleViewMode = {
                            container.settings.setViewMode(
                                if (viewMode == NotesViewMode.GRID) NotesViewMode.LIST else NotesViewMode.GRID,
                            )
                        },
                        onQuery = vm::setQuery,
                        onFilter = vm::setFilter,
                        onSort = vm::setSort,
                        onTagFilter = vm::setTagFilter,
                        onNotebookFilter = vm::setNotebookFilter,
                        onFavoritesOnly = vm::setFavoritesOnly,
                        onRemindersOnly = vm::setRemindersOnly,
                        onLockedOnly = vm::setLockedOnly,
                        onColorFilter = vm::setColorFilter,
                        onToggleSelect = vm::toggleSelection,
                        onSelectAll = vm::selectAllVisible,
                        onClearSelect = vm::clearSelection,
                        onMoveNotebook = vm::setNotebook,
                        onBatchPin = { vm.batchPin(true) },
                        onBatchColor = vm::batchColor,
                        onBatchNotebook = vm::batchNotebook,
                        onBatchArchive = { vm.batchArchive(true) },
                        onBatchTrash = vm::batchTrash,
                        onBatchRestore = vm::batchRestore,
                        onBatchDeleteForever = vm::batchDeleteForever,
                        onNewFromTemplate = { tplId ->
                            navController.navigate(Routes.editor(0L, templateId = tplId))
                        },
                        onDeleteTemplate = vm::deleteTemplate,
                        onOpen = { noteId -> navController.navigate(Routes.editor(noteId)) },
                        onNew = { navController.navigate(Routes.editor(0L)) },
                        onNewChecklist = {
                            navController.navigate(Routes.editor(0L, NoteEntity.TYPE_CHECKLIST))
                        },
                        onAction = { action, row ->
                            vm.onAction(action, row)
                            VNotesWidgetProvider.requestRefresh(context)
                        },
                        onPickColor = vm::setColor,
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
                        navArgument(Routes.ARG_TYPE) {
                            type = NavType.StringType
                            defaultValue = NoteEntity.TYPE_TEXT
                        },
                        navArgument(Routes.ARG_TEMPLATE_ID) {
                            type = NavType.LongType
                            defaultValue = 0L
                        },
                    ),
                ) { entry ->
                    val noteId = entry.arguments?.getLong(Routes.ARG_NOTE_ID) ?: 0L
                    val initialType = entry.arguments?.getString(Routes.ARG_TYPE) ?: NoteEntity.TYPE_TEXT
                    val templateId = entry.arguments?.getLong(Routes.ARG_TEMPLATE_ID) ?: 0L
                    val factory = remember(noteId, initialType, templateId) {
                        viewModelFactory {
                            initializer {
                                EditorViewModel(
                                    repository = container.repository,
                                    crypto = container.crypto,
                                    reminders = container.reminders,
                                    noteId = noteId,
                                    initialType = initialType,
                                    initialTemplateId = templateId,
                                )
                            }
                        }
                    }
                    val vm: EditorViewModel = viewModel(
                        key = "editor-$noteId-$initialType-$templateId",
                        factory = factory,
                    )

                    EditorScreen(
                        vm = vm,
                        onBack = {
                            VNotesWidgetProvider.requestRefresh(context)
                            navController.backToNotes()
                        },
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

@Composable
private fun AppLockOverlay(onUnlocked: () -> Unit) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val promptTitle = stringResource(R.string.app_lock_prompt_title)
    val promptSubtitle = stringResource(R.string.app_lock_prompt_subtitle)
    val unavailableMsg = stringResource(R.string.app_lock_unavailable)

    fun triggerAuth() {
        errorMsg = null
        if (activity == null || !BiometricGate.isAvailable(context)) {
            onUnlocked()
            return
        }
        BiometricGate.authenticate(
            activity = activity,
            title = promptTitle,
            subtitle = promptSubtitle,
            onSuccess = onUnlocked,
            onUnavailable = { errorMsg = unavailableMsg },
            onError = { errorMsg = it },
        )
    }

    LaunchedEffect(Unit) { triggerAuth() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                Icons.Default.Lock,
                contentDescription = null,
                modifier = Modifier.size(56.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = stringResource(R.string.app_lock_screen_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Text(
                text = errorMsg ?: stringResource(R.string.app_lock_prompt_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = if (errorMsg != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Button(onClick = { triggerAuth() }) {
                Text(stringResource(R.string.app_lock_unlock_button))
            }
        }
    }
}

private fun androidx.navigation.NavController.backToNotes() {
    if (!popBackStack()) {
        navigate(Routes.NOTES)
    }
}

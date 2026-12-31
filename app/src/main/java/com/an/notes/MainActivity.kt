package com.an.notes

import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.an.notes.core.data.media.AttachmentStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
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
import com.an.notes.core.data.security.BiometricGate
import com.an.notes.core.common.settings.AppLanguage
import com.an.notes.core.ui.locale.AppLocale
import com.an.notes.core.ui.locale.ProvideAppLocale
import com.an.notes.core.ui.motion.LocalAnimatedVisibilityScope
import com.an.notes.core.ui.motion.LocalSharedTransitionScope
import com.an.notes.core.ui.theme.NotesTheme
import com.an.notes.di.AppContainer
import com.an.notes.feature.editor.EditorScreen
import com.an.notes.feature.editor.EditorViewModel
import com.an.notes.feature.notes.NotesScreen
import com.an.notes.feature.notes.NotesViewModel
import com.an.notes.feature.settings.AboutScreen
import com.an.notes.feature.settings.SettingsScreen
import com.an.notes.feature.settings.SettingsViewModel
import com.an.notes.quick.AppShortcutsHelper
import com.an.notes.reminder.ReminderWorker
import com.an.notes.widget.VNotesWidgetProvider
import kotlinx.coroutines.flow.MutableStateFlow

private data class EditorDraftPayload(
    val title: String = "",
    val body: String = "",
    val openDrawing: Boolean = false,
    val startAudio: Boolean = false,
)

private data class EditorLaunchTarget(
    val noteId: Long,
    val type: String = NoteEntity.TYPE_TEXT,
    val templateId: Long = 0L,
    val initialTitle: String = "",
    val initialBody: String = "",
    val openDrawing: Boolean = false,
    val startAudio: Boolean = false,
    val nonce: Long = 0L,
)

private object PendingDraftStore {
    private val map = LinkedHashMap<Long, EditorDraftPayload>()

    fun put(payload: EditorDraftPayload): Long {
        val nonce = System.nanoTime()
        map[nonce] = payload
        if (map.size > 20) {
            val firstKey = map.keys.firstOrNull()
            if (firstKey != null) map.remove(firstKey)
        }
        return nonce
    }

    fun get(nonce: Long): EditorDraftPayload? = map[nonce]
}

class MainActivity : FragmentActivity() {

    private val pendingNoteId = MutableStateFlow<Long?>(null)
    private val pendingQuickAction = MutableStateFlow<String?>(null)
    private val pendingShare = MutableStateFlow<Pair<String, String>?>(null)
    private val appUnlocked = MutableStateFlow(false)

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase)
        runCatching {
            val saved = newBase.getSharedPreferences("vnotes_settings", Context.MODE_PRIVATE)
                .getString("app_language", null)
            val lang = AppLanguage.fromName(saved)
            AppLocale.overrideConfigurationFor(newBase, lang)?.let { applyOverrideConfiguration(it) }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        consumeIntent(intent)
        val container = (application as NotesApp).container
        appUnlocked.value = !container.settings.appLockEnabled.value
        setContent {
            val target by pendingNoteId.collectAsStateWithLifecycle()
            val quickAction by pendingQuickAction.collectAsStateWithLifecycle()
            val sharedDraft by pendingShare.collectAsStateWithLifecycle()
            val unlocked by appUnlocked.collectAsStateWithLifecycle()
            VNotesApp(
                container = container,
                pendingNoteId = target,
                pendingQuickAction = quickAction,
                pendingShare = sharedDraft,
                appUnlocked = unlocked,
                onPendingConsumed = { pendingNoteId.value = null },
                onQuickActionConsumed = { pendingQuickAction.value = null },
                onShareConsumed = { pendingShare.value = null },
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
        VNotesWidgetProvider.refreshAll(this)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeIntent(intent)
    }

    private fun consumeIntent(intent: Intent?) {
        if (intent == null) return
        val raw = intent.getLongExtra(ReminderWorker.EXTRA_NOTE_ID, 0L)
        intent.removeExtra(ReminderWorker.EXTRA_NOTE_ID)
        if (raw > 0L) {
            pendingNoteId.value = raw
        }
        val action = intent.getStringExtra(VNotesWidgetProvider.EXTRA_QUICK_ACTION)
        intent.removeExtra(VNotesWidgetProvider.EXTRA_QUICK_ACTION)
        if (!action.isNullOrBlank()) {
            pendingQuickAction.value = action
        }
        if (intent.action == Intent.ACTION_SEND && intent.type?.startsWith("text/") == true) {
            val subject = intent.getStringExtra(Intent.EXTRA_SUBJECT)?.take(200).orEmpty()
            val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)?.take(100_000).orEmpty()
            if (subject.isNotBlank() || sharedText.isNotBlank()) {
                pendingShare.value = subject to sharedText
            }
            intent.action = null
        }
    }
}

private object Routes {
    const val NOTES = "notes"
    const val SETTINGS = "settings"
    const val ABOUT = "about"
    const val EDITOR = "editor/{noteId}?type={type}&templateId={templateId}&nonce={nonce}"
    const val ARG_NOTE_ID = "noteId"
    const val ARG_TYPE = "type"
    const val ARG_TEMPLATE_ID = "templateId"
    const val ARG_NONCE = "nonce"

    fun editor(
        noteId: Long,
        type: String = NoteEntity.TYPE_TEXT,
        templateId: Long = 0L,
        nonce: Long = 0L,
    ): String = "editor/$noteId?type=$type&templateId=$templateId&nonce=$nonce"
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun VNotesApp(
    container: AppContainer,
    pendingNoteId: Long?,
    pendingQuickAction: String?,
    pendingShare: Pair<String, String>?,
    appUnlocked: Boolean,
    onPendingConsumed: () -> Unit,
    onQuickActionConsumed: () -> Unit,
    onShareConsumed: () -> Unit,
    onAppUnlocked: () -> Unit,
) {
    val themeMode by container.settings.themeMode.collectAsStateWithLifecycle()
    val dynamicColor by container.settings.dynamicColor.collectAsStateWithLifecycle()
    val language by container.settings.language.collectAsStateWithLifecycle()
    val defaultFont by container.settings.defaultFont.collectAsStateWithLifecycle()
    val viewMode by container.settings.viewMode.collectAsStateWithLifecycle()
    val appStyle by container.settings.appStyle.collectAsStateWithLifecycle()
    val paperPattern by container.settings.paperPattern.collectAsStateWithLifecycle()
    val pageFlipSound by container.settings.pageFlipSound.collectAsStateWithLifecycle()
    val appLockEnabled by container.settings.appLockEnabled.collectAsStateWithLifecycle()
    val bottomDockStyle by container.settings.bottomDockStyle.collectAsStateWithLifecycle()
    val accentTheme by container.settings.accentTheme.collectAsStateWithLifecycle()
    val cardDensity by container.settings.cardDensity.collectAsStateWithLifecycle()
    val cardCornerStyle by container.settings.cardCornerStyle.collectAsStateWithLifecycle()
    val showDashboard by container.settings.showDashboard.collectAsStateWithLifecycle()
    val pinnedOrderIds by container.settings.pinnedOrderIds.collectAsStateWithLifecycle()

    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.AMOLED -> true
        ThemeMode.SEPIA -> false
    }

    val context = LocalContext.current

    LaunchedEffect(darkTheme) {
        (context as? FragmentActivity)?.enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT,
            ) { darkTheme },
            navigationBarStyle = SystemBarStyle.auto(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT,
            ) { darkTheme },
        )
    }

    LaunchedEffect(language) {
        (context.applicationContext as? NotesApp)?.syncNotificationChannel()
        AppShortcutsHelper.sync(context, language)
    }

    ProvideAppLocale(language = language) {
        NotesTheme(
            darkTheme = darkTheme,
            dynamicColor = dynamicColor,
            defaultFont = defaultFont,
            appStyle = appStyle,
            paperPattern = paperPattern,
            accentTheme = accentTheme,
            themeMode = themeMode,
            cardDensity = cardDensity,
            cardCornerStyle = cardCornerStyle,
        ) {
            if (appLockEnabled && !appUnlocked) {
                val hasPin by container.settings.hasAppPin.collectAsStateWithLifecycle()
                AppLockOverlay(
                    hasPinFallback = hasPin,
                    onVerifyPin = { pin -> container.settings.verifyAppPin(pin) },
                    onUnlocked = onAppUnlocked,
                )
                return@NotesTheme
            }

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isTablet = maxWidth >= 840.dp
                val navController = rememberNavController()
                var tabletTarget by remember { mutableStateOf<EditorLaunchTarget?>(null) }
                var activeTabletSave by remember { mutableStateOf<(() -> Unit)?>(null) }
                var requestFocusSearch by remember { mutableStateOf(false) }
                val ioScope = rememberCoroutineScope()

                fun switchTabletTarget(next: EditorLaunchTarget?) {
                    activeTabletSave?.invoke()
                    activeTabletSave = null
                    tabletTarget = next
                }

                fun openEditorTarget(target: EditorLaunchTarget) {
                    if (isTablet) {
                        navController.popBackStack(Routes.NOTES, inclusive = false)
                        switchTabletTarget(target)
                    } else {
                        val nonce = if (
                            target.initialTitle.isNotEmpty() ||
                            target.initialBody.isNotEmpty() ||
                            target.openDrawing ||
                            target.startAudio
                        ) {
                            PendingDraftStore.put(
                                EditorDraftPayload(
                                    title = target.initialTitle,
                                    body = target.initialBody,
                                    openDrawing = target.openDrawing,
                                    startAudio = target.startAudio,
                                ),
                            )
                        } else {
                            0L
                        }
                        navController.navigate(
                            Routes.editor(
                                noteId = target.noteId,
                                type = target.type,
                                templateId = target.templateId,
                                nonce = nonce,
                            ),
                        ) { launchSingleTop = true }
                    }
                }

                LaunchedEffect(pendingNoteId, isTablet) {
                    val id = pendingNoteId
                    if (id != null && id > 0L) {
                        openEditorTarget(EditorLaunchTarget(noteId = id, nonce = System.nanoTime()))
                        onPendingConsumed()
                    }
                }

                LaunchedEffect(pendingQuickAction, isTablet) {
                    when (pendingQuickAction) {
                        VNotesWidgetProvider.ACTION_NEW_NOTE -> {
                            openEditorTarget(EditorLaunchTarget(noteId = 0L, nonce = System.nanoTime()))
                            onQuickActionConsumed()
                        }
                        VNotesWidgetProvider.ACTION_NEW_CHECKLIST -> {
                            openEditorTarget(
                                EditorLaunchTarget(
                                    noteId = 0L,
                                    type = NoteEntity.TYPE_CHECKLIST,
                                    nonce = System.nanoTime(),
                                ),
                            )
                            onQuickActionConsumed()
                        }
                        VNotesWidgetProvider.ACTION_NEW_DRAWING -> {
                            openEditorTarget(
                                EditorLaunchTarget(
                                    noteId = 0L,
                                    openDrawing = true,
                                    nonce = System.nanoTime(),
                                ),
                            )
                            onQuickActionConsumed()
                        }
                        VNotesWidgetProvider.ACTION_SEARCH -> {
                            navController.popBackStack(Routes.NOTES, inclusive = false)
                            requestFocusSearch = true
                            onQuickActionConsumed()
                        }
                    }
                }

                LaunchedEffect(pendingShare, isTablet) {
                    val pair = pendingShare
                    if (pair != null) {
                        openEditorTarget(
                            EditorLaunchTarget(
                                noteId = 0L,
                                initialTitle = pair.first,
                                initialBody = pair.second,
                                nonce = System.nanoTime(),
                            ),
                        )
                        onShareConsumed()
                    }
                }

                SharedTransitionLayout(modifier = Modifier.fillMaxSize()) {
                    CompositionLocalProvider(LocalSharedTransitionScope provides this) {
                NavHost(
                    navController = navController,
                    startDestination = Routes.NOTES,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    composable(Routes.NOTES) {
                        val factory = remember {
                            viewModelFactory {
                                initializer {
                                    NotesViewModel(
                                        repository = container.repository,
                                        reminders = container.reminders,
                                        onDeleteFiles = { paths ->
                                            ioScope.launch(Dispatchers.IO) {
                                                AttachmentStorage.deleteFiles(context, paths)
                                            }
                                        },
                                    )
                                }
                            }
                        }
                        val vm: NotesViewModel = viewModel(factory = factory)
                        val state by vm.state.collectAsStateWithLifecycle()
                        val searchQuery by vm.searchQuery.collectAsStateWithLifecycle()
                        val allNotes by vm.allNotes.collectAsStateWithLifecycle()
                        val dashboardSummary by vm.dashboardSummary.collectAsStateWithLifecycle()
                        val tags by vm.tags.collectAsStateWithLifecycle()
                        val notebooks by vm.notebooks.collectAsStateWithLifecycle()
                        val notebookCovers by vm.notebookCovers.collectAsStateWithLifecycle()
                        val templates by vm.templates.collectAsStateWithLifecycle()

                        LaunchedEffect(pinnedOrderIds) {
                            vm.setPinnedOrder(pinnedOrderIds)
                        }

                        @Composable
                        fun notesListContent(modifier: Modifier = Modifier) {
                            Box(modifier = modifier) {
                                NotesScreen(
                                    state = state,
                                    searchQuery = searchQuery,
                                    graphNotes = allNotes,
                                    dashboardSummary = dashboardSummary,
                                    showDashboard = showDashboard,
                                    onResetFilters = vm::resetFiltersToAll,
                                    onSavePinnedOrder = { ids ->
                                        container.settings.setPinnedOrderIds(ids)
                                        vm.setPinnedOrder(ids)
                                    },
                                    onToggleThemeMode = {
                                        val next = when (themeMode) {
                                            ThemeMode.LIGHT -> ThemeMode.DARK
                                            ThemeMode.DARK -> ThemeMode.AMOLED
                                            ThemeMode.AMOLED -> ThemeMode.SEPIA
                                            ThemeMode.SEPIA -> ThemeMode.SYSTEM
                                            ThemeMode.SYSTEM -> ThemeMode.LIGHT
                                        }
                                        container.settings.setThemeMode(next)
                                    },
                                    tags = tags,
                                    notebooks = notebooks,
                                    notebookCovers = notebookCovers,
                                    templates = templates,
                                    viewMode = viewMode,
                                    requestFocusSearch = requestFocusSearch,
                                    onSearchFocusConsumed = { requestFocusSearch = false },
                                    onToggleViewMode = {
                                        val nextMode = when (viewMode) {
                                            NotesViewMode.GRID -> NotesViewMode.LIST
                                            NotesViewMode.LIST -> NotesViewMode.KANBAN
                                            NotesViewMode.KANBAN -> NotesViewMode.TIMELINE
                                            NotesViewMode.TIMELINE -> NotesViewMode.GRID
                                        }
                                        container.settings.setViewMode(nextMode)
                                    },
                                    onSelectViewMode = container.settings::setViewMode,
                                    onQuery = vm::setQuery,
                                    onFilter = vm::setFilter,
                                    onSort = vm::setSort,
                                    onTagFilter = vm::setTagFilter,
                                    onNotebookFilter = vm::setNotebookFilter,
                                    onSaveNotebookCover = vm::saveNotebookCover,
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
                                        openEditorTarget(
                                            EditorLaunchTarget(
                                                noteId = 0L,
                                                templateId = tplId,
                                                nonce = System.nanoTime(),
                                            ),
                                        )
                                    },
                                    onDeleteTemplate = vm::deleteTemplate,
                                    onOpen = { noteId ->
                                        openEditorTarget(EditorLaunchTarget(noteId = noteId))
                                    },
                                    onNew = {
                                        openEditorTarget(
                                            EditorLaunchTarget(noteId = 0L, nonce = System.nanoTime()),
                                        )
                                    },
                                    onNewChecklist = {
                                        openEditorTarget(
                                            EditorLaunchTarget(
                                                noteId = 0L,
                                                type = NoteEntity.TYPE_CHECKLIST,
                                                nonce = System.nanoTime(),
                                            ),
                                        )
                                    },
                                    bottomDockStyle = bottomDockStyle,
                                    onNewDrawing = {
                                        openEditorTarget(
                                            EditorLaunchTarget(
                                                noteId = 0L,
                                                openDrawing = true,
                                                nonce = System.nanoTime(),
                                            ),
                                        )
                                    },
                                    onNewAudio = {
                                        openEditorTarget(
                                            EditorLaunchTarget(
                                                noteId = 0L,
                                                startAudio = true,
                                                nonce = System.nanoTime(),
                                            ),
                                        )
                                    },
                                    onAction = { action, row ->
                                        vm.onAction(action, row)
                                        if (isTablet && tabletTarget?.noteId == row.note.id &&
                                            (action == com.an.notes.feature.notes.NoteAction.TRASH ||
                                                action == com.an.notes.feature.notes.NoteAction.DELETE_FOREVER)
                                        ) {
                                            tabletTarget = null
                                        }
                                        VNotesWidgetProvider.refreshAll(context)
                                    },
                                    onPickColor = vm::setColor,
                                    onEmptyTrash = vm::emptyTrash,
                                    onSettings = { navController.navigate(Routes.SETTINGS) },
                                )
                            }
                        }

                        if (isTablet) {
                            Row(modifier = Modifier.fillMaxSize()) {
                                notesListContent(
                                    modifier = Modifier
                                        .width(380.dp)
                                        .fillMaxHeight(),
                                )
                                VerticalDivider()
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                ) {
                                    val detail = tabletTarget
                                    if (detail == null) {
                                            TabletEmptyDetailPlaceholder(
                                                onCreateNote = {
                                                    switchTabletTarget(
                                                        EditorLaunchTarget(
                                                            noteId = 0L,
                                                            nonce = System.nanoTime(),
                                                        ),
                                                    )
                                                },
                                            )
                                        } else {
                                            key(detail) {
                                                val editorFactory = remember(detail) {
                                                    viewModelFactory {
                                                        initializer {
                                                            EditorViewModel(
                                                                repository = container.repository,
                                                                crypto = container.crypto,
                                                                reminders = container.reminders,
                                                                noteId = detail.noteId,
                                                                initialType = detail.type,
                                                                initialTemplateId = detail.templateId,
                                                                initialTitle = detail.initialTitle,
                                                                initialBody = detail.initialBody,
                                                            )
                                                        }
                                                    }
                                                }
                                                val editorVm: EditorViewModel = viewModel(
                                                    key = "tablet-${detail.noteId}-${detail.type}-${detail.templateId}-${detail.nonce}",
                                                    factory = editorFactory,
                                                )
                                                val initialScroll = remember(detail.noteId) {
                                                    container.settings.getNoteScrollPosition(detail.noteId)
                                                }
                                                EditorScreen(
                                                    vm = editorVm,
                                                    initialOpenDrawing = detail.openDrawing,
                                                    initialStartAudio = detail.startAudio,
                                                    pageFlipSoundEnabled = pageFlipSound,
                                                    showBackButton = false,
                                                    initialScrollPx = initialScroll,
                                                    onSaveScrollPosition = { id, px ->
                                                        container.settings.setNoteScrollPosition(id, px)
                                                    },
                                                    onRegisterSaveAction = { saveFn -> activeTabletSave = saveFn },
                                                    onOpenLinkedNote = { targetId ->
                                                        switchTabletTarget(EditorLaunchTarget(noteId = targetId))
                                                    },
                                                    onCreateLinkedNote = { linkedTitle ->
                                                        switchTabletTarget(
                                                            EditorLaunchTarget(
                                                                noteId = 0L,
                                                                initialTitle = linkedTitle,
                                                                nonce = System.nanoTime(),
                                                            ),
                                                        )
                                                    },
                                                    onBack = {
                                                        VNotesWidgetProvider.refreshAll(context)
                                                        switchTabletTarget(null)
                                                    },
                                                )
                                            }
                                        }
                                }
                            }
                        } else {
                            CompositionLocalProvider(LocalAnimatedVisibilityScope provides this@composable) {
                                notesListContent(modifier = Modifier.fillMaxSize())
                            }
                        }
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
                            navArgument(Routes.ARG_NONCE) {
                                type = NavType.LongType
                                defaultValue = 0L
                            },
                        ),
                    ) { entry ->
                        val noteId = entry.arguments?.getLong(Routes.ARG_NOTE_ID) ?: 0L
                        val initialType = entry.arguments?.getString(Routes.ARG_TYPE) ?: NoteEntity.TYPE_TEXT
                        val templateId = entry.arguments?.getLong(Routes.ARG_TEMPLATE_ID) ?: 0L
                        val nonce = entry.arguments?.getLong(Routes.ARG_NONCE) ?: 0L
                        val draft = remember(nonce) {
                            if (nonce > 0L) PendingDraftStore.get(nonce) else null
                        }
                        val factory = remember(noteId, initialType, templateId, nonce) {
                            viewModelFactory {
                                initializer {
                                    EditorViewModel(
                                        repository = container.repository,
                                        crypto = container.crypto,
                                        reminders = container.reminders,
                                        noteId = noteId,
                                        initialType = initialType,
                                        initialTemplateId = templateId,
                                        initialTitle = draft?.title.orEmpty(),
                                        initialBody = draft?.body.orEmpty(),
                                    )
                                }
                            }
                        }
                        val vm: EditorViewModel = viewModel(
                            key = "editor-$noteId-$initialType-$templateId-$nonce",
                            factory = factory,
                        )

                        val initialScroll = remember(noteId) {
                            container.settings.getNoteScrollPosition(noteId)
                        }
                        CompositionLocalProvider(LocalAnimatedVisibilityScope provides this@composable) {
                            EditorScreen(
                                vm = vm,
                                initialOpenDrawing = draft?.openDrawing == true,
                                initialStartAudio = draft?.startAudio == true,
                                pageFlipSoundEnabled = pageFlipSound,
                                initialScrollPx = initialScroll,
                                onSaveScrollPosition = { id, px ->
                                    container.settings.setNoteScrollPosition(id, px)
                                },
                                onOpenLinkedNote = { targetId ->
                                    navController.navigate(Routes.editor(targetId)) { launchSingleTop = true }
                                },
                                onCreateLinkedNote = { linkedTitle ->
                                    val newNonce = PendingDraftStore.put(EditorDraftPayload(title = linkedTitle))
                                    navController.navigate(Routes.editor(0L, nonce = newNonce))
                                },
                                onBack = {
                                    VNotesWidgetProvider.refreshAll(context)
                                    navController.backToNotes()
                                },
                            )
                        }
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
        }
    }
}

@Composable
private fun TabletEmptyDetailPlaceholder(onCreateNote: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainerLowest),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = Icons.Default.EditNote,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                modifier = Modifier.size(52.dp),
            )
            Text(
                text = stringResource(R.string.tablet_select_note_hint),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            FilledTonalButton(onClick = onCreateNote) {
                Text(stringResource(R.string.shortcut_new_note))
            }
        }
    }
}

@Composable
private fun AppLockOverlay(
    hasPinFallback: Boolean,
    onVerifyPin: (String) -> Boolean,
    onUnlocked: () -> Unit,
) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val lifecycleOwner = LocalLifecycleOwner.current
    var bioAvailable by remember(context) { mutableStateOf(BiometricGate.isAvailable(context)) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var pinInput by remember { mutableStateOf("") }
    var showPinEntry by remember(bioAvailable, hasPinFallback) { mutableStateOf(!bioAvailable && hasPinFallback) }
    val promptTitle = stringResource(R.string.app_lock_prompt_title)
    val promptSubtitle = stringResource(R.string.app_lock_prompt_subtitle)
    val unavailableMsg = stringResource(R.string.app_lock_fail_closed_hint)
    val wrongPinMsg = stringResource(R.string.app_lock_pin_wrong)

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val availableNow = BiometricGate.isAvailable(context)
                if (availableNow != bioAvailable) {
                    bioAvailable = availableNow
                    if (availableNow) errorMsg = null
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun triggerAuth() {
        errorMsg = null
        val availableNow = BiometricGate.isAvailable(context)
        bioAvailable = availableNow
        if (activity == null || !availableNow) {
            // Fail-closed: KHÔNG tự động mở khoá khi sinh trắc học không khả dụng.
            if (hasPinFallback) {
                showPinEntry = true
            } else {
                errorMsg = unavailableMsg
            }
            return
        }
        BiometricGate.authenticate(
            activity = activity,
            title = promptTitle,
            subtitle = promptSubtitle,
            onSuccess = onUnlocked,
            onUnavailable = {
                if (hasPinFallback) showPinEntry = true else errorMsg = unavailableMsg
            },
            onError = { errorMsg = it },
        )
    }

    LaunchedEffect(Unit) {
        if (bioAvailable) triggerAuth()
    }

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
                text = errorMsg ?: if (!bioAvailable && !hasPinFallback) {
                    unavailableMsg
                } else {
                    stringResource(R.string.app_lock_prompt_subtitle)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = if (errorMsg != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (showPinEntry && hasPinFallback) {
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { raw ->
                        pinInput = raw.filter { it.isDigit() }.take(12)
                        errorMsg = null
                    },
                    label = { Text(stringResource(R.string.app_lock_pin_hint)) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.testTag("app_lock_pin_input"),
                )
                Button(
                    onClick = {
                        if (onVerifyPin(pinInput)) {
                            pinInput = ""
                            onUnlocked()
                        } else {
                            pinInput = ""
                            errorMsg = wrongPinMsg
                        }
                    },
                    modifier = Modifier.testTag("app_lock_pin_submit_button"),
                ) {
                    Text(stringResource(R.string.app_lock_unlock_button))
                }
            } else {
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { triggerAuth() },
                    modifier = Modifier.testTag("app_lock_retry_button"),
                ) {
                    Text(stringResource(R.string.app_lock_unlock_button))
                }
                if (hasPinFallback) {
                    FilledTonalButton(
                        onClick = { showPinEntry = true },
                        modifier = Modifier.testTag("app_lock_use_pin_button"),
                    ) {
                        Text(stringResource(R.string.app_lock_use_pin))
                    }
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

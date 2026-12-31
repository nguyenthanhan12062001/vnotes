package com.an.notes.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.an.notes.NotesApp
import com.an.notes.R
import com.an.notes.core.common.rich.RichDocumentCodec
import com.an.notes.core.data.db.NoteEntity
import com.an.notes.core.common.settings.AppLanguage
import com.an.notes.core.ui.locale.AppLocale
import com.an.notes.core.ui.locale.ProvideAppLocale
import com.an.notes.core.ui.theme.NotesTheme

/** Màn hình chọn ghi chú để ghim lên widget giấy nhớ. Chỉ liệt kê ghi chú chưa khoá. */
class StickyWidgetConfigActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase)
        runCatching {
            val saved = newBase.getSharedPreferences("vnotes_settings", Context.MODE_PRIVATE)
                .getString("app_language", null)
            val lang = AppLanguage.fromName(saved)
            AppLocale.overrideConfigurationFor(newBase, lang)?.let { applyOverrideConfiguration(it) }
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setResult(RESULT_CANCELED)

        val appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val app = application as NotesApp
        setContent {
            val language by app.container.settings.language.collectAsStateWithLifecycle()
            var notes by remember { mutableStateOf<List<NoteEntity>>(emptyList()) }
            var loaded by remember { mutableStateOf(false) }

            LaunchedEffect(Unit) {
                notes = runCatching { app.container.repository.unlockedNotesForPicker(50) }.getOrDefault(emptyList())
                loaded = true
            }

            ProvideAppLocale(language = language) {
                NotesTheme {
                    Scaffold(
                        contentWindowInsets = WindowInsets.safeDrawing,
                        topBar = {
                            TopAppBar(
                                title = { Text(stringResource(R.string.sticky_config_title)) },
                            )
                        },
                    ) { padding ->
                        if (loaded && notes.isEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(padding)
                                    .padding(24.dp),
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Text(
                                    text = stringResource(R.string.sticky_widget_empty),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(padding),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                items(notes, key = { it.id }) { note ->
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                StickyNoteWidgetProvider.saveNoteId(this@StickyWidgetConfigActivity, appWidgetId, note.id)
                                                val manager = AppWidgetManager.getInstance(this@StickyWidgetConfigActivity)
                                                manager.updateAppWidget(
                                                    appWidgetId,
                                                    StickyNoteWidgetProvider.buildViews(this@StickyWidgetConfigActivity, appWidgetId, note),
                                                )
                                                val result = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                                                setResult(RESULT_OK, result)
                                                finish()
                                            }
                                            .testTag("sticky_pick_${note.id}"),
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    ) {
                                        Column(modifier = Modifier.padding(14.dp)) {
                                            Text(
                                                text = note.title.ifBlank { stringResource(com.an.notes.core.ui.R.string.note_untitled) },
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            val preview = remember(note.body, note.isChecklist) {
                                                if (note.isChecklist) "" else RichDocumentCodec.decode(note.body).text
                                            }
                                            if (preview.isNotBlank()) {
                                                Text(
                                                    text = preview,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.padding(top = 4.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

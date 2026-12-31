package com.an.notes.feature.notes

import com.an.notes.core.common.model.AppJson
import com.an.notes.core.data.db.NoteWithTags
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class DashboardSummary(
    val activeCount: Int = 0,
    val archivedCount: Int = 0,
    val trashCount: Int = 0,
    val favoritesCount: Int = 0,
    val remindersCount: Int = 0,
    val lockedCount: Int = 0,
    val continueNote: NoteWithTags? = null,
    val nextReminderNote: NoteWithTags? = null,
    val checklistDone: Int = 0,
    val checklistTotal: Int = 0,
    val streakDays: Int = 0,
    val notebookCounts: Map<String, Int> = emptyMap(),
    val tagCounts: Map<String, Int> = emptyMap(),
)

/** Tính toán dữ liệu Bento Dashboard & số đếm cho Navigation Drawer (100% offline). */
internal fun computeDashboardSummary(
    all: List<NoteWithTags>,
    nowMillis: Long = System.currentTimeMillis(),
    zoneId: ZoneId = ZoneId.systemDefault(),
): DashboardSummary {
    val active = all.filter { !it.note.trashed && !it.note.archived }
    val archived = all.count { !it.note.trashed && it.note.archived }
    val trashed = all.count { it.note.trashed }
    val favorites = active.count { it.note.favorite }
    val reminders = active.count { it.note.reminderAt != null }
    val locked = active.count { it.note.locked }

    val continueNote = active
        .filter { !it.note.locked }
        .maxByOrNull { it.note.updatedAt }

    val nextReminderNote = active
        .filter { (it.note.reminderAt ?: 0L) >= nowMillis - 60_000L }
        .minByOrNull { it.note.reminderAt ?: Long.MAX_VALUE }

    var done = 0
    var total = 0
    active.forEach { row ->
        if (!row.note.locked && row.note.checklist.isNotBlank()) {
            val items = AppJson.decodeChecklist(row.note.checklist)
            total += items.size
            done += items.count { it.done }
        }
    }

    val activeDates = all
        .filter { !it.note.trashed }
        .flatMap { row ->
            listOf(
                Instant.ofEpochMilli(row.note.createdAt).atZone(zoneId).toLocalDate(),
                Instant.ofEpochMilli(row.note.updatedAt).atZone(zoneId).toLocalDate(),
            )
        }
        .toSet()

    val today = LocalDate.now(zoneId)
    var streak = 0
    var cursor = if (today in activeDates) today else today.minusDays(1)
    while (cursor in activeDates) {
        streak++
        cursor = cursor.minusDays(1)
    }

    val nbCounts = linkedMapOf<String, Int>()
    active.forEach { row ->
        val nb = row.note.notebook.trim()
        if (nb.isNotEmpty()) {
            nbCounts[nb] = (nbCounts[nb] ?: 0) + 1
        }
    }

    val tagCounts = linkedMapOf<String, Int>()
    active.forEach { row ->
        row.tags.forEach { tag ->
            val name = tag.name.trim()
            if (name.isNotEmpty()) {
                tagCounts[name] = (tagCounts[name] ?: 0) + 1
            }
        }
    }

    return DashboardSummary(
        activeCount = active.size,
        archivedCount = archived,
        trashCount = trashed,
        favoritesCount = favorites,
        remindersCount = reminders,
        lockedCount = locked,
        continueNote = continueNote,
        nextReminderNote = nextReminderNote,
        checklistDone = done,
        checklistTotal = total,
        streakDays = streak,
        notebookCounts = nbCounts,
        tagCounts = tagCounts,
    )
}

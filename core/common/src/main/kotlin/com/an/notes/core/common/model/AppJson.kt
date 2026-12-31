package com.an.notes.core.common.model

import com.an.notes.core.common.text.Sanitizer
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * JSON codec an toàn: bỏ qua field lạ, không bật các tính năng nguy hiểm
 * (không polymorphic, không cho phép structured map key).
 */
object AppJson {

    val json: Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = false
        allowStructuredMapKeys = false
        explicitNulls = false
    }

    fun decodeChecklist(raw: String?): List<ChecklistItem> =
        if (raw.isNullOrBlank()) emptyList()
        else runCatching { json.decodeFromString<List<ChecklistItem>>(raw) }.getOrDefault(emptyList())

    fun encodeChecklist(items: List<ChecklistItem>): String =
        json.encodeToString(items.take(Sanitizer.MAX_CHECKLIST_ITEMS))

    fun decodeAttachments(raw: String?): List<NoteAttachment> =
        if (raw.isNullOrBlank()) emptyList()
        else runCatching { json.decodeFromString<List<NoteAttachment>>(raw) }.getOrDefault(emptyList())

    fun encodeAttachments(items: List<NoteAttachment>): String =
        json.encodeToString(items.take(MAX_ATTACHMENTS))

    fun decodeTables(raw: String?): List<NoteTable> =
        if (raw.isNullOrBlank()) emptyList()
        else runCatching { json.decodeFromString<List<NoteTable>>(raw) }.getOrDefault(emptyList())

    fun encodeTables(tables: List<NoteTable>): String =
        json.encodeToString(tables.take(MAX_TABLES))

    fun decodeSecret(raw: String?): SecretContent? =
        if (raw.isNullOrBlank()) null
        else runCatching { json.decodeFromString<SecretContent>(raw) }.getOrNull()

    fun encodeSecret(content: SecretContent): String = json.encodeToString(content)

    fun encodePayload(payload: ExportPayload): String = json.encodeToString(payload)

    fun decodePayload(raw: String): ExportPayload? =
        runCatching { json.decodeFromString<ExportPayload>(raw) }.getOrNull()

    fun encodeDrawing(data: SavedDrawingData): String = json.encodeToString(data)

    fun decodeDrawing(raw: String?): SavedDrawingData? =
        if (raw.isNullOrBlank()) null
        else runCatching { json.decodeFromString<SavedDrawingData>(raw) }.getOrNull()

    const val MAX_ATTACHMENTS = 30
    const val MAX_TABLES = 10
}

package com.an.notes.core.common.cache

import com.an.notes.core.common.model.AppJson
import com.an.notes.core.common.model.ChecklistItem
import com.an.notes.core.common.rich.RichDocument
import com.an.notes.core.common.rich.RichDocumentCodec

/**
 * Bộ đệm LRU thuần JVM để tránh parse lại JSON (`RichDocument`, `List<ChecklistItem>`)
 * lặp đi lặp lại trong khi cuộn danh sách, dựng Kanban hoặc Knowledge Graph.
 */
object NoteParseCache {

    private const val MAX_RICH_ENTRIES = 128
    private const val MAX_CHECKLIST_ENTRIES = 160
    private const val MAX_PLAIN_TEXT_ENTRIES = 256

    private data class CacheKey(val noteId: Long, val updatedAt: Long, val length: Int, val hash: Int)

    private val richDocs = lruMap<CacheKey, RichDocument>(MAX_RICH_ENTRIES)
    private val plainTexts = lruMap<CacheKey, String>(MAX_PLAIN_TEXT_ENTRIES)
    private val checklists = lruMap<CacheKey, List<ChecklistItem>>(MAX_CHECKLIST_ENTRIES)

    private fun <K, V> lruMap(maxSize: Int): LinkedHashMap<K, V> =
        object : LinkedHashMap<K, V>(maxSize, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<K, V>?): Boolean =
                size > maxSize
        }

    private fun keyFor(noteId: Long, updatedAt: Long, raw: String): CacheKey =
        CacheKey(noteId, updatedAt, raw.length, raw.hashCode())

    fun richDocument(noteId: Long, updatedAt: Long, rawBody: String): RichDocument {
        if (rawBody.isEmpty()) return RichDocument()
        val key = keyFor(noteId, updatedAt, rawBody)
        synchronized(richDocs) {
            richDocs[key]?.let { return it }
        }
        val parsed = RichDocumentCodec.decode(rawBody)
        synchronized(richDocs) {
            richDocs[key] = parsed
        }
        return parsed
    }

    fun richPlainText(noteId: Long, updatedAt: Long, rawBody: String): String {
        if (rawBody.isEmpty()) return ""
        val key = keyFor(noteId, updatedAt, rawBody)
        synchronized(plainTexts) {
            plainTexts[key]?.let { return it }
        }
        val text = RichDocumentCodec.extractPlainText(rawBody)
        synchronized(plainTexts) {
            plainTexts[key] = text
        }
        return text
    }

    fun checklist(noteId: Long, updatedAt: Long, rawJson: String): List<ChecklistItem> {
        if (rawJson.length <= 2) return emptyList()
        val key = keyFor(noteId, updatedAt, rawJson)
        synchronized(checklists) {
            checklists[key]?.let { return it }
        }
        val items = AppJson.decodeChecklist(rawJson)
        synchronized(checklists) {
            checklists[key] = items
        }
        return items
    }

    fun clear() {
        synchronized(richDocs) { richDocs.clear() }
        synchronized(plainTexts) { plainTexts.clear() }
        synchronized(checklists) { checklists.clear() }
    }
}

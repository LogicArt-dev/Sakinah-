package com.logicart.sakinah.core.packs

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DiagnosticEvent(
    val timestampMs: Long,
    val type: String,
    val message: String
)

object DiagnosticLogger {
    const val MAX_EVENTS = 100

    private val lock = Any()
    private val buffer = ArrayDeque<DiagnosticEvent>(MAX_EVENTS)
    private val _events = MutableStateFlow<List<DiagnosticEvent>>(emptyList())
    val events: StateFlow<List<DiagnosticEvent>> = _events.asStateFlow()

    fun log(
        type: String,
        message: String,
        timestampMs: Long = System.currentTimeMillis()
    ) {
        val snapshot: List<DiagnosticEvent>
        synchronized(lock) {
            if (buffer.size >= MAX_EVENTS) {
                buffer.removeFirst()
            }
            buffer.addLast(DiagnosticEvent(timestampMs = timestampMs, type = type, message = message))
            snapshot = buffer.toList()
        }
        _events.value = snapshot
    }

    fun recent(limit: Int = 20): List<DiagnosticEvent> {
        synchronized(lock) {
            if (limit <= 0) return emptyList()
            return buffer.toList().takeLast(limit).reversed()
        }
    }

    fun all(): List<DiagnosticEvent> {
        synchronized(lock) {
            return buffer.toList()
        }
    }

    fun size(): Int {
        synchronized(lock) {
            return buffer.size
        }
    }

    fun clear() {
        synchronized(lock) {
            buffer.clear()
        }
        _events.value = emptyList()
    }

    fun formatForClipboard(limit: Int = MAX_EVENTS): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        val items = recent(limit).reversed()
        if (items.isEmpty()) return "(no diagnostic events)"
        return items.joinToString("\n") { ev ->
            "[${fmt.format(Date(ev.timestampMs))}] [${ev.type}] ${ev.message}"
        }
    }
}

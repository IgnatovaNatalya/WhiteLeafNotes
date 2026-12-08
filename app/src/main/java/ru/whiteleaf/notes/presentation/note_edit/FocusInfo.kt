package ru.whiteleaf.notes.presentation.note_edit

data class FocusInfo(
    val target: String?,      // "title", "content" или null
    val hasSelection: Boolean,
    val globalPosition: Int   // -1 если фокуса нет
)
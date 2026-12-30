package com.example.data

import androidx.compose.ui.graphics.Color

enum class TodoPriority(
    val key: String,
    val label: String,
    val badgeColor: Color
) {
    HIGH("high", "High", Color(0xFFE53935)),
    MEDIUM("medium", "Medium", Color(0xFFFB8C00)),
    LOW("low", "Low", Color(0xFF2E7D32));

    companion object {
        fun fromKey(raw: String?): TodoPriority =
            entries.firstOrNull { it.key == raw } ?: MEDIUM
    }
}

data class TodoItem(
    val id: String = "",
    val accountId: String = "",
    val title: String = "",
    val notes: String = "",
    val subjectKey: String = SubjectCategory.GENERAL.key,
    val priority: TodoPriority = TodoPriority.MEDIUM,
    val dueLabel: String = "",
    val completed: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    val subject: SubjectCategory
        get() = SubjectCategory.fromKey(subjectKey)
}

enum class MaterialType(
    val key: String,
    val label: String
) {
    NOTE("note", "Note"),
    LINK("link", "Link"),
    FORMULA("formula", "Formula"),
    CHECKLIST("checklist", "Checklist");

    companion object {
        fun fromKey(raw: String?): MaterialType =
            entries.firstOrNull { it.key == raw } ?: NOTE
    }
}

data class StudyFolder(
    val id: String = "",
    val accountId: String = "",
    val name: String = "",
    val description: String = "",
    val subjectKey: String = SubjectCategory.GENERAL.key,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    val subject: SubjectCategory
        get() = SubjectCategory.fromKey(subjectKey)
}

data class StudyMaterial(
    val id: String = "",
    val folderId: String = "",
    val accountId: String = "",
    val title: String = "",
    val type: MaterialType = MaterialType.NOTE,
    val content: String = "",
    val url: String = "",
    val completed: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

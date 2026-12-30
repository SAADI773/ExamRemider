package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.security.SecurityValidators
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Local-first repository for per-account To-Do tasks and Study Material Folders.
 * Persists cleanly in SharedPreferences and seeds rich demo content for Demo Sandbox mode.
 */
class StudyWorkspaceRepository(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _todosByAccount = MutableStateFlow(loadTodos())
    private val _foldersByAccount = MutableStateFlow(loadFolders())
    private val _materialsByAccount = MutableStateFlow(loadMaterials())

    fun observeTodos(accountId: String): Flow<List<TodoItem>> =
        _todosByAccount.map { map ->
            ensureDemoTodosIfNeeded(accountId, map[accountId])
                .sortedWith(
                    compareBy<TodoItem> { it.completed }
                        .thenBy { it.priority.ordinal }
                        .thenByDescending { it.createdAtMillis }
                )
        }

    fun observeFolders(accountId: String): Flow<List<StudyFolder>> =
        _foldersByAccount.map { map ->
            ensureDemoFoldersIfNeeded(accountId, map[accountId])
                .sortedByDescending { it.createdAtMillis }
        }

    fun observeMaterials(accountId: String): Flow<List<StudyMaterial>> =
        _materialsByAccount.map { map ->
            ensureDemoMaterialsIfNeeded(accountId, map[accountId])
                .sortedWith(
                    compareBy<StudyMaterial> { it.completed }
                        .thenByDescending { it.createdAtMillis }
                )
        }

    fun ensureDemoSeeded(accountId: String) {
        if (accountId != LocalExamRepository.DEMO_ACCOUNT.id) return
        if (_todosByAccount.value[accountId].isNullOrEmpty()) {
            val updated = _todosByAccount.value.toMutableMap()
            updated[accountId] = seedDemoTodos(accountId)
            _todosByAccount.value = updated
        }
        if (_foldersByAccount.value[accountId].isNullOrEmpty()) {
            val demoFolders = seedDemoFolders(accountId)
            val updatedFolders = _foldersByAccount.value.toMutableMap()
            updatedFolders[accountId] = demoFolders
            _foldersByAccount.value = updatedFolders

            val updatedMaterials = _materialsByAccount.value.toMutableMap()
            updatedMaterials[accountId] = seedDemoMaterials(accountId, demoFolders)
            _materialsByAccount.value = updatedMaterials
        }
    }

    // ── To-Do Operations ──────────────────────────────────────────────

    fun addTodo(accountId: String, draft: TodoItem): Result<TodoItem> {
        val cleanTitle = draft.title.trim()
        if (cleanTitle.isEmpty()) {
            return Result.failure(IllegalArgumentException("Please enter a task title."))
        }
        val item = draft.copy(
            id = "todo_${UUID.randomUUID().toString().take(10)}",
            accountId = accountId,
            title = cleanTitle.take(120),
            notes = draft.notes.trim().take(500),
            dueLabel = draft.dueLabel.trim().take(32),
            createdAtMillis = System.currentTimeMillis()
        )
        val current = _todosByAccount.value[accountId].orEmpty()
        val updated = _todosByAccount.value.toMutableMap()
        updated[accountId] = current + item
        _todosByAccount.value = updated
        if (accountId != LocalExamRepository.DEMO_ACCOUNT.id) {
            saveTodos(updated)
        }
        return Result.success(item)
    }

    fun toggleTodo(accountId: String, todoId: String, completed: Boolean) {
        val current = _todosByAccount.value[accountId].orEmpty()
        val next = current.map { if (it.id == todoId) it.copy(completed = completed) else it }
        val updated = _todosByAccount.value.toMutableMap()
        updated[accountId] = next
        _todosByAccount.value = updated
        if (accountId != LocalExamRepository.DEMO_ACCOUNT.id) {
            saveTodos(updated)
        }
    }

    fun deleteTodo(accountId: String, todoId: String): TodoItem? {
        val current = _todosByAccount.value[accountId].orEmpty()
        val removed = current.firstOrNull { it.id == todoId } ?: return null
        val updated = _todosByAccount.value.toMutableMap()
        updated[accountId] = current.filterNot { it.id == todoId }
        _todosByAccount.value = updated
        if (accountId != LocalExamRepository.DEMO_ACCOUNT.id) {
            saveTodos(updated)
        }
        return removed
    }

    fun restoreTodo(accountId: String, item: TodoItem) {
        val current = _todosByAccount.value[accountId].orEmpty()
        if (current.any { it.id == item.id }) return
        val updated = _todosByAccount.value.toMutableMap()
        updated[accountId] = current + item
        _todosByAccount.value = updated
        if (accountId != LocalExamRepository.DEMO_ACCOUNT.id) {
            saveTodos(updated)
        }
    }

    fun clearCompletedTodos(accountId: String) {
        val current = _todosByAccount.value[accountId].orEmpty()
        val updated = _todosByAccount.value.toMutableMap()
        updated[accountId] = current.filterNot { it.completed }
        _todosByAccount.value = updated
        if (accountId != LocalExamRepository.DEMO_ACCOUNT.id) {
            saveTodos(updated)
        }
    }

    // ── Folder Operations ─────────────────────────────────────────────

    fun createFolder(accountId: String, name: String, description: String, subjectKey: String): Result<StudyFolder> {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) {
            return Result.failure(IllegalArgumentException("Please enter a folder name."))
        }
        val folder = StudyFolder(
            id = "fld_${UUID.randomUUID().toString().take(10)}",
            accountId = accountId,
            name = cleanName.take(60),
            description = description.trim().take(180),
            subjectKey = subjectKey,
            createdAtMillis = System.currentTimeMillis()
        )
        val current = _foldersByAccount.value[accountId].orEmpty()
        val updated = _foldersByAccount.value.toMutableMap()
        updated[accountId] = current + folder
        _foldersByAccount.value = updated
        if (accountId != LocalExamRepository.DEMO_ACCOUNT.id) {
            saveFolders(updated)
        }
        return Result.success(folder)
    }

    fun deleteFolder(accountId: String, folderId: String) {
        val updatedFolders = _foldersByAccount.value.toMutableMap()
        updatedFolders[accountId] = _foldersByAccount.value[accountId].orEmpty().filterNot { it.id == folderId }
        _foldersByAccount.value = updatedFolders

        val updatedMaterials = _materialsByAccount.value.toMutableMap()
        updatedMaterials[accountId] = _materialsByAccount.value[accountId].orEmpty().filterNot { it.folderId == folderId }
        _materialsByAccount.value = updatedMaterials

        if (accountId != LocalExamRepository.DEMO_ACCOUNT.id) {
            saveFolders(updatedFolders)
            saveMaterials(updatedMaterials)
        }
    }

    // ── Study Material Operations ─────────────────────────────────────

    fun addMaterial(accountId: String, draft: StudyMaterial): Result<StudyMaterial> {
        val cleanTitle = draft.title.trim()
        if (cleanTitle.isEmpty()) {
            return Result.failure(IllegalArgumentException("Please enter a title."))
        }
        val cleanUrl = draft.url.trim()
        if (draft.type == MaterialType.LINK && cleanUrl.isNotEmpty() &&
            !SecurityValidators.isSafeExternalHttpsUrl(cleanUrl)
        ) {
            return Result.failure(IllegalArgumentException("Please enter a valid public https:// link."))
        }
        val item = draft.copy(
            id = "mat_${UUID.randomUUID().toString().take(10)}",
            accountId = accountId,
            title = cleanTitle.take(100),
            content = draft.content.trim().take(2000),
            url = cleanUrl.take(500),
            createdAtMillis = System.currentTimeMillis()
        )
        val current = _materialsByAccount.value[accountId].orEmpty()
        val updated = _materialsByAccount.value.toMutableMap()
        updated[accountId] = current + item
        _materialsByAccount.value = updated
        if (accountId != LocalExamRepository.DEMO_ACCOUNT.id) {
            saveMaterials(updated)
        }
        return Result.success(item)
    }

    fun toggleMaterialDone(accountId: String, materialId: String, completed: Boolean) {
        val current = _materialsByAccount.value[accountId].orEmpty()
        val updated = _materialsByAccount.value.toMutableMap()
        updated[accountId] = current.map { if (it.id == materialId) it.copy(completed = completed) else it }
        _materialsByAccount.value = updated
        if (accountId != LocalExamRepository.DEMO_ACCOUNT.id) {
            saveMaterials(updated)
        }
    }

    fun deleteMaterial(accountId: String, materialId: String) {
        val current = _materialsByAccount.value[accountId].orEmpty()
        val updated = _materialsByAccount.value.toMutableMap()
        updated[accountId] = current.filterNot { it.id == materialId }
        _materialsByAccount.value = updated
        if (accountId != LocalExamRepository.DEMO_ACCOUNT.id) {
            saveMaterials(updated)
        }
    }

    // ── Demo Seeds ────────────────────────────────────────────────────

    private fun ensureDemoTodosIfNeeded(accountId: String, raw: List<TodoItem>?): List<TodoItem> =
        if (!raw.isNullOrEmpty()) raw
        else if (accountId == LocalExamRepository.DEMO_ACCOUNT.id) seedDemoTodos(accountId)
        else emptyList()

    private fun ensureDemoFoldersIfNeeded(accountId: String, raw: List<StudyFolder>?): List<StudyFolder> =
        if (!raw.isNullOrEmpty()) raw
        else if (accountId == LocalExamRepository.DEMO_ACCOUNT.id) seedDemoFolders(accountId)
        else emptyList()

    private fun ensureDemoMaterialsIfNeeded(accountId: String, raw: List<StudyMaterial>?): List<StudyMaterial> =
        if (!raw.isNullOrEmpty()) raw
        else if (accountId == LocalExamRepository.DEMO_ACCOUNT.id) seedDemoMaterials(accountId, seedDemoFolders(accountId))
        else emptyList()

    private fun seedDemoTodos(accountId: String): List<TodoItem> {
        val now = System.currentTimeMillis()
        return listOf(
            TodoItem(
                id = "demo_todo_1",
                accountId = accountId,
                title = "Solve 2024 Calculus past paper",
                notes = "Focus on integration by parts & improper integrals",
                subjectKey = SubjectCategory.MATH.key,
                priority = TodoPriority.HIGH,
                dueLabel = "Today",
                completed = false,
                createdAtMillis = now - 3000L
            ),
            TodoItem(
                id = "demo_todo_2",
                accountId = accountId,
                title = "Review Big-O & Graph BFS/DFS notes",
                notes = "Write down time/space complexity table",
                subjectKey = SubjectCategory.CS.key,
                priority = TodoPriority.HIGH,
                dueLabel = "Tomorrow",
                completed = false,
                createdAtMillis = now - 2500L
            ),
            TodoItem(
                id = "demo_todo_3",
                accountId = accountId,
                title = "Pack student ID, calculator & pens",
                notes = "Check spare batteries too",
                subjectKey = SubjectCategory.GENERAL.key,
                priority = TodoPriority.MEDIUM,
                dueLabel = "Before exam",
                completed = false,
                createdAtMillis = now - 2000L
            ),
            TodoItem(
                id = "demo_todo_4",
                accountId = accountId,
                title = "Memorize 15 Organic Chem mechanisms",
                notes = "SN1 vs SN2 comparison flashcards",
                subjectKey = SubjectCategory.SCIENCE.key,
                priority = TodoPriority.LOW,
                dueLabel = "This week",
                completed = true,
                createdAtMillis = now - 4000L
            )
        )
    }

    private fun seedDemoFolders(accountId: String): List<StudyFolder> {
        val now = System.currentTimeMillis()
        return listOf(
            StudyFolder(
                id = "demo_fld_math",
                accountId = accountId,
                name = "Calculus II Finals",
                description = "Formula sheets, past papers & tricky integral notes",
                subjectKey = SubjectCategory.MATH.key,
                createdAtMillis = now - 2000L
            ),
            StudyFolder(
                id = "demo_fld_cs",
                accountId = accountId,
                name = "Data Structures & Algorithms",
                description = "Cheat sheets, complexity notes & curated lecture links",
                subjectKey = SubjectCategory.CS.key,
                createdAtMillis = now - 3000L
            ),
            StudyFolder(
                id = "demo_fld_chem",
                accountId = accountId,
                name = "Organic Chemistry Lab",
                description = "Reactions summary & exam day checklists",
                subjectKey = SubjectCategory.SCIENCE.key,
                createdAtMillis = now - 4000L
            )
        )
    }

    private fun seedDemoMaterials(accountId: String, folders: List<StudyFolder>): List<StudyMaterial> {
        val now = System.currentTimeMillis()
        val mathId = folders.getOrNull(0)?.id ?: "demo_fld_math"
        val csId = folders.getOrNull(1)?.id ?: "demo_fld_cs"
        val chemId = folders.getOrNull(2)?.id ?: "demo_fld_chem"
        return listOf(
            StudyMaterial(
                id = "demo_mat_1",
                folderId = mathId,
                accountId = accountId,
                title = "Integration by Parts",
                type = MaterialType.FORMULA,
                content = "∫ u dv = uv − ∫ v du\nLIATE order: Logs, Inverse trig, Algebraic, Trig, Exponential.",
                createdAtMillis = now - 1000L
            ),
            StudyMaterial(
                id = "demo_mat_2",
                folderId = mathId,
                accountId = accountId,
                title = "Finish Series Convergence Drill",
                type = MaterialType.CHECKLIST,
                content = "Ratio test, Root test & Alternating series problems #1–12",
                completed = false,
                createdAtMillis = now - 1500L
            ),
            StudyMaterial(
                id = "demo_mat_3",
                folderId = mathId,
                accountId = accountId,
                title = "Khan Academy Calculus II",
                type = MaterialType.LINK,
                content = "Video refreshers for improper integrals & Taylor series",
                url = "https://www.khanacademy.org/math/calculus-2",
                createdAtMillis = now - 2000L
            ),
            StudyMaterial(
                id = "demo_mat_4",
                folderId = csId,
                accountId = accountId,
                title = "Quick Sorting Complexity Guide",
                type = MaterialType.NOTE,
                content = "Merge Sort: O(n log n) always, stable.\nQuick Sort: O(n log n) avg, O(n²) worst.\nHeap Sort: O(n log n) always, O(1) extra space.",
                createdAtMillis = now - 1200L
            ),
            StudyMaterial(
                id = "demo_mat_5",
                folderId = csId,
                accountId = accountId,
                title = "Practice Dijkstra Trace",
                type = MaterialType.CHECKLIST,
                content = "Trace shortest path on weighted 6-node graph by hand",
                completed = true,
                createdAtMillis = now - 2500L
            ),
            StudyMaterial(
                id = "demo_mat_6",
                folderId = chemId,
                accountId = accountId,
                title = "SN1 vs SN2 Key Rules",
                type = MaterialType.NOTE,
                content = "SN1: 2 steps, carbocation intermediate, racemic mix, protic solvent.\nSN2: 1 step, backside attack, inversion of config, aprotic solvent.",
                createdAtMillis = now - 1800L
            )
        )
    }

    // ── Persistence Serialization ─────────────────────────────────────

    private fun loadTodos(): Map<String, List<TodoItem>> {
        val raw = runCatching { prefs.getString(KEY_TODOS, null) }.getOrNull() ?: return emptyMap()
        return runCatching {
            val root = JSONObject(raw)
            buildMap {
                root.keys().forEach { accountId ->
                    val arr = root.optJSONArray(accountId) ?: return@forEach
                    val list = buildList {
                        for (i in 0 until arr.length()) {
                            val obj = arr.optJSONObject(i) ?: continue
                            val id = obj.optString("id")
                            val title = obj.optString("title")
                            if (id.isBlank() || title.isBlank()) continue
                            add(
                                TodoItem(
                                    id = id,
                                    accountId = accountId,
                                    title = title,
                                    notes = obj.optString("notes"),
                                    subjectKey = obj.optString("subjectKey", SubjectCategory.GENERAL.key),
                                    priority = TodoPriority.fromKey(obj.optString("priority")),
                                    dueLabel = obj.optString("dueLabel"),
                                    completed = obj.optBoolean("completed", false),
                                    createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
                                )
                            )
                        }
                    }
                    put(accountId, list)
                }
            }
        }.getOrDefault(emptyMap())
    }

    private fun saveTodos(map: Map<String, List<TodoItem>>) {
        val root = JSONObject()
        map.forEach { (accountId, list) ->
            if (accountId == LocalExamRepository.DEMO_ACCOUNT.id) return@forEach
            val arr = JSONArray()
            list.forEach { item ->
                arr.put(
                    JSONObject().apply {
                        put("id", item.id)
                        put("title", item.title)
                        put("notes", item.notes)
                        put("subjectKey", item.subjectKey)
                        put("priority", item.priority.key)
                        put("dueLabel", item.dueLabel)
                        put("completed", item.completed)
                        put("createdAtMillis", item.createdAtMillis)
                    }
                )
            }
            root.put(accountId, arr)
        }
        prefs.edit().putString(KEY_TODOS, root.toString()).apply()
    }

    private fun loadFolders(): Map<String, List<StudyFolder>> {
        val raw = runCatching { prefs.getString(KEY_FOLDERS, null) }.getOrNull() ?: return emptyMap()
        return runCatching {
            val root = JSONObject(raw)
            buildMap {
                root.keys().forEach { accountId ->
                    val arr = root.optJSONArray(accountId) ?: return@forEach
                    val list = buildList {
                        for (i in 0 until arr.length()) {
                            val obj = arr.optJSONObject(i) ?: continue
                            val id = obj.optString("id")
                            val name = obj.optString("name")
                            if (id.isBlank() || name.isBlank()) continue
                            add(
                                StudyFolder(
                                    id = id,
                                    accountId = accountId,
                                    name = name,
                                    description = obj.optString("description"),
                                    subjectKey = obj.optString("subjectKey", SubjectCategory.GENERAL.key),
                                    createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
                                )
                            )
                        }
                    }
                    put(accountId, list)
                }
            }
        }.getOrDefault(emptyMap())
    }

    private fun saveFolders(map: Map<String, List<StudyFolder>>) {
        val root = JSONObject()
        map.forEach { (accountId, list) ->
            if (accountId == LocalExamRepository.DEMO_ACCOUNT.id) return@forEach
            val arr = JSONArray()
            list.forEach { folder ->
                arr.put(
                    JSONObject().apply {
                        put("id", folder.id)
                        put("name", folder.name)
                        put("description", folder.description)
                        put("subjectKey", folder.subjectKey)
                        put("createdAtMillis", folder.createdAtMillis)
                    }
                )
            }
            root.put(accountId, arr)
        }
        prefs.edit().putString(KEY_FOLDERS, root.toString()).apply()
    }

    private fun loadMaterials(): Map<String, List<StudyMaterial>> {
        val raw = runCatching { prefs.getString(KEY_MATERIALS, null) }.getOrNull() ?: return emptyMap()
        return runCatching {
            val root = JSONObject(raw)
            buildMap {
                root.keys().forEach { accountId ->
                    val arr = root.optJSONArray(accountId) ?: return@forEach
                    val list = buildList {
                        for (i in 0 until arr.length()) {
                            val obj = arr.optJSONObject(i) ?: continue
                            val id = obj.optString("id")
                            val title = obj.optString("title")
                            if (id.isBlank() || title.isBlank()) continue
                            add(
                                StudyMaterial(
                                    id = id,
                                    folderId = obj.optString("folderId"),
                                    accountId = accountId,
                                    title = title,
                                    type = MaterialType.fromKey(obj.optString("type")),
                                    content = obj.optString("content"),
                                    url = obj.optString("url"),
                                    completed = obj.optBoolean("completed", false),
                                    createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
                                )
                            )
                        }
                    }
                    put(accountId, list)
                }
            }
        }.getOrDefault(emptyMap())
    }

    private fun saveMaterials(map: Map<String, List<StudyMaterial>>) {
        val root = JSONObject()
        map.forEach { (accountId, list) ->
            if (accountId == LocalExamRepository.DEMO_ACCOUNT.id) return@forEach
            val arr = JSONArray()
            list.forEach { mat ->
                arr.put(
                    JSONObject().apply {
                        put("id", mat.id)
                        put("folderId", mat.folderId)
                        put("title", mat.title)
                        put("type", mat.type.key)
                        put("content", mat.content)
                        put("url", mat.url)
                        put("completed", mat.completed)
                        put("createdAtMillis", mat.createdAtMillis)
                    }
                )
            }
            root.put(accountId, arr)
        }
        prefs.edit().putString(KEY_MATERIALS, root.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "exam_reminder_workspace_store"
        private const val KEY_TODOS = "todos_by_account_json"
        private const val KEY_FOLDERS = "folders_by_account_json"
        private const val KEY_MATERIALS = "materials_by_account_json"
    }
}

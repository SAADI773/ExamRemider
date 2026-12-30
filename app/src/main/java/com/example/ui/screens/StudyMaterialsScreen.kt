package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.MaterialType
import com.example.data.StudyFolder
import com.example.data.StudyMaterial
import com.example.data.SubjectCategory
import com.example.security.SecurityValidators
import com.example.ui.components.EndOfPageFooter
import com.example.ui.components.rememberEndBounceController
import com.example.ui.components.rememberIsAtScrollEnd
import com.example.ui.components.smoothEndBounceOverscroll
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.launch

@Composable
fun StudyMaterialsScreen(
    folders: List<StudyFolder>,
    materials: List<StudyMaterial>,
    onCreateFolder: (name: String, description: String, subjectKey: String) -> Result<StudyFolder>,
    onDeleteFolder: (folderId: String) -> Unit,
    onAddMaterial: (StudyMaterial) -> Result<StudyMaterial>,
    onToggleMaterialDone: (materialId: String, completed: Boolean) -> Unit,
    onDeleteMaterial: (materialId: String) -> Unit,
    onOpenSidebar: () -> Unit,
    onFeedback: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var openFolderId by rememberSaveable { mutableStateOf<String?>(null) }
    val activeFolder = folders.firstOrNull { it.id == openFolderId }

    // Ensure hardware back closes an open folder back to the folders list
    BackHandler(enabled = activeFolder != null) {
        openFolderId = null
    }

    AnimatedContent(
        targetState = activeFolder,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "study_materials_view"
    ) { folder ->
        if (folder == null) {
            FolderListView(
                folders = folders,
                materials = materials,
                onOpenFolder = { openFolderId = it },
                onCreateFolder = onCreateFolder,
                onDeleteFolder = onDeleteFolder,
                onOpenSidebar = onOpenSidebar,
                modifier = modifier
            )
        } else {
            FolderDetailView(
                folder = folder,
                items = materials.filter { it.folderId == folder.id },
                onBack = { openFolderId = null },
                onAddMaterial = onAddMaterial,
                onToggleDone = onToggleMaterialDone,
                onDeleteMaterial = onDeleteMaterial,
                onDeleteFolder = {
                    onDeleteFolder(folder.id)
                    openFolderId = null
                },
                onFeedback = onFeedback,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun FolderListView(
    folders: List<StudyFolder>,
    materials: List<StudyMaterial>,
    onOpenFolder: (String) -> Unit,
    onCreateFolder: (name: String, description: String, subjectKey: String) -> Result<StudyFolder>,
    onDeleteFolder: (String) -> Unit,
    onOpenSidebar: () -> Unit,
    modifier: Modifier = Modifier
) {
    var search by rememberSaveable { mutableStateOf("") }
    var showCreateDialog by rememberSaveable { mutableStateOf(false) }

    val filtered = remember(folders, search) {
        val q = search.trim().lowercase()
        if (q.isEmpty()) folders
        else folders.filter {
            it.name.lowercase().contains(q) ||
                it.description.lowercase().contains(q) ||
                it.subject.label.lowercase().contains(q)
        }
    }

    val listState = rememberLazyListState()
    val endBounce = rememberEndBounceController()
    val isAtEnd by rememberIsAtScrollEnd(listState)
    val scrollScope = rememberCoroutineScope()

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .smoothEndBounceOverscroll(endBounce),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "folders_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onOpenSidebar,
                            modifier = Modifier.testTag("folders_menu_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Menu,
                                contentDescription = "Open sidebar menu"
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Column {
                            Text(
                                text = "Study Folders",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "${folders.size} folders · ${materials.size} materials",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Button(
                        onClick = { showCreateDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("new_folder_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CreateNewFolder,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("New", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            item(key = "folders_search") {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Search folders or subjects…") },
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = null)
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("folders_search_input")
                )
            }

            if (filtered.isEmpty()) {
                item(key = "folders_empty") {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(22.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Folder,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = "No study folders yet",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Organize notes, formulas, links, and exam checklists by subject.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(items = filtered, key = { it.id }) { folder ->
                    val folderItems = materials.filter { it.folderId == folder.id }
                    val accent = folder.subject.accent

                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenFolder(folder.id) }
                            .testTag("folder_card_${folder.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = accent.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.size(54.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Folder,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = folder.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (folder.description.isNotBlank()) {
                                    Text(
                                        text = folder.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        color = accent.copy(alpha = 0.12f),
                                        shape = RoundedCornerShape(999.dp)
                                    ) {
                                        Text(
                                            text = folder.subject.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = accent,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                    Text(
                                        text = "${folderItems.size} items",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(
                                onClick = { onDeleteFolder(folder.id) },
                                modifier = Modifier.testTag("folder_delete_${folder.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete folder",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            item(key = "folders_end_of_page") {
                EndOfPageFooter(
                    isAtEnd = isAtEnd,
                    endPulseTick = endBounce.bottomPulseTick,
                    title = "End of folders",
                    subtitle = "No more study folders below",
                    onScrollToTop = if (listState.canScrollBackward) {
                        { scrollScope.launch { listState.animateScrollToItem(0) } }
                    } else null
                )
            }
        }
    }

    if (showCreateDialog) {
        CreateFolderDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { name, desc, subjectKey ->
                onCreateFolder(name, desc, subjectKey).onSuccess { showCreateDialog = false }
            }
        )
    }
}

@Composable
private fun FolderDetailView(
    folder: StudyFolder,
    items: List<StudyMaterial>,
    onBack: () -> Unit,
    onAddMaterial: (StudyMaterial) -> Result<StudyMaterial>,
    onToggleDone: (String, Boolean) -> Unit,
    onDeleteMaterial: (String) -> Unit,
    onDeleteFolder: () -> Unit,
    onFeedback: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showAddItem by rememberSaveable { mutableStateOf(false) }
    val accent = folder.subject.accent

    val listState = rememberLazyListState()
    val endBounce = rememberEndBounceController()
    val isAtEnd by rememberIsAtScrollEnd(listState)
    val scrollScope = rememberCoroutineScope()

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .smoothEndBounceOverscroll(endBounce),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "detail_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("folder_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back to folders"
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = folder.name,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${folder.subject.label} · ${items.size} items",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row {
                        IconButton(
                            onClick = onDeleteFolder,
                            modifier = Modifier.testTag("folder_detail_delete_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete folder",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                        Button(
                            onClick = { showAddItem = true },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("add_material_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add")
                        }
                    }
                }
            }

            if (folder.description.isNotBlank()) {
                item(key = "folder_desc") {
                    Surface(
                        color = accent.copy(alpha = 0.10f),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = folder.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            if (items.isEmpty()) {
                item(key = "items_empty") {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Description,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(38.dp)
                            )
                            Text("Folder is empty", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Tap Add to save a study note, formula sheet, link, or checklist.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(items = items, key = { it.id }) { mat ->
                    val icon = when (mat.type) {
                        MaterialType.NOTE -> Icons.Rounded.Description
                        MaterialType.LINK -> Icons.Rounded.Link
                        MaterialType.FORMULA -> Icons.Rounded.Functions
                        MaterialType.CHECKLIST -> Icons.Rounded.CheckBox
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (mat.type == MaterialType.CHECKLIST) {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .clickable { onToggleDone(mat.id, !mat.completed) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(if (mat.completed) accent else Color.Transparent),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (mat.completed) {
                                                Icon(
                                                    Icons.Rounded.Check,
                                                    contentDescription = "Done",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            } else {
                                                Surface(
                                                    color = Color.Transparent,
                                                    shape = RoundedCornerShape(6.dp),
                                                    border = BorderStroke(2.dp, accent),
                                                    modifier = Modifier.size(22.dp)
                                                ) {}
                                            }
                                        }
                                    }
                                } else {
                                    Surface(
                                        color = accent.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = mat.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (mat.completed) MaterialTheme.colorScheme.onSurfaceVariant
                                        else MaterialTheme.colorScheme.onSurface,
                                        textDecoration = if (mat.completed) TextDecoration.LineThrough else TextDecoration.None
                                    )
                                    Text(
                                        text = mat.type.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accent,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }

                                if (mat.type == MaterialType.LINK && mat.url.isNotBlank()) {
                                    IconButton(
                                        onClick = {
                                            if (SecurityValidators.isSafeExternalHttpsUrl(mat.url)) {
                                                runCatching {
                                                    val viewIntent = Intent(Intent.ACTION_VIEW, Uri.parse(mat.url.trim())).apply {
                                                        addCategory(Intent.CATEGORY_BROWSABLE)
                                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                    }
                                                    context.startActivity(viewIntent)
                                                }.onFailure {
                                                    onFeedback("No browser app available to open this link.")
                                                }
                                            } else {
                                                onFeedback("Only valid public https:// links can be opened.")
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.OpenInNew,
                                            contentDescription = "Open link",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = { onDeleteMaterial(mat.id) },
                                    modifier = Modifier.testTag("material_delete_${mat.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete material",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            if (mat.content.isNotBlank()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = mat.content,
                                        style = if (mat.type == MaterialType.FORMULA) {
                                            MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily)
                                        } else {
                                            MaterialTheme.typography.bodySmall
                                        },
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }

                            if (mat.type == MaterialType.LINK && mat.url.isNotBlank()) {
                                Text(
                                    text = mat.url,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            item(key = "folder_detail_end_of_page") {
                EndOfPageFooter(
                    isAtEnd = isAtEnd,
                    endPulseTick = endBounce.bottomPulseTick,
                    title = "End of folder",
                    subtitle = "No more study materials below",
                    onScrollToTop = if (listState.canScrollBackward) {
                        { scrollScope.launch { listState.animateScrollToItem(0) } }
                    } else null
                )
            }
        }
    }

    if (showAddItem) {
        AddMaterialDialog(
            folderId = folder.id,
            onDismiss = { showAddItem = false },
            onSave = { mat ->
                onAddMaterial(mat).onSuccess { showAddItem = false }
            }
        )
    }
}

@Composable
private fun CreateFolderDialog(
    onDismiss: () -> Unit,
    onCreate: (name: String, desc: String, subjectKey: String) -> Result<StudyFolder>
) {
    var name by rememberSaveable { mutableStateOf("") }
    var desc by rememberSaveable { mutableStateOf("") }
    var subjectKey by rememberSaveable { mutableStateOf(SubjectCategory.GENERAL.key) }
    var errorText by rememberSaveable { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Study Folder") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        errorText = null
                    },
                    label = { Text("Folder name") },
                    singleLine = true,
                    isError = errorText != null,
                    supportingText = errorText?.let { { Text(it) } },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("folder_dialog_name")
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Description (optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Subject color", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SubjectCategory.entries.forEach { s ->
                        FilterChip(
                            selected = subjectKey == s.key,
                            onClick = { subjectKey = s.key },
                            label = { Text(s.label) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onCreate(name, desc, subjectKey).onFailure { errorText = it.message }
                },
                modifier = Modifier.testTag("folder_dialog_create_button")
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun AddMaterialDialog(
    folderId: String,
    onDismiss: () -> Unit,
    onSave: (StudyMaterial) -> Result<StudyMaterial>
) {
    var title by rememberSaveable { mutableStateOf("") }
    var type by rememberSaveable { mutableStateOf(MaterialType.NOTE) }
    var content by rememberSaveable { mutableStateOf("") }
    var url by rememberSaveable { mutableStateOf("") }
    var errorText by rememberSaveable { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Study Material") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MaterialType.entries.forEach { t ->
                        FilterChip(
                            selected = type == t,
                            onClick = {
                                type = t
                                errorText = null
                            },
                            label = { Text(t.label) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        errorText = null
                    },
                    label = { Text("Title") },
                    singleLine = true,
                    isError = errorText != null,
                    supportingText = errorText?.let { { Text(it) } },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("material_dialog_title")
                )
                if (type == MaterialType.LINK) {
                    OutlinedTextField(
                        value = url,
                        onValueChange = {
                            url = it
                            errorText = null
                        },
                        label = { Text("URL (https://...)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = {
                        Text(
                            when (type) {
                                MaterialType.FORMULA -> "Formula / equations"
                                MaterialType.LINK -> "Description (optional)"
                                MaterialType.CHECKLIST -> "Details (optional)"
                                MaterialType.NOTE -> "Note content"
                            }
                        )
                    },
                    minLines = 2,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        StudyMaterial(
                            folderId = folderId,
                            title = title,
                            type = type,
                            content = content,
                            url = url
                        )
                    ).onFailure { errorText = it.message }
                },
                modifier = Modifier.testTag("material_dialog_save_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

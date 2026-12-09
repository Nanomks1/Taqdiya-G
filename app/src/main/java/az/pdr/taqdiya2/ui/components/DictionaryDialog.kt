package az.pdr.taqdiya2.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CallMerge
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import az.pdr.taqdiya2.data.local.DictionaryItemEntity
import az.pdr.taqdiya2.data.local.VendorEntity
import az.pdr.taqdiya2.ui.theme.LocalReduceMotion
import az.pdr.taqdiya2.ui.theme.ambientCardBorder
import az.pdr.taqdiya2.ui.theme.tactilePressScale
import az.pdr.taqdiya2.ui.viewmodel.UndoAction
import az.pdr.taqdiya2.util.CurrencyFormatter

enum class DictDialogMode {
    LIST,
    ADD_OR_EDIT,
    MERGE
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DictionaryContent(
    dictionaryItems: List<DictionaryItemEntity>,
    vendors: List<VendorEntity>,
    activeUndo: UndoAction?,
    onPerformUndo: (UndoAction) -> Unit,
    onDismissUndo: () -> Unit,
    onAddEntry: (String, Long, String, List<Long>) -> Unit,
    onRenameEntry: (Long, String, Long, String, List<Long>) -> Unit,
    onMergeEntries: (DictionaryItemEntity, DictionaryItemEntity) -> Unit,
    onDeleteEntry: (DictionaryItemEntity) -> Unit,
    modifier: Modifier = Modifier,
    isEmbedded: Boolean = true,
    resetToListTick: Int = 0,
    onModeChanged: (DictDialogMode) -> Unit = {}
) {
    var mode by remember { mutableStateOf(DictDialogMode.LIST) }
    var searchQuery by remember { mutableStateOf("") }

    var editingEntry by remember { mutableStateOf<DictionaryItemEntity?>(null) }
    var nameInput by remember { mutableStateOf("") }
    var noteInput by remember { mutableStateOf("") }
    var selectedVendorIds by remember {
        mutableStateOf(listOfNotNull(vendors.firstOrNull()?.id))
    }

    var mergeSource by remember { mutableStateOf<DictionaryItemEntity?>(null) }
    var mergeTarget by remember { mutableStateOf<DictionaryItemEntity?>(null) }

    LaunchedEffect(resetToListTick) {
        if (resetToListTick > 0) {
            mode = DictDialogMode.LIST
        }
    }

    LaunchedEffect(mode) {
        onModeChanged(mode)
    }

    BackHandler(enabled = mode != DictDialogMode.LIST) {
        mode = DictDialogMode.LIST
    }

    val vendorMap = remember(vendors) { vendors.associateBy { it.id } }

    val filteredItems = remember(dictionaryItems, searchQuery) {
        if (searchQuery.isBlank()) {
            dictionaryItems
        } else {
            dictionaryItems.filter { item ->
                CurrencyFormatter.matchesArabicQuery(item.name, searchQuery) ||
                    CurrencyFormatter.matchesArabicQuery(item.defaultNote, searchQuery)
            }
        }
    }

    val reduceMotion = LocalReduceMotion.current

    Column(
        modifier = modifier.then(if (isEmbedded) Modifier.fillMaxSize() else Modifier.fillMaxWidth())
    ) {
        InlineUndoBanner(
            activeUndo = activeUndo,
            onPerformUndo = onPerformUndo,
            onDismiss = onDismissUndo
        )

        val renderMode: @Composable (DictDialogMode) -> Unit = { currentMode ->
            when (currentMode) {
                DictDialogMode.LIST -> {
                    Column(
                        modifier = Modifier.then(if (isEmbedded) Modifier.fillMaxSize() else Modifier.fillMaxWidth()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    editingEntry = null
                                    nameInput = ""
                                    noteInput = ""
                                    selectedVendorIds = listOfNotNull(vendors.firstOrNull()?.id)
                                    mode = DictDialogMode.ADD_OR_EDIT
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .tactilePressScale()
                                    .testTag("dict_add_new_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Add,
                                    contentDescription = "إضافة غرض للقاموس",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("إضافة غرض", maxLines = 1, softWrap = false)
                            }

                            OutlinedButton(
                                onClick = {
                                    mergeSource = dictionaryItems.firstOrNull { it.name == "لوبيا بيضاء" }
                                        ?: dictionaryItems.getOrNull(1)
                                    mergeTarget = dictionaryItems.firstOrNull { it.name == "لوبيا" }
                                        ?: dictionaryItems.firstOrNull()
                                    mode = DictDialogMode.MERGE
                                },
                                enabled = dictionaryItems.size >= 2,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .tactilePressScale()
                                    .testTag("dict_open_merge_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CallMerge,
                                    contentDescription = "دمج اسمين لغرض واحد",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("دمج اسمين", maxLines = 1, softWrap = false)
                            }
                        }

                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("بحث في القاموس...") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Search,
                                    contentDescription = "بحث في القاموس"
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dict_search_input")
                        )

                        LazyColumn(
                            modifier = if (isEmbedded) {
                                Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            } else {
                                Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 360.dp)
                            },
                            contentPadding = PaddingValues(bottom = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(filteredItems, key = { it.id }) { item ->
                                val allLinkedIds = CurrencyFormatter.getAllVendorIdsForDictItem(
                                    item.defaultVendorId,
                                    item.secondaryVendorIdsCsv
                                )
                                val vendorNamesText = allLinkedIds
                                    .mapNotNull { vendorMap[it]?.name }
                                    .ifEmpty { listOf("بائع عام") }
                                    .joinToString(" ، ")

                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = ambientCardBorder(),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 11.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = item.name,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.weight(1f)
                                            )

                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                IconButton(
                                                    onClick = {
                                                        mergeSource = item
                                                        mergeTarget = dictionaryItems.firstOrNull { it.id != item.id }
                                                        mode = DictDialogMode.MERGE
                                                    },
                                                    modifier = Modifier.size(44.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.CallMerge,
                                                        contentDescription = "دمج مع غرض آخر",
                                                        tint = MaterialTheme.colorScheme.secondary,
                                                        modifier = Modifier.size(19.dp)
                                                    )
                                                }
                                                IconButton(
                                                    onClick = {
                                                        editingEntry = item
                                                        nameInput = item.name
                                                        noteInput = item.defaultNote
                                                        selectedVendorIds = CurrencyFormatter.getAllVendorIdsForDictItem(
                                                            item.defaultVendorId,
                                                            item.secondaryVendorIdsCsv
                                                        ).ifEmpty { listOfNotNull(vendors.firstOrNull()?.id) }
                                                        mode = DictDialogMode.ADD_OR_EDIT
                                                    },
                                                    modifier = Modifier.size(44.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.Edit,
                                                        contentDescription = "إعادة تسمية أو تعديل البائعين",
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(19.dp)
                                                    )
                                                }
                                                IconButton(
                                                    onClick = { onDeleteEntry(item) },
                                                    modifier = Modifier.size(44.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.DeleteOutline,
                                                        contentDescription = "حذف من القاموس",
                                                        tint = MaterialTheme.colorScheme.error,
                                                        modifier = Modifier.size(19.dp)
                                                    )
                                                }
                                            }
                                        }

                                        Text(
                                            text = "البائعون: $vendorNamesText • التكرار: ${item.usageCount}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                DictDialogMode.ADD_OR_EDIT -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            border = ambientCardBorder(),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = if (editingEntry == null) {
                                        "إضافة سلعة جديدة للقاموس الذكي"
                                    } else {
                                        "تعديل السلعة وتحديد بائعيها"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )

                                OutlinedTextField(
                                    value = nameInput,
                                    onValueChange = { nameInput = it },
                                    label = { Text("اسم السلعة") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("dict_entry_name_input")
                                )

                                OutlinedTextField(
                                    value = noteInput,
                                    onValueChange = { noteInput = it },
                                    label = { Text("ملاحظة افتراضية (اختياري)") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Text(
                                    text = "البائعون المرتبطون",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Bold
                                )

                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    vendors.forEach { vendor ->
                                        val isSelected = selectedVendorIds.contains(vendor.id)
                                        val isPrimary = selectedVendorIds.firstOrNull() == vendor.id
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = {
                                                selectedVendorIds = if (isSelected) {
                                                    if (selectedVendorIds.size > 1) {
                                                        selectedVendorIds.filterNot { it == vendor.id }
                                                    } else {
                                                        selectedVendorIds
                                                    }
                                                } else {
                                                    selectedVendorIds + vendor.id
                                                }
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = if (isSelected) {
                                                        Icons.Outlined.Check
                                                    } else {
                                                        VendorIconMapper.getIcon(vendor.iconKey, vendor.name)
                                                    },
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = if (isPrimary && selectedVendorIds.size > 1) {
                                                        "${vendor.name} (رئيسي)"
                                                    } else {
                                                        vendor.name
                                                    }
                                                )
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { mode = DictDialogMode.LIST },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                            ) {
                                Text("رجوع للقاموس", fontWeight = FontWeight.SemiBold)
                            }
                            Button(
                                onClick = {
                                    val clean = nameInput.trim()
                                    if (clean.isNotEmpty()) {
                                        val primaryId = selectedVendorIds.firstOrNull()
                                            ?: vendors.firstOrNull()?.id
                                            ?: 1L
                                        val secondaryIds = selectedVendorIds.drop(1)
                                        if (editingEntry == null) {
                                            onAddEntry(clean, primaryId, noteInput, secondaryIds)
                                        } else {
                                            onRenameEntry(
                                                editingEntry!!.id,
                                                clean,
                                                primaryId,
                                                noteInput,
                                                secondaryIds
                                            )
                                        }
                                        mode = DictDialogMode.LIST
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1.4f)
                                    .heightIn(min = 48.dp)
                                    .testTag("dict_save_entry_button")
                            ) {
                                Text("حفظ في القاموس", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                DictDialogMode.MERGE -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            border = ambientCardBorder(),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "دمج اسمين لسلعة واحدة",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )

                                Text(
                                    text = "1. الاسم الفرعي المراد دمجه وإزالته:",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    dictionaryItems.forEach { entry ->
                                        FilterChip(
                                            selected = mergeSource?.id == entry.id,
                                            onClick = {
                                                mergeSource = entry
                                                if (mergeTarget?.id == entry.id) {
                                                    mergeTarget = dictionaryItems.firstOrNull { it.id != entry.id }
                                                }
                                            },
                                            label = { Text(entry.name) }
                                        )
                                    }
                                }

                                Text(
                                    text = "2. الاسم الأساسي المعتمد (الذي سيبقى):",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    dictionaryItems.filter { it.id != mergeSource?.id }.forEach { entry ->
                                        FilterChip(
                                            selected = mergeTarget?.id == entry.id,
                                            onClick = { mergeTarget = entry },
                                            label = { Text(entry.name) }
                                        )
                                    }
                                }

                                val src = mergeSource
                                val dst = mergeTarget
                                if (src != null && dst != null && src.id != dst.id) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Text(
                                                text = "معاينة عملية الدمج",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = "سيتم تحويل «${src.name}» إلى «${dst.name}» وجمع عداد استخدامهما وبائعيهما معاً (${src.usageCount + dst.usageCount} مرات).",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        val src = mergeSource
                        val dst = mergeTarget
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { mode = DictDialogMode.LIST },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                            ) {
                                Text("رجوع", fontWeight = FontWeight.SemiBold)
                            }
                            Button(
                                onClick = {
                                    val s = mergeSource
                                    val t = mergeTarget
                                    if (s != null && t != null && s.id != t.id) {
                                        onMergeEntries(s, t)
                                        mode = DictDialogMode.LIST
                                    }
                                },
                                enabled = src != null && dst != null && src.id != dst.id,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1.4f)
                                    .heightIn(min = 48.dp)
                                    .testTag("dict_confirm_merge_button")
                            ) {
                                Text("تأكيد الدمج", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        if (reduceMotion) {
            renderMode(mode)
        } else {
            AnimatedContent(
                targetState = mode,
                transitionSpec = {
                    val forward = targetState != DictDialogMode.LIST && initialState == DictDialogMode.LIST
                    if (forward) {
                        (slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { -it / 4 } + fadeIn(tween(180))) togetherWith
                            (slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { it / 5 } + fadeOut(tween(140)))
                    } else {
                        (slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { it / 4 } + fadeIn(tween(180))) togetherWith
                            (slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { -it / 5 } + fadeOut(tween(140)))
                    }
                },
                label = "dictionary_submode"
            ) { targetMode ->
                renderMode(targetMode)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DictionaryDialog(
    dictionaryItems: List<DictionaryItemEntity>,
    vendors: List<VendorEntity>,
    activeUndo: UndoAction?,
    onPerformUndo: (UndoAction) -> Unit,
    onDismissUndo: () -> Unit,
    onAddEntry: (String, Long, String, List<Long>) -> Unit,
    onRenameEntry: (Long, String, Long, String, List<Long>) -> Unit,
    onMergeEntries: (DictionaryItemEntity, DictionaryItemEntity) -> Unit,
    onDeleteEntry: (DictionaryItemEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var mode by remember { mutableStateOf(DictDialogMode.LIST) }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth(0.95f)
            .padding(vertical = 16.dp),
        containerColor = MaterialTheme.colorScheme.background,
        title = {
            Text(
                text = "إدارة قاموس الأغراض الذكي",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            DictionaryContent(
                dictionaryItems = dictionaryItems,
                vendors = vendors,
                activeUndo = activeUndo,
                onPerformUndo = onPerformUndo,
                onDismissUndo = onDismissUndo,
                onAddEntry = onAddEntry,
                onRenameEntry = onRenameEntry,
                onMergeEntries = onMergeEntries,
                onDeleteEntry = onDeleteEntry,
                isEmbedded = false,
                onModeChanged = { mode = it }
            )
        },
        confirmButton = {},
        dismissButton = {
            if (mode == DictDialogMode.LIST) {
                TextButton(onClick = onDismiss) {
                    Text("إغلاق")
                }
            }
        }
    )
}

package az.pdr.taqdiya2.ui.components

import android.content.Context
import android.view.inputmethod.InputMethodManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.KeyboardHide
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import az.pdr.taqdiya2.data.local.DictionaryItemEntity
import az.pdr.taqdiya2.data.local.ShoppingItemEntity
import az.pdr.taqdiya2.data.local.VendorEntity
import az.pdr.taqdiya2.ui.theme.LocalIsDarkTheme
import az.pdr.taqdiya2.ui.theme.ambientCardBorder
import az.pdr.taqdiya2.ui.theme.heroPrimaryContainerColor
import az.pdr.taqdiya2.ui.theme.heroPrimaryContentColor
import az.pdr.taqdiya2.ui.theme.heroPrimaryDarkBorder
import az.pdr.taqdiya2.ui.viewmodel.UndoAction
import az.pdr.taqdiya2.util.CurrencyFormatter
import az.pdr.taqdiya2.util.RecurrenceHelper

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuickAddPadSheet(
    vendors: List<VendorEntity>,
    dictionaryItems: List<DictionaryItemEntity>,
    shoppingItems: List<ShoppingItemEntity>,
    selectedVendorId: Long?,
    lastTouchedItemId: Long?,
    itemNameInput: String,
    itemNoteInput: String,
    autoMatchedVendorName: String?,
    activeUndo: UndoAction?,
    onPerformUndo: (UndoAction) -> Unit,
    onDismissUndo: () -> Unit,
    onSelectVendor: (Long) -> Unit,
    onToggleTile: (DictionaryItemEntity, Long?) -> Unit,
    onApplyQuickNote: (String) -> Unit,
    onClearTargetItem: () -> Unit,
    onAddCustomUnit: (String, Long, String, String?) -> Unit,
    onRemoveCustomUnit: (String, String) -> Unit,
    onItemNameChanged: (String) -> Unit,
    onItemNoteChanged: (String) -> Unit,
    onSubmitCustomItem: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val scrollState = rememberScrollState()
    val isDark = LocalIsDarkTheme.current

    var isNameFieldFocused by remember { mutableStateOf(false) }
    var isNoteFieldFocused by remember { mutableStateOf(false) }
    var showAddCustomUnitForTarget by remember { mutableStateOf(false) }
    var newCustomUnitText by remember { mutableStateOf("") }
    var newCustomUnitTargetTab by remember { mutableStateOf("COUNT") }
    val isImeOpen = WindowInsets.isImeVisible
    var wasImeOpen by remember { mutableStateOf(false) }
    val isTypingMode = isNameFieldFocused || isNoteFieldFocused || isImeOpen

    fun hideKeyboardAndExitTyping() {
        isNameFieldFocused = false
        isNoteFieldFocused = false
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.hideSoftInputFromWindow(view.windowToken, 0)
    }

    // When the OS keyboard closes via the system bottom-left down arrow, automatically clear focus so the items grid reappears
    LaunchedEffect(isImeOpen) {
        if (isImeOpen) {
            wasImeOpen = true
            scrollState.animateScrollTo(scrollState.maxValue)
        } else if (wasImeOpen) {
            wasImeOpen = false
            isNameFieldFocused = false
            isNoteFieldFocused = false
            focusManager.clearFocus(force = true)
        }
    }

    // When typing or focused in an input field, pressing Back exits typing mode instead of closing the sheet
    BackHandler(enabled = isTypingMode) {
        hideKeyboardAndExitTyping()
    }

    val activeVendorId = selectedVendorId ?: vendors.firstOrNull()?.id
    val currentVendor = vendors.firstOrNull { it.id == activeVendorId }

    val vendorDictionaryItems = remember(dictionaryItems, activeVendorId) {
        val forVendor = dictionaryItems.filter {
            CurrencyFormatter.dictItemMatchesVendor(it.defaultVendorId, it.secondaryVendorIdsCsv, activeVendorId)
        }
        if (forVendor.isNotEmpty()) forVendor else dictionaryItems.take(15)
    }

    val activeShoppingMap = remember(shoppingItems) {
        shoppingItems.filter { !it.isDeleted && !it.isPurchased }
            .associateBy { CurrencyFormatter.normalizeArabicName(it.name) }
    }

    val activeTargetItem = remember(shoppingItems, lastTouchedItemId) {
        if (lastTouchedItemId == null) null
        else shoppingItems.firstOrNull { it.id == lastTouchedItemId && !it.isDeleted && !it.isPurchased }
    }

    val targetItemDictEntry = remember(activeTargetItem, dictionaryItems) {
        if (activeTargetItem == null) null
        else {
            val norm = CurrencyFormatter.normalizeArabicName(activeTargetItem.name)
            dictionaryItems.firstOrNull {
                CurrencyFormatter.normalizeArabicName(it.name) == norm || it.normalizedName == norm
            }
        }
    }

    val targetItemVendor = remember(activeTargetItem, vendors, currentVendor) {
        if (activeTargetItem == null) currentVendor
        else vendors.firstOrNull { it.id == activeTargetItem.vendorId } ?: currentVendor
    }

    val targetCustomUnitsSet = remember(targetItemDictEntry) {
        CurrencyFormatter.parseCustomUnits(targetItemDictEntry?.customUnitsCsv.orEmpty()).toSet()
    }

    val smartQuickNotes = remember(activeTargetItem, targetItemVendor, targetItemDictEntry) {
        if (activeTargetItem == null) emptyList()
        else CurrencyFormatter.getSmartUnitsForItem(
            itemName = activeTargetItem.name,
            vendor = targetItemVendor,
            customUnitsCsv = targetItemDictEntry?.customUnitsCsv.orEmpty()
        )
    }

    val smartTargetModifiers = remember(activeTargetItem) {
        if (activeTargetItem == null) emptyList()
        else CurrencyFormatter.getSmartUnitModifiersForItem(activeTargetItem.name)
    }

    val typedInputSmartUnits = remember(itemNameInput, currentVendor, dictionaryItems) {
        val cleanTyped = itemNameInput.trim()
        val normTyped = CurrencyFormatter.normalizeArabicName(cleanTyped)
        val matchedDict = if (normTyped.isNotEmpty()) {
            dictionaryItems.firstOrNull {
                CurrencyFormatter.normalizeArabicName(it.name) == normTyped || it.normalizedName == normTyped
            }
        } else null
        CurrencyFormatter.getSmartUnitsForItem(
            itemName = cleanTyped,
            vendor = currentVendor,
            customUnitsCsv = matchedDict?.customUnitsCsv.orEmpty()
        )
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = if (isDark) 0.55f else 0.72f),
        focusedContainerColor = MaterialTheme.colorScheme.surface,
        unfocusedContainerColor = MaterialTheme.colorScheme.surface
    )
    val hairlineColor = MaterialTheme.colorScheme.outline.copy(alpha = if (isDark) 0.25f else 0.22f)

    ModalBottomSheet(
        onDismissRequest = {
            if (isTypingMode) {
                hideKeyboardAndExitTyping()
            } else {
                onDismiss()
            }
        },
        sheetState = sheetState,
        properties = ModalBottomSheetProperties(
            shouldDismissOnBackPress = !isTypingMode
        ),
        containerColor = MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // 1. Sleek Single-Line Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "إضافة سريعة باللمس",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold
                )

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f))
                        .testTag("close_quick_pad_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "إغلاق اللوحة",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Inline Global Undo Banner inside Quick Pad
            InlineUndoBanner(
                activeUndo = activeUndo,
                onPerformUndo = onPerformUndo,
                onDismiss = onDismissUndo
            )

            Spacer(modifier = Modifier.height(8.dp))

            // 2. Compact Vendor Selector Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                vendors.forEach { vendor ->
                    val isSelected = vendor.id == activeVendorId
                    val itemCount = shoppingItems.count { it.vendorId == vendor.id && !it.isDeleted && !it.isPurchased }
                    val selectedContainer = heroPrimaryContainerColor()
                    val selectedContent = heroPrimaryContentColor()

                    Surface(
                        modifier = Modifier
                            .heightIn(min = 38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectVendor(vendor.id)
                            }
                            .testTag("pad_vendor_tile_${vendor.id}"),
                        color = if (isSelected) selectedContainer else MaterialTheme.colorScheme.surface,
                        border = if (isSelected) heroPrimaryDarkBorder() else ambientCardBorder(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = VendorIconMapper.getIcon(vendor.iconKey, vendor.name),
                                contentDescription = vendor.name,
                                tint = if (isSelected) selectedContent else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = vendor.name,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isSelected) selectedContent else MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                            if (itemCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(
                                            if (isSelected) {
                                                selectedContent.copy(alpha = 0.22f)
                                            } else {
                                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                                            }
                                        )
                                        .padding(horizontal = 6.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = itemCount.toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) {
                                            selectedContent
                                        } else {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        },
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // When not actively typing in the bottom custom input, show the tactile grid and quick notes
            if (!isTypingMode) {
                Spacer(modifier = Modifier.height(10.dp))

                // 3. Balanced Tactile Item Grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "سلع ${currentVendor?.name ?: "البائع"}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "اضغط للإضافة أو الإزالة",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                        maxLines = 1,
                        softWrap = false
                    )
                }

                Spacer(modifier = Modifier.height(7.dp))

                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 96.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 140.dp, max = 256.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    items(vendorDictionaryItems, key = { it.id }) { dictItem ->
                        val existingInList = activeShoppingMap[dictItem.normalizedName]
                        val isAdded = existingInList != null

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 54.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onToggleTile(dictItem, activeVendorId)
                                }
                                .testTag("tactile_tile_${dictItem.id}"),
                            color = if (isAdded) {
                                MaterialTheme.colorScheme.tertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            border = if (isAdded) {
                                BorderStroke(1.5.dp, MaterialTheme.colorScheme.tertiary)
                            } else {
                                ambientCardBorder()
                            },
                            shape = RoundedCornerShape(13.dp),
                            shadowElevation = if (isAdded) 0.dp else 1.dp
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 7.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    if (isAdded) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = "مضاف",
                                            tint = MaterialTheme.colorScheme.tertiary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                    }
                                    Text(
                                        text = dictItem.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (isAdded) {
                                            MaterialTheme.colorScheme.onTertiaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                if (isAdded && existingInList != null && existingInList.note.isNotBlank()) {
                                    Text(
                                        text = existingInList.note,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.tertiary,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                } else {
                                    Text(
                                        text = if (isAdded) "في القائمة" else "+ أضف",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isAdded) {
                                            MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f)
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.68f)
                                        },
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }

                // 4. 1-Tap Ready Notes Bar for the Active Item (Smart + Custom Units)
                if (activeTargetItem != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        border = ambientCardBorder(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "مقدار «${activeTargetItem.name}»:",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        modifier = Modifier
                                            .heightIn(min = 28.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable {
                                                showAddCustomUnitForTarget = !showAddCustomUnitForTarget
                                            }
                                            .testTag("add_custom_unit_chip"),
                                        color = if (showAddCustomUnitForTarget) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                                        },
                                        border = BorderStroke(
                                            width = 0.8.dp,
                                            color = if (showAddCustomUnitForTarget) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                                            }
                                        ),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Add,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = "خاص",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }

                                    IconButton(
                                        onClick = {
                                            showAddCustomUnitForTarget = false
                                            onClearTargetItem()
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = "إخفاء شريط المقادير",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                smartQuickNotes.forEach { noteOption ->
                                    val isNoteSelected = activeTargetItem.note.trim() == noteOption ||
                                        activeTargetItem.note.trim().split(Regex("\\s+")).contains(noteOption)
                                    val isCustomUnit = targetCustomUnitsSet.contains(noteOption)
                                    Surface(
                                        modifier = Modifier
                                            .heightIn(min = 32.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .clickable {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                val composed = CurrencyFormatter.applySmartBaseUnit(
                                                    activeTargetItem.note,
                                                    noteOption
                                                )
                                                onApplyQuickNote(composed)
                                            },
                                        color = if (isNoteSelected) {
                                            heroPrimaryContainerColor()
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                        },
                                        border = if (isNoteSelected) heroPrimaryDarkBorder() else ambientCardBorder(),
                                        shape = RoundedCornerShape(9.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = noteOption,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (isNoteSelected) {
                                                    heroPrimaryContentColor()
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                },
                                                fontWeight = FontWeight.Bold
                                            )
                                            if (isCustomUnit) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Close,
                                                    contentDescription = "حذف المقدار الخاص",
                                                    tint = if (isNoteSelected) {
                                                        heroPrimaryContentColor()
                                                    } else {
                                                        MaterialTheme.colorScheme.error
                                                    },
                                                    modifier = Modifier
                                                        .size(14.dp)
                                                        .clickable {
                                                            onRemoveCustomUnit(activeTargetItem.name, noteOption)
                                                        }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Composable Size & Count Modifiers Row (single horizontal row)
                            if (smartTargetModifiers.isNotEmpty()) {
                                val defaultContainer = smartQuickNotes.firstOrNull() ?: "علبة"
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "الحجم:",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold
                                    )
                                    smartTargetModifiers.forEach { modChip ->
                                        val isModActive = CurrencyFormatter.isNoteModifierActive(
                                            activeTargetItem.note,
                                            modChip
                                        )
                                        Surface(
                                            modifier = Modifier
                                                .heightIn(min = 30.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    val composed = CurrencyFormatter.applySmartNoteModifier(
                                                        currentNote = activeTargetItem.note,
                                                        modifierChip = modChip,
                                                        defaultContainerIfEmpty = defaultContainer
                                                    )
                                                    onApplyQuickNote(composed)
                                                },
                                            color = if (isModActive) {
                                                MaterialTheme.colorScheme.primaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.surface
                                            },
                                            border = BorderStroke(
                                                width = if (isModActive) 1.2.dp else 0.8.dp,
                                                color = if (isModActive) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                                                }
                                            ),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = modChip,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isModActive) {
                                                        MaterialTheme.colorScheme.onPrimaryContainer
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurface
                                                    },
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (showAddCustomUnitForTarget) {
                                HorizontalDivider(color = hairlineColor, thickness = 0.6.dp)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val tabChoices = listOf(
                                        "COUNT" to "بالعدد / العلبة",
                                        "WEIGHT" to "بالوزن",
                                        "FIXED" to "مبلغ مقطوع"
                                    )
                                    tabChoices.forEach { (tabKey, tabLabel) ->
                                        val isTabSelected = newCustomUnitTargetTab == tabKey
                                        Surface(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { newCustomUnitTargetTab = tabKey }
                                                .testTag("custom_unit_target_tab_$tabKey"),
                                            color = if (isTabSelected) {
                                                MaterialTheme.colorScheme.primaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                            },
                                            border = BorderStroke(
                                                width = if (isTabSelected) 1.2.dp else 0.8.dp,
                                                color = if (isTabSelected) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                                }
                                            ),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = tabLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isTabSelected) {
                                                        MaterialTheme.colorScheme.onPrimaryContainer
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    },
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = newCustomUnitText,
                                        onValueChange = { newCustomUnitText = it },
                                        placeholder = { Text("قرعة كبيرة، نص باكية...", maxLines = 1) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(10.dp),
                                        colors = fieldColors,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Button(
                                        onClick = {
                                            val cleanUnit = newCustomUnitText.trim()
                                            if (cleanUnit.isNotEmpty()) {
                                                onAddCustomUnit(
                                                    activeTargetItem.name,
                                                    activeTargetItem.vendorId,
                                                    cleanUnit,
                                                    newCustomUnitTargetTab
                                                )
                                                onApplyQuickNote(cleanUnit)
                                                newCustomUnitText = ""
                                                showAddCustomUnitForTarget = false
                                            }
                                        },
                                        enabled = newCustomUnitText.trim().isNotEmpty(),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Text("حفظ", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = hairlineColor, thickness = 0.7.dp)
            Spacer(modifier = Modifier.height(8.dp))

            // 5. Balanced, Compact Custom New Item Form
            Surface(
                color = if (isTypingMode) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.background,
                border = if (isTypingMode) BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)) else null,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(if (isTypingMode) 10.dp else 0.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "غرض جديد",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                            if (autoMatchedVendorName != null) {
                                Surface(
                                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.75f),
                                    shape = RoundedCornerShape(7.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.AutoAwesome,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.tertiary,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = autoMatchedVendorName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            } else if (currentVendor != null) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                    shape = RoundedCornerShape(7.dp)
                                ) {
                                    Text(
                                        text = "إلى: ${currentVendor.name}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        if (isTypingMode) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                modifier = Modifier
                                    .heightIn(min = 30.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        hideKeyboardAndExitTyping()
                                    }
                                    .testTag("hide_keyboard_button"),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = ambientCardBorder(),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.KeyboardHide,
                                        contentDescription = "إخفاء الكيبورد",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "إخفاء",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }

                    // Single balanced row: [Name] + [Note] + [+ أضف]
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = itemNameInput,
                            onValueChange = onItemNameChanged,
                            placeholder = {
                                Text(
                                    text = "اسم الغرض...",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(11.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .weight(1.2f)
                                .onFocusChanged { isNameFieldFocused = it.isFocused }
                                .testTag("add_item_name_input"),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                        )

                        OutlinedTextField(
                            value = itemNoteInput,
                            onValueChange = onItemNoteChanged,
                            placeholder = {
                                Text(
                                    text = "المقدار...",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(11.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .weight(0.85f)
                                .onFocusChanged { isNoteFieldFocused = it.isFocused }
                                .testTag("add_item_note_input"),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    onSubmitCustomItem()
                                    hideKeyboardAndExitTyping()
                                }
                            )
                        )

                        Button(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onSubmitCustomItem()
                                hideKeyboardAndExitTyping()
                            },
                            enabled = itemNameInput.trim().isNotEmpty(),
                            contentPadding = PaddingValues(horizontal = 11.dp, vertical = 0.dp),
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("submit_add_item_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = heroPrimaryContainerColor(),
                                contentColor = heroPrimaryContentColor()
                            ),
                            shape = RoundedCornerShape(11.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = "إضافة",
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "أضف",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    // Smart 1-Tap Unit Chips while typing a new item
                    if (itemNameInput.trim().isNotEmpty() || isTypingMode) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "مقدار:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold
                            )
                            typedInputSmartUnits.forEach { unitChip ->
                                val isUnitSelected = itemNoteInput.trim() == unitChip
                                Surface(
                                    modifier = Modifier
                                        .heightIn(min = 30.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onItemNoteChanged(if (isUnitSelected) "" else unitChip)
                                        },
                                    color = if (isUnitSelected) {
                                        heroPrimaryContainerColor()
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                    },
                                    border = if (isUnitSelected) heroPrimaryDarkBorder() else ambientCardBorder(),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = unitChip,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isUnitSelected) {
                                                heroPrimaryContentColor()
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }

                        val (cleanTypedName, activeInputRule) = RecurrenceHelper.parseRecurrenceInput(itemNameInput)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "تكرار:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold
                            )
                            listOf(
                                RecurrenceHelper.RULE_DAILY,
                                RecurrenceHelper.RULE_EVERY_3_DAYS,
                                RecurrenceHelper.RULE_WEEKLY,
                                RecurrenceHelper.RULE_MONTHLY
                            ).forEach { rule ->
                                val code = RecurrenceHelper.shortCode(rule)
                                val isRuleSelected = activeInputRule == rule
                                Surface(
                                    modifier = Modifier
                                        .heightIn(min = 28.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            val nextName = if (isRuleSelected) {
                                                cleanTypedName
                                            } else {
                                                if (cleanTypedName.isEmpty()) code else "$cleanTypedName $code"
                                            }
                                            onItemNameChanged(nextName)
                                        }
                                        .testTag("quick_add_recurrence_${rule.lowercase()}"),
                                    color = if (isRuleSelected) {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                    },
                                    border = if (isRuleSelected) {
                                        BorderStroke(1.dp, MaterialTheme.colorScheme.secondary)
                                    } else {
                                        ambientCardBorder()
                                    },
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${RecurrenceHelper.labelArabic(rule)} $code",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isRuleSelected) {
                                                MaterialTheme.colorScheme.onSecondaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false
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

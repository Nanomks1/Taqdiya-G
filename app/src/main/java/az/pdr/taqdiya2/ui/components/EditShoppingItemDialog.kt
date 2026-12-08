package az.pdr.taqdiya2.ui.components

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import az.pdr.taqdiya2.util.CurrencyFormatter
import az.pdr.taqdiya2.util.RecurrenceHelper

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditShoppingItemDialog(
    item: ShoppingItemEntity,
    vendors: List<VendorEntity>,
    dictionaryItems: List<DictionaryItemEntity> = emptyList(),
    onAddCustomUnit: (String, Long, String, String?) -> Unit = { _, _, _, _ -> },
    onRemoveCustomUnit: (String, String) -> Unit = { _, _ -> },
    onDismiss: () -> Unit,
    onSave: (String, String, Long, Boolean, String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isDark = LocalIsDarkTheme.current

    var nameInput by remember { mutableStateOf(item.name) }
    var noteInput by remember { mutableStateOf(item.note) }
    var selectedVendorId by remember { mutableStateOf(item.vendorId) }
    var isPinned by remember { mutableStateOf(item.isPinned) }
    var recurrenceRule by remember { mutableStateOf(RecurrenceHelper.normalizeRule(item.recurrenceRule)) }
    var showAddCustomUnitInput by remember { mutableStateOf(false) }
    var customUnitText by remember { mutableStateOf("") }
    var customUnitTargetTab by remember { mutableStateOf("COUNT") }

    val selectedVendor = remember(vendors, selectedVendorId) {
        vendors.firstOrNull { it.id == selectedVendorId }
    }

    val dictEntry = remember(nameInput, dictionaryItems) {
        val norm = CurrencyFormatter.normalizeArabicName(nameInput)
        dictionaryItems.firstOrNull {
            CurrencyFormatter.normalizeArabicName(it.name) == norm || it.normalizedName == norm
        }
    }

    val customUnitsSet = remember(dictEntry) {
        CurrencyFormatter.parseCustomUnits(dictEntry?.customUnitsCsv.orEmpty()).toSet()
    }

    val smartUnits = remember(nameInput, selectedVendor, dictEntry) {
        CurrencyFormatter.getSmartUnitsForItem(
            itemName = nameInput,
            vendor = selectedVendor,
            customUnitsCsv = dictEntry?.customUnitsCsv.orEmpty()
        )
    }

    val smartModifiers = remember(nameInput) {
        CurrencyFormatter.getSmartUnitModifiersForItem(nameInput.ifBlank { item.name })
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = if (isDark) 0.55f else 0.72f),
        focusedContainerColor = MaterialTheme.colorScheme.surface,
        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
        focusedLabelColor = MaterialTheme.colorScheme.primary,
        unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
    )
    val hairlineColor = MaterialTheme.colorScheme.outline.copy(alpha = if (isDark) 0.25f else 0.22f)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Clean Single-Line Header with Pin Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "تعديل الغرض",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { isPinned = !isPinned }
                            .testTag("edit_item_pin_toggle"),
                        color = if (isPinned) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = if (isPinned) {
                            BorderStroke(1.2.dp, MaterialTheme.colorScheme.secondary)
                        } else {
                            ambientCardBorder()
                        },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                contentDescription = "تثبيت بالأعلى",
                                tint = if (isPinned) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (isPinned) "مثبت بالأعلى" else "تثبيت بالأعلى",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isPinned) {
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

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f))
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "إغلاق",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // 2. Side-by-Side Inputs (Item Name + Note/Quantity with clear borders & short labels)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = {
                        Text(
                            text = "الغرض",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    modifier = Modifier
                        .weight(1.1f)
                        .testTag("edit_item_name_input")
                )

                OutlinedTextField(
                    value = noteInput,
                    onValueChange = { noteInput = it },
                    label = {
                        Text(
                            text = "المقدار",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    placeholder = {
                        Text(
                            text = "اختياري...",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    trailingIcon = if (noteInput.isNotEmpty()) {
                        {
                            IconButton(
                                onClick = { noteInput = "" },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "مسح المقدار",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    } else null,
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    modifier = Modifier
                        .weight(0.9f)
                        .testTag("edit_item_note_input")
                )
            }

            // 3. Base Units Section (with "+ خاص" inline in header)
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "المقدار أو الوحدة",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold
                    )

                    Surface(
                        modifier = Modifier
                            .heightIn(min = 30.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .clickable { showAddCustomUnitInput = !showAddCustomUnitInput },
                        color = if (showAddCustomUnitInput) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(
                            width = 0.9.dp,
                            color = if (showAddCustomUnitInput) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
                            }
                        ),
                        shape = RoundedCornerShape(9.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "مقدار خاص",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    smartUnits.forEach { unitOption ->
                        val isSelected = noteInput.trim() == unitOption ||
                            noteInput.trim().split(Regex("\\s+")).contains(unitOption)
                        val isCustom = customUnitsSet.contains(unitOption)
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    noteInput = CurrencyFormatter.applySmartBaseUnit(noteInput, unitOption)
                                },
                            color = if (isSelected) {
                                heroPrimaryContainerColor()
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            border = if (isSelected) heroPrimaryDarkBorder() else ambientCardBorder(),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = unitOption,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isSelected) {
                                        heroPrimaryContentColor()
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                                if (isCustom) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "حذف المقدار الخاص",
                                        tint = if (isSelected) {
                                            heroPrimaryContentColor()
                                        } else {
                                            MaterialTheme.colorScheme.error
                                        },
                                        modifier = Modifier
                                            .size(15.dp)
                                            .clickable {
                                                onRemoveCustomUnit(nameInput.ifBlank { item.name }, unitOption)
                                            }
                                    )
                                }
                            }
                        }
                    }
                }

                if (showAddCustomUnitInput) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        border = ambientCardBorder(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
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
                                    val isTabSelected = customUnitTargetTab == tabKey
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { customUnitTargetTab = tabKey },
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
                                    value = customUnitText,
                                    onValueChange = { customUnitText = it },
                                    placeholder = {
                                        Text(
                                            text = "مثال: قرعة، باكية...",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(10.dp),
                                    colors = fieldColors,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = {
                                        val cleanUnit = customUnitText.trim()
                                        val targetName = nameInput.trim().ifEmpty { item.name }
                                        if (cleanUnit.isNotEmpty()) {
                                            onAddCustomUnit(targetName, selectedVendorId, cleanUnit, customUnitTargetTab)
                                            noteInput = cleanUnit
                                            customUnitText = ""
                                            showAddCustomUnitInput = false
                                        }
                                    },
                                    enabled = customUnitText.trim().isNotEmpty(),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("إضافة", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // 4. Size & Count Modifiers (Single clean scrollable row — no orphan chips)
            if (smartModifiers.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "الحجم والعدد",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold
                    )

                    val defaultContainer = smartUnits.firstOrNull() ?: "علبة"
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        smartModifiers.forEach { modChip ->
                            val isModActive = CurrencyFormatter.isNoteModifierActive(noteInput, modChip)
                            Surface(
                                modifier = Modifier
                                    .heightIn(min = 32.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .clickable {
                                        noteInput = CurrencyFormatter.applySmartNoteModifier(
                                            currentNote = noteInput,
                                            modifierChip = modChip,
                                            defaultContainerIfEmpty = defaultContainer
                                        )
                                    },
                                color = if (isModActive) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surface
                                },
                                border = BorderStroke(
                                    width = if (isModActive) 1.3.dp else 0.9.dp,
                                    color = if (isModActive) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                                    }
                                ),
                                shape = RoundedCornerShape(9.dp)
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = modChip,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isModActive) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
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
                }
            }

            HorizontalDivider(color = hairlineColor, thickness = 0.6.dp)

            // 5. Vendor Section (Always clearly visible above Save/Cancel!)
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(
                    text = "البائع",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    vendors.forEach { vendor ->
                        val isVendorSelected = selectedVendorId == vendor.id
                        val isLinkedInDict = dictEntry != null && CurrencyFormatter.dictItemMatchesVendor(
                            dictEntry.defaultVendorId,
                            dictEntry.secondaryVendorIdsCsv,
                            vendor.id
                        )
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedVendorId = vendor.id }
                                .testTag("edit_item_vendor_chip_${vendor.id}"),
                            color = if (isVendorSelected) {
                                heroPrimaryContainerColor()
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            border = if (isVendorSelected) heroPrimaryDarkBorder() else ambientCardBorder(),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = VendorIconMapper.getIcon(vendor.iconKey, vendor.name),
                                    contentDescription = null,
                                    tint = if (isVendorSelected) {
                                        heroPrimaryContentColor()
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = if (isLinkedInDict && !isVendorSelected) {
                                        "${vendor.name} ★"
                                    } else {
                                        vendor.name
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isVendorSelected) {
                                        heroPrimaryContentColor()
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = hairlineColor, thickness = 0.6.dp)

            // 5.5 Auto Recurrence Schedule (الأغراض المتكررة تلقائياً)
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Repeat,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "التكرار التلقائي في القوائم القادمة",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold
                    )
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RecurrenceHelper.ALL_RULES.forEach { rule ->
                        val isRuleSelected = recurrenceRule == rule
                        val code = RecurrenceHelper.shortCode(rule)
                        val label = if (code.isNotEmpty()) {
                            "${RecurrenceHelper.labelArabic(rule)} ($code)"
                        } else {
                            RecurrenceHelper.labelArabic(rule)
                        }
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 32.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .clickable { recurrenceRule = rule }
                                .testTag("edit_item_recurrence_${rule.ifBlank { "none" }.lowercase()}"),
                            color = if (isRuleSelected) {
                                heroPrimaryContainerColor()
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            border = if (isRuleSelected) heroPrimaryDarkBorder() else ambientCardBorder(),
                            shape = RoundedCornerShape(9.dp)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isRuleSelected) {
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
            }

            // 6. Primary Save & Cancel Actions
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = {
                        val clean = nameInput.trim()
                        if (clean.isNotEmpty()) {
                            onSave(clean, noteInput.trim(), selectedVendorId, isPinned, recurrenceRule)
                            onDismiss()
                        }
                    },
                    enabled = nameInput.trim().isNotEmpty(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = heroPrimaryContainerColor(),
                        contentColor = heroPrimaryContentColor()
                    ),
                    border = heroPrimaryDarkBorder(),
                    shape = RoundedCornerShape(13.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 46.dp)
                        .testTag("confirm_edit_item_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "حفظ التعديل",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                Surface(
                    modifier = Modifier
                        .heightIn(min = 46.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .clickable(onClick = onDismiss),
                    color = MaterialTheme.colorScheme.surface,
                    border = ambientCardBorder(),
                    shape = RoundedCornerShape(13.dp)
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "إلغاء",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

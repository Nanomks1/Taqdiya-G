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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import az.pdr.taqdiya2.data.local.VendorEntity
import az.pdr.taqdiya2.ui.theme.LocalReduceMotion
import az.pdr.taqdiya2.ui.theme.ambientCardBorder
import az.pdr.taqdiya2.ui.theme.tactilePressScale
import az.pdr.taqdiya2.ui.viewmodel.UndoAction

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VendorManagerContent(
    vendors: List<VendorEntity>,
    activeUndo: UndoAction?,
    onPerformUndo: (UndoAction) -> Unit,
    onDismissUndo: () -> Unit,
    onAddVendor: (String, String, String) -> Unit,
    onUpdateVendor: (VendorEntity, String, String, String) -> Unit,
    onMoveVendor: (Long, Boolean) -> Unit,
    onDeleteVendor: (VendorEntity) -> Unit,
    modifier: Modifier = Modifier,
    isEmbedded: Boolean = true,
    addRequestTick: Int = 0,
    closeFormRequestTick: Int = 0,
    onFormModeChanged: (isFormOpen: Boolean, isAddingNew: Boolean) -> Unit = { _, _ -> }
) {
    var editingVendor by remember { mutableStateOf<VendorEntity?>(null) }
    var isAddingNew by remember { mutableStateOf(false) }

    var nameInput by remember { mutableStateOf("") }
    var specialtyInput by remember { mutableStateOf("") }
    var selectedIconKey by remember { mutableStateOf("store") }

    val isFormOpen = isAddingNew || editingVendor != null

    LaunchedEffect(addRequestTick) {
        if (addRequestTick > 0) {
            editingVendor = null
            nameInput = ""
            specialtyInput = ""
            selectedIconKey = "store"
            isAddingNew = true
        }
    }

    LaunchedEffect(closeFormRequestTick) {
        if (closeFormRequestTick > 0) {
            isAddingNew = false
            editingVendor = null
        }
    }

    LaunchedEffect(isFormOpen, isAddingNew) {
        onFormModeChanged(isFormOpen, isAddingNew)
    }

    BackHandler(enabled = isFormOpen) {
        isAddingNew = false
        editingVendor = null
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

        val renderContent: @Composable (Boolean) -> Unit = { formOpen ->
            if (formOpen) {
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
                                text = if (isAddingNew) "إضافة بائع جديد" else "تعديل بيانات البائع",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )

                            OutlinedTextField(
                                value = nameInput,
                                onValueChange = {
                                    nameInput = it
                                    if (isAddingNew) {
                                        selectedIconKey = VendorIconMapper.inferIconKeyFromName(it, "store")
                                    }
                                },
                                label = { Text("اسم البائع") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("vendor_name_input")
                            )

                            OutlinedTextField(
                                value = specialtyInput,
                                onValueChange = { specialtyInput = it },
                                label = { Text("وصف السلع (اختياري)") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("vendor_specialty_input")
                            )

                            Text(
                                text = "أيقونة البائع",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold
                            )
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                VendorIconMapper.availableIcons.forEach { option ->
                                    FilterChip(
                                        selected = selectedIconKey == option.key,
                                        onClick = { selectedIconKey = option.key },
                                        label = { Text(option.label) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = option.icon,
                                                contentDescription = option.label,
                                                modifier = Modifier.size(18.dp)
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
                            onClick = {
                                isAddingNew = false
                                editingVendor = null
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Text("إلغاء", fontWeight = FontWeight.SemiBold)
                        }
                        Button(
                            onClick = {
                                val cleanName = nameInput.trim()
                                if (cleanName.isNotEmpty()) {
                                    if (isAddingNew) {
                                        onAddVendor(cleanName, specialtyInput, selectedIconKey)
                                    } else if (editingVendor != null) {
                                        onUpdateVendor(editingVendor!!, cleanName, specialtyInput, selectedIconKey)
                                    }
                                    isAddingNew = false
                                    editingVendor = null
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1.4f)
                                .heightIn(min = 48.dp)
                                .testTag("confirm_save_vendor_button")
                        ) {
                            Text("حفظ البائع", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier.then(if (isEmbedded) Modifier.fillMaxSize() else Modifier.fillMaxWidth()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (isEmbedded) {
                        Button(
                            onClick = {
                                editingVendor = null
                                nameInput = ""
                                specialtyInput = ""
                                selectedIconKey = "store"
                                isAddingNew = true
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .tactilePressScale()
                                .testTag("start_add_vendor_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = "إضافة بائع",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("إضافة بائع جديد", fontWeight = FontWeight.Bold)
                        }
                    }

                    LazyColumn(
                        modifier = if (isEmbedded) {
                            Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        } else {
                            Modifier
                                .fillMaxWidth()
                                .heightIn(max = 390.dp)
                        },
                        contentPadding = PaddingValues(bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        itemsIndexed(vendors, key = { _, v -> v.id }) { index, vendor ->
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
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(11.dp))
                                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = VendorIconMapper.getIcon(vendor.iconKey, vendor.name),
                                                contentDescription = vendor.name,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = vendor.name,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                fontWeight = FontWeight.Bold
                                            )
                                            if (vendor.specialty.isNotBlank()) {
                                                Text(
                                                    text = vendor.specialty,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        IconButton(
                                            onClick = { onMoveVendor(vendor.id, true) },
                                            enabled = index > 0,
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.ArrowUpward,
                                                contentDescription = "تحريك للأعلى",
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { onMoveVendor(vendor.id, false) },
                                            enabled = index < vendors.lastIndex,
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.ArrowDownward,
                                                contentDescription = "تحريك للأسفل",
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                editingVendor = vendor
                                                nameInput = vendor.name
                                                specialtyInput = vendor.specialty
                                                selectedIconKey = VendorIconMapper.inferIconKeyFromName(vendor.name, vendor.iconKey)
                                                isAddingNew = false
                                            },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Edit,
                                                contentDescription = "تعديل البائع",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { onDeleteVendor(vendor) },
                                            enabled = vendors.size > 1,
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.DeleteOutline,
                                                contentDescription = "حذف البائع",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(20.dp)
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

        if (reduceMotion) {
            renderContent(isFormOpen)
        } else {
            AnimatedContent(
                targetState = isFormOpen,
                transitionSpec = {
                    val forward = targetState && !initialState
                    if (forward) {
                        (slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { -it / 4 } + fadeIn(tween(180))) togetherWith
                            (slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { it / 5 } + fadeOut(tween(140)))
                    } else {
                        (slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { it / 4 } + fadeIn(tween(180))) togetherWith
                            (slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { -it / 5 } + fadeOut(tween(140)))
                    }
                },
                label = "vendor_manager_submode"
            ) { formOpen ->
                renderContent(formOpen)
            }
        }
    }
}

@Composable
fun VendorManagerDialog(
    vendors: List<VendorEntity>,
    activeUndo: UndoAction?,
    onPerformUndo: (UndoAction) -> Unit,
    onDismissUndo: () -> Unit,
    onAddVendor: (String, String, String) -> Unit,
    onUpdateVendor: (VendorEntity, String, String, String) -> Unit,
    onMoveVendor: (Long, Boolean) -> Unit,
    onDeleteVendor: (VendorEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var addTick by remember { mutableStateOf(0) }
    var isFormOpen by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth(0.95f)
            .padding(vertical = 16.dp),
        containerColor = MaterialTheme.colorScheme.background,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "إدارة قائمة البائعين",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                if (!isFormOpen) {
                    TextButton(
                        onClick = { addTick++ },
                        modifier = Modifier.testTag("start_add_vendor_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = "إضافة بائع"
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("بائع جديد", maxLines = 1, softWrap = false)
                    }
                }
            }
        },
        text = {
            VendorManagerContent(
                vendors = vendors,
                activeUndo = activeUndo,
                onPerformUndo = onPerformUndo,
                onDismissUndo = onDismissUndo,
                onAddVendor = onAddVendor,
                onUpdateVendor = onUpdateVendor,
                onMoveVendor = onMoveVendor,
                onDeleteVendor = onDeleteVendor,
                isEmbedded = false,
                addRequestTick = addTick,
                onFormModeChanged = { open, _ -> isFormOpen = open }
            )
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إغلاق")
            }
        }
    )
}

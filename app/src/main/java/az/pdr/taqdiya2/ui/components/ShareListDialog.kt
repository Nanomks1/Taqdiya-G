package az.pdr.taqdiya2.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import az.pdr.taqdiya2.data.local.AppSettingsEntity
import az.pdr.taqdiya2.data.local.DictionaryItemEntity
import az.pdr.taqdiya2.data.local.PriceHistoryEntity
import az.pdr.taqdiya2.data.local.ShoppingItemEntity
import az.pdr.taqdiya2.data.local.VendorEntity
import az.pdr.taqdiya2.ui.theme.LocalReduceMotion
import az.pdr.taqdiya2.ui.theme.ambientCardBorder
import az.pdr.taqdiya2.ui.theme.tactilePressScale
import az.pdr.taqdiya2.util.CurrencyFormatter
import az.pdr.taqdiya2.util.ParsedWhatsAppCandidate
import az.pdr.taqdiya2.util.PendingCostEstimator
import az.pdr.taqdiya2.util.WhatsAppListParser

enum class ShareDialogTab {
    EXPORT,
    IMPORT
}

@Composable
fun ShareListContent(
    vendors: List<VendorEntity>,
    shoppingItems: List<ShoppingItemEntity>,
    dictionaryItems: List<DictionaryItemEntity> = emptyList(),
    priceHistory: List<PriceHistoryEntity> = emptyList(),
    appSettings: AppSettingsEntity = AppSettingsEntity(),
    initialTab: ShareDialogTab = ShareDialogTab.EXPORT,
    onDoneOrClose: () -> Unit,
    onMessageCopied: (String) -> Unit,
    onImportCandidates: (List<ParsedWhatsAppCandidate>) -> Unit = {},
    modifier: Modifier = Modifier,
    isEmbedded: Boolean = true,
    onTabChanged: (ShareDialogTab) -> Unit = {}
) {
    val context = LocalContext.current
    val reduceMotion = LocalReduceMotion.current
    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }
    var selectedVendorId by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(activeTab) {
        onTabChanged(activeTab)
    }

    val activeMissingItems = remember(shoppingItems) {
        shoppingItems.filter { !it.isDeleted && !it.isPurchased }
    }

    val visibleItemsForVendor = remember(activeMissingItems, selectedVendorId) {
        if (selectedVendorId == null) activeMissingItems
        else activeMissingItems.filter { it.vendorId == selectedVendorId }
    }

    var checkedItemIds by remember(activeMissingItems) {
        mutableStateOf(activeMissingItems.map { it.id }.toSet())
    }

    val estimatedItemAmounts = remember(
        activeMissingItems,
        priceHistory,
        dictionaryItems,
        appSettings
    ) {
        if (!appSettings.shareIncludeEstimatedPrices) {
            emptyMap()
        } else {
            val roundEstimate = PendingCostEstimator.estimatePendingRound(
                pendingItems = activeMissingItems,
                priceHistory = priceHistory,
                dictionaryItems = dictionaryItems,
                settings = appSettings
            )
            roundEstimate.itemEstimates.mapNotNull { (id, est) ->
                val value = est.estimatedDirhams
                if (value != null && value > 0.0) id to value else null
            }.toMap()
        }
    }

    val autoFormattedText = remember(
        vendors,
        shoppingItems,
        selectedVendorId,
        checkedItemIds,
        appSettings.shareBulletStyle,
        appSettings.shareIncludeEstimatedPrices,
        estimatedItemAmounts
    ) {
        CurrencyFormatter.buildShareText(
            vendors = vendors,
            items = shoppingItems,
            selectedVendorId = selectedVendorId,
            selectedItemIds = checkedItemIds,
            bulletStyle = appSettings.shareBulletStyle,
            estimatedItemAmounts = estimatedItemAmounts,
            includeEstimatedPrices = appSettings.shareIncludeEstimatedPrices
        )
    }

    var editableText by remember { mutableStateOf(autoFormattedText) }
    var isTextManuallyEdited by remember { mutableStateOf(false) }

    LaunchedEffect(autoFormattedText) {
        if (!isTextManuallyEdited) {
            editableText = autoFormattedText
        }
    }

    val vendorsWithItems = remember(vendors, activeMissingItems) {
        val activeVendorIds = activeMissingItems.map { it.vendorId }.toSet()
        vendors.filter { activeVendorIds.contains(it.id) }
    }

    val vendorMap = remember(vendors) {
        vendors.associateBy { it.id }
    }

    var importRawText by remember { mutableStateOf("") }
    val parsedCandidates = remember(importRawText, vendors, dictionaryItems, activeMissingItems) {
        WhatsAppListParser.parse(
            rawText = importRawText,
            vendors = vendors,
            dictionaryItems = dictionaryItems,
            existingActiveItems = activeMissingItems
        )
    }
    val importSelectionMap = remember { mutableStateMapOf<String, Boolean>() }
    val importVendorOverrideMap = remember { mutableStateMapOf<String, Long>() }

    LaunchedEffect(parsedCandidates) {
        val validKeys = parsedCandidates.map { it.key }.toSet()
        importSelectionMap.keys.retainAll(validKeys)
        importVendorOverrideMap.keys.retainAll(validKeys)
        parsedCandidates.forEach { candidate ->
            if (!importSelectionMap.containsKey(candidate.key)) {
                importSelectionMap[candidate.key] = !candidate.alreadyInRound || candidate.note.isNotBlank()
            }
            if (!importVendorOverrideMap.containsKey(candidate.key)) {
                importVendorOverrideMap[candidate.key] = candidate.suggestedVendorId
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Calm Segmented Tabs: إرسال قائمة | استيراد نص
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val isExport = activeTab == ShareDialogTab.EXPORT
                val exportBg by animateColorAsState(
                    targetValue = if (isExport) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0f),
                    animationSpec = tween(if (reduceMotion) 0 else 180),
                    label = "share_export_bg"
                )
                val importBg by animateColorAsState(
                    targetValue = if (!isExport) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0f),
                    animationSpec = tween(if (reduceMotion) 0 else 180),
                    label = "share_import_bg"
                )

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .clickable { activeTab = ShareDialogTab.EXPORT }
                        .testTag("share_tab_export"),
                    color = exportBg,
                    shape = RoundedCornerShape(11.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "إرسال قائمة",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (isExport) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp),
                            maxLines = 1
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .clickable { activeTab = ShareDialogTab.IMPORT }
                        .testTag("share_tab_import"),
                    color = importBg,
                    shape = RoundedCornerShape(11.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "استيراد نص",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (!isExport) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp),
                            maxLines = 1
                        )
                    }
                }
            }
        }

        val renderTabBody: @Composable (ShareDialogTab) -> Unit = { tab ->
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (tab == ShareDialogTab.EXPORT) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedVendorId == null,
                            onClick = {
                                selectedVendorId = null
                                isTextManuallyEdited = false
                            },
                            label = { Text("القائمة كاملة") }
                        )
                        vendorsWithItems.forEach { vendor ->
                            FilterChip(
                                selected = selectedVendorId == vendor.id,
                                onClick = {
                                    selectedVendorId = vendor.id
                                    isTextManuallyEdited = false
                                },
                                label = { Text(vendor.name) }
                            )
                        }
                    }

                    if (visibleItemsForVendor.isNotEmpty()) {
                        val allVisibleSelected = visibleItemsForVendor.all { checkedItemIds.contains(it.id) }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "الأغراض المحددة (${visibleItemsForVendor.count { checkedItemIds.contains(it.id) }} من ${visibleItemsForVendor.size}):",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (allVisibleSelected) "إلغاء تحديد الكل" else "تحديد الكل",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        val visibleIds = visibleItemsForVendor.map { it.id }.toSet()
                                        checkedItemIds = if (allVisibleSelected) {
                                            checkedItemIds - visibleIds
                                        } else {
                                            checkedItemIds + visibleIds
                                        }
                                        isTextManuallyEdited = false
                                    }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                    .testTag("share_toggle_all_items_button")
                            )
                        }

                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            border = ambientCardBorder(),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 76.dp, max = if (isEmbedded) 220.dp else 165.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState())
                                    .padding(vertical = 4.dp)
                            ) {
                                visibleItemsForVendor.forEach { item ->
                                    val isChecked = checkedItemIds.contains(item.id)
                                    val vName = vendorMap[item.vendorId]?.name
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                checkedItemIds = if (isChecked) {
                                                    checkedItemIds - item.id
                                                } else {
                                                    checkedItemIds + item.id
                                                }
                                                isTextManuallyEdited = false
                                            }
                                            .padding(horizontal = 8.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = isChecked,
                                            onCheckedChange = { checked ->
                                                checkedItemIds = if (checked) {
                                                    checkedItemIds + item.id
                                                } else {
                                                    checkedItemIds - item.id
                                                }
                                                isTextManuallyEdited = false
                                            }
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (item.note.isNotBlank()) "${item.name} (${item.note})" else item.name,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (selectedVendorId == null && vName != null) {
                                                Text(
                                                    text = vName,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "نص الرسالة (قابل للتعديل):",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        if (isTextManuallyEdited) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        isTextManuallyEdited = false
                                        editableText = autoFormattedText
                                    }
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "إعادة توليد النص",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = editableText,
                        onValueChange = {
                            editableText = it
                            isTextManuallyEdited = true
                        },
                        shape = RoundedCornerShape(14.dp),
                        minLines = 4,
                        maxLines = 7,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("editable_share_message_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val clip = ClipData.newPlainText("قائمة التقدية", editableText)
                                clipboard.setPrimaryClip(clip)
                                onMessageCopied("تم نسخ قائمة التقدية للحافظة")
                                onDoneOrClose()
                            },
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .tactilePressScale()
                                .testTag("copy_share_text_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ContentCopy,
                                contentDescription = "نسخ النص",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "نسخ النص",
                                maxLines = 1,
                                softWrap = false
                            )
                        }

                        Button(
                            onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, editableText)
                                }
                                val shareIntent = Intent.createChooser(sendIntent, "مشاركة قائمة التقدية عبر")
                                context.startActivity(shareIntent)
                                onDoneOrClose()
                            },
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .tactilePressScale()
                                .testTag("send_whatsapp_share_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = "إرسال عبر واتساب",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "مشاركة / واتساب",
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val clipText = clipboard.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                                if (clipText.isNotBlank()) {
                                    importRawText = clipText
                                } else {
                                    onMessageCopied("الحافظة فارغة حالياً")
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("paste_clipboard_whatsapp_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ContentPaste,
                                contentDescription = "لصق من الحافظة",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("لصق من الحافظة", maxLines = 1, softWrap = false)
                        }

                        if (importRawText.isNotBlank()) {
                            OutlinedButton(
                                onClick = { importRawText = "" },
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Clear,
                                    contentDescription = "مسح النص",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("مسح", maxLines = 1)
                            }
                        }
                    }

                    OutlinedTextField(
                        value = importRawText,
                        onValueChange = { importRawText = it },
                        placeholder = {
                            Text("الصق قائمة النواقص هنا...")
                        },
                        shape = RoundedCornerShape(14.dp),
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("whatsapp_import_text_input")
                    )

                    if (parsedCandidates.isNotEmpty()) {
                        val selectedCount = parsedCandidates.count { importSelectionMap[it.key] == true }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "الأغراض المستخرجة (${selectedCount} من ${parsedCandidates.size}):",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            val allChecked = selectedCount == parsedCandidates.size
                            Text(
                                text = if (allChecked) "إلغاء الكل" else "تحديد الكل",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        val nextVal = !allChecked
                                        parsedCandidates.forEach { importSelectionMap[it.key] = nextVal }
                                    }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }

                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            border = ambientCardBorder(),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 72.dp, max = if (isEmbedded) 260.dp else 210.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState())
                                    .padding(vertical = 4.dp)
                            ) {
                                parsedCandidates.forEach { candidate ->
                                    val isSelected = importSelectionMap[candidate.key] == true
                                    val currentVendorId = importVendorOverrideMap[candidate.key]
                                        ?: candidate.suggestedVendorId
                                    val vendorName = vendorMap[currentVendorId]?.name ?: "البائع"
                                    var vendorMenuOpen by remember(candidate.key) { mutableStateOf(false) }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { importSelectionMap[candidate.key] = !isSelected }
                                            .padding(horizontal = 6.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = isSelected,
                                            onCheckedChange = { checked ->
                                                importSelectionMap[candidate.key] = checked
                                            }
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Text(
                                                    text = if (candidate.note.isNotBlank()) {
                                                        "${candidate.name} (${candidate.note})"
                                                    } else {
                                                        candidate.name
                                                    },
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                if (candidate.alreadyInRound) {
                                                    Surface(
                                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                                        shape = RoundedCornerShape(6.dp)
                                                    ) {
                                                        Text(
                                                            text = "موجود",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            Box {
                                                Surface(
                                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                                    shape = RoundedCornerShape(8.dp),
                                                    modifier = Modifier
                                                        .padding(top = 2.dp)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .clickable { vendorMenuOpen = true }
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = vendorName,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.primary,
                                                            fontWeight = FontWeight.SemiBold,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Icon(
                                                            imageVector = Icons.Outlined.ArrowDropDown,
                                                            contentDescription = "تغيير البائع",
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                                DropdownMenu(
                                                    expanded = vendorMenuOpen,
                                                    onDismissRequest = { vendorMenuOpen = false }
                                                ) {
                                                    vendors.forEach { v ->
                                                        DropdownMenuItem(
                                                            text = { Text(v.name) },
                                                            onClick = {
                                                                importVendorOverrideMap[candidate.key] = v.id
                                                                vendorMenuOpen = false
                                                            }
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = {
                                val chosen = parsedCandidates.mapNotNull { candidate ->
                                    if (importSelectionMap[candidate.key] == true) {
                                        candidate.copy(
                                            suggestedVendorId = importVendorOverrideMap[candidate.key]
                                                ?: candidate.suggestedVendorId
                                        )
                                    } else {
                                        null
                                    }
                                }
                                if (chosen.isNotEmpty()) {
                                    onImportCandidates(chosen)
                                    onDoneOrClose()
                                }
                            },
                            enabled = selectedCount > 0,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .tactilePressScale()
                                .testTag("confirm_whatsapp_import_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Download,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "إضافة المحدد ($selectedCount)",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else if (importRawText.isNotBlank()) {
                        Text(
                            text = "لم يتم التعرف على أغراض واضحة في النص المدخل.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }

        if (reduceMotion) {
            renderTabBody(activeTab)
        } else {
            AnimatedContent(
                targetState = activeTab,
                transitionSpec = {
                    fadeIn(tween(180, easing = FastOutSlowInEasing)) togetherWith
                        fadeOut(tween(130, easing = FastOutSlowInEasing))
                },
                label = "share_tab_transition"
            ) { tab ->
                renderTabBody(tab)
            }
        }
    }
}

@Composable
fun ShareListDialog(
    vendors: List<VendorEntity>,
    shoppingItems: List<ShoppingItemEntity>,
    dictionaryItems: List<DictionaryItemEntity> = emptyList(),
    priceHistory: List<PriceHistoryEntity> = emptyList(),
    appSettings: AppSettingsEntity = AppSettingsEntity(),
    initialTab: ShareDialogTab = ShareDialogTab.EXPORT,
    onDismiss: () -> Unit,
    onMessageCopied: (String) -> Unit,
    onImportCandidates: (List<ParsedWhatsAppCandidate>) -> Unit = {}
) {
    var currentTab by remember(initialTab) { mutableStateOf(initialTab) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (currentTab == ShareDialogTab.EXPORT) {
                    "مشاركة قائمة النواقص نصياً"
                } else {
                    "استيراد قائمة من نص أو واتساب"
                },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            ShareListContent(
                vendors = vendors,
                shoppingItems = shoppingItems,
                dictionaryItems = dictionaryItems,
                priceHistory = priceHistory,
                appSettings = appSettings,
                initialTab = initialTab,
                onDoneOrClose = onDismiss,
                onMessageCopied = onMessageCopied,
                onImportCandidates = onImportCandidates,
                isEmbedded = false,
                onTabChanged = { currentTab = it }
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

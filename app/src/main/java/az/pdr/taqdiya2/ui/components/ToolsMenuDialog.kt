package az.pdr.taqdiya2.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.QueryStats
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import az.pdr.taqdiya2.data.local.DictionaryItemEntity
import az.pdr.taqdiya2.data.local.PassingExpenseEntity
import az.pdr.taqdiya2.data.local.ShoppingItemEntity
import az.pdr.taqdiya2.data.local.VendorEntity
import az.pdr.taqdiya2.ui.components.settings.SettingsGroupCard
import az.pdr.taqdiya2.ui.theme.LocalReduceMotion
import az.pdr.taqdiya2.ui.theme.ambientCardBorder
import az.pdr.taqdiya2.ui.theme.tactilePressScale
import az.pdr.taqdiya2.ui.viewmodel.HomePrepUiState
import az.pdr.taqdiya2.ui.viewmodel.UndoAction
import az.pdr.taqdiya2.util.ParsedWhatsAppCandidate

private enum class ToolsHubRoute(val depth: Int) {
    HUB(0),
    VENDORS(1),
    DICTIONARY(1),
    PRICE_TRACKER(1),
    TRASH_BIN(1),
    SHARE(1)
}

@Composable
fun ToolsMenuDialog(
    visible: Boolean,
    uiState: HomePrepUiState,
    onDismiss: () -> Unit,
    onOpenPassingExpense: () -> Unit,
    onPerformUndo: (UndoAction) -> Unit,
    onDismissUndo: () -> Unit,
    onAddVendor: (String, String, String) -> Unit,
    onUpdateVendor: (VendorEntity, String, String, String) -> Unit,
    onMoveVendor: (Long, Boolean) -> Unit,
    onDeleteVendor: (VendorEntity) -> Unit,
    onAddDictionaryEntry: (String, Long, String, List<Long>) -> Unit,
    onRenameDictionaryEntry: (Long, String, Long, String, List<Long>) -> Unit,
    onMergeDictionaryEntries: (DictionaryItemEntity, DictionaryItemEntity) -> Unit,
    onDeleteDictionaryEntry: (DictionaryItemEntity) -> Unit,
    onSelectItemForHistory: (DictionaryItemEntity) -> Unit,
    onRestoreShoppingItem: (ShoppingItemEntity) -> Unit,
    onRestorePassingExpense: (PassingExpenseEntity) -> Unit,
    onRestoreVendor: (VendorEntity) -> Unit,
    onPermanentDeleteShoppingItem: (ShoppingItemEntity) -> Unit,
    onPermanentDeletePassingExpense: (PassingExpenseEntity) -> Unit,
    onPermanentDeleteVendor: (VendorEntity) -> Unit,
    onEmptyAllTrash: () -> Unit,
    onMessageCopied: (String) -> Unit,
    onImportCandidates: (List<ParsedWhatsAppCandidate>) -> Unit
) {
    val reduceMotion = LocalReduceMotion.current
    var currentRoute by rememberSaveable(visible) { mutableStateOf(ToolsHubRoute.HUB) }

    var vendorFormOpen by remember { mutableStateOf(false) }
    var vendorCloseFormTick by remember { mutableIntStateOf(0) }
    var dictMode by remember { mutableStateOf(DictDialogMode.LIST) }
    var dictResetToListTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(visible) {
        if (visible) {
            currentRoute = ToolsHubRoute.HUB
            vendorFormOpen = false
            dictMode = DictDialogMode.LIST
        }
    }

    fun navigateBack() {
        when (currentRoute) {
            ToolsHubRoute.HUB -> onDismiss()
            ToolsHubRoute.VENDORS -> {
                if (vendorFormOpen) {
                    vendorCloseFormTick++
                } else {
                    currentRoute = ToolsHubRoute.HUB
                }
            }
            ToolsHubRoute.DICTIONARY -> {
                if (dictMode != DictDialogMode.LIST) {
                    dictResetToListTick++
                } else {
                    currentRoute = ToolsHubRoute.HUB
                }
            }
            ToolsHubRoute.PRICE_TRACKER,
            ToolsHubRoute.TRASH_BIN,
            ToolsHubRoute.SHARE -> currentRoute = ToolsHubRoute.HUB
        }
    }

    BackHandler(enabled = visible) {
        navigateBack()
    }

    val renderOverlay: @Composable () -> Unit = {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            color = MaterialTheme.colorScheme.background
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding(),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 620.dp)
                ) {
                    val headerTitle = when (currentRoute) {
                        ToolsHubRoute.HUB -> "أدوات الكناش"
                        ToolsHubRoute.VENDORS -> "إدارة البائعين"
                        ToolsHubRoute.DICTIONARY -> "قاموس الأغراض الذكي"
                        ToolsHubRoute.PRICE_TRACKER -> "كناش الأثمنة ومؤشر الغلاء"
                        ToolsHubRoute.TRASH_BIN -> "سلة المحذوفات (${uiState.totalTrashCount})"
                        ToolsHubRoute.SHARE -> "مشاركة واستيراد القائمة"
                    }
                    val headerSubtitle = when (currentRoute) {
                        ToolsHubRoute.HUB -> null
                        ToolsHubRoute.TRASH_BIN -> "الحفظ لمدة ${uiState.appSettings.trashRetentionDays} يوماً"
                        else -> "أدوات الكناش"
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (currentRoute != ToolsHubRoute.HUB) {
                                IconButton(
                                    onClick = { navigateBack() },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("tools_back_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                        contentDescription = "رجوع",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            } else {
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = headerTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (headerSubtitle != null) {
                                    Text(
                                        text = headerSubtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("close_tools_sheet_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "إغلاق الأدوات",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f),
                        thickness = 0.6.dp
                    )

                    val renderRouteBody: @Composable (ToolsHubRoute) -> Unit = { route ->
                        when (route) {
                            ToolsHubRoute.HUB -> {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(rememberScrollState())
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    // Bento Quick Actions Row (عمليات الجولة)
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            text = "عمليات الجولة",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 4.dp)
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            ToolsBentoActionCard(
                                                title = "مصروف عابر",
                                                subtitle = "تسجيل سريع خارج القائمة",
                                                icon = Icons.Outlined.ReceiptLong,
                                                iconTint = MaterialTheme.colorScheme.secondary,
                                                iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                testTag = "menu_open_passing_expense_card",
                                                onClick = onOpenPassingExpense,
                                                modifier = Modifier.weight(1f)
                                            )
                                            ToolsBentoActionCard(
                                                title = "مشاركة واستيراد",
                                                subtitle = "واتساب أو نص جاهز",
                                                icon = Icons.Outlined.Share,
                                                iconTint = MaterialTheme.colorScheme.primary,
                                                iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                                testTag = "menu_open_share_card",
                                                onClick = { currentRoute = ToolsHubRoute.SHARE },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }

                                    // Grouped Data Tools Card (بيانات الكناش)
                                    SettingsGroupCard(title = "بيانات الكناش") {
                                        ToolHubRow(
                                            title = "إدارة البائعين",
                                            subtitle = "الترتيب والأيقونات وتخصيص المتاجر",
                                            icon = Icons.Outlined.Storefront,
                                            iconTint = MaterialTheme.colorScheme.primary,
                                            iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            countBadge = uiState.vendors.size,
                                            testTag = "menu_open_vendors_card",
                                            onClick = { currentRoute = ToolsHubRoute.VENDORS }
                                        )
                                        ToolsSoftDivider()
                                        ToolHubRow(
                                            title = "قاموس الأغراض",
                                            subtitle = "الأغراض المحفوظة ودمج المكرر",
                                            icon = Icons.Outlined.MenuBook,
                                            iconTint = MaterialTheme.colorScheme.secondary,
                                            iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                            countBadge = uiState.dictionaryItems.size,
                                            testTag = "menu_open_dictionary_card",
                                            onClick = { currentRoute = ToolsHubRoute.DICTIONARY }
                                        )
                                        ToolsSoftDivider()
                                        ToolHubRow(
                                            title = "كناش الأثمنة",
                                            subtitle = "تاريخ الأسعار ومقارنة الغلاء والرخاء",
                                            icon = Icons.Outlined.QueryStats,
                                            iconTint = MaterialTheme.colorScheme.tertiary,
                                            iconContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                            countBadge = uiState.priceHistory.size,
                                            testTag = "menu_open_price_tracker_card",
                                            onClick = { currentRoute = ToolsHubRoute.PRICE_TRACKER }
                                        )
                                        ToolsSoftDivider()
                                        val hasTrash = uiState.totalTrashCount > 0
                                        ToolHubRow(
                                            title = "سلة المحذوفات",
                                            subtitle = if (hasTrash) "استرجاع الأغراض والمصاريف المحذوفة" else "السلة فارغة حالياً",
                                            icon = Icons.Outlined.DeleteSweep,
                                            iconTint = if (hasTrash) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                            iconContainerColor = if (hasTrash) {
                                                MaterialTheme.colorScheme.errorContainer
                                            } else {
                                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                                            },
                                            countBadge = uiState.totalTrashCount,
                                            highlightErrorBadge = hasTrash,
                                            testTag = "menu_open_trash_bin_card",
                                            onClick = { currentRoute = ToolsHubRoute.TRASH_BIN }
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))
                                }
                            }

                            ToolsHubRoute.VENDORS -> {
                                VendorManagerContent(
                                    vendors = uiState.vendors,
                                    activeUndo = uiState.activeUndo,
                                    onPerformUndo = onPerformUndo,
                                    onDismissUndo = onDismissUndo,
                                    onAddVendor = onAddVendor,
                                    onUpdateVendor = onUpdateVendor,
                                    onMoveVendor = onMoveVendor,
                                    onDeleteVendor = onDeleteVendor,
                                    isEmbedded = true,
                                    closeFormRequestTick = vendorCloseFormTick,
                                    onFormModeChanged = { isOpen, _ -> vendorFormOpen = isOpen },
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 16.dp, vertical = 14.dp)
                                )
                            }

                            ToolsHubRoute.DICTIONARY -> {
                                DictionaryContent(
                                    dictionaryItems = uiState.dictionaryItems,
                                    vendors = uiState.vendors,
                                    activeUndo = uiState.activeUndo,
                                    onPerformUndo = onPerformUndo,
                                    onDismissUndo = onDismissUndo,
                                    onAddEntry = onAddDictionaryEntry,
                                    onRenameEntry = onRenameDictionaryEntry,
                                    onMergeEntries = onMergeDictionaryEntries,
                                    onDeleteEntry = onDeleteDictionaryEntry,
                                    isEmbedded = true,
                                    resetToListTick = dictResetToListTick,
                                    onModeChanged = { dictMode = it },
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 16.dp, vertical = 14.dp)
                                )
                            }

                            ToolsHubRoute.PRICE_TRACKER -> {
                                AllItemsPriceTrackerContent(
                                    dictionaryItems = uiState.dictionaryItems,
                                    priceHistory = uiState.priceHistory,
                                    thresholdPercent = uiState.appSettings.priceTrendThresholdPercent,
                                    useLastAsBaseline = uiState.appSettings.priceTrendUseLastAsBaseline,
                                    onSelectItemForHistory = onSelectItemForHistory,
                                    isEmbedded = true,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 16.dp, vertical = 14.dp)
                                )
                            }

                            ToolsHubRoute.TRASH_BIN -> {
                                TrashBinContent(
                                    deletedItems = uiState.deletedShoppingItems,
                                    deletedExpenses = uiState.deletedPassingExpenses,
                                    deletedVendors = uiState.deletedVendors,
                                    vendors = uiState.vendors,
                                    retentionDays = uiState.appSettings.trashRetentionDays,
                                    onRestoreShoppingItem = onRestoreShoppingItem,
                                    onRestorePassingExpense = onRestorePassingExpense,
                                    onRestoreVendor = onRestoreVendor,
                                    onPermanentDeleteShoppingItem = onPermanentDeleteShoppingItem,
                                    onPermanentDeletePassingExpense = onPermanentDeletePassingExpense,
                                    onPermanentDeleteVendor = onPermanentDeleteVendor,
                                    onEmptyAllTrash = onEmptyAllTrash,
                                    isEmbedded = true,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 16.dp, vertical = 14.dp)
                                )
                            }

                            ToolsHubRoute.SHARE -> {
                                ShareListContent(
                                    vendors = uiState.vendors,
                                    shoppingItems = uiState.shoppingItems,
                                    dictionaryItems = uiState.dictionaryItems,
                                    priceHistory = uiState.priceHistory,
                                    appSettings = uiState.appSettings,
                                    initialTab = ShareDialogTab.EXPORT,
                                    onDoneOrClose = { currentRoute = ToolsHubRoute.HUB },
                                    onMessageCopied = onMessageCopied,
                                    onImportCandidates = onImportCandidates,
                                    isEmbedded = true,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 16.dp, vertical = 14.dp)
                                )
                            }
                        }
                    }

                    if (reduceMotion) {
                        renderRouteBody(currentRoute)
                    } else {
                        AnimatedContent(
                            targetState = currentRoute,
                            transitionSpec = {
                                val forward = targetState.depth >= initialState.depth
                                if (forward) {
                                    (slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { -it / 4 } + fadeIn(tween(200))) togetherWith
                                        (slideOutHorizontally(tween(210, easing = FastOutSlowInEasing)) { it / 5 } + fadeOut(tween(150)))
                                } else {
                                    (slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { it / 4 } + fadeIn(tween(200))) togetherWith
                                        (slideOutHorizontally(tween(210, easing = FastOutSlowInEasing)) { -it / 5 } + fadeOut(tween(150)))
                                }
                            },
                            label = "tools_hub_route_transition",
                            modifier = Modifier.weight(1f)
                        ) { route ->
                            renderRouteBody(route)
                        }
                    }
                }
            }
        }
    }

    if (reduceMotion) {
        if (visible) {
            renderOverlay()
        }
    } else {
        AnimatedVisibility(
            visible = visible,
            enter = slideInVertically(tween(240, easing = FastOutSlowInEasing)) { it / 12 } + fadeIn(tween(200)),
            exit = slideOutVertically(tween(190, easing = FastOutSlowInEasing)) { it / 12 } + fadeOut(tween(160))
        ) {
            renderOverlay()
        }
    }
}

@Composable
private fun ToolsBentoActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    iconContainerColor: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cardShape = RoundedCornerShape(18.dp)
    Surface(
        modifier = modifier
            .heightIn(min = 104.dp)
            .clip(cardShape)
            .clickable(onClick = onClick)
            .tactilePressScale()
            .testTag(testTag),
        color = MaterialTheme.colorScheme.surface,
        border = ambientCardBorder(),
        shape = cardShape
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconContainerColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(21.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ToolHubRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    iconContainerColor: Color,
    countBadge: Int?,
    highlightErrorBadge: Boolean = false,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .tactilePressScale()
            .padding(vertical = 4.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconContainerColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(21.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (countBadge != null) {
                Surface(
                    color = if (highlightErrorBadge) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                    },
                    border = if (highlightErrorBadge) {
                        BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f))
                    } else {
                        null
                    },
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = countBadge.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (highlightErrorBadge) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }

            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = "فتح $title",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun ToolsSoftDivider() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.20f),
        thickness = 0.6.dp
    )
}

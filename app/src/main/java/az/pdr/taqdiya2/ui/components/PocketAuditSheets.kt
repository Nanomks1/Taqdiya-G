package az.pdr.taqdiya2.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import az.pdr.taqdiya2.data.local.AppSettingsEntity
import az.pdr.taqdiya2.data.local.ShoppingItemEntity
import az.pdr.taqdiya2.data.local.ShoppingRoundEntity
import az.pdr.taqdiya2.ui.theme.LocalIsDarkTheme
import az.pdr.taqdiya2.ui.theme.ambientCardBorder
import az.pdr.taqdiya2.ui.theme.ambientCardShadow
import az.pdr.taqdiya2.ui.theme.heroPrimaryContainerColor
import az.pdr.taqdiya2.ui.theme.heroPrimaryContentColor
import az.pdr.taqdiya2.ui.theme.heroPrimaryDarkBorder
import az.pdr.taqdiya2.ui.viewmodel.HomePrepUiState
import az.pdr.taqdiya2.util.CurrencyFormatter
import kotlin.math.abs

@Composable
fun AuditCompactActionPill(
    text: String,
    icon: ImageVector,
    isTinted: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val shape = RoundedCornerShape(10.dp)
    Surface(
        modifier = modifier
            .heightIn(min = 36.dp)
            .clip(shape)
            .clickable(onClick = onClick),
        color = if (isTinted) {
            accentColor.copy(alpha = if (isDark) 0.16f else 0.09f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.35f else 0.32f)
        },
        border = BorderStroke(
            width = 0.9.dp,
            color = if (isTinted) {
                accentColor.copy(alpha = if (isDark) 0.42f else 0.30f)
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.75f)
            }
        ),
        shape = shape
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isTinted) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = if (isTinted) accentColor else MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun PocketLedgerSummaryCard(
    uiState: HomePrepUiState,
    purchasedItemsCount: Int,
    waitingItemsCount: Int,
    onOpenFinishRound: () -> Unit
) {
    val isOverBudget = uiState.netPocketBalanceDirhams < -0.009
    val showRial = uiState.appSettings.showRial
    val summaryShape = RoundedCornerShape(18.dp)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .ambientCardShadow(shape = summaryShape, elevation = 5.dp),
        color = MaterialTheme.colorScheme.surface,
        border = ambientCardBorder(),
        shape = summaryShape
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Surface(
                color = if (isOverBudget) {
                    MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f)
                } else {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                },
                shape = RoundedCornerShape(13.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 11.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isOverBudget) {
                                "تجاوزت ميزانية الجيب\u00A0بـ:"
                            } else {
                                "الباقي المفترض في جيبك\u00A0الآن:"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isOverBudget) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            },
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (showRial) {
                            Text(
                                text = CurrencyFormatter.formatPocketRials(abs(uiState.netPocketBalanceDirhams)),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isOverBudget) {
                                    MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f)
                                } else {
                                    MaterialTheme.colorScheme.secondary
                                },
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Surface(
                        color = if (isOverBudget) MaterialTheme.colorScheme.error else heroPrimaryContainerColor(),
                        border = if (isOverBudget) null else heroPrimaryDarkBorder(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = CurrencyFormatter.formatPocketDirhams(abs(uiState.netPocketBalanceDirhams)),
                            style = MaterialTheme.typography.titleLarge,
                            color = if (isOverBudget) MaterialTheme.colorScheme.onError else heroPrimaryContentColor(),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                                .testTag("audit_remaining_pocket_text")
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.50f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "خرجت من البيت بـ",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = CurrencyFormatter.formatPocketDirhams(uiState.initialPocketDirhams),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                        if (showRial) {
                            Text(
                                text = CurrencyFormatter.formatPocketRials(uiState.initialPocketDirhams),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                Surface(
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "مجموع ما صرفته",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.92f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = CurrencyFormatter.formatDirhams(uiState.totalActualSpentDirhams),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.testTag("audit_total_spent_text")
                        )
                        if (showRial) {
                            Text(
                                text = CurrencyFormatter.formatRials(uiState.totalActualSpentDirhams),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            Text(
                text = buildString {
                    append("اشتريت ${CurrencyFormatter.formatItemsCount(purchasedItemsCount)} • بقي $waitingItemsCount في القائمة")
                    if (uiState.totalPassingExpensesDirhams > 0.0) {
                        append("\nعند البائعين ${CurrencyFormatter.formatDirhams(uiState.totalActualVendorPaidDirhams)} + عابرة ${CurrencyFormatter.formatDirhams(uiState.totalPassingExpensesDirhams)}")
                    }
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 2.dp)
            )

            if (uiState.totalForgivenSavingsDirhams > 0.0) {
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Savings,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "توفير المسامحة في الصرف:",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            text = "+ ${CurrencyFormatter.formatDirhams(uiState.totalForgivenSavingsDirhams)}" +
                                if (showRial) " (${CurrencyFormatter.formatRials(uiState.totalForgivenSavingsDirhams)})" else "",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.tertiary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            Button(
                onClick = onOpenFinishRound,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .testTag("open_finish_round_button"),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = heroPrimaryContainerColor(),
                    contentColor = heroPrimaryContentColor()
                ),
                border = heroPrimaryDarkBorder(),
                shape = RoundedCornerShape(13.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Archive,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(7.dp))
                Text(
                    text = "إنهاء الجولة وحفظها في الأرشيف",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 2
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinishRoundSheet(
    remainingPocketDirhams: Double,
    waitingItemsCount: Int,
    purchasedItemsCount: Int,
    totalActualSpentDirhams: Double,
    showRial: Boolean = true,
    appSettings: AppSettingsEntity = AppSettingsEntity(),
    onConfirmFinishRound: (
        newPocketDirhams: Double,
        newRoundTitle: String,
        rolloverUnpurchasedItems: Boolean
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var rolloverWaitingItems by remember { mutableStateOf(appSettings.defaultRolloverUnpurchased) }
    val resolvedDefaultTitle = remember(appSettings.defaultRoundTitle, appSettings.autoDateRoundTitle) {
        CurrencyFormatter.resolveDefaultRoundTitle(
            baseTitle = appSettings.defaultRoundTitle,
            autoDate = appSettings.autoDateRoundTitle
        )
    }
    var newRoundTitle by remember { mutableStateOf(resolvedDefaultTitle) }
    var nextPocketBudget by remember {
        mutableDoubleStateOf(
            if (appSettings.autoCarryoverLeftoverPocket && remainingPocketDirhams > 0.0) {
                remainingPocketDirhams
            } else {
                0.0
            }
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "إنهاء الجولة وحفظ الأرشيف",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = "إغلاق")
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp),
                border = ambientCardBorder()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "ملخص الجولة التي ستُحفظ في الأرشيف:",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "• عدد الأغراض المشتراة: ${CurrencyFormatter.formatItemsCount(purchasedItemsCount)}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    val spentRialSuffix = if (showRial) {
                        " (${CurrencyFormatter.formatRials(totalActualSpentDirhams)})"
                    } else {
                        ""
                    }
                    Text(
                        text = "• مجموع المصروف الفعلي: ${CurrencyFormatter.formatDirhams(totalActualSpentDirhams)}$spentRialSuffix",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (waitingItemsCount > 0) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ترحيل النواقص المتبقية (${CurrencyFormatter.formatItemsCount(waitingItemsCount)})",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "نقل الأغراض التي لم تشترِها اليوم تلقائياً إلى الجولة الجديدة",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                            )
                        }
                        Switch(
                            checked = rolloverWaitingItems,
                            onCheckedChange = { rolloverWaitingItems = it }
                        )
                    }
                }
            }

            Text(
                text = "ميزانية الجيب للجولة القادمة:",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )

            val configuredPresets = remember(appSettings.pocketBudgetPresetsCsv) {
                CurrencyFormatter.parseMoneyPresetsCsv(
                    appSettings.pocketBudgetPresetsCsv,
                    listOf(50.0, 100.0, 150.0, 200.0, 300.0, 500.0)
                )
            }
            val budgetPresets = remember(remainingPocketDirhams, configuredPresets) {
                val list = mutableListOf<Pair<String, Double>>()
                if (remainingPocketDirhams > 0.0) {
                    list.add("الباقي في الجيب (${CurrencyFormatter.formatDirhams(remainingPocketDirhams)})" to remainingPocketDirhams)
                }
                list.add("تحديد لاحقاً (0 درهم)" to 0.0)
                configuredPresets.forEach { dh ->
                    if (abs(dh - remainingPocketDirhams) > 0.009) {
                        list.add(CurrencyFormatter.formatDirhams(dh) to dh)
                    }
                }
                list
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                budgetPresets.forEach { (label, dhValue) ->
                    val isSelected = abs(nextPocketBudget - dhValue) < 0.009
                    Surface(
                        modifier = Modifier
                            .height(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { nextPocketBudget = dhValue },
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        border = if (isSelected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = newRoundTitle,
                onValueChange = { newRoundTitle = it },
                label = { Text("عنوان الجولة القادمة") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    onConfirmFinishRound(
                        nextPocketBudget,
                        newRoundTitle.trim().ifEmpty { resolvedDefaultTitle },
                        rolloverWaitingItems
                    )
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .testTag("confirm_finish_round_submit_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = heroPrimaryContainerColor(),
                    contentColor = heroPrimaryContentColor()
                ),
                border = heroPrimaryDarkBorder(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "تأكيد الأرشفة وبدء جولة جديدة",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun ArchivedRoundDetailsDialog(
    roundToView: ShoppingRoundEntity,
    showRial: Boolean,
    onLoadArchivedRoundItems: suspend (Long) -> List<ShoppingItemEntity>,
    onImportArchivedRound: (roundId: Long, includeUnpurchasedInArchive: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var archivedItems by remember(roundToView.id) { mutableStateOf<List<ShoppingItemEntity>>(emptyList()) }
    var includeUnpurchasedInArchive by remember(roundToView.id) { mutableStateOf(false) }
    LaunchedEffect(roundToView.id) {
        archivedItems = onLoadArchivedRoundItems(roundToView.id)
    }

    val boughtInArchive = archivedItems.filter { it.isPurchased }
    val unpurchasedInArchive = archivedItems.filter { !it.isPurchased }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.background,
        title = {
            Text(
                text = roundToView.title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 390.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "ميزانية البداية: ${CurrencyFormatter.formatPocketDirhams(roundToView.initialPocketDirhams)}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                        val rialSpentSuffix = if (showRial) {
                            " (${CurrencyFormatter.formatRials(roundToView.archivedTotalSpentDirhams)})"
                        } else {
                            ""
                        }
                        Text(
                            text = "مجموع ما صُرف: ${CurrencyFormatter.formatDirhams(roundToView.archivedTotalSpentDirhams)}$rialSpentSuffix",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.Bold
                        )
                        if (roundToView.archivedSavingsDirhams > 0.0) {
                            Text(
                                text = "توفير المسامحة فالصرف: ${CurrencyFormatter.formatDirhams(roundToView.archivedSavingsDirhams)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.tertiary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (boughtInArchive.isEmpty() && unpurchasedInArchive.isEmpty()) {
                    Text(
                        text = "لا توجد أغراض مسجلة في هذه الجولة.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    if (boughtInArchive.isNotEmpty()) {
                        Text(
                            text = "الأغراض المشتراة (${boughtInArchive.size}):",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        boughtInArchive.forEach { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "• ${item.name}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = CurrencyFormatter.formatDirhams(item.totalDirhams),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.tertiary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    if (unpurchasedInArchive.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { includeUnpurchasedInArchive = !includeUnpurchasedInArchive },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = includeUnpurchasedInArchive,
                                onCheckedChange = { includeUnpurchasedInArchive = it }
                            )
                            Text(
                                text = "تضمين النواقص غير المشتراة أيضاً (${unpurchasedInArchive.size})",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (boughtInArchive.isNotEmpty() || unpurchasedInArchive.isNotEmpty()) {
                Button(
                    onClick = {
                        onImportArchivedRound(roundToView.id, includeUnpurchasedInArchive)
                        onDismiss()
                    },
                    enabled = boughtInArchive.isNotEmpty() || includeUnpurchasedInArchive,
                    modifier = Modifier.testTag("import_archived_round_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Replay,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("استيراد للجولة الحالية")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إغلاق")
            }
        }
    )
}

package az.pdr.taqdiya2.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Handshake
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import az.pdr.taqdiya2.data.local.PassingExpenseEntity
import az.pdr.taqdiya2.data.local.ShoppingItemEntity
import az.pdr.taqdiya2.data.local.ShoppingRoundEntity
import az.pdr.taqdiya2.data.local.VendorEntity
import az.pdr.taqdiya2.ui.components.ArchivedRoundDetailsDialog
import az.pdr.taqdiya2.ui.components.AuditCompactActionPill
import az.pdr.taqdiya2.ui.components.CalmOutlinedActionButton
import az.pdr.taqdiya2.ui.components.ConfirmVendorPaymentSheet
import az.pdr.taqdiya2.ui.components.FinishRoundSheet
import az.pdr.taqdiya2.ui.components.PocketLedgerSummaryCard
import az.pdr.taqdiya2.ui.components.VendorIconMapper
import az.pdr.taqdiya2.ui.components.VendorPendingBalanceSheet
import az.pdr.taqdiya2.ui.theme.LocalIsDarkTheme
import az.pdr.taqdiya2.ui.theme.ambientCardBorder
import az.pdr.taqdiya2.ui.theme.ambientCardShadow
import az.pdr.taqdiya2.ui.viewmodel.HomePrepUiState
import az.pdr.taqdiya2.util.CurrencyFormatter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

@Composable
fun PocketAuditScreen(
    uiState: HomePrepUiState,
    onOpenPassingExpenseClick: () -> Unit,
    onDeletePassingExpense: (PassingExpenseEntity) -> Unit,
    onConfirmVendorPayment: (
        vendor: VendorEntity,
        calculatedTotalDirhams: Double,
        actualPaidDirhams: Double,
        forgivenDiscountDirhams: Double,
        newVendorPendingBalanceDirhams: Double
    ) -> Unit,
    onResetVendorPaymentAndBasket: (VendorEntity, Boolean) -> Unit = { _, _ -> },
    onUpdateVendorPendingBalance: (VendorEntity, Double) -> Unit,
    onFinishAndArchiveRound: (
        newPocketDirhams: Double,
        newRoundTitle: String,
        rolloverUnpurchasedItems: Boolean
    ) -> Unit,
    onLoadArchivedRoundItems: suspend (Long) -> List<ShoppingItemEntity>,
    onDeleteArchivedRound: (ShoppingRoundEntity) -> Unit,
    onImportArchivedRound: (roundId: Long, includeUnpurchasedInArchive: Boolean) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    var paymentDialogVendor by remember { mutableStateOf<VendorEntity?>(null) }
    var pendingBalanceDialogVendor by remember { mutableStateOf<VendorEntity?>(null) }
    var showFinishRoundSheet by remember { mutableStateOf(false) }
    var viewingArchivedRound by remember { mutableStateOf<ShoppingRoundEntity?>(null) }

    val activeItems = remember(uiState.shoppingItems) {
        uiState.shoppingItems.filter { !it.isDeleted }
    }
    val purchasedItems = remember(activeItems) {
        activeItems.filter { it.isPurchased }
    }
    val waitingItems = remember(activeItems) {
        activeItems.filter { !it.isPurchased }
    }

    // Vendors that either have items in this round, a payment in this round, or a non-zero pending balance
    val auditVendors = remember(uiState.vendors, activeItems, uiState.vendorPayments) {
        val itemVendorIds = activeItems.map { it.vendorId }.toSet()
        val paidVendorIds = uiState.vendorPayments.map { it.vendorId }.toSet()
        uiState.vendors.filter { v ->
            itemVendorIds.contains(v.id) ||
                paidVendorIds.contains(v.id) ||
                abs(v.pendingBalanceDirhams) > 0.009
        }
    }

    val isDark = LocalIsDarkTheme.current
    val hairlineColor = MaterialTheme.colorScheme.outline.copy(alpha = if (isDark) 0.26f else 0.22f)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Main Pocket Financial Audit Card (كشف جرد الجيب)
        item(key = "pocket_audit_summary_card") {
            PocketLedgerSummaryCard(
                uiState = uiState,
                purchasedItemsCount = purchasedItems.size,
                waitingItemsCount = waitingItems.size,
                onOpenFinishRound = { showFinishRoundSheet = true }
            )
        }

        // 2. Unified Passing Expenses Card (المصاريف العابرة)
        item(key = "passing_expenses_card") {
            val cardShape = RoundedCornerShape(18.dp)
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = cardShape,
                border = ambientCardBorder(),
                modifier = Modifier
                    .fillMaxWidth()
                    .ambientCardShadow(shape = cardShape, elevation = 4.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 13.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "المصاريف العابرة (${uiState.passingExpenses.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "خبز، طاكسي، أكياس، أو أي مصروف خارج البائعين",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        CalmOutlinedActionButton(
                            text = "مصروف عابر",
                            icon = Icons.Outlined.Add,
                            iconContentDescription = "إضافة مصروف عابر",
                            iconTint = MaterialTheme.colorScheme.primary,
                            minHeight = 32.dp,
                            horizontalPadding = 10.dp,
                            verticalPadding = 5.dp,
                            onClick = onOpenPassingExpenseClick,
                            modifier = Modifier.testTag("audit_add_passing_expense_button")
                        )
                    }

                    HorizontalDivider(color = hairlineColor, thickness = 0.6.dp)

                    if (uiState.passingExpenses.isEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 13.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ReceiptLong,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "لا توجد مصاريف عابرة مسجلة في هذه الجولة بعد.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        uiState.passingExpenses.forEachIndexed { index, expense ->
                            if (index > 0) {
                                HorizontalDivider(color = hairlineColor, thickness = 0.6.dp)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 13.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .border(
                                                width = 1.8.dp,
                                                color = MaterialTheme.colorScheme.primary,
                                                shape = CircleShape
                                            )
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = expense.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (uiState.appSettings.showRial) {
                                            Text(
                                                text = CurrencyFormatter.formatRials(expense.amountDirhams),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = CurrencyFormatter.formatDirhams(expense.amountDirhams),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    IconButton(
                                        onClick = { onDeletePassingExpense(expense) },
                                        modifier = Modifier
                                            .size(36.dp)
                                            .testTag("delete_passing_expense_${expense.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = "حذف ${expense.title}",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Unified Vendor-by-Vendor Breakdown & Pending Change Card ("كشف حساب البائعين والصرف العالق")
        if (auditVendors.isNotEmpty()) {
            item(key = "vendor_breakdown_card") {
                val vendorCardShape = RoundedCornerShape(18.dp)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .ambientCardShadow(shape = vendorCardShape, elevation = 5.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = ambientCardBorder(),
                    shape = vendorCardShape
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 13.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "كشف حساب البائعين والصرف العالق",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${auditVendors.size}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        HorizontalDivider(color = hairlineColor, thickness = 0.6.dp)

                        auditVendors.forEachIndexed { index, vendor ->
                            if (index > 0) {
                                HorizontalDivider(
                                    color = hairlineColor.copy(alpha = if (isDark) 0.34f else 0.28f),
                                    thickness = 0.7.dp
                                )
                            }

                            val vPurchased = purchasedItems.filter { it.vendorId == vendor.id }
                            val vWaiting = waitingItems.filter { it.vendorId == vendor.id }
                            val vCalcTotal = vPurchased.sumOf { it.totalDirhams }
                            val vPayment = uiState.vendorPayments.firstOrNull { it.vendorId == vendor.id }
                            val vActualPaid = vPayment?.actualPaidDirhams ?: vCalcTotal
                            val hasPending = abs(vendor.pendingBalanceDirhams) > 0.009

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 13.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(RoundedCornerShape(9.dp))
                                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = VendorIconMapper.getIcon(vendor.iconKey, vendor.name),
                                                contentDescription = vendor.name,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column {
                                            Text(
                                                text = vendor.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "تم شراء ${CurrencyFormatter.formatItemsCount(vPurchased.size)}" +
                                                    if (vWaiting.isNotEmpty()) " • بقي ${vWaiting.size} في الانتظار" else "",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(8.dp))

                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = CurrencyFormatter.formatDirhams(vActualPaid),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (vActualPaid > 0.009) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.82f)
                                            },
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                        if (uiState.appSettings.showRial) {
                                            Text(
                                                text = CurrencyFormatter.formatRials(vActualPaid),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }

                                if (vPayment != null && abs(vPayment.calculatedTotalDirhams - vCalcTotal) > 0.009) {
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(9.dp))
                                            .clickable { paymentDialogVendor = vendor }
                                            .testTag("audit_vendor_drift_warning_${vendor.id}"),
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        shape = RoundedCornerShape(9.dp)
                                    ) {
                                        Text(
                                            text = "تنبيه: تغير مجموع القفة إلى ${CurrencyFormatter.formatDirhams(vCalcTotal)} بعد تأكيد الدفع (${CurrencyFormatter.formatDirhams(vPayment.actualPaidDirhams)})، اضغط لتحديث الدفع",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                        )
                                    }
                                } else if (vPayment != null && vPayment.forgivenDiscountDirhams > 0.0) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                                        shape = RoundedCornerShape(9.dp)
                                    ) {
                                        Text(
                                            text = "حساب الميزان كان ${CurrencyFormatter.formatDirhams(vPayment.calculatedTotalDirhams)}، سامح البائع في ${CurrencyFormatter.formatDirhams(vPayment.forgivenDiscountDirhams)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                        )
                                    }
                                }

                                if (hasPending) {
                                    val isVendorOwingMe = vendor.pendingBalanceDirhams > 0.0
                                    val absPending = abs(vendor.pendingBalanceDirhams)
                                    val rialSuffix = if (uiState.appSettings.showRial) {
                                        " (${CurrencyFormatter.formatRials(absPending)})"
                                    } else {
                                        ""
                                    }
                                    Surface(
                                        color = if (isVendorOwingMe) {
                                            MaterialTheme.colorScheme.tertiaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.errorContainer
                                        },
                                        shape = RoundedCornerShape(9.dp)
                                    ) {
                                        Text(
                                            text = if (isVendorOwingMe) {
                                                "↑ بقا ليا عندو: ${CurrencyFormatter.formatDirhams(absPending)}$rialSuffix"
                                            } else {
                                                "↓ بقا ليه عندي: ${CurrencyFormatter.formatDirhams(absPending)}$rialSuffix"
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (isVendorOwingMe) {
                                                MaterialTheme.colorScheme.onTertiaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onErrorContainer
                                            },
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 9.dp, vertical = 5.dp)
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val showPaymentAction = vPurchased.isNotEmpty() || vPayment != null
                                    if (showPaymentAction) {
                                        val isOutOfSync = vPayment != null && abs(vPayment.calculatedTotalDirhams - vCalcTotal) > 0.009
                                        AuditCompactActionPill(
                                            text = when {
                                                isOutOfSync -> "تحديث الدفع الآن"
                                                vPayment != null -> "تعديل الدفع"
                                                else -> "تأكيد الدفع"
                                            },
                                            icon = Icons.Outlined.Payments,
                                            isTinted = true,
                                            accentColor = if (isOutOfSync) {
                                                MaterialTheme.colorScheme.secondary
                                            } else {
                                                MaterialTheme.colorScheme.primary
                                            },
                                            onClick = { paymentDialogVendor = vendor },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    AuditCompactActionPill(
                                        text = if (hasPending) "تصفية الصرف" else "تسجيل صرف عالق",
                                        icon = Icons.Outlined.Handshake,
                                        isTinted = !showPaymentAction && hasPending,
                                        accentColor = MaterialTheme.colorScheme.primary,
                                        onClick = { pendingBalanceDialogVendor = vendor },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Unified Archived Shopping Rounds Card (أرشيف وسجل الجولات السابقة)
        item(key = "archived_rounds_card") {
            val archiveCardShape = RoundedCornerShape(18.dp)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .ambientCardShadow(shape = archiveCardShape, elevation = 4.dp),
                color = MaterialTheme.colorScheme.surface,
                border = ambientCardBorder(),
                shape = archiveCardShape
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 13.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = "أرشيف الجولات السابقة (${uiState.archivedRounds.size})",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    HorizontalDivider(color = hairlineColor, thickness = 0.6.dp)

                    if (uiState.archivedRounds.isEmpty()) {
                        Text(
                            text = "لا توجد جولات مؤرشفة بعد. عند الانتهاء من التقدية والعودة للبيت، اضغط على «إنهاء الجولة وحفظها في الأرشيف» ليُحفظ سجل تقديتك هنا.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp)
                        )
                    } else {
                        val dateFormat = remember { SimpleDateFormat("yyyy/MM/dd - HH:mm", Locale.getDefault()) }
                        uiState.archivedRounds.forEachIndexed { index, round ->
                            if (index > 0) {
                                HorizontalDivider(color = hairlineColor, thickness = 0.6.dp)
                            }
                            val dateStr = dateFormat.format(Date(round.completedAt ?: round.createdAt))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewingArchivedRound = round }
                                    .testTag("archived_round_card_${round.id}")
                                    .padding(start = 13.dp, end = 6.dp, top = 9.dp, bottom = 9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = round.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "$dateStr • ${CurrencyFormatter.formatPurchasedItemsCount(round.archivedItemsCount)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "خرجت بـ ${CurrencyFormatter.formatPocketDirhams(round.initialPocketDirhams)} | صرفت ${CurrencyFormatter.formatDirhams(round.archivedTotalSpentDirhams)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.94f),
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Spacer(modifier = Modifier.width(4.dp))

                                IconButton(
                                    onClick = { onImportArchivedRound(round.id, false) },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("quick_import_archived_round_${round.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Replay,
                                        contentDescription = "تكرار الجولة للجولة الحالية",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                IconButton(
                                    onClick = { onDeleteArchivedRound(round) },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("delete_archived_round_${round.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "حذف الجولة من الأرشيف",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.88f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Confirm Vendor Payment Sheet
    val targetPaymentVendor = paymentDialogVendor
    if (targetPaymentVendor != null) {
        val vCalc = purchasedItems.filter { it.vendorId == targetPaymentVendor.id }.sumOf { it.totalDirhams }
        val vExisting = uiState.vendorPayments.firstOrNull { it.vendorId == targetPaymentVendor.id }
        ConfirmVendorPaymentSheet(
            vendor = targetPaymentVendor,
            calculatedItemsTotalDirhams = vCalc,
            existingPayment = vExisting,
            autoSettlePendingBalance = uiState.appSettings.autoSettleVendorPendingBalance,
            onConfirmPayment = { calcTotal, actualPaid, forgiven, newPending ->
                onConfirmVendorPayment(
                    targetPaymentVendor,
                    calcTotal,
                    actualPaid,
                    forgiven,
                    newPending
                )
            },
            onResetVendorPayment = {
                onResetVendorPaymentAndBasket(targetPaymentVendor, true)
            },
            onDismiss = { paymentDialogVendor = null }
        )
    }

    // Vendor Pending Balance Sheet
    val targetPendingVendor = pendingBalanceDialogVendor
    if (targetPendingVendor != null) {
        VendorPendingBalanceSheet(
            vendor = targetPendingVendor,
            onSavePendingBalance = { newPending ->
                onUpdateVendorPendingBalance(targetPendingVendor, newPending)
            },
            onDismiss = { pendingBalanceDialogVendor = null }
        )
    }

    // Finish & Archive Round Sheet
    if (showFinishRoundSheet) {
        FinishRoundSheet(
            remainingPocketDirhams = uiState.remainingPocketDirhams,
            waitingItemsCount = waitingItems.size,
            purchasedItemsCount = purchasedItems.size,
            totalActualSpentDirhams = uiState.totalActualSpentDirhams,
            showRial = uiState.appSettings.showRial,
            appSettings = uiState.appSettings,
            onConfirmFinishRound = { newPocketDh, newTitle, rollover ->
                onFinishAndArchiveRound(newPocketDh, newTitle, rollover)
            },
            onDismiss = { showFinishRoundSheet = false }
        )
    }

    // View Archived Round Details Dialog (with scroll fix + re-import into current round)
    val roundToView = viewingArchivedRound
    if (roundToView != null) {
        ArchivedRoundDetailsDialog(
            roundToView = roundToView,
            showRial = uiState.appSettings.showRial,
            onLoadArchivedRoundItems = onLoadArchivedRoundItems,
            onImportArchivedRound = onImportArchivedRound,
            onDismiss = { viewingArchivedRound = null }
        )
    }
}

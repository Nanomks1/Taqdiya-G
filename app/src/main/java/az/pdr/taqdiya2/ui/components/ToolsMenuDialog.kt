package az.pdr.taqdiya2.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.QueryStats
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import az.pdr.taqdiya2.ui.theme.ambientCardBorder

@Composable
fun ToolsMenuDialog(
    totalTrashCount: Int,
    trashRetentionDays: Int = 30,
    onDismiss: () -> Unit,
    onOpenPriceTracker: () -> Unit,
    onOpenMarketCalculatorSettings: () -> Unit,
    onOpenPassingExpense: () -> Unit,
    onOpenDictionary: () -> Unit,
    onOpenVendors: () -> Unit,
    onOpenShare: () -> Unit,
    onOpenTrashBin: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenBackupRestore: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.background,
        title = {
            Text(
                text = "أدوات الكناش والإدارة",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "أدوات التقدية والسوق",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )

                ToolMenuItemCard(
                    title = "كناش الأثمنة ومؤشر الغلاء والرخاء",
                    subtitle = "تاريخ أثمنة السلع، مقارنة الرخاء والغلاء، وإضافة سعر يدوي",
                    icon = Icons.Outlined.QueryStats,
                    iconTint = MaterialTheme.colorScheme.tertiary,
                    testTag = "menu_open_price_tracker_card",
                    onClick = onOpenPriceTracker
                )

                ToolMenuItemCard(
                    title = "إعدادات السوق وحاسبة «احسب الثمن»",
                    subtitle = "ربط المقادير بالتبويبات الثلاثة، إضافة وحذف الوحدات، وخيارات الحاسبة",
                    icon = Icons.Outlined.Calculate,
                    iconTint = MaterialTheme.colorScheme.primary,
                    testTag = "menu_open_market_calculator_settings_card",
                    onClick = onOpenMarketCalculatorSettings
                )

                ToolMenuItemCard(
                    title = "+ تسجيل مصروف عابر",
                    subtitle = "خبز، طاكسي، أكياس، أو أي مصروف سريع خارج البائعين",
                    icon = Icons.Outlined.ReceiptLong,
                    iconTint = MaterialTheme.colorScheme.secondary,
                    testTag = "menu_open_passing_expense_card",
                    onClick = onOpenPassingExpense
                )

                ToolMenuItemCard(
                    title = "قاموس الأغراض ودمج الأسماء",
                    subtitle = "إعادة تسمية السلع أو دمج اسمين (مثل لوبيا ولوبيا بيضاء)",
                    icon = Icons.Outlined.MenuBook,
                    iconTint = MaterialTheme.colorScheme.secondary,
                    testTag = "menu_open_dictionary_card",
                    onClick = onOpenDictionary
                )

                ToolMenuItemCard(
                    title = "إدارة قائمة البائعين",
                    subtitle = "إضافة بائع جديد، تعديل الأسماء، أو تغيير الترتيب العام",
                    icon = Icons.Outlined.Storefront,
                    iconTint = MaterialTheme.colorScheme.primary,
                    testTag = "menu_open_vendors_card",
                    onClick = onOpenVendors
                )

                ToolMenuItemCard(
                    title = "مشاركة واستيراد القائمة (واتساب)",
                    subtitle = "إرسال قائمة النواقص أو لصق قائمة جاهزة لإضافتها",
                    icon = Icons.Outlined.Share,
                    iconTint = MaterialTheme.colorScheme.tertiary,
                    testTag = "menu_open_share_card",
                    onClick = onOpenShare
                )

                Text(
                    text = "النظام والحفظ",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 4.dp)
                )

                ToolMenuItemCard(
                    title = "سلة المحذوفات ($totalTrashCount)",
                    subtitle = "استرجاع الأغراض والمصاريف والبائعين المحذوفين خلال $trashRetentionDays يوماً",
                    icon = Icons.Outlined.DeleteSweep,
                    iconTint = MaterialTheme.colorScheme.error,
                    testTag = "menu_open_trash_bin_card",
                    onClick = onOpenTrashBin
                )

                ToolMenuItemCard(
                    title = "الإعدادات الشاملة والمظهر والخصوصية",
                    subtitle = "المظهر والخطوط، السوق والحاسبة، قواعد الجولة، والرمز السري",
                    icon = Icons.Outlined.Settings,
                    iconTint = MaterialTheme.colorScheme.primary,
                    testTag = "menu_open_settings_card",
                    onClick = onOpenSettings
                )

                ToolMenuItemCard(
                    title = "النسخ الاحتياطي الشامل وودجت الشاشة",
                    subtitle = "حفظ واسترجاع كامل الكناش (JSON) وتثبيت ودجت الشاشة الرئيسية",
                    icon = Icons.Outlined.Backup,
                    iconTint = MaterialTheme.colorScheme.secondary,
                    testTag = "menu_open_backup_restore_card",
                    onClick = onOpenBackupRestore
                )
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إغلاق")
            }
        }
    )
}

@Composable
private fun ToolMenuItemCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    testTag: String,
    onClick: () -> Unit
) {
    val cardShape = RoundedCornerShape(14.dp)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .clickable(onClick = onClick)
            .testTag(testTag),
        color = MaterialTheme.colorScheme.surface,
        border = ambientCardBorder(),
        shape = cardShape
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

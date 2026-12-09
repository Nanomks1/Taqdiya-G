package az.pdr.taqdiya2.ui.components.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Scale
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import az.pdr.taqdiya2.data.local.AppSettingsEntity
import az.pdr.taqdiya2.quickcapture.QuickCaptureNotificationHelper
import az.pdr.taqdiya2.ui.theme.ambientCardBorder
import az.pdr.taqdiya2.util.CurrencyFormatter

@Composable
fun SettingsBehaviorRulesSectionContent(
    settings: AppSettingsEntity,
    callbacks: SettingsHubCallbacks
) {
    val context = LocalContext.current
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        callbacks.onSetQuickCaptureNotificationEnabled(isGranted)
    }

    var draftRoundTitle by remember(settings.defaultRoundTitle) {
        mutableStateOf(settings.defaultRoundTitle)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. التحضير والشاشة الرئيسية
        SettingsGroupCard(title = "التحضير والشاشة الرئيسية") {
            Text(
                text = "الشاشة الافتراضية عند فتح التطبيق",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SettingsOptionTile(
                    title = "التحضير",
                    subtitle = "",
                    icon = Icons.Outlined.Home,
                    selected = settings.startupTabMode == "PREP",
                    onClick = { callbacks.onUpdateStartupTabMode("PREP") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("startup_tab_prep")
                )
                SettingsOptionTile(
                    title = "عند البائع",
                    subtitle = "",
                    icon = Icons.Outlined.Scale,
                    selected = settings.startupTabMode == "MARKET",
                    onClick = { callbacks.onUpdateStartupTabMode("MARKET") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("startup_tab_market")
                )
                SettingsOptionTile(
                    title = "آخر شاشة",
                    subtitle = "",
                    icon = Icons.Outlined.History,
                    selected = settings.startupTabMode == "REMEMBER_LAST",
                    onClick = { callbacks.onUpdateStartupTabMode("REMEMBER_LAST") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("startup_tab_remember")
                )
            }

            SettingsSoftDivider()

            SettingsSwitchRow(
                title = "تقدير تكلفة النواقص قبل الخروج",
                subtitle = "",
                checked = settings.showPreDepartureEstimateStrip,
                onToggle = callbacks.onToggleShowPreDepartureEstimateStrip,
                testTag = "toggle_show_pre_departure_estimate"
            )

            SettingsSwitchRow(
                title = "إشعار الإضافة السريعة من شريط الهاتف",
                subtitle = "",
                checked = settings.quickCaptureNotificationEnabled,
                onToggle = {
                    if (settings.quickCaptureNotificationEnabled) {
                        callbacks.onSetQuickCaptureNotificationEnabled(false)
                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        !QuickCaptureNotificationHelper.hasNotificationPermission(context)
                    ) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        callbacks.onSetQuickCaptureNotificationEnabled(true)
                    }
                },
                testTag = "toggle_quick_capture_notification"
            )

            SettingsSoftDivider()

            Text(
                text = "عدد شرائح «أكثر السلع تكراراً» عند فراغ القائمة",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    0 to "مخفي",
                    6 to "6 سلع",
                    12 to "12 سلعة",
                    18 to "18 سلعة"
                ).forEach { (limitVal, label) ->
                    SettingsBadgeTile(
                        title = label,
                        badge = if (limitVal == 0) "مساحة" else "$limitVal",
                        selected = settings.frequentChipsLimit == limitVal,
                        onClick = { callbacks.onUpdateFrequentChipsLimit(limitVal) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("frequent_chips_limit_$limitVal")
                    )
                }
            }
        }

        // 2. الجولة والأرشيف
        SettingsGroupCard(title = "الجولة والأرشيف") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
                border = ambientCardBorder(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "العنوان الافتراضي للجولة الجديدة",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = draftRoundTitle,
                            onValueChange = { draftRoundTitle = it },
                            placeholder = { Text(AppSettingsEntity.DEFAULT_ROUND_TITLE) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("default_round_title_input")
                        )
                        Button(
                            onClick = { callbacks.onUpdateDefaultRoundTitle(draftRoundTitle) },
                            enabled = draftRoundTitle.trim() != settings.defaultRoundTitle && draftRoundTitle.isNotBlank(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("save_default_round_title_button")
                        ) {
                            Text("حفظ")
                        }
                    }
                    val previewTitle = remember(draftRoundTitle, settings.autoDateRoundTitle) {
                        CurrencyFormatter.resolveDefaultRoundTitle(
                            baseTitle = draftRoundTitle,
                            autoDate = settings.autoDateRoundTitle
                        )
                    }
                    Text(
                        text = "المعاينة: $previewTitle",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            SettingsSwitchRow(
                title = "إضافة اليوم والتاريخ لاسم الجولة",
                subtitle = "",
                checked = settings.autoDateRoundTitle,
                onToggle = callbacks.onToggleAutoDateRoundTitle,
                testTag = "toggle_auto_date_round_title"
            )
            SettingsSwitchRow(
                title = "ترحيل النواقص غير المشتراة افتراضياً",
                subtitle = "",
                checked = settings.defaultRolloverUnpurchased,
                onToggle = callbacks.onToggleDefaultRolloverUnpurchased,
                testTag = "toggle_default_rollover_unpurchased"
            )
            SettingsSwitchRow(
                title = "اقتراح الباقي في الجيب للجولة القادمة",
                subtitle = "",
                checked = settings.autoCarryoverLeftoverPocket,
                onToggle = callbacks.onToggleAutoCarryoverLeftoverPocket,
                testTag = "toggle_auto_carryover_pocket"
            )

            val pocketPresets = remember(settings.pocketBudgetPresetsCsv) {
                CurrencyFormatter.parseMoneyPresetsCsv(
                    settings.pocketBudgetPresetsCsv,
                    listOf(50.0, 100.0, 150.0, 200.0, 300.0, 500.0)
                )
            }
            SettingsMoneyPresetEditor(
                title = "اختصارات ميزانية الجيب",
                subtitle = "",
                presets = pocketPresets,
                inputPlaceholder = "أضف مبلغاً...",
                onAddPreset = { callbacks.onAddMoneyPreset("POCKET", it) },
                onRemovePreset = { callbacks.onRemoveMoneyPreset("POCKET", it) },
                onResetToDefaults = { callbacks.onResetMoneyPresetsToDefault("POCKET") },
                testTagPrefix = "pocket_preset_editor"
            )
        }

        // 3. المشاركة والمحذوفات
        SettingsGroupCard(title = "المشاركة والمحذوفات") {
            SettingsSwitchRow(
                title = "تضمين الأثمنة التقديرية في نص المشاركة",
                subtitle = "",
                checked = settings.shareIncludeEstimatedPrices,
                onToggle = callbacks.onToggleShareIncludeEstimatedPrices,
                testTag = "toggle_share_include_estimated_prices"
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    Triple("DASH", "شرطة", "- مطيشة"),
                    Triple("DOT", "نقطة", "• مطيشة"),
                    Triple("NUMBER", "أرقام", "1. مطيشة")
                ).forEach { (styleKey, label, badge) ->
                    SettingsBadgeTile(
                        title = label,
                        badge = badge,
                        selected = settings.shareBulletStyle == styleKey,
                        onClick = { callbacks.onUpdateShareBulletStyle(styleKey) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("share_bullet_style_$styleKey")
                    )
                }
            }

            SettingsSoftDivider()

            Text(
                text = "مدة الاحتفاظ بالمحذوفات قبل الحذف النهائي",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(7, 15, 30, 60).forEach { days ->
                    SettingsBadgeTile(
                        title = "$days يوم",
                        badge = if (days == 30) "افتراضي" else "${days}d",
                        selected = settings.trashRetentionDays == days,
                        onClick = { callbacks.onUpdateTrashRetentionDays(days) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("trash_retention_days_$days")
                    )
                }
            }
        }
    }
}

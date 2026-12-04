package az.pdr.taqdiya2.ui.components.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import az.pdr.taqdiya2.data.local.AppSettingsEntity
import az.pdr.taqdiya2.util.CurrencyFormatter

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsMarketCalcSectionContent(
    settings: AppSettingsEntity,
    callbacks: SettingsHubCallbacks
) {
    var showUnitManager by remember { mutableStateOf(false) }
    var selectedUnitManagerTab by remember { mutableStateOf("COUNT") }
    var newTabUnitText by remember { mutableStateOf("") }

    // 1. Default Tab & Currency
    Text(
        text = "التبويب الافتراضي عند فتح الحاسبة بدون ملاحظة:",
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        val defaultTabs = listOf(
            "WEIGHT" to "1. بالوزن",
            "FIXED" to "2. مبلغ مقطوع",
            "COUNT" to "3. بالعدد"
        )
        defaultTabs.forEach { (tabKey, tabLabel) ->
            val isSelected = settings.defaultPricingTab == tabKey
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { callbacks.onUpdateDefaultPricingTab(tabKey) }
                    .testTag("default_pricing_tab_$tabKey"),
                color = if (isSelected) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.background
                },
                border = BorderStroke(
                    width = if (isSelected) 1.8.dp else 1.dp,
                    color = if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tabLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }

    Text(
        text = "عملة الإدخال الافتراضية في الحاسبة:",
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val isRialDefault = settings.defaultPricingCurrencyInRials
        SettingsBadgeTile(
            title = "إدخال بالدرهم",
            badge = "درهم",
            selected = !isRialDefault,
            onClick = { callbacks.onUpdateDefaultPricingCurrencyInRials(false) },
            modifier = Modifier
                .weight(1f)
                .testTag("default_calc_currency_dirham")
        )
        SettingsBadgeTile(
            title = "إدخال بالريال",
            badge = "1 د.م = 20 ر",
            selected = isRialDefault,
            onClick = { callbacks.onUpdateDefaultPricingCurrencyInRials(true) },
            modifier = Modifier
                .weight(1f)
                .testTag("default_calc_currency_rial")
        )
    }

    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

    // 2. Price Trend Analyzer Rules (حساسية الغلاء والرخاء ومرجع المقارنة)
    Text(
        text = "قواعد مؤشر «الغلاء والرخاء»:",
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold
    )
    SettingsSwitchRow(
        title = "إظهار شارات الغلاء والرخاء",
        subtitle = "عرض حالة الثمن مقارنة بالسجل التاريخي في البطاقات والحاسبة",
        checked = settings.showPriceTrendBadges,
        onToggle = callbacks.onToggleShowPriceTrendBadges,
        testTag = "toggle_show_price_trend_badges"
    )
    if (settings.showPriceTrendBadges) {
        Text(
            text = "حساسية تنبيه الغلاء والرخاء:",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                Triple(5, "دقيق", "±5%"),
                Triple(10, "متوازن", "±10%"),
                Triple(15, "مرن", "±15%")
            ).forEach { (pct, label, badge) ->
                SettingsBadgeTile(
                    title = label,
                    badge = badge,
                    selected = settings.priceTrendThresholdPercent == pct,
                    onClick = { callbacks.onUpdatePriceTrendThresholdPercent(pct) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("price_trend_threshold_$pct")
                )
            }
        }

        Text(
            text = "مرجع المقارنة عند تقييم الثمن:",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SettingsBadgeTile(
                title = "المتوسط العام",
                badge = "أكثر استقراراً",
                selected = !settings.priceTrendUseLastAsBaseline,
                onClick = { callbacks.onUpdatePriceTrendUseLastAsBaseline(false) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("price_trend_baseline_avg")
            )
            SettingsBadgeTile(
                title = "آخر ثمن مسجل",
                badge = "مقارنة فورية",
                selected = settings.priceTrendUseLastAsBaseline,
                onClick = { callbacks.onUpdatePriceTrendUseLastAsBaseline(true) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("price_trend_baseline_last")
            )
        }
    }

    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

    // 3. Market Experience & Payment Switches
    Text(
        text = "خيارات السوق والدفع:",
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold
    )
    SettingsSwitchRow(
        title = "زر الشراء السريع بلمسة واحدة (✓ د.م)",
        subtitle = "شراء مباشر للسلع ذات الملاحظة المالية (مثل 5 دراهم)",
        checked = settings.enableQuickFixedBuyButton,
        onToggle = callbacks.onToggleEnableQuickFixedBuyButton,
        testTag = "toggle_quick_fixed_buy_button"
    )
    SettingsSwitchRow(
        title = "إبقاء الشاشة مضاءة تلقائياً عند البائع",
        subtitle = "منع انطفاء الشاشة أثناء الوقوف عند البائع",
        checked = settings.autoKeepScreenAwakeInMarket,
        onToggle = callbacks.onToggleAutoKeepScreenAwakeInMarket,
        testTag = "toggle_auto_keep_screen_awake"
    )
    SettingsSwitchRow(
        title = "تصفية الصرف العالق تلقائياً عند الدفع",
        subtitle = "إدراج دين أو رصيد البائع السابق تلقائياً في نافذة تأكيد الحساب",
        checked = settings.autoSettleVendorPendingBalance,
        onToggle = callbacks.onToggleAutoSettleVendorPendingBalance,
        testTag = "toggle_auto_settle_pending_balance"
    )
    SettingsSwitchRow(
        title = "إظهار خيار ثمن التنقية للسمك والدجاج",
        subtitle = "أزرار سريعة لثمن التنظيف داخل تبويب الوزن",
        checked = settings.showCleaningFeeOption,
        onToggle = callbacks.onToggleShowCleaningFeeOption,
        testTag = "toggle_show_cleaning_fee"
    )

    // 4. Custom Money Presets inside Calculator (Cleaning Fee & Fixed Amounts)
    if (settings.showCleaningFeeOption) {
        val cleaningPresets = remember(settings.cleaningFeePresetsCsv) {
            CurrencyFormatter.parseMoneyPresetsCsv(
                settings.cleaningFeePresetsCsv,
                listOf(2.0, 3.0, 4.0, 5.0)
            )
        }
        SettingsMoneyPresetEditor(
            title = "أزرار ثمن التنقية السريعة:",
            subtitle = "اضغط على أي قيمة لإزالتها أو أضف قيمة جديدة (بدون تنقية دائماً متاح)",
            presets = cleaningPresets,
            inputPlaceholder = "مثلاً 10",
            onAddPreset = { callbacks.onAddMoneyPreset("CLEANING", it) },
            onRemovePreset = { callbacks.onRemoveMoneyPreset("CLEANING", it) },
            onResetToDefaults = { callbacks.onResetMoneyPresetsToDefault("CLEANING") },
            testTagPrefix = "cleaning_preset_editor"
        )
    }

    val fixedPresets = remember(settings.fixedAmountPresetsCsv) {
        CurrencyFormatter.parseMoneyPresetsCsv(
            settings.fixedAmountPresetsCsv,
            listOf(1.0, 2.0, 3.0, 5.0, 10.0, 15.0, 20.0, 30.0)
        )
    }
    SettingsMoneyPresetEditor(
        title = "أزرار المبلغ المقطوع السريعة:",
        subtitle = "تظهر في تبويب «مبلغ مقطوع» داخل حاسبة الثمن",
        presets = fixedPresets,
        inputPlaceholder = "مثلاً 25 أو 50",
        onAddPreset = { callbacks.onAddMoneyPreset("FIXED", it) },
        onRemovePreset = { callbacks.onRemoveMoneyPreset("FIXED", it) },
        onResetToDefaults = { callbacks.onResetMoneyPresetsToDefault("FIXED") },
        testTagPrefix = "fixed_preset_editor"
    )

    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

    // 5. Auto-Link Rules & Collapsible Unit-to-Tab Manager
    Text(
        text = "الربط التلقائي للملاحظات والمقادير:",
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold
    )
    SettingsSwitchRow(
        title = "ربط المبالغ المالية بتبويب «مبلغ مقطوع»",
        subtitle = "أي مبلغ (5 دراهم، 100 ريال…) يفتح تبويب المقطوع تلقائياً",
        checked = settings.autoLinkMoneyToFixed,
        onToggle = callbacks.onToggleAutoLinkMoneyToFixed,
        testTag = "toggle_auto_link_money"
    )
    SettingsSwitchRow(
        title = "ربط الأوزان بتبويب «بالوزن»",
        subtitle = "كيلو، نص كيلو، رابعة، غرام…",
        checked = settings.autoLinkWeightToWeight,
        onToggle = callbacks.onToggleAutoLinkWeightToWeight,
        testTag = "toggle_auto_link_weight"
    )
    SettingsSwitchRow(
        title = "ربط العبوات والأعداد بتبويب «بالعدد»",
        subtitle = "حبة، علبة، قرعة، باكية، بلاطو…",
        checked = settings.autoLinkCountToCount,
        onToggle = callbacks.onToggleAutoLinkCountToCount,
        testTag = "toggle_auto_link_count"
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { showUnitManager = !showUnitManager }
            .testTag("toggle_unit_manager_subpanel"),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "جرد وتخصيص كلمات المقادير لكل تبويب",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                fontWeight = FontWeight.Bold
            )
            Icon(
                imageVector = if (showUnitManager) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(20.dp)
            )
        }
    }

    if (showUnitManager) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("unit_to_tab_manager_card"),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(11.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "المقادير المرتبطة بكل تبويب:",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { callbacks.onResetPricingTabUnitsToDefaults() }
                            .testTag("reset_pricing_tab_units_button"),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Replay,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "استعادة الافتراضي",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                val weightUnits = remember(settings.weightUnitsCsv) {
                    CurrencyFormatter.parseCustomUnits(settings.weightUnitsCsv)
                }
                val fixedUnits = remember(settings.fixedUnitsCsv) {
                    CurrencyFormatter.parseCustomUnits(settings.fixedUnitsCsv)
                }
                val countUnits = remember(settings.countUnitsCsv) {
                    CurrencyFormatter.parseCustomUnits(settings.countUnitsCsv)
                }
                val unitManagerTabs = listOf(
                    Triple("WEIGHT", "1. الوزن", weightUnits.size),
                    Triple("FIXED", "2. مقطوع", fixedUnits.size),
                    Triple("COUNT", "3. العدد", countUnits.size)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    unitManagerTabs.forEach { (tabKey, label, count) ->
                        val isTabSelected = selectedUnitManagerTab == tabKey
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedUnitManagerTab = tabKey }
                                .testTag("unit_manager_tab_$tabKey"),
                            color = if (isTabSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                            },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$label ($count)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isTabSelected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }

                val displayedUnits = when (selectedUnitManagerTab) {
                    "WEIGHT" -> weightUnits
                    "FIXED" -> fixedUnits
                    else -> countUnits
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    displayedUnits.forEach { unitText ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    callbacks.onRemoveUnitFromPricingTab(unitText, selectedUnitManagerTab)
                                }
                                .testTag("mapped_unit_chip_${selectedUnitManagerTab}_$unitText")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = unitText,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold
                                )
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "إزالة $unitText",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(13.dp)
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
                        value = newTabUnitText,
                        onValueChange = { newTabUnitText = it },
                        placeholder = {
                            Text(
                                text = "أضف مقداراً (مثل: طاسة، سطل…)",
                                style = MaterialTheme.typography.bodySmall
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("unit_manager_add_input")
                    )
                    Button(
                        onClick = {
                            val clean = newTabUnitText.trim()
                            if (clean.isNotEmpty()) {
                                callbacks.onAddUnitToPricingTab(clean, selectedUnitManagerTab)
                                newTabUnitText = ""
                            }
                        },
                        enabled = newTabUnitText.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("unit_manager_add_button")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("ربط")
                    }
                }
            }
        }
    }
}

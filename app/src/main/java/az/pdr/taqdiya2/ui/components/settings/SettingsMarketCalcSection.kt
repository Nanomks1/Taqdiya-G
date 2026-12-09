package az.pdr.taqdiya2.ui.components.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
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
import az.pdr.taqdiya2.ui.theme.LocalReduceMotion
import az.pdr.taqdiya2.ui.theme.ambientCardBorder
import az.pdr.taqdiya2.ui.theme.tactilePressScale
import az.pdr.taqdiya2.util.CurrencyFormatter

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsMarketCalcSectionContent(
    settings: AppSettingsEntity,
    callbacks: SettingsHubCallbacks,
    onOpenUnitManager: (() -> Unit)? = null
) {
    var showInlineUnitManager by remember { mutableStateOf(false) }
    val reduceMotion = LocalReduceMotion.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. الحاسبة والأزرار السريعة
        SettingsGroupCard(title = "الحاسبة والأزرار السريعة") {
            Text(
                text = "التبويب الافتراضي عند فتح الحاسبة",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val defaultTabs = listOf(
                    "WEIGHT" to "بالوزن",
                    "FIXED" to "مبلغ مقطوع",
                    "COUNT" to "بالعدد"
                )
                defaultTabs.forEach { (tabKey, tabLabel) ->
                    val isSelected = settings.defaultPricingTab == tabKey
                    val bgColor by animateColorAsState(
                        targetValue = if (isSelected) {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.78f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.36f)
                        },
                        animationSpec = tween(if (reduceMotion) 0 else 180),
                        label = "default_tab_bg_$tabKey"
                    )
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .clickable { callbacks.onUpdateDefaultPricingTab(tabKey) }
                            .tactilePressScale()
                            .testTag("default_pricing_tab_$tabKey"),
                        color = bgColor,
                        border = if (isSelected) {
                            BorderStroke(1.2.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f))
                        } else {
                            ambientCardBorder()
                        },
                        shape = RoundedCornerShape(13.dp)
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

            SettingsSoftDivider()

            Text(
                text = "عملة الإدخال الافتراضية في الحاسبة",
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

            SettingsSoftDivider()

            SettingsSwitchRow(
                title = "زر الشراء السريع (✓ د.م)",
                subtitle = "",
                checked = settings.enableQuickFixedBuyButton,
                onToggle = callbacks.onToggleEnableQuickFixedBuyButton,
                testTag = "toggle_quick_fixed_buy_button"
            )
            SettingsSwitchRow(
                title = "خيار ثمن التنقية للسمك والدجاج",
                subtitle = "",
                checked = settings.showCleaningFeeOption,
                onToggle = callbacks.onToggleShowCleaningFeeOption,
                testTag = "toggle_show_cleaning_fee"
            )

            val cleaningPresets = remember(settings.cleaningFeePresetsCsv) {
                CurrencyFormatter.parseMoneyPresetsCsv(
                    settings.cleaningFeePresetsCsv,
                    listOf(2.0, 3.0, 4.0, 5.0)
                )
            }
            if (reduceMotion) {
                if (settings.showCleaningFeeOption) {
                    SettingsMoneyPresetEditor(
                        title = "أزرار ثمن التنقية",
                        subtitle = "",
                        presets = cleaningPresets,
                        inputPlaceholder = "أضف مبلغاً...",
                        onAddPreset = { callbacks.onAddMoneyPreset("CLEANING", it) },
                        onRemovePreset = { callbacks.onRemoveMoneyPreset("CLEANING", it) },
                        onResetToDefaults = { callbacks.onResetMoneyPresetsToDefault("CLEANING") },
                        testTagPrefix = "cleaning_preset_editor"
                    )
                }
            } else {
                AnimatedVisibility(
                    visible = settings.showCleaningFeeOption,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    SettingsMoneyPresetEditor(
                        title = "أزرار ثمن التنقية",
                        subtitle = "",
                        presets = cleaningPresets,
                        inputPlaceholder = "أضف مبلغاً...",
                        onAddPreset = { callbacks.onAddMoneyPreset("CLEANING", it) },
                        onRemovePreset = { callbacks.onRemoveMoneyPreset("CLEANING", it) },
                        onResetToDefaults = { callbacks.onResetMoneyPresetsToDefault("CLEANING") },
                        testTagPrefix = "cleaning_preset_editor"
                    )
                }
            }

            val fixedPresets = remember(settings.fixedAmountPresetsCsv) {
                CurrencyFormatter.parseMoneyPresetsCsv(
                    settings.fixedAmountPresetsCsv,
                    listOf(1.0, 2.0, 3.0, 5.0, 10.0, 15.0, 20.0, 30.0)
                )
            }
            SettingsMoneyPresetEditor(
                title = "أزرار المبلغ المقطوع",
                subtitle = "",
                presets = fixedPresets,
                inputPlaceholder = "أضف مبلغاً...",
                onAddPreset = { callbacks.onAddMoneyPreset("FIXED", it) },
                onRemovePreset = { callbacks.onRemoveMoneyPreset("FIXED", it) },
                onResetToDefaults = { callbacks.onResetMoneyPresetsToDefault("FIXED") },
                testTagPrefix = "fixed_preset_editor"
            )
        }

        // 2. التنبيهات وتجربة السوق
        SettingsGroupCard(title = "التنبيهات وتجربة السوق") {
            SettingsSwitchRow(
                title = "إظهار شارات الغلاء والرخاء",
                subtitle = "",
                checked = settings.showPriceTrendBadges,
                onToggle = callbacks.onToggleShowPriceTrendBadges,
                testTag = "toggle_show_price_trend_badges"
            )

            val renderTrendOptions: @Composable () -> Unit = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "حساسية تنبيه الغلاء والرخاء",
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
                        text = "مرجع المقارنة عند تقييم الثمن",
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
            }

            if (reduceMotion) {
                if (settings.showPriceTrendBadges) renderTrendOptions()
            } else {
                AnimatedVisibility(
                    visible = settings.showPriceTrendBadges,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    renderTrendOptions()
                }
            }

            SettingsSoftDivider()

            SettingsSwitchRow(
                title = "إبقاء الشاشة مضاءة عند البائع",
                subtitle = "",
                checked = settings.autoKeepScreenAwakeInMarket,
                onToggle = callbacks.onToggleAutoKeepScreenAwakeInMarket,
                testTag = "toggle_auto_keep_screen_awake"
            )
            SettingsSwitchRow(
                title = "تصفية الصرف العالق تلقائياً عند الدفع",
                subtitle = "",
                checked = settings.autoSettleVendorPendingBalance,
                onToggle = callbacks.onToggleAutoSettleVendorPendingBalance,
                testTag = "toggle_auto_settle_pending_balance"
            )
        }

        // 3. الربط التلقائي للمقادير
        SettingsGroupCard(title = "الربط التلقائي للمقادير") {
            SettingsSwitchRow(
                title = "ربط المبالغ المالية بتبويب «مبلغ مقطوع»",
                subtitle = "",
                checked = settings.autoLinkMoneyToFixed,
                onToggle = callbacks.onToggleAutoLinkMoneyToFixed,
                testTag = "toggle_auto_link_money"
            )
            SettingsSwitchRow(
                title = "ربط الأوزان بتبويب «بالوزن»",
                subtitle = "",
                checked = settings.autoLinkWeightToWeight,
                onToggle = callbacks.onToggleAutoLinkWeightToWeight,
                testTag = "toggle_auto_link_weight"
            )
            SettingsSwitchRow(
                title = "ربط العبوات والأعداد بتبويب «بالعدد»",
                subtitle = "",
                checked = settings.autoLinkCountToCount,
                onToggle = callbacks.onToggleAutoLinkCountToCount,
                testTag = "toggle_auto_link_count"
            )

            SettingsSoftDivider()

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        if (onOpenUnitManager != null) {
                            onOpenUnitManager()
                        } else {
                            showInlineUnitManager = !showInlineUnitManager
                        }
                    }
                    .tactilePressScale()
                    .testTag("toggle_unit_manager_subpanel"),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.48f),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Tune,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "جرد وتخصيص كلمات المقادير لكل تبويب",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Icon(
                        imageVector = when {
                            onOpenUnitManager != null -> Icons.AutoMirrored.Outlined.KeyboardArrowRight
                            showInlineUnitManager -> Icons.Outlined.ExpandLess
                            else -> Icons.Outlined.ExpandMore
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (onOpenUnitManager == null && showInlineUnitManager) {
                SettingsUnitManagerContent(settings = settings, callbacks = callbacks)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsUnitManagerContent(
    settings: AppSettingsEntity,
    callbacks: SettingsHubCallbacks,
    modifier: Modifier = Modifier
) {
    var selectedUnitManagerTab by remember { mutableStateOf("COUNT") }
    var newTabUnitText by remember { mutableStateOf("") }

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
        Triple("WEIGHT", "الوزن", weightUnits.size),
        Triple("FIXED", "مقطوع", fixedUnits.size),
        Triple("COUNT", "العدد", countUnits.size)
    )

    SettingsGroupCard(
        title = "المقادير المرتبطة بكل تبويب",
        modifier = modifier.testTag("unit_to_tab_manager_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "اختر التبويب لتعديل كلماته",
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
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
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

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            unitManagerTabs.forEach { (tabKey, label, count) ->
                val isTabSelected = selectedUnitManagerTab == tabKey
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .clickable { selectedUnitManagerTab = tabKey }
                        .testTag("unit_manager_tab_$tabKey"),
                    color = if (isTabSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                    },
                    shape = RoundedCornerShape(11.dp)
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
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = ambientCardBorder(),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            callbacks.onRemoveUnitFromPricingTab(unitText, selectedUnitManagerTab)
                        }
                        .testTag("mapped_unit_chip_${selectedUnitManagerTab}_$unitText")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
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
                            modifier = Modifier.size(14.dp)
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
                        text = "أضف مقداراً...",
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

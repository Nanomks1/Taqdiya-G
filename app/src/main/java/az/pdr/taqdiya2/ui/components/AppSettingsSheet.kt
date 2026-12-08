package az.pdr.taqdiya2.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import az.pdr.taqdiya2.data.local.AppSettingsEntity
import az.pdr.taqdiya2.ui.components.settings.CollapsibleSettingsAccordionCard
import az.pdr.taqdiya2.ui.components.settings.SettingsAppearanceSectionContent
import az.pdr.taqdiya2.ui.components.settings.SettingsBehaviorRulesSectionContent
import az.pdr.taqdiya2.ui.components.settings.SettingsHubCallbacks
import az.pdr.taqdiya2.ui.components.settings.SettingsMarketCalcSectionContent
import az.pdr.taqdiya2.ui.components.settings.SettingsPrivacyBackupSectionContent
import az.pdr.taqdiya2.ui.components.settings.SettingsSection
import az.pdr.taqdiya2.ui.theme.resolveUiScalePercent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppSettingsSheet(
    settings: AppSettingsEntity,
    callbacks: SettingsHubCallbacks,
    initialExpandedSection: SettingsSection = SettingsSection.APPEARANCE,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var expandedSection by remember(initialExpandedSection) {
        mutableStateOf<SettingsSection?>(initialExpandedSection)
    }

    fun toggleSection(section: SettingsSection) {
        expandedSection = if (expandedSection == section) null else section
    }

    val appearanceSummary = remember(settings) {
        val themeText = when (settings.themeMode) {
            "DARK" -> "ليلي"
            "SYSTEM" -> "تلقائي"
            else -> "نهاري"
        }
        val paletteText = az.pdr.taqdiya2.util.AppThemeCatalog.paletteTitleArabic(settings.colorPalette)
        val scalePct = resolveUiScalePercent(settings.uiScaleMode)
        val fontText = when (settings.fontFamilyKey) {
            "VAZIRMATN" -> "وزير"
            "RUBIK" -> "روبيك"
            "BALOO" -> "Baloo"
            "SYSTEM" -> "النظام"
            else -> "IBM Plex"
        }
        "$themeText • $paletteText • $scalePct% • $fontText"
    }

    val marketSummary = remember(settings) {
        val tabText = when (settings.defaultPricingTab) {
            "FIXED" -> "مقطوع"
            "COUNT" -> "بالعدد"
            else -> "بالوزن"
        }
        val curText = if (settings.defaultPricingCurrencyInRials) "ريال" else "درهم"
        val trendText = if (settings.showPriceTrendBadges) "مؤشر ±${settings.priceTrendThresholdPercent}%" else "بدون مؤشر"
        "$tabText • $curText • $trendText"
    }

    val behaviorSummary = remember(settings) {
        val rialText = if (settings.showRial) "مع الريال" else "درهم فقط"
        val chipsText = if (settings.frequentChipsLimit == 0) "شرائح مخفية" else "${settings.frequentChipsLimit} سلعة"
        "$rialText • $chipsText • سلة ${settings.trashRetentionDays} يوم"
    }

    val privacySummary = remember(settings) {
        val eyeText = when {
            !settings.privacyMaskAmounts -> "العين معطلة"
            settings.privacyMaskPocketOnly -> "إخفاء الجيب فقط"
            else -> "إخفاء المبالغ كلها"
        }
        val pinText = if (settings.pinCode.isNotBlank()) "PIN مفعل" else "بدون PIN"
        "$eyeText • $pinText • النسخ الاحتياطي"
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
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "الإعدادات الشاملة",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "اضغط على أي قسم لفتحه أو طيه بسهولة",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_settings_sheet_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "إغلاق الإعدادات"
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

            CollapsibleSettingsAccordionCard(
                title = "1. المظهر، الخطوط، واللمس",
                summary = appearanceSummary,
                icon = Icons.Outlined.Palette,
                iconTint = MaterialTheme.colorScheme.primary,
                iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                expanded = expandedSection == SettingsSection.APPEARANCE,
                onToggleExpand = { toggleSection(SettingsSection.APPEARANCE) },
                testTag = "settings_accordion_appearance"
            ) {
                SettingsAppearanceSectionContent(
                    settings = settings,
                    callbacks = callbacks
                )
            }

            CollapsibleSettingsAccordionCard(
                title = "2. السوق، الحاسبة، ومؤشر الأثمنة",
                summary = marketSummary,
                icon = Icons.Outlined.Calculate,
                iconTint = MaterialTheme.colorScheme.secondary,
                iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                expanded = expandedSection == SettingsSection.MARKET_CALC,
                onToggleExpand = { toggleSection(SettingsSection.MARKET_CALC) },
                testTag = "settings_accordion_market_calc"
            ) {
                SettingsMarketCalcSectionContent(
                    settings = settings,
                    callbacks = callbacks
                )
            }

            CollapsibleSettingsAccordionCard(
                title = "3. التحضير، الجيب، الجولة، وواتساب",
                summary = behaviorSummary,
                icon = Icons.Outlined.Tune,
                iconTint = MaterialTheme.colorScheme.tertiary,
                iconContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                expanded = expandedSection == SettingsSection.BEHAVIOR_RULES,
                onToggleExpand = { toggleSection(SettingsSection.BEHAVIOR_RULES) },
                testTag = "settings_accordion_behavior_rules"
            ) {
                SettingsBehaviorRulesSectionContent(
                    settings = settings,
                    callbacks = callbacks
                )
            }

            CollapsibleSettingsAccordionCard(
                title = "4. الخصوصية، الرمز السري، والنسخ",
                summary = privacySummary,
                icon = Icons.Outlined.Security,
                iconTint = MaterialTheme.colorScheme.primary,
                iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                expanded = expandedSection == SettingsSection.PRIVACY_BACKUP,
                onToggleExpand = { toggleSection(SettingsSection.PRIVACY_BACKUP) },
                testTag = "settings_accordion_privacy_backup"
            ) {
                SettingsPrivacyBackupSectionContent(
                    settings = settings,
                    callbacks = callbacks,
                    onDismissSheet = onDismiss
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

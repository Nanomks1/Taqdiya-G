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
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import az.pdr.taqdiya2.data.local.AppSettingsEntity
import az.pdr.taqdiya2.ui.components.settings.SettingsAppearanceSectionContent
import az.pdr.taqdiya2.ui.components.settings.SettingsBehaviorRulesSectionContent
import az.pdr.taqdiya2.ui.components.settings.SettingsGroupCard
import az.pdr.taqdiya2.ui.components.settings.SettingsHubCallbacks
import az.pdr.taqdiya2.ui.components.settings.SettingsMarketCalcSectionContent
import az.pdr.taqdiya2.ui.components.settings.SettingsPrivacyBackupSectionContent
import az.pdr.taqdiya2.ui.components.settings.SettingsSection
import az.pdr.taqdiya2.ui.components.settings.SettingsUnitManagerContent
import az.pdr.taqdiya2.ui.theme.LocalReduceMotion
import az.pdr.taqdiya2.ui.theme.ambientCardBorder
import az.pdr.taqdiya2.ui.theme.resolveUiScalePercent
import az.pdr.taqdiya2.ui.theme.tactilePressScale
import az.pdr.taqdiya2.ui.viewmodel.HomePrepUiState

private enum class SettingsHubRoute(val depth: Int) {
    HUB(0),
    APPEARANCE(1),
    MARKET_CALC(1),
    BEHAVIOR_RULES(1),
    PRIVACY_BACKUP(1),
    UNIT_MANAGER(2),
    BACKUP_WIDGETS(2)
}

@Composable
fun AppSettingsSheet(
    visible: Boolean,
    settings: AppSettingsEntity,
    callbacks: SettingsHubCallbacks,
    uiState: HomePrepUiState? = null,
    onExportBackupJson: (suspend () -> String)? = null,
    onImportBackupJson: (suspend (String) -> Result<String>)? = null,
    onNotifyMessage: ((String) -> Unit)? = null,
    onUpdateWidgetBackgroundOpacity: ((Int) -> Unit)? = null,
    directSection: SettingsSection? = null,
    onDismiss: () -> Unit
) {
    val reduceMotion = LocalReduceMotion.current

    val initialRoute = remember(directSection) {
        when (directSection) {
            SettingsSection.APPEARANCE -> SettingsHubRoute.APPEARANCE
            SettingsSection.MARKET_CALC -> SettingsHubRoute.MARKET_CALC
            SettingsSection.BEHAVIOR_RULES -> SettingsHubRoute.BEHAVIOR_RULES
            SettingsSection.PRIVACY_BACKUP -> SettingsHubRoute.PRIVACY_BACKUP
            null -> SettingsHubRoute.HUB
        }
    }

    var currentRoute by rememberSaveable(visible, directSection) {
        mutableStateOf(initialRoute)
    }
    var backupParentRoute by rememberSaveable(visible) {
        mutableStateOf(SettingsHubRoute.HUB)
    }

    LaunchedEffect(visible, directSection) {
        if (visible) {
            currentRoute = when (directSection) {
                SettingsSection.APPEARANCE -> SettingsHubRoute.APPEARANCE
                SettingsSection.MARKET_CALC -> SettingsHubRoute.MARKET_CALC
                SettingsSection.BEHAVIOR_RULES -> SettingsHubRoute.BEHAVIOR_RULES
                SettingsSection.PRIVACY_BACKUP -> SettingsHubRoute.PRIVACY_BACKUP
                null -> SettingsHubRoute.HUB
            }
            backupParentRoute = SettingsHubRoute.HUB
        }
    }

    fun navigateBack() {
        when (currentRoute) {
            SettingsHubRoute.UNIT_MANAGER -> currentRoute = SettingsHubRoute.MARKET_CALC
            SettingsHubRoute.BACKUP_WIDGETS -> currentRoute = backupParentRoute
            SettingsHubRoute.APPEARANCE,
            SettingsHubRoute.MARKET_CALC,
            SettingsHubRoute.BEHAVIOR_RULES,
            SettingsHubRoute.PRIVACY_BACKUP -> {
                if (directSection != null) {
                    onDismiss()
                } else {
                    currentRoute = SettingsHubRoute.HUB
                }
            }
            SettingsHubRoute.HUB -> onDismiss()
        }
    }

    BackHandler(enabled = visible) {
        navigateBack()
    }

    val embeddedCallbacks = remember(callbacks, uiState) {
        callbacks.copy(
            onOpenBackupRestore = {
                if (uiState != null && onExportBackupJson != null && onImportBackupJson != null && onNotifyMessage != null) {
                    backupParentRoute = SettingsHubRoute.PRIVACY_BACKUP
                    currentRoute = SettingsHubRoute.BACKUP_WIDGETS
                } else {
                    callbacks.onOpenBackupRestore()
                }
            }
        )
    }

    val appearanceSummary = remember(settings) {
        val themeText = when (settings.themeMode) {
            "DARK" -> "ليلي"
            "SYSTEM" -> "تلقائي"
            else -> "نهاري"
        }
        val paletteText = az.pdr.taqdiya2.util.AppThemeCatalog.paletteTitleArabic(settings.colorPalette)
        val scalePct = resolveUiScalePercent(settings.uiScaleMode)
        val rialText = if (settings.showRial) "مع الريال" else "درهم فقط"
        "$themeText • $paletteText • $scalePct% • $rialText"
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
        val startupText = when (settings.startupTabMode) {
            "MARKET" -> "عند البائع"
            "REMEMBER_LAST" -> "آخر شاشة"
            else -> "التحضير"
        }
        val chipsText = if (settings.frequentChipsLimit == 0) "شرائح مخفية" else "${settings.frequentChipsLimit} سلعة"
        "$startupText • $chipsText • سلة ${settings.trashRetentionDays} يوم"
    }

    val privacySummary = remember(settings) {
        val eyeText = when {
            !settings.privacyMaskAmounts -> "العين معطلة"
            settings.privacyMaskPocketOnly -> "إخفاء الجيب فقط"
            else -> "إخفاء المبالغ كلها"
        }
        val pinText = if (settings.pinCode.isNotBlank()) "PIN مفعل" else "بدون PIN"
        "$eyeText • $pinText • النسخ والويدجت"
    }

    val renderSheetSurface: @Composable () -> Unit = {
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
                    // Unified Calm Top Bar
                    val routeTitle = when (currentRoute) {
                        SettingsHubRoute.HUB -> "الإعدادات"
                        SettingsHubRoute.APPEARANCE -> "المظهر والعرض"
                        SettingsHubRoute.MARKET_CALC -> "السوق والحاسبة"
                        SettingsHubRoute.BEHAVIOR_RULES -> "التحضير والجولة والمشاركة"
                        SettingsHubRoute.PRIVACY_BACKUP -> "الخصوصية والنسخ والويدجت"
                        SettingsHubRoute.UNIT_MANAGER -> "تخصيص كلمات المقادير"
                        SettingsHubRoute.BACKUP_WIDGETS -> "النسخ الاحتياطي والودجت"
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (currentRoute != SettingsHubRoute.HUB) {
                                IconButton(
                                    onClick = { navigateBack() },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("settings_back_button")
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
                                    text = routeTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (currentRoute != SettingsHubRoute.HUB && directSection == null) {
                                    Text(
                                        text = if (currentRoute == SettingsHubRoute.UNIT_MANAGER) {
                                            "الإعدادات / السوق والحاسبة"
                                        } else {
                                            "الإعدادات"
                                        },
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
                                .testTag("close_settings_sheet_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "إغلاق الإعدادات",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f),
                        thickness = 0.6.dp
                    )

                    val renderRouteContent: @Composable (SettingsHubRoute) -> Unit = { route ->
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            when (route) {
                                SettingsHubRoute.HUB -> {
                                    // Calm Quick Controls Strip
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        val nextTheme = when (settings.themeMode) {
                                            "LIGHT" -> "DARK"
                                            "DARK" -> "SYSTEM"
                                            else -> "LIGHT"
                                        }
                                        val themeLabel = when (settings.themeMode) {
                                            "DARK" -> "ليلي"
                                            "SYSTEM" -> "تلقائي"
                                            else -> "نهاري"
                                        }
                                        val themeIcon = when (settings.themeMode) {
                                            "DARK" -> Icons.Outlined.DarkMode
                                            "SYSTEM" -> Icons.Outlined.BrightnessAuto
                                            else -> Icons.Outlined.LightMode
                                        }
                                        QuickSettingPill(
                                            label = themeLabel,
                                            icon = themeIcon,
                                            active = settings.themeMode == "DARK",
                                            onClick = { callbacks.onUpdateThemeMode(nextTheme) },
                                            testTag = "quick_setting_theme",
                                            modifier = Modifier.weight(1f)
                                        )
                                        QuickSettingPill(
                                            label = if (settings.showRial) "الريال: مفعل" else "درهم فقط",
                                            icon = Icons.Outlined.Calculate,
                                            active = settings.showRial,
                                            onClick = callbacks.onToggleShowRial,
                                            testTag = "quick_setting_rial",
                                            modifier = Modifier.weight(1f)
                                        )
                                        QuickSettingPill(
                                            label = if (settings.privacyMaskAmounts) "مخفي ***" else "الأرقام ظاهرة",
                                            icon = if (settings.privacyMaskAmounts) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                            active = settings.privacyMaskAmounts,
                                            onClick = callbacks.onTogglePrivacyMask,
                                            testTag = "quick_setting_privacy",
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    SettingsGroupCard(title = "أقسام الإعدادات") {
                                        SettingsHubCategoryRow(
                                            title = "المظهر والعرض",
                                            summary = appearanceSummary,
                                            icon = Icons.Outlined.Palette,
                                            iconTint = MaterialTheme.colorScheme.primary,
                                            iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            testTag = "settings_accordion_appearance_header",
                                            onClick = { currentRoute = SettingsHubRoute.APPEARANCE }
                                        )
                                        SettingsHubDivider()
                                        SettingsHubCategoryRow(
                                            title = "السوق والحاسبة",
                                            summary = marketSummary,
                                            icon = Icons.Outlined.Calculate,
                                            iconTint = MaterialTheme.colorScheme.secondary,
                                            iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                            testTag = "settings_accordion_market_calc_header",
                                            onClick = { currentRoute = SettingsHubRoute.MARKET_CALC }
                                        )
                                        SettingsHubDivider()
                                        SettingsHubCategoryRow(
                                            title = "التحضير والجولة والمشاركة",
                                            summary = behaviorSummary,
                                            icon = Icons.Outlined.Tune,
                                            iconTint = MaterialTheme.colorScheme.tertiary,
                                            iconContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                            testTag = "settings_accordion_behavior_rules_header",
                                            onClick = { currentRoute = SettingsHubRoute.BEHAVIOR_RULES }
                                        )
                                        SettingsHubDivider()
                                        SettingsHubCategoryRow(
                                            title = "الخصوصية والنسخ والويدجت",
                                            summary = privacySummary,
                                            icon = Icons.Outlined.Security,
                                            iconTint = MaterialTheme.colorScheme.primary,
                                            iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            testTag = "settings_accordion_privacy_backup_header",
                                            onClick = { currentRoute = SettingsHubRoute.PRIVACY_BACKUP }
                                        )
                                    }

                                    if (uiState != null && onExportBackupJson != null && onImportBackupJson != null && onNotifyMessage != null) {
                                        SettingsGroupCard(title = "البيانات والشاشة الرئيسية") {
                                            SettingsHubCategoryRow(
                                                title = "النسخ الاحتياطي وودجت الشاشة",
                                                summary = "تصدير واستيراد الكناش وإدارة ودجتات الشاشة",
                                                icon = Icons.Outlined.Backup,
                                                iconTint = MaterialTheme.colorScheme.secondary,
                                                iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                testTag = "settings_hub_backup_shortcut",
                                                onClick = {
                                                    backupParentRoute = SettingsHubRoute.HUB
                                                    currentRoute = SettingsHubRoute.BACKUP_WIDGETS
                                                }
                                            )
                                        }
                                    }
                                }

                                SettingsHubRoute.APPEARANCE -> {
                                    SettingsAppearanceSectionContent(
                                        settings = settings,
                                        callbacks = embeddedCallbacks
                                    )
                                }

                                SettingsHubRoute.MARKET_CALC -> {
                                    SettingsMarketCalcSectionContent(
                                        settings = settings,
                                        callbacks = embeddedCallbacks,
                                        onOpenUnitManager = {
                                            currentRoute = SettingsHubRoute.UNIT_MANAGER
                                        }
                                    )
                                }

                                SettingsHubRoute.BEHAVIOR_RULES -> {
                                    SettingsBehaviorRulesSectionContent(
                                        settings = settings,
                                        callbacks = embeddedCallbacks
                                    )
                                }

                                SettingsHubRoute.PRIVACY_BACKUP -> {
                                    SettingsPrivacyBackupSectionContent(
                                        settings = settings,
                                        callbacks = embeddedCallbacks,
                                        onDismissSheet = onDismiss
                                    )
                                }

                                SettingsHubRoute.UNIT_MANAGER -> {
                                    SettingsUnitManagerContent(
                                        settings = settings,
                                        callbacks = embeddedCallbacks
                                    )
                                }

                                SettingsHubRoute.BACKUP_WIDGETS -> {
                                    if (uiState != null && onExportBackupJson != null && onImportBackupJson != null && onNotifyMessage != null) {
                                        BackupRestoreContent(
                                            uiState = uiState,
                                            onExportBackupJson = onExportBackupJson,
                                            onImportBackupJson = onImportBackupJson,
                                            onNotifyMessage = onNotifyMessage,
                                            onUpdateWidgetBackgroundOpacity = onUpdateWidgetBackgroundOpacity ?: {}
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                    }

                    if (reduceMotion) {
                        renderRouteContent(currentRoute)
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
                            label = "settings_hub_route_transition",
                            modifier = Modifier.weight(1f)
                        ) { route ->
                            renderRouteContent(route)
                        }
                    }
                }
            }
        }
    }

    if (reduceMotion) {
        if (visible) {
            renderSheetSurface()
        }
    } else {
        AnimatedVisibility(
            visible = visible,
            enter = slideInVertically(tween(240, easing = FastOutSlowInEasing)) { it / 12 } + fadeIn(tween(200)),
            exit = slideOutVertically(tween(190, easing = FastOutSlowInEasing)) { it / 12 } + fadeOut(tween(160))
        ) {
            renderSheetSurface()
        }
    }
}

@Composable
private fun QuickSettingPill(
    label: String,
    icon: ImageVector,
    active: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .tactilePressScale()
            .testTag(testTag),
        color = if (active) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = if (active) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
        } else {
            ambientCardBorder()
        },
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SettingsHubCategoryRow(
    title: String,
    summary: String,
    icon: ImageVector,
    iconTint: Color,
    iconContainerColor: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .tactilePressScale()
            .padding(vertical = 4.dp)
            .testTag(testTag),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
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
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = "فتح $title",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun SettingsHubDivider() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.20f),
        thickness = 0.6.dp
    )
}

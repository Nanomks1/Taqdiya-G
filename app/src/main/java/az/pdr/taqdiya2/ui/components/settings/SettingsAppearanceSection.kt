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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import az.pdr.taqdiya2.data.local.AppSettingsEntity
import az.pdr.taqdiya2.ui.theme.LocalReduceMotion
import az.pdr.taqdiya2.ui.theme.ambientCardBorder
import az.pdr.taqdiya2.ui.theme.resolveUiScalePercent
import az.pdr.taqdiya2.ui.theme.tactilePressScale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsAppearanceSectionContent(
    settings: AppSettingsEntity,
    callbacks: SettingsHubCallbacks
) {
    var showFontPreview by remember { mutableStateOf(false) }
    val reduceMotion = LocalReduceMotion.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. الإضاءة والألوان
        SettingsGroupCard(title = "الإضاءة والألوان") {
            Text(
                text = "إضاءة ومظهر الشاشة",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SettingsOptionTile(
                    title = "نهاري",
                    subtitle = "",
                    icon = Icons.Outlined.LightMode,
                    selected = settings.themeMode == "LIGHT",
                    onClick = { callbacks.onUpdateThemeMode("LIGHT") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("theme_mode_light_button")
                )
                SettingsOptionTile(
                    title = "ليلي",
                    subtitle = "",
                    icon = Icons.Outlined.DarkMode,
                    selected = settings.themeMode == "DARK",
                    onClick = { callbacks.onUpdateThemeMode("DARK") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("theme_mode_dark_button")
                )
                SettingsOptionTile(
                    title = "تلقائي",
                    subtitle = "",
                    icon = Icons.Outlined.BrightnessAuto,
                    selected = settings.themeMode == "SYSTEM",
                    onClick = { callbacks.onUpdateThemeMode("SYSTEM") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("theme_mode_system_button")
                )
            }

            SettingsSoftDivider()

            Text(
                text = "نسق الألوان",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            val normalizedPalette = az.pdr.taqdiya2.util.AppThemeCatalog.normalizePalette(settings.colorPalette)
            val palettes = listOf(
                Triple(az.pdr.taqdiya2.util.AppThemeCatalog.PALETTE_TERRACOTTA, "زمرد وعنبر", Color(0xFF0A6847) to Color(0xFFB45309)),
                Triple(az.pdr.taqdiya2.util.AppThemeCatalog.PALETTE_VIBRANT_COBALT, "ياقوتي ومرجاني", Color(0xFF1E40AF) to Color(0xFFC2410C)),
                Triple(az.pdr.taqdiya2.util.AppThemeCatalog.PALETTE_KARUI_AMBER, "كاروي الأصفر", Color(0xFF1E1E1E) to Color(0xFFE0A82E)),
                Triple(az.pdr.taqdiya2.util.AppThemeCatalog.PALETTE_KARUI_OLED, "أسود ليلي", Color(0xFF000000) to Color(0xFFF4F4F5))
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                maxItemsInEachRow = 2
            ) {
                palettes.forEach { (paletteKey, label, swatchPair) ->
                    val isSelected = normalizedPalette == paletteKey
                    val bgColor by animateColorAsState(
                        targetValue = if (isSelected) {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.78f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.36f)
                        },
                        animationSpec = tween(if (reduceMotion) 0 else 180),
                        label = "palette_bg_$paletteKey"
                    )
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { callbacks.onUpdateColorPalette(paletteKey) }
                            .tactilePressScale()
                            .testTag("color_palette_${paletteKey.lowercase()}_button"),
                        color = bgColor,
                        border = if (isSelected) {
                            BorderStroke(1.2.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f))
                        } else {
                            ambientCardBorder()
                        },
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(swatchPair.first)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(swatchPair.second)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // 2. الخط والحجم
        SettingsGroupCard(title = "الخط والحجم") {
            val currentScalePercent = resolveUiScalePercent(settings.uiScaleMode)
            val scaleDescription = when {
                currentScalePercent <= 90 -> "مدمج وصغير"
                currentScalePercent <= 97 -> "متوسط مدمج"
                currentScalePercent <= 103 -> "عادي واضح"
                currentScalePercent <= 114 -> "كبير للسوق"
                else -> "ضخم جداً"
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.FormatSize,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "حجم الخط والأزرار ($currentScalePercent%)",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (currentScalePercent != 100) {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { callbacks.onUpdateUiScaleMode("100") }
                            .testTag("ui_scale_reset_100_button"),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "إعادة لـ 100%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
                border = ambientCardBorder(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val canDecrease = currentScalePercent > 85
                        Surface(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = canDecrease) {
                                    val nextVal = when {
                                        currentScalePercent > 100 && currentScalePercent - 3 < 100 -> 100
                                        else -> (currentScalePercent - 3).coerceAtLeast(85)
                                    }
                                    callbacks.onUpdateUiScaleMode(nextVal.toString())
                                }
                                .testTag("ui_scale_decrease_button"),
                            color = if (canDecrease) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Remove,
                                    contentDescription = "تصغير الخط",
                                    tint = if (canDecrease) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                    },
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "$currentScalePercent%",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("ui_scale_percent_text")
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = scaleDescription,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }

                        val canIncrease = currentScalePercent < 122
                        Surface(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = canIncrease) {
                                    val nextVal = when {
                                        currentScalePercent < 100 && currentScalePercent + 3 > 100 -> 100
                                        else -> (currentScalePercent + 3).coerceAtMost(122)
                                    }
                                    callbacks.onUpdateUiScaleMode(nextVal.toString())
                                }
                                .testTag("ui_scale_increase_button"),
                            color = if (canIncrease) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Add,
                                    contentDescription = "تكبير الخط",
                                    tint = if (canIncrease) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                    },
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val quickStops = listOf(
                            Triple(85, "85%", "ui_scale_85_button"),
                            Triple(92, "92%", "ui_scale_92_button"),
                            Triple(100, "100%", "ui_scale_normal_button"),
                            Triple(112, "112%", "ui_scale_large_button"),
                            Triple(122, "122%", "ui_scale_xl_button")
                        )
                        quickStops.forEach { (pct, label, tag) ->
                            val isPresetSelected = currentScalePercent == pct
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { callbacks.onUpdateUiScaleMode(pct.toString()) }
                                    .testTag(tag),
                                color = if (isPresetSelected) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surface
                                },
                                border = if (isPresetSelected) {
                                    BorderStroke(1.2.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f))
                                } else {
                                    ambientCardBorder()
                                },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isPresetSelected) {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            SettingsSoftDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "نوع الخط",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { showFontPreview = !showFontPreview }
                        .testTag("toggle_font_preview_button"),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (showFontPreview) "إخفاء المعاينة" else "معاينة الخط",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.Bold
                        )
                        Icon(
                            imageVector = if (showFontPreview) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            val normalizedSelectedFont = when (settings.fontFamilyKey) {
                "CAIRO", "TAJAWAL", "CUSTOM", "" -> "IBM_PLEX"
                else -> settings.fontFamilyKey
            }
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                maxItemsInEachRow = 2
            ) {
                val fontFamilies = listOf(
                    Triple("IBM_PLEX", "IBM Plex Arabic", "واضح للأرقام"),
                    Triple("VAZIRMATN", "وزير (Vazirmatn)", "مريح للقراءة"),
                    Triple("RUBIK", "روبيك (Rubik)", "هندسي أنيق"),
                    Triple("BALOO", "Baloo Bhaijaan 2", "ودود وبارز"),
                    Triple("SYSTEM", "خط الهاتف", "أصلي")
                )
                fontFamilies.forEach { (fontKey, title, badge) ->
                    SettingsBadgeTile(
                        title = title,
                        badge = badge,
                        selected = normalizedSelectedFont == fontKey,
                        onClick = { callbacks.onUpdateFontFamilyKey(fontKey) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("font_family_${fontKey.lowercase()}_button")
                    )
                }
            }

            val renderPreviewCard: @Composable () -> Unit = {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "عادي: مطيشة وبطاطا: 12.5 درهم (250 ريال)",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Normal),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "متوسط: زيت الزيتون وأتاي: 85 درهم (1700 ريال)",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "عريض: الباقي في الجيب الآن 188.5 درهم",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            if (reduceMotion) {
                if (showFontPreview) renderPreviewCard()
            } else {
                AnimatedVisibility(
                    visible = showFontPreview,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    renderPreviewCard()
                }
            }
        }

        // 3. العرض والتفاعل
        SettingsGroupCard(title = "العرض والتفاعل") {
            SettingsSwitchRow(
                title = "إظهار الريال بجانب الدرهم",
                subtitle = "1 درهم = 20 ريال",
                checked = settings.showRial,
                onToggle = callbacks.onToggleShowRial,
                testTag = "toggle_show_rial_card"
            )

            SettingsSoftDivider()

            Text(
                text = "المؤثرات الحركية وسرعة الانتقال",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            val isAnimOff = settings.animationMode == "OFF"
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SettingsBadgeTile(
                    title = "خفيفة وسريعة",
                    badge = "موصى به",
                    selected = !isAnimOff,
                    onClick = { callbacks.onUpdateAnimationMode("LIGHT") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("anim_mode_light_button")
                )
                SettingsBadgeTile(
                    title = "إطفاء الحركات",
                    badge = "فوري",
                    selected = isAnimOff,
                    onClick = { callbacks.onUpdateAnimationMode("OFF") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("anim_mode_off_button")
                )
            }

            SettingsSoftDivider()

            SettingsSwitchRow(
                title = "اهتزاز اللمس",
                subtitle = "",
                checked = settings.hapticFeedbackEnabled,
                onToggle = callbacks.onToggleHapticFeedbackEnabled,
                testTag = "toggle_haptic_feedback"
            )
        }
    }
}

package az.pdr.taqdiya2.widget

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import az.pdr.taqdiya2.R
import az.pdr.taqdiya2.util.AppThemeCatalog
import az.pdr.taqdiya2.util.WidgetSortHelper

data class WidgetPalette(
    val isDark: Boolean,
    val isCobalt: Boolean,
    val rootBgFillColor: Int,
    val rootBgStrokeColor: Int,
    val innerCardBackgroundRes: Int,
    val primaryButtonBackgroundRes: Int,
    val subtleButtonBackgroundRes: Int,
    val titleColor: Int,
    val secondaryTextColor: Int,
    val primaryAccentColor: Int,
    val highlightAmountColor: Int,
    val onPrimaryAccentColor: Int,
    val positiveColor: Int,
    val negativeColor: Int,
    val warningColor: Int,
    val progressTrackColor: Int,
    val progressFillColor: Int
)

object WidgetThemeHelper {

    fun resolvePalette(
        context: Context,
        themeMode: String,
        colorPalette: String
    ): WidgetPalette {
        val isSystemNight = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val normalizedPalette = AppThemeCatalog.normalizePalette(colorPalette)
        val isDark = when (themeMode) {
            "DARK" -> true
            "SYSTEM" -> isSystemNight
            else -> AppThemeCatalog.isDarkFirstPalette(normalizedPalette)
        }

        return when (normalizedPalette) {
            AppThemeCatalog.PALETTE_KARUI_AMBER -> {
                if (isDark) {
                    WidgetPalette(
                        isDark = true,
                        isCobalt = false,
                        rootBgFillColor = Color.parseColor("#1E1E1E"),
                        rootBgStrokeColor = Color.parseColor("#5C4920"),
                        innerCardBackgroundRes = R.drawable.widget_inner_karui_amber,
                        primaryButtonBackgroundRes = R.drawable.widget_btn_karui_amber,
                        subtleButtonBackgroundRes = R.drawable.widget_btn_subtle_dark,
                        titleColor = Color.parseColor("#F4EBD0"),
                        secondaryTextColor = Color.parseColor("#B4A98C"),
                        primaryAccentColor = Color.parseColor("#E0A82E"),
                        highlightAmountColor = Color.parseColor("#E0A82E"),
                        onPrimaryAccentColor = Color.parseColor("#1E1E1E"),
                        positiveColor = Color.parseColor("#7BC96F"),
                        negativeColor = Color.parseColor("#F87171"),
                        warningColor = Color.parseColor("#F59E0B"),
                        progressTrackColor = Color.parseColor("#333333"),
                        progressFillColor = Color.parseColor("#E0A82E")
                    )
                } else {
                    WidgetPalette(
                        isDark = false,
                        isCobalt = false,
                        rootBgFillColor = Color.parseColor("#FBF6EA"),
                        rootBgStrokeColor = Color.parseColor("#D9CCA8"),
                        innerCardBackgroundRes = R.drawable.widget_inner_emerald_light,
                        primaryButtonBackgroundRes = R.drawable.widget_btn_karui_amber,
                        subtleButtonBackgroundRes = R.drawable.widget_btn_subtle_light,
                        titleColor = Color.parseColor("#1E1E1E"),
                        secondaryTextColor = Color.parseColor("#6B5F47"),
                        primaryAccentColor = Color.parseColor("#9C6B00"),
                        highlightAmountColor = Color.parseColor("#9C6B00"),
                        onPrimaryAccentColor = Color.parseColor("#1E1E1E"),
                        positiveColor = Color.parseColor("#1E7B43"),
                        negativeColor = Color.parseColor("#B91C1C"),
                        warningColor = Color.parseColor("#B45309"),
                        progressTrackColor = Color.parseColor("#EFE6CE"),
                        progressFillColor = Color.parseColor("#9C6B00")
                    )
                }
            }

            AppThemeCatalog.PALETTE_KARUI_OLED -> {
                if (isDark) {
                    WidgetPalette(
                        isDark = true,
                        isCobalt = false,
                        rootBgFillColor = Color.parseColor("#000000"),
                        rootBgStrokeColor = Color.parseColor("#2E2E32"),
                        innerCardBackgroundRes = R.drawable.widget_inner_karui_oled,
                        primaryButtonBackgroundRes = R.drawable.widget_btn_karui_oled,
                        subtleButtonBackgroundRes = R.drawable.widget_btn_subtle_dark,
                        titleColor = Color.parseColor("#F4F4F5"),
                        secondaryTextColor = Color.parseColor("#A1A1AA"),
                        primaryAccentColor = Color.parseColor("#F4F4F5"),
                        highlightAmountColor = Color.parseColor("#FBBF24"),
                        onPrimaryAccentColor = Color.parseColor("#000000"),
                        positiveColor = Color.parseColor("#4ADE80"),
                        negativeColor = Color.parseColor("#F87171"),
                        warningColor = Color.parseColor("#FBBF24"),
                        progressTrackColor = Color.parseColor("#1C1C1F"),
                        progressFillColor = Color.parseColor("#F4F4F5")
                    )
                } else {
                    WidgetPalette(
                        isDark = false,
                        isCobalt = false,
                        rootBgFillColor = Color.parseColor("#FFFFFF"),
                        rootBgStrokeColor = Color.parseColor("#E4E4E7"),
                        innerCardBackgroundRes = R.drawable.widget_inner_cobalt_light,
                        primaryButtonBackgroundRes = R.drawable.widget_btn_cobalt_light,
                        subtleButtonBackgroundRes = R.drawable.widget_btn_subtle_light,
                        titleColor = Color.parseColor("#09090B"),
                        secondaryTextColor = Color.parseColor("#52525B"),
                        primaryAccentColor = Color.parseColor("#18181B"),
                        highlightAmountColor = Color.parseColor("#92400E"),
                        onPrimaryAccentColor = Color.parseColor("#FFFFFF"),
                        positiveColor = Color.parseColor("#047857"),
                        negativeColor = Color.parseColor("#B91C1C"),
                        warningColor = Color.parseColor("#B45309"),
                        progressTrackColor = Color.parseColor("#E4E4E7"),
                        progressFillColor = Color.parseColor("#18181B")
                    )
                }
            }

            AppThemeCatalog.PALETTE_VIBRANT_COBALT -> if (isDark) {
                WidgetPalette(
                    isDark = true,
                    isCobalt = true,
                    rootBgFillColor = Color.parseColor("#141E33"),
                    rootBgStrokeColor = Color.parseColor("#263656"),
                    innerCardBackgroundRes = R.drawable.widget_inner_cobalt_dark,
                    primaryButtonBackgroundRes = R.drawable.widget_btn_cobalt_dark,
                    subtleButtonBackgroundRes = R.drawable.widget_btn_subtle_dark,
                    titleColor = Color.parseColor("#F8FAFC"),
                    secondaryTextColor = Color.parseColor("#94A3B8"),
                    primaryAccentColor = Color.parseColor("#60A5FA"),
                    highlightAmountColor = Color.parseColor("#FB923C"),
                    onPrimaryAccentColor = Color.parseColor("#F8FAFC"),
                    positiveColor = Color.parseColor("#34D399"),
                    negativeColor = Color.parseColor("#F87171"),
                    warningColor = Color.parseColor("#FBBF24"),
                    progressTrackColor = Color.parseColor("#263656"),
                    progressFillColor = Color.parseColor("#60A5FA")
                )
            } else {
                WidgetPalette(
                    isDark = false,
                    isCobalt = true,
                    rootBgFillColor = Color.parseColor("#FFFFFF"),
                    rootBgStrokeColor = Color.parseColor("#E1E8F5"),
                    innerCardBackgroundRes = R.drawable.widget_inner_cobalt_light,
                    primaryButtonBackgroundRes = R.drawable.widget_btn_cobalt_light,
                    subtleButtonBackgroundRes = R.drawable.widget_btn_subtle_light,
                    titleColor = Color.parseColor("#0F172A"),
                    secondaryTextColor = Color.parseColor("#475569"),
                    primaryAccentColor = Color.parseColor("#1E40AF"),
                    highlightAmountColor = Color.parseColor("#C2410C"),
                    onPrimaryAccentColor = Color.parseColor("#FFFFFF"),
                    positiveColor = Color.parseColor("#047857"),
                    negativeColor = Color.parseColor("#B91C1C"),
                    warningColor = Color.parseColor("#B45309"),
                    progressTrackColor = Color.parseColor("#DCE5F5"),
                    progressFillColor = Color.parseColor("#1E40AF")
                )
            }

            else -> if (isDark) {
                WidgetPalette(
                    isDark = true,
                    isCobalt = false,
                    rootBgFillColor = Color.parseColor("#14211C"),
                    rootBgStrokeColor = Color.parseColor("#253B32"),
                    innerCardBackgroundRes = R.drawable.widget_inner_emerald_dark,
                    primaryButtonBackgroundRes = R.drawable.widget_btn_emerald_dark,
                    subtleButtonBackgroundRes = R.drawable.widget_btn_subtle_dark,
                    titleColor = Color.parseColor("#ECFDF5"),
                    secondaryTextColor = Color.parseColor("#94B0A3"),
                    primaryAccentColor = Color.parseColor("#34D399"),
                    highlightAmountColor = Color.parseColor("#FBBF24"),
                    onPrimaryAccentColor = Color.parseColor("#ECFDF5"),
                    positiveColor = Color.parseColor("#34D399"),
                    negativeColor = Color.parseColor("#F87171"),
                    warningColor = Color.parseColor("#FBBF24"),
                    progressTrackColor = Color.parseColor("#253B32"),
                    progressFillColor = Color.parseColor("#34D399")
                )
            } else {
                WidgetPalette(
                    isDark = false,
                    isCobalt = false,
                    rootBgFillColor = Color.parseColor("#FFFFFF"),
                    rootBgStrokeColor = Color.parseColor("#DCE6E0"),
                    innerCardBackgroundRes = R.drawable.widget_inner_emerald_light,
                    primaryButtonBackgroundRes = R.drawable.widget_btn_emerald_light,
                    subtleButtonBackgroundRes = R.drawable.widget_btn_subtle_light,
                    titleColor = Color.parseColor("#0F1F18"),
                    secondaryTextColor = Color.parseColor("#4E655B"),
                    primaryAccentColor = Color.parseColor("#0A6847"),
                    highlightAmountColor = Color.parseColor("#B45309"),
                    onPrimaryAccentColor = Color.parseColor("#FFFFFF"),
                    positiveColor = Color.parseColor("#047857"),
                    negativeColor = Color.parseColor("#B91C1C"),
                    warningColor = Color.parseColor("#B45309"),
                    progressTrackColor = Color.parseColor("#D6E4DD"),
                    progressFillColor = Color.parseColor("#0A6847")
                )
            }
        }
    }

    /**
     * Generates a rounded-rectangle widget backdrop bitmap supporting exact opacity presets (100/75/45/15)
     * while preserving crisp rounded corners and hairline border across all Android launchers.
     */
    fun createRoundedBackgroundBitmap(
        widthPx: Int = 600,
        heightPx: Int = 400,
        cornerRadiusPx: Float = 44f,
        fillColor: Int,
        strokeColor: Int,
        opacityPercent: Int = 100
    ): Bitmap {
        val safeW = widthPx.coerceAtLeast(120)
        val safeH = heightPx.coerceAtLeast(120)
        val clampedOpacity = WidgetSortHelper.normalizeOpacity(opacityPercent)
        val fillAlpha = ((clampedOpacity / 100f) * 255f).toInt().coerceIn(0, 255)
        val strokeAlpha = ((clampedOpacity / 100f) * 220f).toInt().coerceIn(40, 255)

        val bitmap = Bitmap.createBitmap(safeW, safeH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val strokeW = 2.4f
        val inset = strokeW / 2f
        val rect = RectF(inset, inset, safeW - inset, safeH - inset)

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.argb(
                fillAlpha,
                Color.red(fillColor),
                Color.green(fillColor),
                Color.blue(fillColor)
            )
        }
        canvas.drawRoundRect(rect, cornerRadiusPx, cornerRadiusPx, fillPaint)

        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = strokeW
            color = Color.argb(
                strokeAlpha,
                Color.red(strokeColor),
                Color.green(strokeColor),
                Color.blue(strokeColor)
            )
        }
        canvas.drawRoundRect(rect, cornerRadiusPx, cornerRadiusPx, strokePaint)
        return bitmap
    }

    /**
     * Draws a crisp rounded progress bar bitmap compatible across all Android API levels in RemoteViews.
     * Supports RTL progress fill (fills from trailing/right edge in RTL so progress feels natural in Arabic).
     */
    fun createProgressBitmap(
        widthPx: Int = 360,
        heightPx: Int = 14,
        progressFraction: Float,
        trackColor: Int,
        fillColor: Int,
        rtl: Boolean = true
    ): Bitmap {
        val safeW = widthPx.coerceAtLeast(32)
        val safeH = heightPx.coerceAtLeast(6)
        val clamped = progressFraction.coerceIn(0f, 1f)
        val bitmap = Bitmap.createBitmap(safeW, safeH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val radius = safeH / 2f

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = trackColor
        canvas.drawRoundRect(RectF(0f, 0f, safeW.toFloat(), safeH.toFloat()), radius, radius, paint)

        if (clamped > 0.01f) {
            val fillWidth = (safeW * clamped).coerceAtLeast(safeH.toFloat())
            paint.color = fillColor
            val rect = if (rtl) {
                RectF(safeW - fillWidth, 0f, safeW.toFloat(), safeH.toFloat())
            } else {
                RectF(0f, 0f, fillWidth, safeH.toFloat())
            }
            canvas.drawRoundRect(rect, radius, radius, paint)
        }
        return bitmap
    }
}

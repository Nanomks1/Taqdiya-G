package az.pdr.taqdiya2.widget

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import az.pdr.taqdiya2.R

data class WidgetPalette(
    val isDark: Boolean,
    val isCobalt: Boolean,
    val rootBackgroundRes: Int,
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
        val isDark = when (themeMode) {
            "DARK" -> true
            "SYSTEM" -> isSystemNight
            else -> false
        }
        val isCobalt = colorPalette == "VIBRANT_COBALT"

        return when {
            isCobalt && isDark -> WidgetPalette(
                isDark = true,
                isCobalt = true,
                rootBackgroundRes = R.drawable.widget_bg_cobalt_dark,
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

            isCobalt && !isDark -> WidgetPalette(
                isDark = false,
                isCobalt = true,
                rootBackgroundRes = R.drawable.widget_bg_cobalt_light,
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

            !isCobalt && isDark -> WidgetPalette(
                isDark = true,
                isCobalt = false,
                rootBackgroundRes = R.drawable.widget_bg_emerald_dark,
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

            else -> WidgetPalette(
                isDark = false,
                isCobalt = false,
                rootBackgroundRes = R.drawable.widget_bg_emerald_light,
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

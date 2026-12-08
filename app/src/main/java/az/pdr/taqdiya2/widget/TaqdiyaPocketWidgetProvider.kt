package az.pdr.taqdiya2.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import az.pdr.taqdiya2.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class TaqdiyaPocketWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateWidgetsInternal(context.applicationContext, appWidgetManager, appWidgetIds)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            WidgetContracts.ACTION_REFRESH_ALL_WIDGETS,
            Intent.ACTION_CONFIGURATION_CHANGED -> {
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val appContext = context.applicationContext
                        val manager = AppWidgetManager.getInstance(appContext)
                        val ids = manager.getAppWidgetIds(
                            ComponentName(appContext, TaqdiyaPocketWidgetProvider::class.java)
                        )
                        if (ids.isNotEmpty()) {
                            updateWidgetsInternal(appContext, manager, ids)
                        }
                    } finally {
                        pendingResult.finish()
                    }
                }
            }

            WidgetContracts.ACTION_TOGGLE_PRIVACY_MASK -> {
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        WidgetDataHelper.togglePrivacyMaskFromWidget(context.applicationContext)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }

    companion object {
        fun requestWidgetUpdate(context: Context) {
            CoroutineScope(Dispatchers.IO).launch {
                val appContext = context.applicationContext
                val manager = AppWidgetManager.getInstance(appContext)
                val ids = manager.getAppWidgetIds(
                    ComponentName(appContext, TaqdiyaPocketWidgetProvider::class.java)
                )
                if (ids.isNotEmpty()) {
                    updateWidgetsInternal(appContext, manager, ids)
                }
            }
        }

        private suspend fun updateWidgetsInternal(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val snapshot = WidgetDataHelper.loadSnapshot(context)
            val palette = WidgetThemeHelper.resolvePalette(
                context = context,
                themeMode = snapshot.settings.themeMode,
                colorPalette = snapshot.settings.colorPalette
            )
            val bgBitmap = WidgetThemeHelper.createRoundedBackgroundBitmap(
                widthPx = 360,
                heightPx = 360,
                fillColor = palette.rootBgFillColor,
                strokeColor = palette.rootBgStrokeColor,
                opacityPercent = snapshot.settings.widgetBackgroundOpacity
            )

            val pocketValue = WidgetDataHelper.formatPocketPrimary(snapshot)
            val pocketRial = WidgetDataHelper.formatPocketRialOrHint(snapshot)

            val progressColor = when {
                snapshot.spentRatio >= 0.90f -> palette.negativeColor
                snapshot.spentRatio >= 0.75f -> palette.warningColor
                else -> palette.progressFillColor
            }
            val progressBitmap = WidgetThemeHelper.createProgressBitmap(
                widthPx = 280,
                heightPx = 12,
                progressFraction = if (snapshot.initialPocketDirhams > 0.0) snapshot.spentRatio else 0f,
                trackColor = palette.progressTrackColor,
                fillColor = progressColor
            )

            val openBudgetPendingIntent = WidgetContracts.createOpenAppPendingIntent(
                context = context,
                requestCode = 2001,
                destination = WidgetContracts.DEST_POCKET_BUDGET
            )
            val openExpensePendingIntent = WidgetContracts.createOpenAppPendingIntent(
                context = context,
                requestCode = 2002,
                destination = WidgetContracts.DEST_PASSING_EXPENSE
            )

            val togglePrivacyIntent = Intent(context, TaqdiyaPocketWidgetProvider::class.java).apply {
                action = WidgetContracts.ACTION_TOGGLE_PRIVACY_MASK
            }
            val togglePrivacyPendingIntent = PendingIntent.getBroadcast(
                context,
                2003,
                togglePrivacyIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            for (widgetId in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_taqdiya_pocket)

                views.setImageViewBitmap(R.id.pocket_widget_bg_image, bgBitmap)
                views.setInt(R.id.pocket_widget_privacy_btn, "setBackgroundResource", palette.subtleButtonBackgroundRes)
                views.setInt(R.id.pocket_widget_expense_btn, "setBackgroundResource", palette.primaryButtonBackgroundRes)

                views.setTextColor(R.id.pocket_widget_label, palette.secondaryTextColor)
                views.setTextColor(R.id.pocket_widget_value, palette.highlightAmountColor)
                views.setTextColor(R.id.pocket_widget_rial, palette.secondaryTextColor)
                views.setTextColor(R.id.pocket_widget_expense_label, palette.onPrimaryAccentColor)

                views.setImageViewResource(
                    R.id.pocket_widget_privacy_icon,
                    if (snapshot.settings.privacyMaskAmounts) R.drawable.ic_widget_eye_off else R.drawable.ic_widget_eye_open
                )
                views.setInt(R.id.pocket_widget_privacy_icon, "setColorFilter", palette.titleColor)
                views.setInt(R.id.pocket_widget_expense_icon, "setColorFilter", palette.onPrimaryAccentColor)

                views.setTextViewText(R.id.pocket_widget_value, pocketValue)
                views.setTextViewText(R.id.pocket_widget_rial, pocketRial)

                if (snapshot.initialPocketDirhams > 0.0 && !snapshot.settings.privacyMaskAmounts) {
                    views.setViewVisibility(R.id.pocket_widget_progress_img, View.VISIBLE)
                    views.setImageViewBitmap(R.id.pocket_widget_progress_img, progressBitmap)
                } else {
                    views.setViewVisibility(R.id.pocket_widget_progress_img, View.GONE)
                }

                views.setOnClickPendingIntent(R.id.pocket_widget_balance_area, openBudgetPendingIntent)
                views.setOnClickPendingIntent(R.id.pocket_widget_privacy_btn, togglePrivacyPendingIntent)
                views.setOnClickPendingIntent(R.id.pocket_widget_expense_btn, openExpensePendingIntent)

                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }
    }
}

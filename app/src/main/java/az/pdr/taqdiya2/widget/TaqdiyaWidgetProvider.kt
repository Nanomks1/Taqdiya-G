package az.pdr.taqdiya2.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.View
import android.widget.RemoteViews
import az.pdr.taqdiya2.R
import az.pdr.taqdiya2.util.WidgetSortHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class TaqdiyaWidgetProvider : AppWidgetProvider() {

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
        val action = intent.action ?: return
        when (action) {
            WidgetContracts.ACTION_REFRESH_ALL_WIDGETS,
            Intent.ACTION_CONFIGURATION_CHANGED -> {
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val appContext = context.applicationContext
                        val manager = AppWidgetManager.getInstance(appContext)
                        val ids = manager.getAppWidgetIds(
                            ComponentName(appContext, TaqdiyaWidgetProvider::class.java)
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

            WidgetContracts.ACTION_CYCLE_WIDGET_SORT -> {
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        WidgetDataHelper.cycleWidgetSortMode(context.applicationContext)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }

            WidgetContracts.ACTION_WIDGET_ITEM_ACTION -> {
                val subaction = intent.getStringExtra(WidgetContracts.EXTRA_WIDGET_ITEM_SUBACTION)
                    ?: WidgetContracts.SUBACTION_OPEN
                val appContext = context.applicationContext
                if (subaction == WidgetContracts.SUBACTION_CHECK_OFF) {
                    val itemId = intent.getLongExtra(WidgetContracts.EXTRA_ITEM_ID, -1L)
                    if (itemId > 0L) {
                        val pendingResult = goAsync()
                        CoroutineScope(Dispatchers.IO).launch {
                            try {
                                WidgetDataHelper.checkOffItemFromWidget(appContext, itemId)
                            } finally {
                                pendingResult.finish()
                            }
                        }
                    }
                } else {
                    val vendorId = intent.getLongExtra(WidgetContracts.EXTRA_VENDOR_ID, -1L)
                    appContext.startActivity(
                        WidgetContracts.createOpenAppIntent(
                            context = appContext,
                            destination = WidgetContracts.DEST_AT_VENDOR,
                            vendorId = vendorId
                        )
                    )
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
                    ComponentName(appContext, TaqdiyaWidgetProvider::class.java)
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
                widthPx = 600,
                heightPx = 420,
                fillColor = palette.rootBgFillColor,
                strokeColor = palette.rootBgStrokeColor,
                opacityPercent = snapshot.settings.widgetBackgroundOpacity
            )

            val pocketValueText = WidgetDataHelper.formatPocketPrimary(snapshot)
            val pocketRialText = WidgetDataHelper.formatPocketRialOrHint(snapshot)
            val missingCount = snapshot.missingItems.size
            val sortLabel = WidgetSortHelper.labelArabic(snapshot.settings.widgetSortMode)
            val badgeText = "• $missingCount ($sortLabel)"

            val progressColor = when {
                snapshot.spentRatio >= 0.90f -> palette.negativeColor
                snapshot.spentRatio >= 0.75f -> palette.warningColor
                else -> palette.progressFillColor
            }
            val progressBitmap = WidgetThemeHelper.createProgressBitmap(
                progressFraction = if (snapshot.initialPocketDirhams > 0.0) snapshot.spentRatio else 0f,
                trackColor = palette.progressTrackColor,
                fillColor = progressColor
            )

            val openHomePendingIntent = WidgetContracts.createOpenAppPendingIntent(
                context = context,
                requestCode = 1001,
                destination = WidgetContracts.DEST_HOME_PREP
            )
            val openQuickAddPendingIntent = WidgetContracts.createOpenAppPendingIntent(
                context = context,
                requestCode = 1003,
                destination = WidgetContracts.DEST_QUICK_ADD
            )
            val openBudgetPendingIntent = WidgetContracts.createOpenAppPendingIntent(
                context = context,
                requestCode = 1004,
                destination = WidgetContracts.DEST_POCKET_BUDGET
            )

            val refreshIntent = Intent(context, TaqdiyaWidgetProvider::class.java).apply {
                action = WidgetContracts.ACTION_REFRESH_ALL_WIDGETS
            }
            val refreshPendingIntent = PendingIntent.getBroadcast(
                context,
                1002,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val togglePrivacyIntent = Intent(context, TaqdiyaWidgetProvider::class.java).apply {
                action = WidgetContracts.ACTION_TOGGLE_PRIVACY_MASK
            }
            val togglePrivacyPendingIntent = PendingIntent.getBroadcast(
                context,
                1005,
                togglePrivacyIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val cycleSortIntent = Intent(context, TaqdiyaWidgetProvider::class.java).apply {
                action = WidgetContracts.ACTION_CYCLE_WIDGET_SORT
            }
            val cycleSortPendingIntent = PendingIntent.getBroadcast(
                context,
                1007,
                cycleSortIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val itemRowTemplateIntent = Intent(context, TaqdiyaWidgetProvider::class.java).apply {
                action = WidgetContracts.ACTION_WIDGET_ITEM_ACTION
            }
            val itemRowTemplatePendingIntent = PendingIntent.getBroadcast(
                context,
                1006,
                itemRowTemplateIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            )

            for (widgetId in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_taqdiya_home)

                views.setImageViewBitmap(R.id.widget_root_bg_image, bgBitmap)
                views.setInt(R.id.widget_pocket_card, "setBackgroundResource", palette.innerCardBackgroundRes)
                views.setInt(R.id.widget_sort_btn, "setBackgroundResource", palette.subtleButtonBackgroundRes)
                views.setInt(R.id.widget_privacy_btn, "setBackgroundResource", palette.subtleButtonBackgroundRes)
                views.setInt(R.id.widget_refresh_btn, "setBackgroundResource", palette.subtleButtonBackgroundRes)
                views.setInt(R.id.widget_quick_add_btn, "setBackgroundResource", palette.primaryButtonBackgroundRes)

                views.setTextColor(R.id.widget_title, palette.titleColor)
                views.setTextColor(R.id.widget_missing_badge, palette.primaryAccentColor)
                views.setTextViewText(R.id.widget_missing_badge, badgeText)

                views.setInt(R.id.widget_sort_icon, "setColorFilter", palette.primaryAccentColor)
                views.setImageViewResource(
                    R.id.widget_privacy_icon,
                    if (snapshot.settings.privacyMaskAmounts) R.drawable.ic_widget_eye_off else R.drawable.ic_widget_eye_open
                )
                views.setInt(R.id.widget_privacy_icon, "setColorFilter", palette.titleColor)
                views.setInt(R.id.widget_refresh_icon, "setColorFilter", palette.titleColor)
                views.setInt(R.id.widget_quick_add_icon, "setColorFilter", palette.onPrimaryAccentColor)
                views.setTextColor(R.id.widget_quick_add_label, palette.onPrimaryAccentColor)

                views.setTextColor(R.id.widget_pocket_label, palette.secondaryTextColor)
                views.setTextColor(R.id.widget_pocket_value, palette.highlightAmountColor)
                views.setTextColor(R.id.widget_pocket_rial, palette.secondaryTextColor)
                views.setTextViewText(R.id.widget_pocket_value, pocketValueText)
                views.setTextViewText(R.id.widget_pocket_rial, pocketRialText)

                if (snapshot.initialPocketDirhams > 0.0 && !snapshot.settings.privacyMaskAmounts) {
                    views.setViewVisibility(R.id.widget_pocket_progress_img, View.VISIBLE)
                    views.setImageViewBitmap(R.id.widget_pocket_progress_img, progressBitmap)
                } else {
                    views.setViewVisibility(R.id.widget_pocket_progress_img, View.GONE)
                }

                views.setTextColor(R.id.widget_missing_empty, palette.secondaryTextColor)

                val serviceIntent = Intent(context, TaqdiyaMissingListService::class.java).apply {
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                    data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
                }
                views.setRemoteAdapter(R.id.widget_missing_list, serviceIntent)
                views.setEmptyView(R.id.widget_missing_list, R.id.widget_missing_empty)
                views.setPendingIntentTemplate(R.id.widget_missing_list, itemRowTemplatePendingIntent)

                views.setOnClickPendingIntent(R.id.widget_header_open_app, openHomePendingIntent)
                views.setOnClickPendingIntent(R.id.widget_pocket_card, openBudgetPendingIntent)
                views.setOnClickPendingIntent(R.id.widget_quick_add_btn, openQuickAddPendingIntent)
                views.setOnClickPendingIntent(R.id.widget_sort_btn, cycleSortPendingIntent)
                views.setOnClickPendingIntent(R.id.widget_refresh_btn, refreshPendingIntent)
                views.setOnClickPendingIntent(R.id.widget_privacy_btn, togglePrivacyPendingIntent)
                views.setOnClickPendingIntent(R.id.widget_missing_empty, openQuickAddPendingIntent)

                appWidgetManager.updateAppWidget(widgetId, views)
                appWidgetManager.notifyAppWidgetViewDataChanged(widgetId, R.id.widget_missing_list)
            }
        }
    }
}

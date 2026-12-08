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

class TaqdiyaQuickActionsWidgetProvider : AppWidgetProvider() {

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
                            ComponentName(appContext, TaqdiyaQuickActionsWidgetProvider::class.java)
                        )
                        if (ids.isNotEmpty()) {
                            updateWidgetsInternal(appContext, manager, ids)
                        }
                    } finally {
                        pendingResult.finish()
                    }
                }
            }

            WidgetContracts.ACTION_TOGGLE_DICT_ITEM -> {
                val dictId = intent.getLongExtra(WidgetContracts.EXTRA_DICT_ITEM_ID, -1L)
                if (dictId > 0L) {
                    val pendingResult = goAsync()
                    CoroutineScope(Dispatchers.IO).launch {
                        try {
                            WidgetDataHelper.toggleDictItemFromWidget(context.applicationContext, dictId)
                        } finally {
                            pendingResult.finish()
                        }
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
                    ComponentName(appContext, TaqdiyaQuickActionsWidgetProvider::class.java)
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
                heightPx = 300,
                fillColor = palette.rootBgFillColor,
                strokeColor = palette.rootBgStrokeColor,
                opacityPercent = snapshot.settings.widgetBackgroundOpacity
            )

            val addItemPI = WidgetContracts.createOpenAppPendingIntent(
                context, 3001, WidgetContracts.DEST_QUICK_ADD
            )
            val expensePI = WidgetContracts.createOpenAppPendingIntent(
                context, 3002, WidgetContracts.DEST_PASSING_EXPENSE
            )
            val vendorPI = WidgetContracts.createOpenAppPendingIntent(
                context, 3003, WidgetContracts.DEST_AT_VENDOR
            )
            val pocketPI = WidgetContracts.createOpenAppPendingIntent(
                context, 3004, WidgetContracts.DEST_POCKET_BUDGET
            )

            val chipIds = listOf(
                R.id.quick_chip_0,
                R.id.quick_chip_1,
                R.id.quick_chip_2,
                R.id.quick_chip_3
            )
            val chips = snapshot.quickDictChips.take(4)

            for (widgetId in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_taqdiya_quick_actions)

                views.setImageViewBitmap(R.id.quick_widget_bg_image, bgBitmap)
                views.setInt(R.id.quick_btn_add_item, "setBackgroundResource", palette.primaryButtonBackgroundRes)
                views.setInt(R.id.quick_btn_expense, "setBackgroundResource", palette.subtleButtonBackgroundRes)
                views.setInt(R.id.quick_btn_vendor, "setBackgroundResource", palette.subtleButtonBackgroundRes)
                views.setInt(R.id.quick_btn_pocket, "setBackgroundResource", palette.subtleButtonBackgroundRes)

                views.setInt(R.id.quick_icon_add_item, "setColorFilter", palette.onPrimaryAccentColor)
                views.setTextColor(R.id.quick_label_add_item, palette.onPrimaryAccentColor)

                views.setInt(R.id.quick_icon_expense, "setColorFilter", palette.highlightAmountColor)
                views.setTextColor(R.id.quick_label_expense, palette.titleColor)

                views.setInt(R.id.quick_icon_vendor, "setColorFilter", palette.primaryAccentColor)
                views.setTextColor(R.id.quick_label_vendor, palette.titleColor)

                views.setInt(R.id.quick_icon_pocket, "setColorFilter", palette.positiveColor)
                views.setTextColor(R.id.quick_label_pocket, palette.titleColor)

                views.setTextColor(R.id.quick_dict_section_title, palette.secondaryTextColor)

                views.setOnClickPendingIntent(R.id.quick_btn_add_item, addItemPI)
                views.setOnClickPendingIntent(R.id.quick_btn_expense, expensePI)
                views.setOnClickPendingIntent(R.id.quick_btn_vendor, vendorPI)
                views.setOnClickPendingIntent(R.id.quick_btn_pocket, pocketPI)

                views.setViewVisibility(R.id.quick_dict_row_1, if (chips.isEmpty()) View.GONE else View.VISIBLE)
                views.setViewVisibility(R.id.quick_dict_row_2, if (chips.size <= 2) View.GONE else View.VISIBLE)

                for (i in chipIds.indices) {
                    val viewId = chipIds[i]
                    val chip = chips.getOrNull(i)
                    if (chip == null) {
                        views.setViewVisibility(viewId, View.INVISIBLE)
                    } else {
                        views.setViewVisibility(viewId, View.VISIBLE)
                        val prefix = if (chip.isInActiveMissingList) "✓ " else "+ "
                        views.setTextViewText(viewId, "$prefix${chip.name}")
                        if (chip.isInActiveMissingList) {
                            views.setInt(viewId, "setBackgroundResource", palette.primaryButtonBackgroundRes)
                            views.setTextColor(viewId, palette.onPrimaryAccentColor)
                        } else {
                            views.setInt(viewId, "setBackgroundResource", palette.innerCardBackgroundRes)
                            views.setTextColor(viewId, palette.titleColor)
                        }
                        val toggleIntent = Intent(context, TaqdiyaQuickActionsWidgetProvider::class.java).apply {
                            action = WidgetContracts.ACTION_TOGGLE_DICT_ITEM
                            putExtra(WidgetContracts.EXTRA_DICT_ITEM_ID, chip.dictId)
                        }
                        val togglePI = PendingIntent.getBroadcast(
                            context,
                            3100 + i,
                            toggleIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                        views.setOnClickPendingIntent(viewId, togglePI)
                    }
                }

                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }
    }
}

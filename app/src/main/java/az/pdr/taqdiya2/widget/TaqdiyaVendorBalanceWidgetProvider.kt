package az.pdr.taqdiya2.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.RemoteViews
import az.pdr.taqdiya2.R
import az.pdr.taqdiya2.util.CurrencyFormatter
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class TaqdiyaVendorBalanceWidgetProvider : AppWidgetProvider() {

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
        if (
            intent.action == WidgetContracts.ACTION_REFRESH_ALL_WIDGETS ||
            intent.action == Intent.ACTION_CONFIGURATION_CHANGED
        ) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val appContext = context.applicationContext
                    val manager = AppWidgetManager.getInstance(appContext)
                    val ids = manager.getAppWidgetIds(
                        ComponentName(appContext, TaqdiyaVendorBalanceWidgetProvider::class.java)
                    )
                    if (ids.isNotEmpty()) {
                        updateWidgetsInternal(appContext, manager, ids)
                    }
                } finally {
                    pendingResult.finish()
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
                    ComponentName(appContext, TaqdiyaVendorBalanceWidgetProvider::class.java)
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
                heightPx = 340,
                fillColor = palette.rootBgFillColor,
                strokeColor = palette.rootBgStrokeColor,
                opacityPercent = snapshot.settings.widgetBackgroundOpacity
            )

            val netBalance = snapshot.netVendorBalanceDirhams
            val (summaryText, summaryColor) = when {
                snapshot.settings.privacyMaskAmounts ->
                    "الصافي: *** درهم (${snapshot.vendorsWithPendingBalance.size} بائعين)" to palette.secondaryTextColor
                snapshot.vendorsWithPendingBalance.isEmpty() ->
                    "لا توجد مستحقات أو صرف معلق" to palette.secondaryTextColor
                netBalance > 0.0 ->
                    "الصافي ليك: +${CurrencyFormatter.formatAmountPlain(netBalance)} درهم" to palette.positiveColor
                netBalance < 0.0 ->
                    "الصافي عليك: -${CurrencyFormatter.formatAmountPlain(abs(netBalance))} درهم" to palette.negativeColor
                else ->
                    "الصافي متوازن (${snapshot.vendorsWithPendingBalance.size} بائعين)" to palette.secondaryTextColor
            }

            val openAuditPI = WidgetContracts.createOpenAppPendingIntent(
                context, 4001, WidgetContracts.DEST_POCKET_AUDIT
            )

            val refreshIntent = Intent(context, TaqdiyaVendorBalanceWidgetProvider::class.java).apply {
                action = WidgetContracts.ACTION_REFRESH_ALL_WIDGETS
            }
            val refreshPI = PendingIntent.getBroadcast(
                context,
                4002,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val rowTemplateIntent = WidgetContracts.createOpenAppIntent(
                context, WidgetContracts.DEST_POCKET_AUDIT
            )
            val rowTemplatePI = PendingIntent.getActivity(
                context,
                4003,
                rowTemplateIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            )

            for (widgetId in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_taqdiya_vendor_balances)

                views.setImageViewBitmap(R.id.vendor_widget_bg_image, bgBitmap)
                views.setInt(R.id.vendor_widget_refresh_btn, "setBackgroundResource", palette.subtleButtonBackgroundRes)
                views.setInt(R.id.vendor_widget_refresh_icon, "setColorFilter", palette.titleColor)

                views.setTextColor(R.id.vendor_widget_title, palette.titleColor)
                views.setTextColor(R.id.vendor_widget_net_summary, summaryColor)
                views.setTextViewText(R.id.vendor_widget_net_summary, summaryText)
                views.setTextColor(R.id.vendor_widget_empty, palette.secondaryTextColor)

                val serviceIntent = Intent(context, TaqdiyaVendorBalanceService::class.java).apply {
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                    data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
                }
                views.setRemoteAdapter(R.id.vendor_widget_list, serviceIntent)
                views.setEmptyView(R.id.vendor_widget_list, R.id.vendor_widget_empty)
                views.setPendingIntentTemplate(R.id.vendor_widget_list, rowTemplatePI)

                views.setOnClickPendingIntent(R.id.vendor_widget_header_area, openAuditPI)
                views.setOnClickPendingIntent(R.id.vendor_widget_empty, openAuditPI)
                views.setOnClickPendingIntent(R.id.vendor_widget_refresh_btn, refreshPI)

                appWidgetManager.updateAppWidget(widgetId, views)
                appWidgetManager.notifyAppWidgetViewDataChanged(widgetId, R.id.vendor_widget_list)
            }
        }
    }
}

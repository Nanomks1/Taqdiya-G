package az.pdr.taqdiya2.widget

import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import az.pdr.taqdiya2.R
import az.pdr.taqdiya2.data.local.VendorEntity
import az.pdr.taqdiya2.util.CurrencyFormatter
import kotlin.math.abs
import kotlinx.coroutines.runBlocking

class TaqdiyaVendorBalanceService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        return VendorBalanceRemoteViewsFactory(applicationContext)
    }
}

private class VendorBalanceRemoteViewsFactory(
    private val context: Context
) : RemoteViewsService.RemoteViewsFactory {

    private var vendors: List<VendorEntity> = emptyList()
    private var palette: WidgetPalette? = null
    private var maskAmounts: Boolean = false

    override fun onCreate() {}

    override fun onDataSetChanged() {
        runBlocking {
            val snapshot = WidgetDataHelper.loadSnapshot(context)
            vendors = snapshot.vendorsWithPendingBalance
            maskAmounts = snapshot.settings.privacyMaskAmounts
            palette = WidgetThemeHelper.resolvePalette(
                context = context,
                themeMode = snapshot.settings.themeMode,
                colorPalette = snapshot.settings.colorPalette
            )
        }
    }

    override fun onDestroy() {
        vendors = emptyList()
    }

    override fun getCount(): Int = vendors.size

    override fun getViewAt(position: Int): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_vendor_balance_row)
        val vendor = vendors.getOrNull(position) ?: return views
        val activePalette = palette ?: WidgetThemeHelper.resolvePalette(context, "LIGHT", "TERRACOTTA")

        views.setInt(R.id.vendor_balance_row_root, "setBackgroundResource", activePalette.innerCardBackgroundRes)
        views.setTextViewText(R.id.vendor_balance_name, vendor.name)
        views.setTextColor(R.id.vendor_balance_name, activePalette.titleColor)

        val balance = vendor.pendingBalanceDirhams
        val isPositive = balance > 0.0
        val directionLabel = if (isPositive) "↑ بقا ليا عندو" else "↓ بقا ليه عندي"
        val statusColor = if (isPositive) activePalette.positiveColor else activePalette.negativeColor

        val amountStr = if (maskAmounts) {
            "*** درهم"
        } else {
            val absStr = CurrencyFormatter.formatAmountPlain(abs(balance))
            val sign = if (isPositive) "+" else "-"
            "$sign$absStr درهم"
        }

        views.setTextViewText(R.id.vendor_balance_direction, directionLabel)
        views.setTextColor(R.id.vendor_balance_direction, statusColor)
        views.setTextViewText(R.id.vendor_balance_amount, amountStr)
        views.setTextColor(R.id.vendor_balance_amount, statusColor)

        val fillInIntent = Intent().apply {
            putExtra(WidgetContracts.EXTRA_WIDGET_DESTINATION, WidgetContracts.DEST_POCKET_AUDIT)
        }
        views.setOnClickFillInIntent(R.id.vendor_balance_row_root, fillInIntent)

        return views
    }

    override fun getLoadingView(): RemoteViews? = null

    override fun getViewTypeCount(): Int = 1

    override fun getItemId(position: Int): Long = vendors.getOrNull(position)?.id ?: position.toLong()

    override fun hasStableIds(): Boolean = true
}

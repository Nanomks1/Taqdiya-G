package az.pdr.taqdiya2.widget

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import az.pdr.taqdiya2.MainActivity

object WidgetContracts {
    const val EXTRA_WIDGET_DESTINATION = "az.pdr.taqdiya2.extra.WIDGET_DESTINATION"
    const val EXTRA_VENDOR_ID = "az.pdr.taqdiya2.extra.VENDOR_ID"
    const val EXTRA_DICT_ITEM_ID = "az.pdr.taqdiya2.extra.DICT_ITEM_ID"
    const val EXTRA_ITEM_ID = "az.pdr.taqdiya2.extra.ITEM_ID"
    const val EXTRA_WIDGET_ITEM_SUBACTION = "az.pdr.taqdiya2.extra.WIDGET_ITEM_SUBACTION"

    const val SUBACTION_OPEN = "OPEN"
    const val SUBACTION_CHECK_OFF = "CHECK_OFF"

    const val DEST_HOME_PREP = "HOME_PREP"
    const val DEST_QUICK_ADD = "QUICK_ADD"
    const val DEST_PASSING_EXPENSE = "PASSING_EXPENSE"
    const val DEST_POCKET_BUDGET = "POCKET_BUDGET"
    const val DEST_AT_VENDOR = "AT_VENDOR"
    const val DEST_POCKET_AUDIT = "POCKET_AUDIT"

    const val ACTION_REFRESH_ALL_WIDGETS = "az.pdr.taqdiya2.action.REFRESH_WIDGET"
    const val ACTION_TOGGLE_PRIVACY_MASK = "az.pdr.taqdiya2.action.TOGGLE_PRIVACY_MASK"
    const val ACTION_TOGGLE_DICT_ITEM = "az.pdr.taqdiya2.action.TOGGLE_DICT_ITEM"
    const val ACTION_CYCLE_WIDGET_SORT = "az.pdr.taqdiya2.action.CYCLE_WIDGET_SORT"
    const val ACTION_WIDGET_ITEM_ACTION = "az.pdr.taqdiya2.action.WIDGET_ITEM_ACTION"

    fun createOpenAppIntent(
        context: Context,
        destination: String = DEST_HOME_PREP,
        vendorId: Long = -1L
    ): Intent {
        return Intent(context, MainActivity::class.java).apply {
            action = "az.pdr.taqdiya2.open.$destination"
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_WIDGET_DESTINATION, destination)
            if (vendorId > 0L) {
                putExtra(EXTRA_VENDOR_ID, vendorId)
            }
        }
    }

    fun createOpenAppPendingIntent(
        context: Context,
        requestCode: Int,
        destination: String = DEST_HOME_PREP,
        vendorId: Long = -1L
    ): PendingIntent {
        val intent = createOpenAppIntent(context, destination, vendorId)
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun requestAllWidgetsUpdate(context: Context) {
        val appContext = context.applicationContext
        TaqdiyaWidgetProvider.requestWidgetUpdate(appContext)
        TaqdiyaPocketWidgetProvider.requestWidgetUpdate(appContext)
        TaqdiyaQuickActionsWidgetProvider.requestWidgetUpdate(appContext)
        TaqdiyaVendorBalanceWidgetProvider.requestWidgetUpdate(appContext)
    }
}

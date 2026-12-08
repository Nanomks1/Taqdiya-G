package az.pdr.taqdiya2.widget

import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import az.pdr.taqdiya2.R
import kotlinx.coroutines.runBlocking

class TaqdiyaMissingListService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        return MissingItemsRemoteViewsFactory(applicationContext)
    }
}

private class MissingItemsRemoteViewsFactory(
    private val context: Context
) : RemoteViewsService.RemoteViewsFactory {

    private var items: List<WidgetMissingItem> = emptyList()
    private var palette: WidgetPalette? = null

    override fun onCreate() {}

    override fun onDataSetChanged() {
        runBlocking {
            val snapshot = WidgetDataHelper.loadSnapshot(context)
            items = snapshot.missingItems
            palette = WidgetThemeHelper.resolvePalette(
                context = context,
                themeMode = snapshot.settings.themeMode,
                colorPalette = snapshot.settings.colorPalette
            )
        }
    }

    override fun onDestroy() {
        items = emptyList()
    }

    override fun getCount(): Int = items.size

    override fun getViewAt(position: Int): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_missing_item_row)
        val item = items.getOrNull(position) ?: return views
        val activePalette = palette ?: WidgetThemeHelper.resolvePalette(context, "LIGHT", "TERRACOTTA")

        views.setInt(R.id.widget_item_row_root, "setBackgroundResource", activePalette.innerCardBackgroundRes)

        val pinPrefix = if (item.isPinned) "📌 " else ""
        val titleText = if (item.note.isNotBlank()) {
            "$pinPrefix${item.name}  •  ${item.note}"
        } else {
            "$pinPrefix${item.name}"
        }
        views.setTextViewText(R.id.widget_item_name, titleText)
        views.setTextColor(R.id.widget_item_name, activePalette.titleColor)

        views.setTextViewText(R.id.widget_item_vendor, item.vendorName)
        views.setTextColor(R.id.widget_item_vendor, activePalette.primaryAccentColor)

        views.setViewVisibility(R.id.widget_item_bullet, View.VISIBLE)
        views.setInt(
            R.id.widget_item_bullet,
            "setColorFilter",
            if (item.isPinned || item.note.isNotBlank()) activePalette.primaryAccentColor else activePalette.secondaryTextColor
        )

        views.setInt(R.id.widget_item_check_btn, "setBackgroundResource", activePalette.subtleButtonBackgroundRes)
        views.setInt(R.id.widget_item_check_icon, "setColorFilter", activePalette.positiveColor)

        val openFillInIntent = Intent().apply {
            putExtra(WidgetContracts.EXTRA_WIDGET_ITEM_SUBACTION, WidgetContracts.SUBACTION_OPEN)
            putExtra(WidgetContracts.EXTRA_VENDOR_ID, item.vendorId)
        }
        views.setOnClickFillInIntent(R.id.widget_item_row_root, openFillInIntent)

        val checkFillInIntent = Intent().apply {
            putExtra(WidgetContracts.EXTRA_WIDGET_ITEM_SUBACTION, WidgetContracts.SUBACTION_CHECK_OFF)
            putExtra(WidgetContracts.EXTRA_ITEM_ID, item.id)
        }
        views.setOnClickFillInIntent(R.id.widget_item_check_btn, checkFillInIntent)

        return views
    }

    override fun getLoadingView(): RemoteViews? = null

    override fun getViewTypeCount(): Int = 1

    override fun getItemId(position: Int): Long = items.getOrNull(position)?.id ?: position.toLong()

    override fun hasStableIds(): Boolean = true
}

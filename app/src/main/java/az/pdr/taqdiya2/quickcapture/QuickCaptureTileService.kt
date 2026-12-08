package az.pdr.taqdiya2.quickcapture

import android.annotation.SuppressLint
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import az.pdr.taqdiya2.R
import az.pdr.taqdiya2.widget.WidgetContracts

class QuickCaptureTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        qsTile?.apply {
            state = Tile.STATE_INACTIVE
            label = getString(R.string.qs_tile_quick_add_label)
            updateTile()
        }
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    override fun onClick() {
        super.onClick()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pendingIntent = WidgetContracts.createOpenAppPendingIntent(
                context = this,
                requestCode = 7101,
                destination = WidgetContracts.DEST_QUICK_ADD
            )
            startActivityAndCollapse(pendingIntent)
        } else {
            val intent = WidgetContracts.createOpenAppIntent(
                context = this,
                destination = WidgetContracts.DEST_QUICK_ADD
            )
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }
}

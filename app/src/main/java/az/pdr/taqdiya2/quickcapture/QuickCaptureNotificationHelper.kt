package az.pdr.taqdiya2.quickcapture

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import az.pdr.taqdiya2.R
import az.pdr.taqdiya2.widget.WidgetContracts

object QuickCaptureNotificationHelper {
    private const val CHANNEL_ID = "taqdiya_quick_capture_channel"
    private const val NOTIFICATION_ID = 4109

    fun hasNotificationPermission(context: Context): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
    }

    fun syncNotification(context: Context, enabled: Boolean) {
        val appContext = context.applicationContext
        val managerCompat = NotificationManagerCompat.from(appContext)
        if (!enabled) {
            managerCompat.cancel(NOTIFICATION_ID)
            return
        }
        if (!hasNotificationPermission(appContext)) {
            return
        }

        ensureChannel(appContext)
        val openQuickAddIntent = WidgetContracts.createOpenAppPendingIntent(
            context = appContext,
            requestCode = 7102,
            destination = WidgetContracts.DEST_QUICK_ADD
        )

        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_widget_add)
            .setContentTitle("إضافة سريعة لكناش التقدية")
            .setContentText("اضغط هنا لتسجيل أي غرض في القائمة فوراً")
            .setContentIntent(openQuickAddIntent)
            .addAction(R.drawable.ic_widget_add, "إضافة غرض", openQuickAddIntent)
            .setOngoing(true)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        try {
            managerCompat.notify(NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // Permission was revoked concurrently; fail safely without crashing
        }
    }

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val sysManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            if (sysManager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "الإضافة السريعة من الإشعارات",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "اختصار دائم في شريط الإشعارات لإضافة النواقص بسرعة"
                    setShowBadge(false)
                    enableVibration(false)
                    setSound(null, null)
                }
                sysManager.createNotificationChannel(channel)
            }
        }
    }
}

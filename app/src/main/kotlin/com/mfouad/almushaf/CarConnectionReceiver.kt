package com.mfouad.almushaf

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.mfouad.almushaf.core.reminders.ReminderLinks
import com.mfouad.almushaf.widget.DESTINATION_CAR
import com.mfouad.almushaf.widget.WidgetEntryPoint
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * When the Bluetooth device the user marked as their car connects, offers car mode with a
 * notification. (Android does not let an app open a screen by itself from the background, so
 * the offer is one tap.) Nothing happens for any other device, or when no car was chosen.
 */
class CarConnectionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != BluetoothDevice.ACTION_ACL_CONNECTED) return
        @Suppress("DEPRECATION")
        val device: BluetoothDevice = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE) ?: return
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val prefs = EntryPointAccessors.fromApplication(context.applicationContext, WidgetEntryPoint::class.java).preferences().preferences.first()
                if (shouldOffer(prefs.carBluetoothAddress, device.address)) offer(context)
            } finally {
                pending.finish()
            }
        }
    }

    private fun offer(context: Context) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(NotificationChannel(CHANNEL, context.getString(R.string.car_channel), NotificationManager.IMPORTANCE_HIGH))
        }
        val open = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .putExtra(ReminderLinks.EXTRA_DESTINATION, DESTINATION_CAR)
            .setData(android.net.Uri.parse("almushaf://open/car"))
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(context.getString(R.string.car_notification_title))
            .setContentText(context.getString(R.string.car_notification_text))
            .setContentIntent(PendingIntent.getActivity(context, 7001, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        manager.notify(7001, notification)
    }

    companion object {
        private const val CHANNEL = "car"

        /** Car mode is offered only for the one device the user chose. */
        fun shouldOffer(chosenAddress: String, connectedAddress: String?): Boolean =
            chosenAddress.isNotEmpty() && chosenAddress.equals(connectedAddress, ignoreCase = true)
    }
}

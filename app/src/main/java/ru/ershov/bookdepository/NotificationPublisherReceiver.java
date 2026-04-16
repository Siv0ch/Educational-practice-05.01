package ru.ershov.bookdepository;

import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import androidx.core.app.NotificationCompat;

public class NotificationPublisherReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        NotificationUtils.createNotificationChannel(context);
        if (!NotificationUtils.hasNotificationPermission(context)) {
            return;
        }

        NotificationManager manager = NotificationUtils.getManager(context);
        if (manager == null) {
            return;
        }

        NotificationCompat.Builder builder = NotificationUtils.baseBuilder(context)
                .setContentTitle(context.getString(R.string.periodic_notification_title))
                .setContentText(context.getString(R.string.periodic_notification_text))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true);

        manager.notify(NotificationUtils.NOTIFICATION_ID + 200, builder.build());
    }
}

package com.fairphone.updater.tools;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;

import com.fairphone.updater.R;
import com.fairphone.updater.UpdaterActivity;
import com.fairphone.updater.data.Message;

import java.util.Locale;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.core.app.TaskStackBuilder;

public class NotificationUtils {

    private static final int UPDATE_AVAILABLE_MESSAGE_ID = 0x01;
    private static final int NOTIFICATION_MESSAGE_ID = 0x42;

    public static void setNotification(@NonNull Context context) {
        String channelId = context.getString(R.string.notification_channel_id);
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_stat_updater)
                .setContentTitle(context.getResources().getString(R.string.app_full_name))
                .setContentText(context.getResources().getString(R.string.fairphone_update_message));

        Intent resultIntent = new Intent(context, UpdaterActivity.class);
        TaskStackBuilder stackBuilder = TaskStackBuilder.create(context);
        stackBuilder.addParentStack(UpdaterActivity.class);
        stackBuilder.addNextIntent(resultIntent);
        PendingIntent resultPendingIntent = stackBuilder.getPendingIntent(0, PendingIntent.FLAG_UPDATE_CURRENT);
        builder.setContentIntent(resultPendingIntent);

        // Display notification
        getNotificationManager(context).notify(UPDATE_AVAILABLE_MESSAGE_ID, builder.build());
    }

    public static void setNotificationMessage(Context context, Message message) {
        String channelId = context.getString(R.string.notification_channel_id);
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_stat_updater)
                .setContentTitle(message.getTitle(Locale.getDefault().getLanguage()))
                .setContentText(message.getContent(Locale.getDefault().getLanguage()))
                .setOngoing(message.isPersistent())
                .setAutoCancel(message.isAutoCancel())
                .setStyle(new NotificationCompat.BigTextStyle()
                        .bigText(message.getBigText(Locale.getDefault().getLanguage()))
                );

        Intent resultIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(message.getUrl()));
        PendingIntent resultPendingIntent = PendingIntent.getActivity(context, 0, resultIntent, 0);
        builder.setContentIntent(resultPendingIntent);
        Notification notificationWhileRunning = builder.build();

        // Display notification
        getNotificationManager(context).notify(NOTIFICATION_MESSAGE_ID, notificationWhileRunning);
    }

    public static void createNotificationChannel(@NonNull Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return;
        }
        String channelId = context.getString(R.string.notification_channel_id);
        String name = context.getString(R.string.notification_channel_name);
        NotificationChannel channel = new NotificationChannel(
                channelId,
                name,
                NotificationManager.IMPORTANCE_HIGH
        );
        getNotificationManager(context).createNotificationChannel(channel);
    }

    private static NotificationManager getNotificationManager(Context context) {
        return (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
    }
}

package com.fairphone.updater;

import android.app.Application;

import com.fairphone.updater.tools.NotificationUtils;

public class App extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        NotificationUtils.createNotificationChannel(this);
    }
}

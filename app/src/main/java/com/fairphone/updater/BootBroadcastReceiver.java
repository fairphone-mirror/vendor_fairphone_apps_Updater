/*
 * Copyright 2018 Fairphone B.V.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.fairphone.updater;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import com.fairphone.updater.tools.Prefs;
import com.fairphone.updater.tools.PrivilegeChecker;
import com.fairphone.updater.tools.Utils;

import java.util.Calendar;

public class BootBroadcastReceiver extends BroadcastReceiver {

    private static final String TAG = BootBroadcastReceiver.class.getSimpleName();

    private static final int SERVICE_START_DELAY = 30;
    private final static long NOTIFICATION_INTERVAL_MILLIS = 1000 * Utils.SECONDS_IN_MINUTE * Utils.MINUTES_IN_HOUR * 8;

    @Override
    public void onReceive(Context context, Intent intent) {
        if (!Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            return;
        }

        if (!Utils.isDeviceSupported(context)) {
            Log.d(TAG, "Device not supported.");
            return;
        }
        if (!PrivilegeChecker.isPrivilegedApp()) {
            Log.d(TAG, "App needs to be a privileged system app.");
            return;
        }

        Prefs.resetUpdaterPreferences(context);
        startUpdaterService(context);
    }

    /**
     * Starts the UpdaterService in the background to check for updates.
     * It first starts the service calling context.startService(intent), and then schedules a
     * repeating alarm every {@link BootBroadcastReceiver#NOTIFICATION_INTERVAL_MILLIS} with a
     * delay of {@link BootBroadcastReceiver#SERVICE_START_DELAY}
     *
     * @param context
     */
    private void startUpdaterService(Context context) {
        AlarmManager service = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        Intent i = new Intent(context, UpdaterService.class);
        PendingIntent pending = PendingIntent.getService(context, 0, i, PendingIntent.FLAG_CANCEL_CURRENT);

        // start service for the first time
        context.startService(i);
        Calendar cal = Calendar.getInstance();
        // Start 30 seconds after boot completed
        cal.add(Calendar.SECOND, SERVICE_START_DELAY);

        // InexactRepeating allows Android to optimize the energy
        // consumption
        service.setRepeating(AlarmManager.RTC_WAKEUP, cal.getTimeInMillis(), NOTIFICATION_INTERVAL_MILLIS, pending);
    }
}

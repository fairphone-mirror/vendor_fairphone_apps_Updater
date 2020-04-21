/*
 * Copyright 2020 Fairphone B.V.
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
package com.fairphone.updater.workers;

import android.content.Context;

import com.fairphone.updater.tools.Utils;

import java.util.concurrent.TimeUnit;

import androidx.work.Constraints;
import androidx.work.Data;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import androidx.work.WorkRequest;

public class WorkerUtils {

    static final String EXTRA_FORCE_CONFIG_FILE_DOWNLOAD = "FORCE_DOWNLOAD";
    private static final int SERVICE_START_DELAY = 30;
    private final static Long NOTIFICATION_INTERVAL_MILLIS = 1000 * Utils.SECONDS_IN_MINUTE * Utils.MINUTES_IN_HOUR * 8;

    /**
     * Creates a periodic UpdaterWorker request and enqueues it to th WorkManager.
     *
     * It has a delay of {@link WorkerUtils#SERVICE_START_DELAY} and repeats every
     * {@link WorkerUtils#NOTIFICATION_INTERVAL_MILLIS}
     *
     * @param context
     */
    public static void enqueuePeriodicUpdaterWorker(Context context) {
        Constraints constraints = new Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build();
        WorkRequest request = new PeriodicWorkRequest.Builder(
                UpdaterWorker.class,
                NOTIFICATION_INTERVAL_MILLIS,
                TimeUnit.MILLISECONDS)
                .setConstraints(constraints)
                .setInitialDelay(SERVICE_START_DELAY, TimeUnit.MILLISECONDS)
                .build();
        enqueueWorkRequest(context, request);
    }

    public static void enqueueUpdaterWorker(Context context, boolean forceDownload) {
        Data updaterData = new Data.Builder()
                .putBoolean(EXTRA_FORCE_CONFIG_FILE_DOWNLOAD, forceDownload)
                .build();
        Constraints constraints = new Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build();
        WorkRequest request = new OneTimeWorkRequest.Builder(UpdaterWorker.class)
                .setConstraints(constraints)
                .setInputData(updaterData)
                .build();
        enqueueWorkRequest(context, request);
    }

    private static void enqueueWorkRequest(Context context, WorkRequest workRequest) {
        WorkManager.getInstance(context).enqueue(workRequest);
    }
}


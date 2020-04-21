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

import android.app.DownloadManager;
import android.app.DownloadManager.Request;
import android.app.Notification;
import android.app.PendingIntent;
import android.app.TaskStackBuilder;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.SharedPreferences.Editor;
import android.database.Cursor;
import android.net.ConnectivityManager;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.widget.Toast;

import com.fairphone.updater.BetaEnablerActivity;
import com.fairphone.updater.R;
import com.fairphone.updater.UpdaterActivity;
import com.fairphone.updater.data.Message;
import com.fairphone.updater.data.UpdaterData;
import com.fairphone.updater.data.Version;
import com.fairphone.updater.data.VersionParserHelper;
import com.fairphone.updater.tools.Prefs;
import com.fairphone.updater.tools.PrivilegeChecker;
import com.fairphone.updater.tools.RSAUtils;
import com.fairphone.updater.tools.Utils;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.nio.channels.FileChannel;
import java.nio.charset.Charset;
import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

public class UpdaterWorker extends Worker {

    private static final String TAG = UpdaterWorker.class.getSimpleName();

    private static final int CONFIG_FILE_DOWNLOAD_TIMEOUT_MILLIS = 23500;
    private static final int UPDATE_AVAILABLE_MESSAGE_ID = 0x01;
    private static final int NOTIFICATION_MESSAGE_ID = 0x42;
    private static final int MAX_DOWNLOAD_RETRIES = 3;
    private final static long DOWNLOAD_GRACE_PERIOD_IN_MS = 24 /* hour */ * Utils.MINUTES_IN_HOUR /* minute */ * Utils.SECONDS_IN_MINUTE /* second */ * 1000 /* millisecond */;


    private DownloadManager mDownloadManager;
    private DownloadBroadCastReceiver mDownloadBroadCastReceiver;
    private NetworkStateReceiver mNetworkStateReceiver;

    private int mDownloadRetries;
    private boolean mInternetConnectionAvailable;

    public UpdaterWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
    }

    @NonNull
    @Override
    public Result doWork() {
        // remove the logs
        Utils.clearDataLogs();

        if (!Utils.isDeviceSupported(getApplicationContext()) || !PrivilegeChecker.isPrivilegedApp()) {
            return Result.failure();
        }
        init(getApplicationContext());

        if (Utils.isInternetEnabled(getApplicationContext())) {
            boolean forceDownload = getInputData().getBoolean(WorkerUtils.EXTRA_FORCE_CONFIG_FILE_DOWNLOAD, false);
            downloadConfigFile(getApplicationContext(), forceDownload);
        }

        return Result.success();
    }

    private void init(Context context) {
        setupDownloadManager(context);
        setupConnectivityMonitoring(context);
    }

    private void downloadConfigFile(Context context, boolean forceDownload) {
        SharedPreferences prefs = Prefs.getUpdaterPrefs(context);
        long now = System.currentTimeMillis();
        long last_download = prefs.getLong(Prefs.PREFERENCE_LAST_CONFIG_DOWNLOAD_IN_MS, 0L);
        if (forceDownload || now > (last_download + DOWNLOAD_GRACE_PERIOD_IN_MS)) {
            Log.i(TAG, "Downloading updater configuration file.");
            // remove the old file if its still there for some reason
            removeLatestFileDownload(context);

            // start the download of the latest file
            startDownloadLatest(context);

            prefs.edit().putLong(Prefs.PREFERENCE_LAST_CONFIG_DOWNLOAD_IN_MS, now).apply();
        }
    }

    private void startDownloadLatest(@NonNull final Context context) {
        String downloadLink = getConfigDownloadLink(context);
        String fileName = context.getString(R.string.configFilename) + context.getString(R.string.config_zip);
        // set the download for the latest version on the download manager
        Request request = createDownloadRequest(context, downloadLink, fileName);

        if (request != null && mDownloadManager != null) {
            //Guarantee that only we have only one download
            long oldDownloadId = Prefs.getLastConfigDownloadId(context);
            if (oldDownloadId != 0) {
                mDownloadManager.remove(oldDownloadId);
                saveLatestDownloadId(context, 0);
            }

            final long currentId = mDownloadManager.enqueue(request);
            saveLatestDownloadId(context, currentId);

            // Cancel download if it is stuck since DownloadManager doesn't seem able to do it.
            if (Looper.myLooper() == null) {
                Looper.prepare();
            }
            new Handler().postAtTime(new Runnable() {
                @Override
                public void run() {
                    onDownloadStatus(currentId, new Runnable() {
                        @Override
                        public void run() {
                            onDownloadTimeout(currentId);
                        }
                    });
                }
            }, SystemClock.uptimeMillis() + CONFIG_FILE_DOWNLOAD_TIMEOUT_MILLIS);
        } else {
            Log.e(TAG, "Invalid request for link " + downloadLink);
            Intent i = new Intent(UpdaterActivity.FAIRPHONE_UPDATER_CONFIG_DOWNLOAD_FAILED);
            i.putExtra(UpdaterActivity.FAIRPHONE_UPDATER_CONFIG_DOWNLOAD_LINK, downloadLink);
            context.sendBroadcast(i);
        }
    }

    private void onDownloadTimeout(long currentId) {
        Log.w(TAG, "Configuration file download timed out");
        mDownloadManager.remove(currentId);
        SharedPreferences.Editor editor = Prefs.getUpdaterPrefs(getApplicationContext()).edit();
        editor.remove(Prefs.PREFERENCE_LAST_CONFIG_DOWNLOAD_IN_MS).apply();
    }

    private void saveLatestDownloadId(Context context, long newDownloadId) {
        Prefs.setLastConfigDownloadId(context, newDownloadId);
    }

    private String getConfigDownloadLink(Context context) {
        StringBuilder sb = new StringBuilder();
        String download_url = Prefs.getOtaDownloadUrl(context);
        sb.append(download_url);
        sb.append(Build.BOARD);
        sb.append("/");
        sb.append(context.getString(R.string.configFilename));
        sb.append(context.getString(R.string.config_zip));

        addUrlParameters(context, sb);

        String downloadLink = sb.toString();

        Log.d(TAG, "Download link: " + downloadLink);

        return downloadLink;
    }

    //TODO: Refactor method
    private static void addUrlParameters(Context context, StringBuilder sb) {
        sb.append("?");
        Version currentVersion = VersionParserHelper.getDeviceVersion(context);

        if (currentVersion != null) {
            try {
                final String defaultCharset = Charset.defaultCharset().displayName();

                sb.append("&ap=").append(URLEncoder.encode(String.valueOf(currentVersion.getId()), defaultCharset));
                if (Build.BOARD.equalsIgnoreCase(context.getResources().getString(R.string.fp2_board))) {
                    sb.append("&bp=").append(URLEncoder.encode(String.valueOf(currentVersion.getBasebandVersion()), defaultCharset));
                }
                sb.append("&u=").append(URLEncoder.encode(String.valueOf(Utils.getVersionCode(context)), defaultCharset));
                if (Prefs.isBetaEnabled(context)) {
                    sb.append("&beta=").append(BetaEnablerActivity.BETA_ENABLED);
                }
                if (UpdaterActivity.DEV_MODE_ENABLED) {
                    sb.append("&dev=").append("1");
                }
            } catch (UnsupportedEncodingException e) {
                Log.e(TAG, "Failed to add extra info on update request: " + e.getLocalizedMessage());
            }
        }
    }

    //TODO: Migrate to use Notification Channels(compulsory from A8)
    private static void setNotification(Context context) {
        NotificationCompat.Builder builder =
                new NotificationCompat.Builder(context).setSmallIcon(R.drawable.ic_stat_updater)
                        .setContentTitle(context.getResources().getString(R.string.app_full_name))
                        .setContentText(context.getResources().getString(R.string.fairphone_update_message));

        Intent resultIntent = new Intent(context, UpdaterActivity.class);
        TaskStackBuilder stackBuilder = TaskStackBuilder.create(context);
        stackBuilder.addParentStack(UpdaterActivity.class);
        stackBuilder.addNextIntent(resultIntent);
        PendingIntent resultPendingIntent = stackBuilder.getPendingIntent(0, PendingIntent.FLAG_UPDATE_CURRENT);
        builder.setContentIntent(resultPendingIntent);

        // Display notification
        Utils.getNotificationManager(context).notify(UPDATE_AVAILABLE_MESSAGE_ID, builder.build());
    }

    //TODO: Migrate to use Notification Channels(compulsory from A8)
    private static void setNotificationMessage(Context context, Message message) {
        NotificationCompat.Builder builder =
                new NotificationCompat.Builder(context).setSmallIcon(R.drawable.ic_stat_updater)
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
        Utils.getNotificationManager(context).notify(NOTIFICATION_MESSAGE_ID, notificationWhileRunning);
    }

    @Nullable
    private static Request createDownloadRequest(Context context, String url, String fileName) {
        Request request;

        try {
            request = new Request(Uri.parse(url));
            request.setDestinationInExternalFilesDir(context, null, fileName);
            request.setTitle(context.getString(R.string.fairphone_update_message_title));
            // Allow download over mobile data and Wi-Fi
            request.setAllowedNetworkTypes(Request.NETWORK_MOBILE | Request.NETWORK_WIFI);
            // Don't allow download over roaming
            request.setAllowedOverRoaming(false);
            // Let the notification stay hidden to don't bother user
            request.setNotificationVisibility(Request.VISIBILITY_HIDDEN);
        } catch (Exception e) {
            Log.e(TAG, "Error creating request: " + e.getMessage());
            request = null;
        }

        return request;
    }

    private void setupConnectivityMonitoring(Context context) {
        if (mNetworkStateReceiver == null) {
            // Check current connectivity status
            mInternetConnectionAvailable = Utils.isInternetEnabled(context);
            // Setup monitoring for future connectivity status changes
            mNetworkStateReceiver = new NetworkStateReceiver();
            IntentFilter filter = new IntentFilter(ConnectivityManager.CONNECTIVITY_ACTION);
            context.registerReceiver(mNetworkStateReceiver, filter);
        }
    }

    private void setupDownloadManager(Context context) {
        if (mDownloadManager == null) {
            mDownloadManager = (DownloadManager) context.getSystemService(Context.DOWNLOAD_SERVICE);
        }
        if (mDownloadBroadCastReceiver == null) {
            mDownloadBroadCastReceiver = new DownloadBroadCastReceiver();
            IntentFilter intentFilter = new IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE);
            context.registerReceiver(mDownloadBroadCastReceiver, intentFilter);
        }
    }

    private static void copyConfigToData(Context context) throws IOException, NullPointerException {
        String targetPath = context.getExternalFilesDir(null).getAbsolutePath() + File.separator;
        FileInputStream inStream = new FileInputStream(targetPath + context.getString(R.string.configFilename) + context.getString(R.string.config_xml));
        FileOutputStream outStream = context.openFileOutput(context.getString(R.string.configFilename) + context.getString(R.string.config_xml), Context.MODE_PRIVATE);
        FileChannel inChannel = inStream.getChannel();
        FileChannel outChannel = outStream.getChannel();
        inChannel.transferTo(0, inChannel.size(), outChannel);
        inStream.close();
        outStream.close();
    }

    private static void checkVersionValidation(Context context) {
        Version latestVersion = VersionParserHelper.getLatestVersion(context);
        Version currentVersion = VersionParserHelper.getDeviceVersion(context);
        if (latestVersion != null) {
            if (latestVersion.isNewerVersionThan(currentVersion)) {
                setNotification(context);
            }
        }
        // to update the activity
        Intent updateIntent = new Intent(UpdaterActivity.FAIRPHONE_UPDATER_NEW_VERSION_RECEIVED);
        context.sendBroadcast(updateIntent);
    }

    private static void checkMessages(Context context) {
        SharedPreferences prefs = Prefs.getUpdaterPrefs(context);
        if (!UpdaterData.getInstance().isMessageListEmpty()) {
            final Set<String> displayedMessages = prefs.getStringSet(Prefs.PREFERENCE_DISPLAYED_NOTIFICATION_MESSAGES, Collections.EMPTY_SET);

            // The list is already sorted
            for (Message message : UpdaterData.getInstance().getMessageList()) {
                if (displayedMessages.contains(message.getId())) {
                    // Keep going on, this message has been shown already
                    continue;
                }

                // Hurray, we found a message to display!
                if (Utils.getCurrentDate() < message.getExpiryDate()) {
                    setNotificationMessage(context, message);

                    final Set<String> updatedDisplayedMessages = new HashSet<>(displayedMessages);
                    updatedDisplayedMessages.add(message.getId());

                    final Editor editor = prefs.edit();
                    editor.putStringSet(Prefs.PREFERENCE_DISPLAYED_NOTIFICATION_MESSAGES, updatedDisplayedMessages);
                    editor.apply();
                    break;
                }

                // Otherwise, try the next message because this one is too old to be displayed
            }
        }
    }

    public static boolean updateUpdaterData(Context context) {
        boolean retVal = false;
        String targetPath = context.getExternalFilesDir(null).getAbsolutePath() + File.separator;

        String filePath = targetPath + context.getString(R.string.configFilename) + context.getString(R.string.config_zip);

        File file = new File(filePath);

        if (file.exists()) {
            String md5sum = Utils.calculateMD5(file);
            SharedPreferences prefs = Prefs.getUpdaterPrefs(context);
            if (prefs.getString(Prefs.PREFERENCE_CONFIG_MD_5, "").equals(md5sum)) {
                retVal = true;
            } else {
                if (RSAUtils.checkFileSignature(context, filePath, targetPath)) {
                    try {
                        copyConfigToData(context);
                        checkVersionValidation(context);
                        checkMessages(context);
                        retVal = true;
                        prefs.edit().putString(Prefs.PREFERENCE_CONFIG_MD_5, md5sum).apply();
                    } catch (IOException | NullPointerException e) {
                        Log.e(TAG, "Failed to store configuration " + e.getLocalizedMessage());
                        retVal = false;
                    }
                } else {
                    final boolean notDeleted = !file.delete();
                    if (notDeleted) {
                        Log.d(TAG, "Unable to delete " + file.getAbsolutePath());
                    }
                }
            }
        } else {
            Log.wtf(TAG, "No file");
        }

        return retVal;
    }

    private void removeLatestFileDownload(Context context) {
        long lastConfigDownloadId = Prefs.getLastConfigDownloadId(context);
        if (lastConfigDownloadId != 0 && mDownloadManager != null) {
            mDownloadManager.remove(lastConfigDownloadId);
            saveLatestDownloadId(context, 0);
        }
        VersionParserHelper.removeConfigFiles(context);
    }

    private boolean retryDownload(Context context) {
        Log.d(TAG, "Retry " + mDownloadRetries + " of " + MAX_DOWNLOAD_RETRIES);
        // invalid file
        boolean removeReceiver = true;
        removeLatestFileDownload(context);
        if (mDownloadRetries < MAX_DOWNLOAD_RETRIES) {
            startDownloadLatest(context);
            mDownloadRetries++;
            removeReceiver = false;
        }
        return removeReceiver;
    }

    private void onDownloadStatus(long id, @NonNull Runnable ifRunning) {
        Cursor cursor = mDownloadManager != null ? mDownloadManager.query(new DownloadManager.Query().setFilterById(id)) : null;
        if (cursor != null && cursor.moveToFirst()) {
            int status = cursor.getInt(cursor.getColumnIndex(DownloadManager.COLUMN_STATUS));
            switch (status) {
                case DownloadManager.STATUS_PAUSED:
                case DownloadManager.STATUS_PENDING:
                case DownloadManager.STATUS_RUNNING:
                    ifRunning.run();
                    break;
                case DownloadManager.STATUS_FAILED:
                case DownloadManager.STATUS_SUCCESSFUL:
                default:
                    break;
            }
        }
        if (cursor != null) {
            cursor.close();
        }
    }

    private class DownloadBroadCastReceiver extends BroadcastReceiver {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (!DownloadManager.ACTION_DOWNLOAD_COMPLETE.equals(intent.getAction())) {
                return;
            }

            boolean removeReceiver = false;
            DownloadManager.Query query = new DownloadManager.Query();
            long lastConfigDownloadId = Prefs.getLastConfigDownloadId(context);
            query.setFilterById(lastConfigDownloadId);

            Cursor cursor = mDownloadManager != null ? mDownloadManager.query(query) : null;

            if (cursor != null && cursor.moveToFirst()) {
                int columnIndex = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS);
                int status = cursor.getInt(columnIndex);

                switch (status) {
                    case DownloadManager.STATUS_SUCCESSFUL: {
                        Log.d(TAG, "Download successful.");

                        if (updateUpdaterData(context)) {
                            removeLatestFileDownload(context);
                        } else {
                            Toast.makeText(context, context.getString(R.string.invalid_signature_download_message), Toast.LENGTH_LONG).show();
                            removeReceiver = retryDownload(context);
                        }
                        break;
                    }
                    case DownloadManager.STATUS_FAILED: {
                        Log.d(TAG, "Download failed.");
                        removeReceiver = retryDownload(context);
                        break;
                    }
                    default: {
                        Log.d(TAG, "Status broadcast on mLatestFileDownloadId (" + lastConfigDownloadId + "): " + status);
                    }
                }
            }

            if (cursor != null) {
                cursor.close();
            }

            if (removeReceiver) {
                Log.d(TAG, "Configuration download failed. Clearing grace period.");
                SharedPreferences.Editor editor = Prefs.getUpdaterPrefs(context).edit();
                editor.remove(Prefs.PREFERENCE_LAST_CONFIG_DOWNLOAD_IN_MS).apply();
            }
        }
    }

    private class NetworkStateReceiver extends BroadcastReceiver {
        @Override
        public void onReceive(final Context context, Intent intent) {
            if (!ConnectivityManager.CONNECTIVITY_ACTION.equals(intent.getAction())) {
                return;
            }
            if (intent.getBooleanExtra(ConnectivityManager.EXTRA_NO_CONNECTIVITY, false)) {
                Log.i(TAG, "Lost network connectivity.");
                mInternetConnectionAvailable = false;
                final long lastConfigDownloadId = Prefs.getLastConfigDownloadId(context);
                if (lastConfigDownloadId != 0 && mDownloadManager != null) {
                    onDownloadStatus(lastConfigDownloadId, new Runnable() {
                        @Override
                        public void run() {
                            Log.d(TAG, "Removing pending download.");
                            mDownloadManager.remove(lastConfigDownloadId);
                            saveLatestDownloadId(context, 0);
                        }
                    });
                }
            } else {
                int conn_type = intent.getIntExtra(ConnectivityManager.EXTRA_NETWORK_TYPE, ConnectivityManager.TYPE_DUMMY);
                if (conn_type == ConnectivityManager.TYPE_WIFI || conn_type == ConnectivityManager.TYPE_MOBILE) {
                    Log.i(TAG, "Network connectivity potentially available.");
                    if (!mInternetConnectionAvailable) {
                        downloadConfigFile(context, false);
                    }
                    mInternetConnectionAvailable = true;
                }
            }
        }
    }
}

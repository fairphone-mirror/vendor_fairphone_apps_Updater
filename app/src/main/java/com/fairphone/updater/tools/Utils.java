/*
 * Copyright 2018-2019 Fairphone B.V.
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
package com.fairphone.updater.tools;

import android.app.AlarmManager;
import android.app.DownloadManager;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.admin.DevicePolicyManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Build;
import android.util.Log;

import com.fairphone.updater.R;
import com.fairphone.updater.UpdaterActivity;
import com.fairphone.updater.UpdaterService;
import com.fairphone.updater.data.DownloadableItem;
import com.fairphone.updater.data.Version;
import com.fairphone.updater.data.VersionParserHelper;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigInteger;
import java.nio.channels.FileChannel;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Scanner;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

public class Utils {
    private static final String TAG = Utils.class.getSimpleName();
    public static final int DELAY_HALF_SECOND = 500;
    public static final long SECONDS_IN_MINUTE = 60L;
    public static final long MINUTES_IN_HOUR = 60L;

    public static final int BUFFER_SIZE_2_KBYTES = 2048;
    private static final int BUFFER_SIZE_8_KBYTES = 8192;
    public static final int BUFFER_SIZE_10_MBYTES = 10240;
    private static final int RADIX_BASE_16 = 16;
    private static final char CHAR_SPACE = ' ';
    private static final char CHAR_ZERO = '0';

    public static long getAvailablePartitionSizeInBytes(File path) {
        android.os.StatFs stat = new android.os.StatFs(path.getPath());
        return stat.getAvailableBytes();
    }

    public static void startUpdaterService(Context context, boolean forceDownload) {
        Intent i = new Intent(context, UpdaterService.class);
        i.putExtra(UpdaterService.EXTRA_FORCE_CONFIG_FILE_DOWNLOAD, forceDownload);
        context.startService(i);
    }

    // **************************************************************************************************************
    // HELPERS
    // **************************************************************************************************************

    public static boolean isConfigLoaded(Context context) {
        Version latestVersion = VersionParserHelper.getLatestVersion(context);
        return latestVersion != null;
    }

    public static NotificationManager getNotificationManager(Context context) {
        return (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
    }

    public static void clearDataLogs() {
        try {
            Log.d(TAG, "Clearing dump log data...");
            Process p = Runtime.getRuntime().exec("rm /data/log_other_mode/*_log");
            try {
                p.waitFor();
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        } catch (IOException e) {
            Log.d(TAG, "Clearing dump log data failed: " + e.getLocalizedMessage());
        }
    }

    public static boolean checkMD5(String md5, File updateFile) {

        if (updateFile == null || !updateFile.exists()) {
            return false;
        }

        if (md5 == null || md5.isEmpty()) {
            Log.e(TAG, "MD5 String NULL or UpdateFile NULL");
            return false;
        }

        String calculatedDigest = calculateMD5(updateFile);
        if (calculatedDigest == null) {
            Log.e(TAG, "calculatedDigest NULL");
            return false;
        }

        return calculatedDigest.equalsIgnoreCase(md5);
    }

    public static String calculateMD5(File updateFile) {
        MessageDigest digest;
        try {
            digest = MessageDigest.getInstance("MD5");
        } catch (NoSuchAlgorithmException e) {
            Log.e(TAG, "Exception while getting Digest", e);
            return null;
        }

        InputStream is;
        try {
            is = new FileInputStream(updateFile);
        } catch (FileNotFoundException e) {
            Log.e(TAG, "Exception while getting FileInputStream", e);
            return null;
        }

        byte[] buffer = new byte[BUFFER_SIZE_8_KBYTES];
        int read;
        try {
            while ((read = is.read(buffer)) > 0) {
                digest.update(buffer, 0, read);
            }
            byte[] md5sum = digest.digest();
            BigInteger bigInt = new BigInteger(1, md5sum);
            String output = bigInt.toString(RADIX_BASE_16);
            // Fill to 32 chars
            output = String.format("%32s", output).replace(CHAR_SPACE, CHAR_ZERO);
            return output;
        } catch (IOException e) {
            Log.e(TAG, "Error digesting MD5: " + e.getLocalizedMessage());
            return null;
        } finally {
            try {
                is.close();
            } catch (IOException e) {
                Log.e(TAG, "Exception on closing MD5 input stream", e);
            }
        }
    }

    public static boolean copy(File src, File dst) throws IOException {
        FileInputStream inStream = new FileInputStream(src);
        FileOutputStream outStream = new FileOutputStream(dst);
        FileChannel inChannel = inStream.getChannel();
        FileChannel outChannel = outStream.getChannel();
        final long bytesToWrite = inChannel.size();
        final long bytesWritten = inChannel.transferTo(0, bytesToWrite, outChannel);
        inStream.close();
        outStream.close();
        return bytesWritten == bytesToWrite;
    }

    public static void clearCache(Context context) {
        final String recoveryCachePath = getRecoveryDataPath(context);
        File f = new File(recoveryCachePath);
        File[] files = f.listFiles();
        if (files != null) {
            Log.d(TAG, "Size: " + files.length);
            for (File file : files) {
                String filename = file.getName();

                if (filename.endsWith(".zip")) {
                    final boolean delete = file.delete();
                    if (delete) {
                        Log.d(TAG, "Deleted file " + filename);
                    } else {
                        Log.d(TAG, "Failed to delete file " + filename);
                    }
                }
            }
        }
    }

    public static boolean canCopyToCache(Context context, File file) {
        final String recoveryCachePath = getRecoveryDataPath(context);
        // Make sure to not fill userdata completely.
        final long bufferSpace = installFromUserdata(context)
                ? Long.parseLong(context.getString(R.string.minimumSpaceUserdataMB)) * 1024 * 1024
                : 0;
        final long fileSize = file.length() + bufferSpace;
        final long cacheSize = getAvailablePartitionSizeInBytes(new File(recoveryCachePath));
        return fileSize > 0 && cacheSize >= fileSize;
    }

    public static String getFilenameFromDownloadableItem(DownloadableItem item) {
        StringBuilder filename = new StringBuilder();

        filename = getFilenameForItem(item, "update_");

        return filename.toString();
    }

    private static StringBuilder getFilenameForItem(DownloadableItem item, String type) {
        StringBuilder filename = new StringBuilder();
        filename.append("fp_");
        if (item != null) {
            filename.append(type);
            filename.append(item.getId());
        }
        filename.append(".zip");
        return filename;
    }

    public static String getDownloadTitleFromDownloadableItem(DownloadableItem item) {
        String title = "";
        if (item != null) {
            Version version = (Version) item;
            title = version.getHumanReadableName();
        }
        return title;
    }

    public static boolean isDeviceSupported(Context context) {
        String[] supportedDevices = context.getResources().getStringArray(R.array.known_boards);
        for (String device : supportedDevices) {
            if (device.equals(Build.BOARD)) {
                return true;
            }
        }
        return false;
    }

    private static Map<String, String> buildProps;

    public static Map<String, String> getpropAll() {

        if (buildProps == null) {
            buildProps = new HashMap<>();
            ProcessBuilder pb = new ProcessBuilder("/system/bin/getprop");
            pb.redirectErrorStream(true);
            Pattern propRegex = Pattern.compile("\\[([^\\]]+)\\]: \\[([^\\]]+)\\]");

            Process p;
            InputStream is = null;
            try {
                p = pb.start();
                is = p.getInputStream();
                Scanner scan = new Scanner(is);
                String prop;
                do {
                    prop = scan.nextLine();
                    Matcher match = propRegex.matcher(prop);
                    if (match.find()) {
                        buildProps.put(match.group(1), match.group(2));
                    }
                } while (!prop.isEmpty());
            } catch (NoSuchElementException e) {
            } catch (IOException e) {
            }
        }
        return buildProps;
    }

    public static String getprop(String name, String defaultValue) {
        String result;
        if (getpropAll().containsKey(name)) {
            result = getpropAll().get(name);
        } else {
            result = defaultValue;
        }
        return result;
    }

    public static String getOtaPackagePath(Context context, DownloadableItem item) {
        return getRecoveryDataPath(context) + getFilenameFromDownloadableItem(item);
    }

    public static boolean fileExists(String otaPackagePath) {
        File f = new File(otaPackagePath);
        return f.exists();
    }

    public static String getPath(final Context context, final Uri uri) {
        String filePath = uri.getPath();
        if ("content".equalsIgnoreCase(uri.getScheme())) {

            //Get the zip file name
            String[] path = filePath.split("/");
            String downloadIdStr = "";
            if (path != null && path.length > 0) {
                downloadIdStr = path[path.length - 1];
            }
            long downloadId = 0;
            try {
                downloadId = Long.parseLong(downloadIdStr);
            } catch (NumberFormatException nfe) {
                Log.w(TAG, "NumberFormatException: " + nfe.getMessage());
            }

            DownloadManager downloadManager = (DownloadManager) context.getSystemService(Context.DOWNLOAD_SERVICE);
            DownloadManager.Query query = new DownloadManager.Query();

            query.setFilterById(downloadId);

            Cursor cursor = downloadManager != null ? downloadManager.query(query) : null;

            if (cursor != null && cursor.moveToFirst()) {
                int columnIndex = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS);
                int status = cursor.getInt(columnIndex);

                switch (status) {
                    case DownloadManager.STATUS_SUCCESSFUL: {
                        filePath = downloadManager.getUriForDownloadedFile(downloadId).getPath();
                        break;
                    }
                    case DownloadManager.STATUS_FAILED:
                    case DownloadManager.STATUS_PAUSED:
                    case DownloadManager.STATUS_PENDING:
                    case DownloadManager.STATUS_RUNNING:
                    default:
                        filePath = "";
                        break;
                }
            }
        }

        return filePath;
    }

    public static boolean isInternetEnabled(Context context) {
        ConnectivityManager manager = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkInfo activeNetwork = manager.getActiveNetworkInfo();
        boolean isConnected = activeNetwork != null && activeNetwork.isConnectedOrConnecting();
        return isConnected;
    }

    public static boolean isWiFiEnabled(Context context) {

        ConnectivityManager manager = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);

        NetworkInfo network = manager.getActiveNetworkInfo();
        return network != null &&
                network.getType() == ConnectivityManager.TYPE_WIFI &&
                network.isConnectedOrConnecting();
    }

    public static boolean isBatteryLevelOk(Context context) {
        IntentFilter ifilter = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
        Intent batteryStatus = context.registerReceiver(null, ifilter);
        int level = batteryStatus.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = batteryStatus.getIntExtra(BatteryManager.EXTRA_SCALE, -1);

        float batteryPct = level / (float) scale;

        if (batteryPct >= Float.parseFloat(context.getResources().getString(R.string.minimumBatteryLevel))) {
            return true;
        }
        return false;
    }

    public static boolean hasMicronDDRChipset() {
        try {
            BufferedReader reader = new BufferedReader(new FileReader("/proc/sys/dev/ddr/vendor"));
            final String ddrChipsetVendor = reader.readLine().trim();
            Log.d(TAG, "Detected DDR chipset vendor:" + ddrChipsetVendor);
            if (ddrChipsetVendor.equals("Micron")) {
                return true;
            }
        } catch (Exception e) {
            // The file does not exist on earlier Android 6 builds. Safely ignore any exceptions.
            Log.w(TAG, "DDR chipset vendor file could not be read.");
        }

        return false;
    }

    /**
     * Check if we are potentially affected by a L-M-N upgrade issue related to encryption.
     *
     * If all of the following requirements are met, updates from M to N are currently broken:
     *  * The phone was originally on Android 5.
     *  * Storage is encrypted.
     *  * A PIN, password or pattern is set and used also while booting ("secure boot-up")
     *
     * We don't have a proper way to check if the phone was originally on Android 5. However, we can
     * safely exclude any devices with Micron (vs. the previous Samsung) chipset, as they were never
     * shipped with Android 5, and our Android 5 versions would miss required patches for them.
     */
    public static boolean hasLMNStorageEncryptionIssue(Context context) {
        String deviceAndroidVersion = VersionParserHelper.getDeviceVersion(context).getAndroidVersion();
        String updateAndroidVersion = VersionParserHelper.getLatestVersion(context).getAndroidVersion();

        if (!deviceAndroidVersion.isEmpty() && !updateAndroidVersion.isEmpty()) {
            int deviceAndroidMajorVersion = Integer.parseInt(deviceAndroidVersion.replaceFirst("\\..*", ""));
            int updateAndroidMajorVersion = Integer.parseInt(updateAndroidVersion.replaceFirst("\\..*", ""));

            // The issue occurs only when upgrading from M to N.
            if (deviceAndroidMajorVersion != 6 || updateAndroidMajorVersion != 7) {
                return false;
            }
        }

        // Are we on the new Micron DDR chipset? The issue can't occur then.
        if (hasMicronDDRChipset()) {
            return false;
        }

        DevicePolicyManager devicePolicyManager = context.getSystemService(DevicePolicyManager.class);
        final int status = devicePolicyManager.getStorageEncryptionStatus();
        switch (status) {
            case DevicePolicyManager.ENCRYPTION_STATUS_ACTIVE:
            case DevicePolicyManager.ENCRYPTION_STATUS_ACTIVE_PER_USER:
                return true;
        }

        return false;
    }

    public static void restartUpdater(AppCompatActivity activity) {
        Intent startActivity = new Intent(activity.getApplicationContext(), UpdaterActivity.class);
        int pendingIntentId = 123456;
        PendingIntent pendingIntent = PendingIntent.getActivity(activity.getApplicationContext(), pendingIntentId, startActivity, PendingIntent.FLAG_CANCEL_CURRENT);
        AlarmManager mgr = (AlarmManager) activity.getApplicationContext().getSystemService(Context.ALARM_SERVICE);
        mgr.set(AlarmManager.RTC, System.currentTimeMillis() + 100, pendingIntent);
        System.exit(0);
    }

    public static int getVersionCode(Context context) {
        PackageManager packageManager = context.getPackageManager();
        String packageName = context.getPackageName();

        int versionCode = 0;

        try {
            versionCode = packageManager.getPackageInfo(packageName, 0).versionCode;
        } catch (PackageManager.NameNotFoundException e) {
            Log.e(TAG, "App versionCode cannot be retrieved", e);
        }

        return versionCode;
    }

    public static int getCurrentDate() {
        Date date = new Date(System.currentTimeMillis());
        SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMdd");
        String dateString = sdf.format(date);
        int intDate = Integer.valueOf(dateString);
        return intDate;
    }

    public static boolean installFromUserdata(Context context) {
        String deviceAndroidVersion = VersionParserHelper.getDeviceVersion(context).getAndroidVersion();

        if (!deviceAndroidVersion.isEmpty()) {
            int deviceAndroidMajorVersion = Integer.parseInt(deviceAndroidVersion.replaceFirst("\\..*", ""));

            // Install from userdata is only available from Android 7
            if (deviceAndroidMajorVersion >= 7) {
                return true;
            }
        }
        return false;
    }

    private static String getRecoveryDataPath(Context context) {
        if (installFromUserdata(context)) {
            return context.getString(R.string.recoveryUserdataPath);
        }
        return context.getString(R.string.recoveryCachePath);
    }

    public static void alertNoRecoveryCacheSpace(Context context) {
        final int messageStrId;
        if (installFromUserdata(context)) {
            Log.e(TAG, "Not enough space on userdata.");
            messageStrId = R.string.no_space_available_internal_storage_message;
        } else {
            Log.e(TAG, "Not enough space on /cache.");
            messageStrId = R.string.no_space_available_cache_message;
        }

        AlertDialog.Builder noSpaceDialog = new AlertDialog.Builder(context);
        noSpaceDialog.setTitle(messageStrId);
        noSpaceDialog.setPositiveButton(R.string.got_it, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface dialog, int id) {
                // do nothing, since the state is still the same
            }
        });
        noSpaceDialog.create();
        noSpaceDialog.show();
    }
}

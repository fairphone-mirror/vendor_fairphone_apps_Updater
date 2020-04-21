package com.fairphone.updater.tools;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.SharedPreferences;

import com.fairphone.updater.R;
import com.fairphone.updater.UpdaterActivity;

public class Prefs {

    public static final String PREFERENCE_CONFIG_MD_5 = "CONFIG_MD5";
    public static final String PREFERENCE_DISPLAYED_NOTIFICATION_MESSAGES = "DisplayedNotificationMessages";
    public static final String PREFERENCE_CURRENT_UPDATER_STATE = "CurrentUpdaterState";
    public static final String PREFERENCE_SELECTED_VERSION_NUMBER = "SelectedVersionNumber";
    public static final String PREFERENCE_SELECTED_VERSION_TYPE = "SelectedVersionImageType";
    public static final String PREFERENCE_BETA_MODE = "BetaMode";
    public static final String PREFERENCE_LAST_CONFIG_DOWNLOAD_IN_MS = "LAST_CONFIG_DOWNLOAD_IN_MS";

    private static final String PREFERENCE_OTA_DOWNLOAD_URL = "OtaDownloadUrl";
    private static final String PREFERENCE_LAST_CONFIG_DOWNLOAD_ID = "LastConfigDownloadId";
    private static final String PREFERENCE_LAST_UPDATE_DOWNLOAD_ID = "LatestUpdateDownloadId";

    private static final String FAIRPHONE_UPDATER_PREFERENCES = "FairphoneUpdaterPreferences";

    public static SharedPreferences getUpdaterPrefs(Context context) {
        return context.getSharedPreferences(Prefs.FAIRPHONE_UPDATER_PREFERENCES, Context.MODE_PRIVATE);
    }

    public static void setOtaDownloadUrl(Context context, String newUrl) {
        SharedPreferences.Editor editor = getUpdaterPrefs(context).edit();
        editor.putString(PREFERENCE_OTA_DOWNLOAD_URL, newUrl);
        editor.apply();
    }

    public static boolean isBetaEnabled(Context context) {
        SharedPreferences prefs = getUpdaterPrefs(context);
        return prefs.getBoolean(Prefs.PREFERENCE_BETA_MODE, context.getResources().getBoolean(R.bool.defaultBetaStatus));
    }

    public static void enableBeta(Context context) {
        SharedPreferences.Editor editor = getUpdaterPrefs(context).edit();
        editor.putBoolean(Prefs.PREFERENCE_BETA_MODE, true);
        editor.apply();
    }

    public static String getOtaDownloadUrl(Context context) {
        SharedPreferences prefs = getUpdaterPrefs(context);
        return prefs.getString(PREFERENCE_OTA_DOWNLOAD_URL, context.getString(R.string.downloadUrl));
    }

    public static Long getLastConfigDownloadId(Context context) {
        SharedPreferences prefs = getUpdaterPrefs(context);
        return prefs.getLong(Prefs.PREFERENCE_LAST_CONFIG_DOWNLOAD_ID, 0);
    }

    public static void setLastConfigDownloadId(Context context, Long downloadId) {
        SharedPreferences.Editor editor = getUpdaterPrefs(context).edit();
        editor.putLong(Prefs.PREFERENCE_LAST_CONFIG_DOWNLOAD_ID, downloadId);
        editor.apply();
    }

    public static Long getLastUpdateDownloadId(Context context) {
        SharedPreferences prefs = getUpdaterPrefs(context);
        return prefs.getLong(Prefs.PREFERENCE_LAST_UPDATE_DOWNLOAD_ID, 0);
    }

    public static void setLastUpdateDownloadId(Context context, Long downloadId) {
        SharedPreferences.Editor editor = getUpdaterPrefs(context).edit();
        editor.putLong(Prefs.PREFERENCE_LAST_UPDATE_DOWNLOAD_ID, downloadId);
        editor.apply();
    }

    /**
     * Resets the updater SharedPrefs to "default" values.
     *
     * @param context
     */
    @SuppressLint("ApplySharedPref")
    public static void resetUpdaterPreferences(Context context) {
        SharedPreferences.Editor editor = Prefs.getUpdaterPrefs(context).edit();
        editor.putString(Prefs.PREFERENCE_CURRENT_UPDATER_STATE, UpdaterActivity.UpdaterState.NORMAL.name());
        editor.putInt(Prefs.PREFERENCE_SELECTED_VERSION_NUMBER, 0);
        editor.putString(Prefs.PREFERENCE_SELECTED_VERSION_TYPE, "");
        editor.remove(Prefs.PREFERENCE_LAST_CONFIG_DOWNLOAD_IN_MS);
        editor.commit();
    }
}

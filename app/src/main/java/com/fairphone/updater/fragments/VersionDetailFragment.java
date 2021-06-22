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

package com.fairphone.updater.fragments;

import android.app.DownloadManager;
import android.app.DownloadManager.Request;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.Html;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.text.style.URLSpan;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.View.OnClickListener;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import com.fairphone.updater.R;
import com.fairphone.updater.UpdaterActivity.HeaderType;
import com.fairphone.updater.UpdaterActivity.UpdaterState;
import com.fairphone.updater.data.Version;
import com.fairphone.updater.tools.Prefs;
import com.fairphone.updater.tools.Utils;

import java.net.MalformedURLException;
import java.net.URL;
import java.util.Locale;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;

public class VersionDetailFragment extends BaseFragment {

    private static final String TAG = VersionDetailFragment.class.getSimpleName();

    public enum DetailLayoutType {
        UPDATE_FAIRPHONE, LATEST_FAIRPHONE
    }

    private HeaderType mHeaderType;
    private String mHeaderText;
    private TextView mVersion_details_title_text;
    private TextView mVersion_release_notes_text;
    private Button mDownload_and_update_button;
    private TextView mVersion_details_name_text;
    private String mVersionDetailsTitle;
    private Version mSelectedVersion;
    private DetailLayoutType mDetailLayoutType;

    public VersionDetailFragment() {
        super();
    }

    @Nullable
    @Override
    public View onCreateView(LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_version_detail_fairphone, container, false);
    }

    @Override
    public void onViewCreated(View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        mVersion_details_title_text = view.findViewById(R.id.version_details_title_text);
        mVersion_details_name_text = view.findViewById(R.id.version_details_name_text);
        mVersion_release_notes_text = view.findViewById(R.id.version_release_notes_text);
        mDownload_and_update_button = view.findViewById(R.id.download_and_update_button);
    }

    @Override
    public void onResume() {
        super.onResume();

        setHeaderAndVersionDetailsTitles();
        mainActivity.updateHeader(mHeaderType, mHeaderText);
        updateVersionName();
        updateReleaseNotesText();
        setupDownloadAndUpdateButton();
    }

    private void setupDownloadAndUpdateButton() {
        setDownloadAndUpdateButtonText();
        mDownload_and_update_button.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                downloadUpdate(false);
            }
        });
    }

    private void setDownloadAndUpdateButtonText() {
        switch (mDetailLayoutType) {
            case UPDATE_FAIRPHONE:
                mDownload_and_update_button.setText(R.string.download_update);
                break;
            case LATEST_FAIRPHONE:
            default:
                mDownload_and_update_button.setText(R.string.download);
                break;
        }
    }

    private void updateReleaseNotesText() {
        if (mSelectedVersion != null && mVersion_release_notes_text != null) {
            Spanned styledText = Html.fromHtml(mSelectedVersion.getReleaseNotes(Locale.getDefault().getLanguage()));

            SpannableStringBuilder strBuilder = new SpannableStringBuilder(styledText);
            URLSpan[] urls = strBuilder.getSpans(0, styledText.length(), URLSpan.class);
            for(URLSpan span : urls) {
                initClickableLink(strBuilder, span);
            }

            mVersion_release_notes_text.setText(strBuilder);
            mVersion_release_notes_text.setMovementMethod(LinkMovementMethod.getInstance());
        }
    }

    private void initClickableLink(SpannableStringBuilder strBuilder, final URLSpan span) {
        int start = strBuilder.getSpanStart(span);
        int end = strBuilder.getSpanEnd(span);
        int flags = strBuilder.getSpanFlags(span);
        ClickableSpan clickable = new ClickableSpan() {
            public void onClick(@NonNull View view) {
                Intent browserIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(span.getURL()));
                startActivity(browserIntent);
            }
        };
        strBuilder.setSpan(clickable, start, end, flags);
        strBuilder.removeSpan(span);
    }

    private void updateVersionName() {
        mVersion_details_title_text.setText(mVersionDetailsTitle);
        if (mSelectedVersion != null) {
            mVersion_details_name_text.setText(mainActivity.getItemName(mSelectedVersion));
        }
    }

    public void setupFragment(Version selectedVersion, DetailLayoutType detailType) {
        mSelectedVersion = selectedVersion;
        mDetailLayoutType = detailType;
    }

    private void setHeaderAndVersionDetailsTitles() {
        mHeaderType = HeaderType.FAIRPHONE;
        if (mSelectedVersion != null) {
            mHeaderText = mSelectedVersion.getHumanReadableName();
        } else {
            mHeaderText = "";
        }

        switch (mDetailLayoutType) {
            case UPDATE_FAIRPHONE:
            case LATEST_FAIRPHONE:
                mVersionDetailsTitle = getString(R.string.latest_version);
                break;
        }
    }

    private Request createDownloadRequest(String url, String fileName, String downloadTitle) {
        try {
            return new Request(Uri.parse(url))
                    .setDestinationInExternalFilesDir(getContext().getApplicationContext(), null, fileName)
                    .setAllowedNetworkTypes(Request.NETWORK_WIFI | Request.NETWORK_MOBILE)
                    .setAllowedOverRoaming(false)
                    .setTitle(downloadTitle);
        } catch (Exception e) {
            Log.w(TAG, "Error setting the download request: " + e.getLocalizedMessage());
            return null;
        }
    }

    private void downloadUpdate(boolean allowMobileDataConnection) {
        final boolean isWifiEnabled = Utils.isWiFiEnabled(getContext());
        final boolean isBatteryLevelOk = Utils.isBatteryLevelOk(getContext());
        final boolean hasLMNStorageEncryptionIssue = Utils.hasLMNStorageEncryptionIssue(getContext());

        if (!isWifiEnabled && !allowMobileDataConnection) {
            showNoWifiConnectionAvailableAlertDialog();
            return;
        }
        if (!isBatteryLevelOk) {
            showChargeBatteryAlertDialog();
            return;
        }
        if (hasLMNStorageEncryptionIssue) {
            showDisableStorageEncryptionAlertDialog();
            return;
        }
        if (mSelectedVersion.hasEraseAllPartitionWarning()) {
            showEraseAllDataAlertDialog();
            return;
        }
        showBackupAlertDialog();
    }

    private void startUpdateDownload() {
        if (mainActivity.getCurrentUpdaterState() != UpdaterState.NORMAL) {
            mainActivity.setSelectedVersion(null);
            return;
        }
        mainActivity.setSelectedVersion(mSelectedVersion);
        //TODO: Move logic to create download link to a separate method/class
        // set the download for the latest version on the download manager
        String fileName = Utils.getFilenameFromDownloadableItem(mSelectedVersion);
        String downloadTitle = Utils.getDownloadTitleFromDownloadableItem(mSelectedVersion);
        String download_link = mSelectedVersion.getDownloadLink();
        if (!(download_link.startsWith("http://") || download_link.startsWith("https://"))) {
            // If the download URL is a relative path, make it an absolute
            download_link = Prefs.getOtaDownloadUrl(requireContext()) + "/" + download_link;
            // Sanitize URL - e.g. turn http://a.b//c/./d/../e to http://a.b/c/e
            download_link = download_link.replaceAll("([^:])//", "/");
            download_link = download_link.replaceAll("/([^/]+)/\\.\\./", "/");
            download_link = download_link.replaceAll("/\\./", "/");
            try {
                download_link = new URL(download_link).toExternalForm();
            } catch (MalformedURLException e) {
                Log.w(TAG, "Potentially malformed download link " + download_link + ": " + e.getLocalizedMessage());
            }
        }
        Request request = createDownloadRequest(download_link, fileName, downloadTitle);
        DownloadManager downloadManager = (DownloadManager) mainActivity.getSystemService(Context.DOWNLOAD_SERVICE);
        if (request != null && downloadManager != null) {
            //Guarantee that only we have only one download
            long oldDownloadId = Prefs.getLastUpdateDownloadId(requireContext());
            if (oldDownloadId != 0) {
                downloadManager.remove(oldDownloadId);
                Prefs.setLastUpdateDownloadId(requireContext(), 0L);
            }

            long mLatestUpdateDownloadId = downloadManager.enqueue(request);

            // save it on the shared preferences
            Prefs.setLastUpdateDownloadId(requireContext(), mLatestUpdateDownloadId);

            // change state to download
            mainActivity.updateStatePreference(UpdaterState.DOWNLOAD);
            mainActivity.changeFragment(mainActivity.getFragmentFromState());
        } else {
            Toast.makeText(mainActivity, getResources().getString(R.string.error_downloading) + " " + downloadTitle, Toast.LENGTH_LONG).show();
        }
    }

    private void showNoWifiConnectionAvailableAlertDialog() {
        new AlertDialog.Builder(getContext())
                .setIcon(R.drawable.ic_signal_wifi_4_bar_fpblue_24dp)
                .setTitle(R.string.no_wifi_available_warning_title)
                .setMessage(R.string.no_wifi_available_warning_message)
                .setPositiveButton(android.R.string.ok, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        downloadUpdate(true);
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void showChargeBatteryAlertDialog() {
        new AlertDialog.Builder(mainActivity)
                .setIcon(R.drawable.ic_battery_std_fpblue_24dp)
                .setTitle(R.string.charge_battery)
                .setPositiveButton(R.string.got_it, null)
                .show();
    }

    private void showDisableStorageEncryptionAlertDialog() {
        new AlertDialog.Builder(mainActivity)
                .setMessage(R.string.disable_storage_encryption_lock)
                .setPositiveButton(R.string.security_settings, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int id) {
                        openSecuritySettings();
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showBackupAlertDialog() {
        final AlertDialog backupDialog = new AlertDialog.Builder(mainActivity)
                .setMessage(R.string.dialog_backup_message)
                .setPositiveButton(R.string.dialog_backup_positive, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int id) {
                        startUpdateDownload();
                    }
                })
                .setNegativeButton(R.string.dialog_backup_negative, null)
                .show();
        ((TextView)backupDialog.findViewById(android.R.id.message)).setMovementMethod(LinkMovementMethod.getInstance());
    }

    private void showEraseAllDataAlertDialog() {
        new AlertDialog.Builder(mainActivity)
                .setTitle(android.R.string.dialog_alert_title)
                .setMessage(R.string.erase_all_partitions_warning_message)
                .setPositiveButton(android.R.string.yes, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        startUpdateDownload();
                    }
                })
                .setNegativeButton(android.R.string.no, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int which) {
                        mainActivity.setSelectedVersion(null);
                    }
                })
                .show();
    }

    private void openSecuritySettings() {
        Intent intent = new Intent();
        intent.setAction(Settings.ACTION_SECURITY_SETTINGS);
        startActivity(intent);
    }
}

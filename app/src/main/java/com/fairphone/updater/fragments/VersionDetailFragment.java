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
import android.content.res.Resources;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.support.annotation.Nullable;
import android.support.v7.app.AlertDialog;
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
import com.fairphone.updater.UpdaterActivity;
import com.fairphone.updater.UpdaterActivity.HeaderType;
import com.fairphone.updater.UpdaterActivity.UpdaterState;
import com.fairphone.updater.data.Version;
import com.fairphone.updater.tools.Utils;

import java.net.MalformedURLException;
import java.net.URL;
import java.util.Locale;

public class VersionDetailFragment extends BaseFragment {

    private static final String TAG = VersionDetailFragment.class.getSimpleName();

    public enum DetailLayoutType {
        UPDATE_FAIRPHONE, LATEST_FAIRPHONE, FAIRPHONE
    }

    private HeaderType mHeaderType;
    private String mHeaderText;
    private TextView mVersion_details_title_text;
    private TextView mVersion_release_notes_text;
    private Button mDownload_and_update_button;
    private TextView mVersion_details_name_text;
    private String mVersionDetailsTitle;
    private Version mSelectedVersion;
    private DownloadManager mDownloadManager;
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

        mVersion_details_title_text = (TextView) view.findViewById(R.id.version_details_title_text);
        mVersion_details_name_text = (TextView) view.findViewById(R.id.version_details_name_text);

        mVersion_release_notes_text = (TextView) view.findViewById(R.id.version_release_notes_text);

        mDownload_and_update_button = (Button) view.findViewById(R.id.download_and_update_button);
    }

    private void setupDownloadAndUpdateButton() {
        setDownloadAndUpdateButtonText();

        mDownload_and_update_button.setOnClickListener(new OnClickListener() {

            @Override
            public void onClick(View v) {
                final boolean isWifiEnabled = Utils.isWiFiEnabled(mainActivity);
                final boolean isBatteryLevelOk = Utils.isBatteryLevelOk(mainActivity);
                final boolean hasLMNStorageEncryptionIssue = Utils.hasLMNStorageEncryptionIssue(mainActivity);

                if (isWifiEnabled && isBatteryLevelOk && !hasLMNStorageEncryptionIssue) {
                    startDownload();
                    return;
                }

                if (!isWifiEnabled) {
                    AlertDialog.Builder wifiDialog = new AlertDialog.Builder(mainActivity);
                    wifiDialog.setIcon(R.drawable.ic_signal_wifi_4_bar_fpblue_24dp);
                    wifiDialog.setTitle(R.string.connect_to_wifi);
                    wifiDialog.setPositiveButton(R.string.got_it, new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface dialog, int id) {
                            // do nothing, since the state is still the same
                        }
                    });
                    wifiDialog.create();
                    wifiDialog.show();
                }

                if (!isBatteryLevelOk) {
                    AlertDialog.Builder batteryDialog = new AlertDialog.Builder(mainActivity);
                    batteryDialog.setIcon(R.drawable.ic_battery_std_fpblue_24dp);
                    batteryDialog.setTitle(R.string.charge_battery);
                    batteryDialog.setPositiveButton(R.string.got_it, new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface dialog, int id) {
                            // do nothing, since the state is still the same
                        }
                    });
                    batteryDialog.create();
                    batteryDialog.show();
                }

                if (hasLMNStorageEncryptionIssue) {
                    AlertDialog.Builder storageDialog = new AlertDialog.Builder(mainActivity);
                    storageDialog.setMessage(R.string.disable_storage_encryption_lock);
                    storageDialog.setPositiveButton(R.string.security_settings, new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface dialog, int id) {
                            Intent intent = new Intent();
                            intent.setAction(Settings.ACTION_SECURITY_SETTINGS);
                            startActivity(intent);
                        }
                    });
                    storageDialog.setNegativeButton(R.string.cancel, new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface dialog, int id) {
                            // do nothing, since the state is still the same
                        }
                    });
                    storageDialog.create();
                    storageDialog.show();
                }
            }
        });
    }

    private void setDownloadAndUpdateButtonText() {
        switch (mDetailLayoutType) {
            case UPDATE_FAIRPHONE:
                mDownload_and_update_button.setText(R.string.install_update);
                break;
            case LATEST_FAIRPHONE:
            case FAIRPHONE:
            default:
                mDownload_and_update_button.setText(R.string.install);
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

    private void initClickableLink(SpannableStringBuilder strBuilder, final URLSpan span)
    {
        int start = strBuilder.getSpanStart(span);
        int end = strBuilder.getSpanEnd(span);
        int flags = strBuilder.getSpanFlags(span);
        ClickableSpan clickable = new ClickableSpan() {
            public void onClick(View view) {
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

        Resources resources = mainActivity.getResources();

        if (mSelectedVersion != null) {
            mHeaderType = UpdaterActivity.getHeaderTypeFromImageType(mSelectedVersion.getImageType());
        } else {
            mHeaderType = HeaderType.FAIRPHONE;
        }

        switch (mDetailLayoutType) {
            case UPDATE_FAIRPHONE:
            case LATEST_FAIRPHONE:
                mHeaderText = mSelectedVersion.getHumanReadableName();
                mVersionDetailsTitle = resources.getString(R.string.latest_version);
                break;
            case FAIRPHONE:
            default:
                mHeaderText = mSelectedVersion.getHumanReadableName();
                mVersionDetailsTitle = resources.getString(R.string.additional_download);
                break;
        }
    }

    private Request createDownloadRequest(String url, String fileName, String downloadTitle) {

        Request request;
        try {
            request = new Request(Uri.parse(url));
            request.setDestinationInExternalFilesDir(getContext().getApplicationContext(), null, fileName);
            request.setAllowedNetworkTypes(DownloadManager.Request.NETWORK_WIFI);
            request.setAllowedOverRoaming(false);

            request.setTitle(downloadTitle);
        } catch (Exception e) {
            Log.w(TAG, "Error setting the download request: " + e.getLocalizedMessage());
            request = null;
        }

        return request;
    }

    private void startUpdateDownload() {
        boolean isWifiEnabled = Utils.isWiFiEnabled(mainActivity);
        boolean isBatteryLevelOk = Utils.isBatteryLevelOk(mainActivity);

        if (isWifiEnabled && isBatteryLevelOk) {
            if (mSelectedVersion != null) {
                // set the download for the latest version on the download
                // manager
                String fileName = Utils.getFilenameFromDownloadableItem(mSelectedVersion);
                String downloadTitle = Utils.getDownloadTitleFromDownloadableItem(mSelectedVersion);
                String download_link = mSelectedVersion.getDownloadLink();
                if (!(download_link.startsWith("http://") || download_link.startsWith("https://"))) {
                    // If the download URL is a relative path, make it an absolute
                    download_link = mainActivity.getPreferenceOtaDownloadUrl() + "/" + download_link;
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
                if (request != null && mDownloadManager != null) {
                    //Guarantee that only we have only one download
                    long oldDownloadId = mainActivity.getLatestUpdateDownloadIdFromSharedPreference();
                    if (oldDownloadId != 0) {
                        mDownloadManager.remove(oldDownloadId);
                        mainActivity.saveLatestUpdateDownloadId(0);
                    }

                    long mLatestUpdateDownloadId = mDownloadManager.enqueue(request);

                    // save it on the shared preferences
                    mainActivity.saveLatestUpdateDownloadId(mLatestUpdateDownloadId);

                    // change state to download
                    mainActivity.updateStatePreference(UpdaterState.DOWNLOAD);
                    mainActivity.changeFragment(mainActivity.getFragmentFromState());
                } else {
                    Toast.makeText(mainActivity, getResources().getString(R.string.error_downloading) + " " + downloadTitle, Toast.LENGTH_LONG).show();
                }
            }
        } else {
            Resources resources = this.getResources();

            if (!isWifiEnabled) {
                AlertDialog.Builder wifiDialog = new AlertDialog.Builder(mainActivity);
                wifiDialog.setIcon(R.drawable.ic_signal_wifi_4_bar_fpblue_24dp);
                wifiDialog.setTitle(resources.getString(R.string.connect_to_wifi));
                wifiDialog.setPositiveButton(resources.getString(R.string.got_it), new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int id) {
                        // do nothing, since the state is still the same
                    }
                });
                wifiDialog.create();
                wifiDialog.show();
            }

            if (!isBatteryLevelOk) {
                AlertDialog.Builder batteryDialog = new AlertDialog.Builder(mainActivity);
                batteryDialog.setIcon(R.drawable.ic_battery_std_fpblue_24dp);
                batteryDialog.setTitle(resources.getString(R.string.charge_battery));
                batteryDialog.setPositiveButton(resources.getString(R.string.got_it), new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int id) {
                        // do nothing, since the state is still the same
                    }
                });
                batteryDialog.create();
                batteryDialog.show();
            }
        }
    }

    @Override
    public void onResume() {
        super.onResume();

        mDownloadManager = (DownloadManager) mainActivity.getSystemService(Context.DOWNLOAD_SERVICE);

        setHeaderAndVersionDetailsTitles();
        mainActivity.updateHeader(mHeaderType, mHeaderText);
        updateVersionName();
        updateReleaseNotesText();
        setupDownloadAndUpdateButton();
    }

    private void startDownload() {
        if (mSelectedVersion != null) {
            mainActivity.setSelectedVersion(mSelectedVersion);
            showEraseAllDataWarning();
        }
    }

    private void showEraseAllDataWarning() {

        final UpdaterState currentState = mainActivity.getCurrentUpdaterState();

        if (mSelectedVersion != null && mSelectedVersion.hasEraseAllPartitionWarning()) {
            new AlertDialog.Builder(mainActivity).setTitle(android.R.string.dialog_alert_title).setMessage(R.string.erase_all_partitions_warning_message)
                    .setPositiveButton(android.R.string.yes, new DialogInterface.OnClickListener() {

                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            if (currentState == UpdaterState.NORMAL) {
                                startUpdateDownload();
                            }
                        }
                    }).setNegativeButton(android.R.string.no, new DialogInterface.OnClickListener() {
                public void onClick(DialogInterface dialog, int which) {
                    mainActivity.setSelectedVersion(null);
                }
            }).show();
        } else {
            if (currentState == UpdaterState.NORMAL) {
                startUpdateDownload();
            } else {
                mainActivity.setSelectedVersion(null);
            }
        }
    }
}

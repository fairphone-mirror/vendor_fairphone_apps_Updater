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

package com.fairphone.updater.data;

import android.support.annotation.NonNull;
import android.support.annotation.Nullable;
import android.text.TextUtils;
import android.util.Log;

import java.util.HashMap;
import java.util.Map;

public abstract class DownloadableItem {

    private static final String TAG = "DownloadableItem";

    public static final String DEFAULT_NOTES_LANG = "en";

    private String mId;
    private String mName;
    private String mOtaDownloadLink;
    private String mOtaMd5Sum;
    private String mBuildNumber;
    private final Map<String, String> mReleaseNotesMap;

    DownloadableItem() {
        mId = "";
        mName = "";
        mOtaDownloadLink = "";
        mOtaMd5Sum = "";
        mBuildNumber = "";
        mReleaseNotesMap = new HashMap<>();
    }

    public String getId() {
        return mId;
    }

    public void setId(@NonNull String id) {
        mId = id;
    }

    public String getName() {
        return mName;
    }

    public void setName(String name) {
        mName = name;
    }

    public String getDownloadLink() {
        return mOtaDownloadLink;
    }

    public void setDownloadLink(String mDownloadLink) {
        mOtaDownloadLink = mDownloadLink;
    }

    public String getMd5Sum() {
        return mOtaMd5Sum;
    }

    public void setMd5Sum(String mMd5Sum) {
        mOtaMd5Sum = mMd5Sum;
    }

    public void setBuildNumber(String buildNumber) {
        mBuildNumber = buildNumber;
    }

    public String getBuildNumber() {
        return mBuildNumber;
    }

    public String getReleaseNotes(String language) {
        String releaseNotes = "";

        if (mReleaseNotesMap.containsKey(language)) {
            releaseNotes = mReleaseNotesMap.get(language);
        } else if (mReleaseNotesMap.containsKey(DEFAULT_NOTES_LANG)) {
            releaseNotes = mReleaseNotesMap.get(DEFAULT_NOTES_LANG);
        }
        return TextUtils.isEmpty(releaseNotes) ? "" : releaseNotes;
    }

    public void setReleaseNotes(String language, String releaseNotes) {
        mReleaseNotesMap.put(language.toLowerCase(), releaseNotes);
    }

    public boolean isNewerVersionThan(@Nullable DownloadableItem item) {
        boolean result = false;

        if (item != null) {
            result = !mId.equals(item.mId);
        } else {
            Log.e(TAG, "Invalid Number for Version");
        }

        return result;
    }
}

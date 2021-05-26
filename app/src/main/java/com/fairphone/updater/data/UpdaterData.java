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

import android.util.Log;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class UpdaterData {

    private static final String TAG = "UpdaterData";

    private static UpdaterData mInstance;

    private String mLatestVersionNumber;
    private final Map<String, Version> mVersionMap;
    private final Map<String, Message> mMessagesMap;

    public static UpdaterData getInstance() {
        if (mInstance == null) {
            mInstance = new UpdaterData();
        }
        return mInstance;
    }

    private UpdaterData() {
        mLatestVersionNumber = "0";
        mVersionMap = new HashMap<>();
        mMessagesMap = new HashMap<>();
    }

    public void resetUpdaterData() {
        mLatestVersionNumber = "0";
        mVersionMap.clear();
        mMessagesMap.clear();
    }

    private static String getLatestVersionFromTag(String latestVersion) {
        String latestVersionNumber;
        try {
            latestVersionNumber = latestVersion;
        } catch (NumberFormatException e) {
            Log.w(TAG, "Error decoding latest version number. Defaulting to 0: " + e.getLocalizedMessage());
            latestVersionNumber = "0";
        }
        return latestVersionNumber;
    }

    public void setLatestVersionNumber(String latestVersion) {
        mLatestVersionNumber = getLatestVersionFromTag(latestVersion);
    }

    public void addVersion(Version version) {
        mVersionMap.put(version.getId(), version);
    }

    public void addMessage(Message message) {
        mMessagesMap.put(message.getId(), message);
    }

    public Version getLatestVersion() {
        return mVersionMap.get(mLatestVersionNumber);
    }

    private static List<Version> mapToOrderedVersionList(Collection<Version> a) {
        List<Version> retval = new ArrayList<>(a);
        Collections.sort(retval);
        return retval;
    }

    private static List<Message> mapToOrderedMessageList(Collection<Message> a) {
        List<Message> retval = new ArrayList<>(a);
        Collections.sort(retval);
        return retval;
    }

    public List<Version> getVersionList() {
        return mapToOrderedVersionList(mVersionMap.values());
    }

    public List<Message> getMessageList() {
        return mapToOrderedMessageList(mMessagesMap.values());
    }

    public Version getVersion(String versionNumber) {
        return mVersionMap.get(versionNumber);
    }

    public boolean isVersionListNotEmpty() {
        return !mVersionMap.isEmpty();
    }

    public boolean isMessageListEmpty() {
        return mMessagesMap.isEmpty();
    }
}

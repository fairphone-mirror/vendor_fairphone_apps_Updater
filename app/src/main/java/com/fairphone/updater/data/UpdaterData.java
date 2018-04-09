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

    private static final String TAG = UpdaterData.class.getSimpleName();

    private static UpdaterData mInstance;

    private String mLatestAOSPVersionNumber;

    private String mLatestFairphoneVersionNumber;

    private final Map<String, Version> mAOSPVersionMap;

    private final Map<String, Version> mFairphoneVersionMap;

    private final Map<String, Store> mAppStoresMap;

    private final Map<String, Message> mMessagesMap;

    public static UpdaterData getInstance() {
        if (mInstance == null) {
            mInstance = new UpdaterData();
        }
        return mInstance;
    }

    private UpdaterData() {
        mLatestAOSPVersionNumber = "0";
        mLatestFairphoneVersionNumber = "0";
        mAOSPVersionMap = new HashMap<>();
        mFairphoneVersionMap = new HashMap<>();
        mAppStoresMap = new HashMap<>();
        mMessagesMap = new HashMap<>();
    }

    public void resetUpdaterData() {
        mLatestAOSPVersionNumber = "0";
        mLatestFairphoneVersionNumber = "0";
        mAOSPVersionMap.clear();
        mFairphoneVersionMap.clear();
        mAppStoresMap.clear();
        mMessagesMap.clear();
    }

    public void setLatestAOSPVersionNumber(String latestVersion) {
        mLatestAOSPVersionNumber = getLatestVersionFromTag(latestVersion);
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

    public void setLatestFairphoneVersionNumber(String latestVersion) {
        mLatestFairphoneVersionNumber = getLatestVersionFromTag(latestVersion);
    }

    public void addAOSPVersion(Version version) {
        mAOSPVersionMap.put(version.getId(), version);
    }

    public void addFairphoneVersion(Version version) {
        mFairphoneVersionMap.put(version.getId(), version);
    }

    public void addAppStore(Store store) {
        mAppStoresMap.put(store.getId(), store);
    }

    public void addMessage(Message message) {
        mMessagesMap.put(message.getId(), message);
    }

    public Version getLatestVersion(String imageType) {
        Version version = null;
        if (Version.IMAGE_TYPE_AOSP.equalsIgnoreCase(imageType)) {
            version = mAOSPVersionMap.get(mLatestAOSPVersionNumber);
        } else if (Version.IMAGE_TYPE_FAIRPHONE.equalsIgnoreCase(imageType)) {
            version = mFairphoneVersionMap.get(mLatestFairphoneVersionNumber);
        }

        return version;
    }

    private static List<Version> mapToOrderedVersionList(Collection<Version> a) {
        List<Version> retval = new ArrayList<>();
        for (Version version : a) {
            retval.add(version);
        }
        Collections.sort(retval);
        return retval;
    }

    private static List<Store> mapToOrderedStoreList(Collection<Store> a) {
        List<Store> retval = new ArrayList<>();
        for (Store store : a) {
            retval.add(store);
        }
        Collections.sort(retval);
        return retval;
    }

    private static List<Message> mapToOrderedMessageList(Collection<Message> a) {
        List<Message> retval = new ArrayList<>();
        for (Message message : a) {
            retval.add(message);
        }
        Collections.sort(retval);
        return retval;
    }

    public List<Version> getAOSPVersionList() {
        return mapToOrderedVersionList(mAOSPVersionMap.values());
    }

    public List<Version> getFairphoneVersionList() {
        return mapToOrderedVersionList(mFairphoneVersionMap.values());
    }

    public List<Store> getAppStoreList() {
        return mapToOrderedStoreList(mAppStoresMap.values());
    }

    public List<Message> getMessageList() {
        return mapToOrderedMessageList(mMessagesMap.values());
    }

    public Version getVersion(String imageType, String versionNumber) {
        Version version = null;
        if (Version.IMAGE_TYPE_AOSP.equalsIgnoreCase(imageType)) {
            version = mAOSPVersionMap.get(versionNumber);
        } else if (Version.IMAGE_TYPE_FAIRPHONE.equalsIgnoreCase(imageType)) {
            version = mFairphoneVersionMap.get(versionNumber);
        }

        return version;
    }

    public Store getStore(String storeNumber) {
        return mAppStoresMap.get(storeNumber);
    }

    public boolean isAOSPVersionListNotEmpty() {
        return !mAOSPVersionMap.isEmpty();
    }

    public boolean isFairphoneVersionListNotEmpty() {
        return !mFairphoneVersionMap.isEmpty();
    }

    public boolean isAppStoreListEmpty() {
        return mAppStoresMap.isEmpty();
    }

    public boolean isMessageListEmpty() {
        return mMessagesMap.isEmpty();
    }
}

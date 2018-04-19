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

import android.support.annotation.Nullable;
import android.util.Log;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Version extends DownloadableItem implements Comparable<Version> {

    private static final String TAG = "Version";

    public static final String IMAGE_TYPE_AOSP = "AOSP";
    public static final String IMAGE_TYPE_FAIRPHONE = "FAIRPHONE";
    public static final String ZIP_INSTALL_VERSION = "999";

    private String mImageType;
    private boolean mErasePartitionsWarning;
    private String mBasebandVersion;

    public Version() {
        super();
        mImageType = IMAGE_TYPE_FAIRPHONE;
        mErasePartitionsWarning = false;
        mBasebandVersion = "";
    }

    public void setEraseAllPartitionWarning() {
        mErasePartitionsWarning = true;
    }

    public boolean hasEraseAllPartitionWarning() {
        return mErasePartitionsWarning;
    }

    public void setImageType(String imageType) {
        mImageType = imageType;
    }

    public String getImageType() {
        return mImageType;
    }

    public String getBasebandVersion() {
        return mBasebandVersion;
    }

    public void setBasebandVersion(String basebandVersion) {
        mBasebandVersion = basebandVersion;
    }

    @Override
    public int compareTo(@Nullable Version another) {
        int retVal;
        if (another != null) {
            if (!getId().equals(another.getId()) && mImageType.equalsIgnoreCase(another.mImageType)) {
                retVal = 1;
            } else if (getId().equals(another.getId()) && mImageType.equalsIgnoreCase(another.mImageType)) {
                retVal = 0;
            } else {
                retVal = -1;
            }
        } else {
            retVal = 1;
        }
        return retVal;
    }

    /**
     * This method retrieves the int.int.int part of the fingerprint
     *
     * @return the version as string or empty string if no version was found
     */
    public String getBuildNumberFromId() {
        String id = getId();
        Pattern pattern = Pattern.compile(".*?(\\d+)(\\.)(\\d+)(\\.)(\\d+)", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);    // is this pattern sufficient?
        Matcher matcher = pattern.matcher(id);                             // get version number from fingerprint
        if (matcher.find()) {
            return matcher.group(1) + "." + matcher.group(3) + "." + matcher.group(5);
        }
        Log.d(TAG, String.format("Failed to determine version number from fingerprint: %s", id));
        return ""; /* we don't know what version is here */
    }

    /**
     * This method constructs the current version type from the device fingerprint
     *
     * @return A human (english) version type to be displayed on the screen
     */
    public String getCurrentImageType() {
        String id = getId();
        if (id.contains("gms")) {
            return "Fairphone OS";
        } else if (id.contains("sibon")) {
            return "Fairphone Open";
        } else if (id.contains("AOSP+")) {
            return "Fairphone Internal";
        } else {
            // we do have a version but.. we don't know about it. return the full "number"
            return id;
        }
    }

    public String getHumanReadableName() {
        return getName() + " " + getBuildNumber();
    }
}

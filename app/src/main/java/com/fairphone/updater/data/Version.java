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

import androidx.annotation.Nullable;

public class Version extends DownloadableItem implements Comparable<Version> {

    public static final String ZIP_INSTALL_VERSION = "999";

    private String mAndroidVersion;
    private boolean mErasePartitionsWarning;
    private String mBasebandVersion;

    public Version() {
        super();
        mAndroidVersion = "";
        mErasePartitionsWarning = false;
        mBasebandVersion = "";
    }

    public void setEraseAllPartitionWarning() {
        mErasePartitionsWarning = true;
    }

    public boolean hasEraseAllPartitionWarning() {
        return mErasePartitionsWarning;
    }

    public String getAndroidVersion() {
        return mAndroidVersion;
    }

    public void setAndroidVersion(String androidVersion) {
        mAndroidVersion = androidVersion;
    }

    public String getBasebandVersion() {
        return mBasebandVersion;
    }

    public void setBasebandVersion(String basebandVersion) {
        mBasebandVersion = basebandVersion;
    }

    @Override
    public int compareTo(@Nullable Version another) {
        return (another != null && getId().equals(another.getId()))? 0 : 1;
    }

    public String getHumanReadableName() {
        return getName() + " " + getBuildNumber();
    }
}

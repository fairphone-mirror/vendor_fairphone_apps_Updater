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

public class Store extends DownloadableItem implements Comparable<Store> {

    private boolean mShowDisclaimer;

    public Store() {
        super();
        mShowDisclaimer = false;
    }

    public boolean showDisclaimer() {
        return mShowDisclaimer;
    }

    public void setShowDisclaimer() {
        mShowDisclaimer = true;
    }

    @Override
    public int compareTo(@Nullable Store another) {
        int retVal;
        if (another != null) {
            if (!getId().equals(another.getId())) {
                retVal = 1;
            } else if (getId().equals(another.getId())) {
                retVal = 0;
            } else {
                retVal = -1;
            }
        } else {
            retVal = 1;
        }
        return retVal;
    }
}

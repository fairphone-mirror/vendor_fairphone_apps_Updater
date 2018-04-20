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
package com.fairphone.updater.tools;


import android.util.Log;

import java.io.File;
import java.io.IOException;

public final class PrivilegeChecker {
    private static final String TAG = PrivilegeChecker.class.getSimpleName();

    private static final boolean sIsPrivilegedApp;

    static {
        // If we have permissions to write instructions to the recovery, we are a privileged app.
        boolean success = false;
        try {
            File.createTempFile("updater-test", null, new File("/cache")).delete();
            success = true;
        } catch (IOException | SecurityException ignored) {
            success = false;
        } finally {
            sIsPrivilegedApp = success;
        }
        Log.i(TAG, "App is " + (sIsPrivilegedApp ? "" : "not") + " privileged.");
    }

    public static boolean isPrivilegedApp() {
        return sIsPrivilegedApp;
    }

}

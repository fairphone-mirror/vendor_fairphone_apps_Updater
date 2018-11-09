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
package com.fairphone.updater;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.support.v7.app.AppCompatActivity;
import android.util.Log;
import android.view.View;
import android.view.View.OnClickListener;
import android.widget.Button;
import android.widget.Toast;

import com.fairphone.updater.tools.PrivilegeChecker;
import com.fairphone.updater.tools.Utils;

public class BetaEnablerActivity extends AppCompatActivity {

    private static final String TAG = BetaEnablerActivity.class.getSimpleName();

    public static final String BETA_ENABLED = "1";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (Utils.isDeviceUnsupported(this)) {
            Log.d(TAG, "Device not supported.");
            Toast.makeText(this, R.string.device_not_supported_message, Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        if (!PrivilegeChecker.isPrivilegedApp()) {
            Log.d(TAG, "App needs to be a privileged system app.");
            Toast.makeText(this, R.string.unprivileged_message, Toast.LENGTH_LONG).show();
            finish();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        setContentView(R.layout.activity_beta_enabler);

        Button b = (Button) findViewById(R.id.beta_activator);

        if (!isBetaEnabled()) {
            b.setEnabled(true);
            b.setText(R.string.enable_beta);
            b.setOnClickListener(new OnClickListener() {
                @Override
                public void onClick(View v) {
                    Utils.enableBeta(getApplicationContext());
                    if (isBetaEnabled()) {
                        Button b = (Button) findViewById(R.id.beta_activator);
                        b.setEnabled(false);
                        b.setText(R.string.beta_is_enabled);
                        b.setOnClickListener(null);
                        final Handler handler = new Handler();
                        handler.postDelayed(new Runnable() {
                            @Override
                            public void run() {
                                Utils.restartUpdater(BetaEnablerActivity.this);
                            }
                        }, 1000);

                    } else {
                        Toast.makeText(getApplicationContext(), R.string.beta_activation_failed, Toast.LENGTH_LONG).show();
                    }
                }
            });
        }
    }

    private boolean isBetaEnabled() {
        SharedPreferences settings = getSharedPreferences(UpdaterActivity.FAIRPHONE_UPDATER_PREFERENCES, Context.MODE_PRIVATE);
        return settings.getBoolean(UpdaterActivity.PREFERENCE_BETA_MODE, getResources().getBoolean(R.bool.defaultBetaStatus));
    }

}

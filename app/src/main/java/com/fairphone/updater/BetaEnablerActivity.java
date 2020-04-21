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

import android.os.Bundle;
import android.os.Handler;
import android.util.Log;
import android.view.View;
import android.view.View.OnClickListener;
import android.widget.Button;
import android.widget.Toast;

import com.fairphone.updater.tools.Prefs;
import com.fairphone.updater.tools.PrivilegeChecker;
import com.fairphone.updater.tools.Utils;

import androidx.appcompat.app.AppCompatActivity;

public class BetaEnablerActivity extends AppCompatActivity {

    private static final String TAG = BetaEnablerActivity.class.getSimpleName();

    public static final String BETA_ENABLED = "1";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_beta_enabler);

        if (!Utils.isDeviceSupported(this)) {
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
        initBetaEnablerButton();
    }

    private void initBetaEnablerButton() {
        Button button = findViewById(R.id.beta_activator);

        if (!Prefs.isBetaEnabled(this)) {
            button.setEnabled(true);
            button.setText(R.string.enable_beta);
            button.setOnClickListener(new OnClickListener() {
                @Override
                public void onClick(View v) {
                    Prefs.enableBeta(BetaEnablerActivity.this);

                    if (Prefs.isBetaEnabled(BetaEnablerActivity.this)) {
                        Button button = findViewById(R.id.beta_activator);
                        button.setEnabled(false);
                        button.setText(R.string.beta_is_enabled);
                        button.setOnClickListener(null);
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
}

// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.muntashirakon.AppManager.settings;

import android.content.Intent;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.preference.Preference;

import io.github.muntashirakon.AppManager.R;

public class MainPreferences extends PreferenceFragment {

    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        setPreferencesFromResource(R.xml.preferences_main, rootKey);
    }

    @Override
    public boolean onPreferenceTreeClick(@NonNull Preference preference) {
        String key = preference.getKey();
        if (key == null) return super.onPreferenceTreeClick(preference);
        return switch (key) {
            case "about_device" -> {
                startActivity(new Intent(requireContext(), AboutDeviceActivity.class));
                yield true;
            }
            case "about_app" -> {
                startActivity(new Intent(requireContext(), AboutAppActivity.class));
                yield true;
            }
            default -> super.onPreferenceTreeClick(preference);
        };

    }

    @Override
    public void onStart() {
        super.onStart();
    }

}
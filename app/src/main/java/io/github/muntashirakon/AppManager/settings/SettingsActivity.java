package io.github.muntashirakon.AppManager.settings;

import android.os.Bundle;

import androidx.annotation.Nullable;
import androidx.fragment.app.FragmentTransaction;

import io.github.muntashirakon.AppManager.R;
import io.github.muntashirakon.AppManager.BaseActivity;

public class SettingsActivity extends BaseActivity {

    @Override
    protected void onAuthenticated(@Nullable Bundle savedInstanceState) {
        setContentView(R.layout.activity_settings);
        if (savedInstanceState == null) {
            MainPreferences fragment = new MainPreferences();
            FragmentTransaction transaction = getSupportFragmentManager().beginTransaction();
            transaction.replace(R.id.container, fragment);
            transaction.commit();
        }
    }

}
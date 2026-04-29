package io.github.muntashirakon.AppManager.settings;

import android.os.Bundle;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.fragment.app.FragmentTransaction;
import androidx.lifecycle.ViewModelProvider;

import io.github.muntashirakon.AppManager.BaseActivity;
import io.github.muntashirakon.AppManager.ExtensionsKt;
import io.github.muntashirakon.AppManager.R;
import io.github.muntashirakon.AppManager.misc.DeviceInfo2;
import io.github.muntashirakon.widget.NestedScrollView;

public class AboutAppActivity extends BaseActivity {

    @Override
    protected void onAuthenticated(@Nullable Bundle savedInstanceState) {
        setContentView(R.layout.activity_about_app);
        if (savedInstanceState == null) {
            AboutPreferences fragment = new AboutPreferences();
            FragmentTransaction transaction = getSupportFragmentManager().beginTransaction();
            transaction.replace(R.id.container, fragment);
            transaction.commit();
        }
    }

}
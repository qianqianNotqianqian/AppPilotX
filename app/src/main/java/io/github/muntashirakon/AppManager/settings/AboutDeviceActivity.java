package io.github.muntashirakon.AppManager.settings;

import android.os.Bundle;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.fragment.app.FragmentTransaction;
import androidx.lifecycle.ViewModelProvider;

import io.github.muntashirakon.AppManager.ExtensionsKt;
import io.github.muntashirakon.AppManager.R;
import io.github.muntashirakon.AppManager.BaseActivity;
import io.github.muntashirakon.AppManager.misc.DeviceInfo2;
import io.github.muntashirakon.widget.NestedScrollView;

public class AboutDeviceActivity extends BaseActivity {
    private MainPreferencesViewModel mModel;
    private TextView mTextView;
    @Override
    protected void onAuthenticated(@Nullable Bundle savedInstanceState) {
        setContentView(R.layout.activity_about_device);
        if (savedInstanceState == null) {
            mModel = new ViewModelProvider(this).get(MainPreferencesViewModel.class);
            mTextView = findViewById(R.id.content);
            mModel.getDeviceInfo().observe(this, deviceInfo ->
                    mTextView.setText(deviceInfo.toLocalizedString(this)));
            mModel.loadDeviceInfo(new DeviceInfo2(this));
        }
        NestedScrollView nestedScrollView = findViewById(R.id.nestedScrollView);
        ExtensionsKt.enableEdgeToEdgePaddingListener(
                nestedScrollView,
                false,
                false,
                null
        );
    }

}
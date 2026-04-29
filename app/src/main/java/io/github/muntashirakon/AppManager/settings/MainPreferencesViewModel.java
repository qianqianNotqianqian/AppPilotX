package io.github.muntashirakon.AppManager.settings;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import org.xmlpull.v1.XmlPullParserException;

import java.io.IOException;

import io.github.muntashirakon.AppManager.R;
import io.github.muntashirakon.AppManager.changelog.Changelog;
import io.github.muntashirakon.AppManager.changelog.ChangelogParser;
import io.github.muntashirakon.AppManager.logs.Log;
import io.github.muntashirakon.AppManager.misc.DeviceInfo2;
import io.github.muntashirakon.AppManager.utils.ThreadUtils;
import io.github.muntashirakon.lifecycle.SingleLiveEvent;

public class MainPreferencesViewModel extends AndroidViewModel {
    private static final String TAG = "AboutDevice-VM";
    private final MutableLiveData<DeviceInfo2> mDeviceInfo = new SingleLiveEvent<>();
    private final MutableLiveData<Changelog> mChangeLog = new SingleLiveEvent<>();
    public MainPreferencesViewModel(@NonNull Application application) {
        super(application);
        Log.d(TAG, "ViewModel 初始化成功");
    }

    public LiveData<DeviceInfo2> getDeviceInfo() {
        return mDeviceInfo;
    }

    public LiveData<Changelog> getChangeLog() {
        return mChangeLog;
    }

    public void loadChangeLog() {
        ThreadUtils.postOnBackgroundThread(() -> {
            try {
                Changelog changelog = new ChangelogParser(getApplication(), R.raw.changelog).parse();
                mChangeLog.postValue(changelog);
            } catch (IOException | XmlPullParserException e) {
                e.printStackTrace();
            }
        });
    }

    public void loadDeviceInfo(@NonNull DeviceInfo2 di) {
        Log.d(TAG, "收到加载设备信息请求");
        ThreadUtils.postOnBackgroundThread(() -> {
            try {
                Log.d(TAG, "后台线程开始加载设备信息...");
                di.loadInfo();
                Log.d(TAG, "设备信息加载完成");

                mDeviceInfo.postValue(di);
                Log.d(TAG, "已发送设备信息到 UI");
            } catch (Exception e) {
                Log.e(TAG, "❌ 加载设备信息时发生异常", e);
            }
        });
    }
}
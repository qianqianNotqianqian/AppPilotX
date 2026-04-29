// SPDX-License-Identifier: Apache-2.0 AND GPL-3.0-or-later
package io.github.muntashirakon.AppManager.scanner;

import static io.github.muntashirakon.AppManager.utils.UIUtils.getColoredText;
import static io.github.muntashirakon.AppManager.utils.UIUtils.getMonospacedText;
import static io.github.muntashirakon.AppManager.utils.UIUtils.getPrimaryText;
import static io.github.muntashirakon.AppManager.utils.UIUtils.getSmallerText;

import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.text.Spannable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;
import android.util.Pair;
import android.view.MenuItem;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.ActionBar;
import androidx.collection.ArrayMap;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentContainerView;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.card.MaterialCardView;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.io.File;
import java.io.FileNotFoundException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import io.github.muntashirakon.AppManager.ExtensionsKt;
import io.github.muntashirakon.AppManager.R;
import io.github.muntashirakon.AppManager.BaseActivity;
import io.github.muntashirakon.AppManager.intercept.IntentCompat;
import io.github.muntashirakon.AppManager.logs.Log;
import io.github.muntashirakon.AppManager.utils.FileUtils;
import io.github.muntashirakon.AppManager.utils.LangUtils;
import io.github.muntashirakon.AppManager.utils.TextUtilsCompat;
import io.github.muntashirakon.AppManager.utils.appearance.ColorCodes;
import io.github.muntashirakon.io.IoUtils;
import io.github.muntashirakon.util.UiUtils;
import io.github.muntashirakon.widget.NestedScrollView;

// Copyright 2015 Google, Inc.
public class ScannerActivity extends BaseActivity {

    @Nullable
    private ActionBar mActionBar;
    @Nullable
    private LinearProgressIndicator mProgressIndicator;
    @Nullable
    private ParcelFileDescriptor mFd;
    @Nullable
    private Uri mApkUri;
    private CharSequence mAppName;
    private ScannerViewModel mViewModel;

    private NestedScrollView nestedScrollView;
    private FragmentContainerView container;
    private static final int ANIM_DURATION = 280;
    private boolean isClassPageOpen = false;
    @Override
    protected void onDestroy() {
        FileUtils.deleteSilently(getCodeCacheDir());
        IoUtils.closeQuietly(mFd);
        super.onDestroy();
    }

    @Override
    protected void onAuthenticated(@NonNull Bundle bundle) {
        // 原有 Activity 逻辑
        setContentView(R.layout.activity_scanner);
        mViewModel = new ViewModelProvider(this).get(ScannerViewModel.class);
        mActionBar = getSupportActionBar();
        Intent intent = getIntent();
        mProgressIndicator = findViewById(R.id.progress_linear);
        mProgressIndicator.setVisibilityAfterHide(View.GONE);
        showProgress(true);

        mApkUri = IntentCompat.getDataUri(intent);
        if (mApkUri == null) {
            finish();
            return;
        }

        File apkFile = null;
        if (Intent.ACTION_VIEW.equals(intent.getAction())) {
            try {
                mFd = FileUtils.getFdFromUri(this, mApkUri, "r");
            } catch (FileNotFoundException e) {
                throw new RuntimeException(e);
            }
            apkFile = FileUtils.getFileFromFd(mFd);
        } else {
            String path = mApkUri.getPath();
            if (path != null) apkFile = new File(path);
        }

        mViewModel.setApkFile(apkFile);
        mViewModel.setApkUri(mApkUri);
        Log.d(this.getClass().getName(), mApkUri.getPath());

        // 视图绑定
        container = findViewById(R.id.container);
        nestedScrollView = findViewById(R.id.nestedScrollView);

        // 初始状态：容器隐藏在右侧
        container.setTranslationX(2000);
        container.setVisibility(View.GONE);

        // 边缘到Edge布局
        ExtensionsKt.enableEdgeToEdgePaddingListener(findViewById(R.id.nestedScrollView), false, false, null);
        OnBackPressedCallback backCallback = new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (isClassPageOpen) {
                    // 执行关闭动画 + 关闭Fragment
                    closeClassListWithAnimation();
                } else {
                    // 正常退出Activity
                    finish();
                }
            }
        };
        getOnBackPressedDispatcher().addCallback(this, backCallback);
        int cardColor = ColorCodes.getListItemColor1(this);
        MaterialCardView classesView = findViewById(R.id.classes);
        classesView.setCardBackgroundColor(cardColor);
        MaterialCardView trackersView = findViewById(R.id.tracker);
        trackersView.setCardBackgroundColor(cardColor);
        MaterialCardView libsView = findViewById(R.id.libs);
        libsView.setCardBackgroundColor(cardColor);
        MaterialCardView apkInfoView = findViewById(R.id.apk);
        apkInfoView.setCardBackgroundColor(cardColor);

        // APK 校验和
        mViewModel.apkChecksumsLiveData().observe(this, checksums -> {
            if (checksums == null) return;
            List<CharSequence> lines = new ArrayList<>();
            for (Pair<String, String> digest : checksums) {
                lines.add(new SpannableStringBuilder()
                        .append(getPrimaryText(this, digest.first + LangUtils.getSeparatorString()))
                        .append(getMonospacedText(digest.second)));
            }
            ((TextView) findViewById(R.id.apk_title)).setText(R.string.apk_checksums);
            ((TextView) findViewById(R.id.apk_description)).setText(TextUtilsCompat.joinSpannable("\n", lines));
        });

        // 包信息 & 标题
        mViewModel.packageInfoLiveData().observe(this, packageInfo -> {
            if (packageInfo != null) {
                String archiveFilePath = mViewModel.getApkFile().getAbsolutePath();
                final ApplicationInfo applicationInfo = packageInfo.applicationInfo;
                applicationInfo.publicSourceDir = archiveFilePath;
                applicationInfo.sourceDir = archiveFilePath;
                mAppName = applicationInfo.loadLabel(getPackageManager());
            } else {
                mAppName = mViewModel.getApkFile() != null ? mViewModel.getApkFile().getName() : mViewModel.getApkUri().getLastPathSegment();
            }
            setToolbarTitle(mAppName);
            setToolbarSubtitle(getString(R.string.scanner));
        });

        // 类列表点击
        mViewModel.allClassesLiveData().observe(this, allClasses -> {
            int size = allClasses == null ? 0 : allClasses.size();
            ((TextView) findViewById(R.id.classes_title)).setText(getResources().getQuantityString(R.plurals.classes, size, size));
            classesView.setOnClickListener(v -> {
                openClassListWithAnimation();
            });
        });

        // 追踪器
        mViewModel.trackerClassesLiveData().observe(this, this::setTrackerInfo);

        // 库信息（最后关闭进度）
        mViewModel.libraryClassesLiveData().observe(this, libraryClasses -> {
            setLibraryInfo(libraryClasses);
            showProgress(false);
        });

        // 开始加载
        mViewModel.loadSummary();
    }

    private void openClassListWithAnimation() {
        isClassPageOpen = true;

        // 显示容器
        container.setVisibility(View.VISIBLE);
        container.setTranslationX(2000);

        // 动画：主界面左滑，容器右滑进入
        nestedScrollView.animate()
                .translationX(-2000)
                .setDuration(ANIM_DURATION)
                .setInterpolator(new AccelerateDecelerateInterpolator())
                .start();

        container.animate()
                .translationX(0)
                .setDuration(ANIM_DURATION)
                .setInterpolator(new AccelerateDecelerateInterpolator())
                .start();

        loadNewFragment(new ClassListingFragment());
    }

    private void closeClassListWithAnimation() {
        isClassPageOpen = false;

        // 反向动画：容器右滑，主界面左滑回来
        container.animate()
                .translationX(2000)
                .setDuration(ANIM_DURATION)
                .setInterpolator(new AccelerateDecelerateInterpolator())
                .withEndAction(() -> {
                    container.setVisibility(View.GONE);
                    getSupportFragmentManager().popBackStack();
                })
                .start();

        nestedScrollView.animate()
                .translationX(0)
                .setDuration(ANIM_DURATION)
                .setInterpolator(new AccelerateDecelerateInterpolator())
                .start();
    }

    private void setLibraryInfo(@NonNull List<SignatureInfo> libraryInfoList) {
        Map<String, SpannableStringBuilder> foundLibInfoMap = new ArrayMap<>();
        foundLibInfoMap.putAll(getNativeLibraryInfo(false));
        for (SignatureInfo libraryInfo : libraryInfoList) {
            if (foundLibInfoMap.get(libraryInfo.label) == null) {
                foundLibInfoMap.put(libraryInfo.label, new SpannableStringBuilder()
                        .append(getPrimaryText(this, libraryInfo.label))
                        .append(getSmallerText(" (" + libraryInfo.type + ")")));
            }
            foundLibInfoMap.get(libraryInfo.label)
                    .append("\n")
                    .append(getMonospacedText(libraryInfo.signature))
                    .append(getSmallerText(" (" + libraryInfo.getCount() + ")"));
        }
        Set<String> foundLibNames = foundLibInfoMap.keySet();
        List<Spannable> foundLibInfoList = new ArrayList<>(foundLibInfoMap.values());
        int totalLibsFound = foundLibInfoList.size();
        foundLibInfoList.sort((o1, o2) -> o1.toString().compareToIgnoreCase(o2.toString()));
        Spanned foundLibsInfo = UiUtils.getOrderedList(foundLibInfoList);
        String summary = totalLibsFound == 0 ? getString(R.string.no_libs)
                : getResources().getQuantityString(R.plurals.libraries, totalLibsFound, totalLibsFound);

        ((TextView) findViewById(R.id.libs_title)).setText(summary);
        ((TextView) findViewById(R.id.libs_description)).setText(TextUtils.join(", ", foundLibNames));
        if (totalLibsFound == 0) return;
        findViewById(R.id.libs).setOnClickListener(v -> {
            LibraryInfoDialog fragment = LibraryInfoDialog.getInstance(summary, foundLibsInfo);
            fragment.show(getSupportFragmentManager(), LibraryInfoDialog.TAG);
        });
    }

    @NonNull
    private Map<String, SpannableStringBuilder> getNativeLibraryInfo(boolean trackerOnly) {
        Collection<String> nativeLibsInApk = mViewModel.getNativeLibraries();
        if (nativeLibsInApk.isEmpty()) return new HashMap<>();
        String[] libNames = getResources().getStringArray(R.array.lib_native_names);
        String[] libSignatures = getResources().getStringArray(R.array.lib_native_signatures);
        int[] isTracker = getResources().getIntArray(R.array.lib_native_is_tracker);
        List<String>[] matchedLibs = new List[libSignatures.length];
        Map<String, SpannableStringBuilder> foundNativeLibInfoMap = new ArrayMap<>();

        for (int i = 0; i < libSignatures.length; ++i) {
            if (trackerOnly && isTracker[i] == 0) continue;
            Pattern pattern = Pattern.compile(libSignatures[i]);
            for (String lib : nativeLibsInApk) {
                if (pattern.matcher(lib).find()) {
                    if (matchedLibs[i] == null) matchedLibs[i] = new ArrayList<>();
                    matchedLibs[i].add(lib);
                }
            }
            if (matchedLibs[i] == null) continue;
            SpannableStringBuilder builder = foundNativeLibInfoMap.get(libNames[i]);
            if (builder == null) {
                builder = new SpannableStringBuilder(getPrimaryText(this, libNames[i]));
                foundNativeLibInfoMap.put(libNames[i], builder);
            }
            for (String lib : matchedLibs[i]) {
                builder.append("\n").append(getMonospacedText(lib));
            }
        }
        return foundNativeLibInfoMap;
    }

    private void setTrackerInfo(@NonNull List<SignatureInfo> trackerInfoList) {
        Map<String, SpannableStringBuilder> foundTrackerInfoMap = new ArrayMap<>();
        foundTrackerInfoMap.putAll(getNativeLibraryInfo(true));
        boolean hasSecondDegree = false;

        for (SignatureInfo trackerInfo : trackerInfoList) {
            if (foundTrackerInfoMap.get(trackerInfo.label) == null) {
                foundTrackerInfoMap.put(trackerInfo.label, new SpannableStringBuilder()
                        .append(getPrimaryText(this, trackerInfo.label)));
            }
            foundTrackerInfoMap.get(trackerInfo.label)
                    .append("\n")
                    .append(getMonospacedText(trackerInfo.signature))
                    .append(getSmallerText(" (" + trackerInfo.getCount() + ")"));
            if (!hasSecondDegree) hasSecondDegree = trackerInfo.label.startsWith("²");
        }

        Set<String> foundTrackerNames = foundTrackerInfoMap.keySet();
        List<Spannable> foundTrackerInfo = new ArrayList<>(foundTrackerInfoMap.values());
        Collections.sort(foundTrackerInfo, (o1, o2) -> o1.toString().compareToIgnoreCase(o2.toString()));
        SpannableStringBuilder trackerList = new SpannableStringBuilder(UiUtils.getOrderedList(foundTrackerInfo));
        SpannableStringBuilder foundTrackerList = new SpannableStringBuilder();
        int totalTrackersFound = foundTrackerInfoMap.size();
        if (totalTrackersFound > 0) {
            foundTrackerList.append(getString(R.string.found_trackers)).append(" ")
                    .append(TextUtilsCompat.joinSpannable(", ", foundTrackerNames));
        }
        int totalTrackerClasses = mViewModel.getTrackerClasses().size();

        // 摘要
        CharSequence summary;
        if (totalTrackersFound == 0) {
            summary = getString(R.string.no_tracker_found);
        } else if (totalTrackersFound == 1) {
            summary = getResources().getQuantityString(R.plurals.tracker_and_classes, totalTrackerClasses, totalTrackerClasses);
        } else if (totalTrackersFound == 2) {
            summary = getResources().getQuantityString(R.plurals.two_trackers_and_classes, totalTrackerClasses, totalTrackerClasses);
        } else {
            summary = getResources().getQuantityString(R.plurals.other_trackers_and_classes, totalTrackersFound, totalTrackerClasses, totalTrackersFound);
        }

        CharSequence coloredSummary = totalTrackersFound == 0
                ? getColoredText(summary, ColorCodes.getScannerNoTrackerIndicatorColor(this))
                : getColoredText(summary, ColorCodes.getScannerTrackerIndicatorColor(this));

        TextView trackerInfoTitle = findViewById(R.id.tracker_title);
        TextView trackerInfoDescription = findViewById(R.id.tracker_description);
        trackerInfoTitle.setText(coloredSummary);

        if (totalTrackersFound == 0) {
            trackerInfoDescription.setVisibility(View.GONE);
            return;
        }
        trackerInfoDescription.setVisibility(View.VISIBLE);
        trackerInfoDescription.setText(foundTrackerList);

        boolean finalHasSecondDegree = hasSecondDegree;
        findViewById(R.id.tracker).setOnClickListener(v -> {
            TrackerInfoDialog fragment = TrackerInfoDialog.getInstance(coloredSummary, trackerList, finalHasSecondDegree);
            fragment.show(getSupportFragmentManager(), TrackerInfoDialog.TAG);
        });
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            getOnBackPressedDispatcher().onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    public void setSubtitle(CharSequence subtitle) {
        if (mActionBar != null) mActionBar.setSubtitle(subtitle);
    }

    void showProgress(boolean willShow) {
        if (mProgressIndicator == null) return;
        if (willShow) mProgressIndicator.show();
        else mProgressIndicator.hide();
    }

    public void loadNewFragment(Fragment fragment) {
        getSupportFragmentManager()
                .beginTransaction()
                .setCustomAnimations(0,0) // 关闭默认动画，我们自己做
                .replace(R.id.container, fragment)
                .addToBackStack(null)
                .commit();
    }
}
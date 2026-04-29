// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.muntashirakon.AppManager.intercept;

import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Parcelable;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.os.BundleCompat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import io.github.muntashirakon.AppManager.fm.FmUtils;

public class IntentCompat {
    public static void putWrappedParcelableExtra(@NonNull Intent intent, @Nullable String name,
                                                 @Nullable Parcelable parcelable) {
        Bundle bundle = new Bundle();
        bundle.putParcelable(name, parcelable);
        intent.putExtra(name, bundle);
    }

    @Nullable
    public static <T extends Parcelable> T getUnwrappedParcelableExtra(@NonNull Intent intent,
                                                                       @Nullable String name,
                                                                       @NonNull Class<T> clazz) {
        Bundle bundle = intent.getBundleExtra(name);
        if (bundle == null) {
            return null;
        }
        return BundleCompat.getParcelable(bundle, name, clazz);
    }

    @Nullable
    public static Uri getDataUri(@Nullable Intent intent) {
        if (intent == null) {
            return null;
        }

        // 处理 ACTION_SEND 分享文件
        if (Intent.ACTION_SEND.equals(intent.getAction())) {
            Uri streamUri = getStreamUri(intent);
            return sanitizeUri(streamUri);
        }

        // 普通情况获取 data Uri
        return sanitizeUri(intent.getData());
    }

    // 从 EXTRA_STREAM 中安全获取 Uri
    private static Uri getStreamUri(Intent intent) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                return intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri.class);
            }
        } catch (Exception e) {
            return null;
        }
        return null;
    }

    // 内联实现 FmUtils.sanitizeContentInput 的核心逻辑：安全校验 Uri
    private static Uri sanitizeUri(@Nullable Uri uri) {
        if (uri == null) return null;

        // 只允许 content:// 和 file:// 协议（安全过滤）
        String scheme = uri.getScheme();
        if ("content".equals(scheme) || "file".equals(scheme)) {
            return uri;
        }

        // 不安全的 Uri 直接返回 null
        return null;
    }
    @Nullable
    public static <T extends Parcelable> ArrayList<T> getParcelableArrayListExtra(@NonNull Intent intent,
                                                                                  @Nullable String name,
                                                                                  @NonNull Class<? extends T> clazz) {
        return androidx.core.content.IntentCompat.getParcelableArrayListExtra(intent, name, clazz);
    }
    @Nullable
    public static List<Uri> getDataUris(@NonNull Intent intent) {
        if (Intent.ACTION_SEND_MULTIPLE.equals(intent.getAction())) {
            List<Uri> inputUris = getParcelableArrayListExtra(intent, Intent.EXTRA_STREAM, Uri.class);
            if (inputUris == null) {
                return null;
            }
            List<Uri> filteredUris = new ArrayList<>(inputUris.size());
            for (Uri uri : inputUris) {
                Uri fixedUri = FmUtils.sanitizeContentInput(uri);
                if (fixedUri != null) {
                    filteredUris.add(fixedUri);
                }
            }
            return filteredUris.isEmpty() ? null : filteredUris;
        }
        Uri uri = getDataUri(intent);
        return uri != null ? Collections.singletonList(uri) : null;
    }

}
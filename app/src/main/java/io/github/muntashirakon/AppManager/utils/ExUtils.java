package io.github.muntashirakon.AppManager.utils;


import android.os.Build;
import android.os.DeadObjectException;
import android.os.DeadSystemException;
import android.os.RemoteException;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.jetbrains.annotations.Contract;

import java.io.IOException;

import io.github.muntashirakon.AppManager.logs.Log;
import io.github.muntashirakon.compat.ObjectsCompat;

public class ExUtils {

    /**
     * 将异常包装成 IOException 抛出
     */

    @Contract("_ -> fail")
    public static <T> T rethrowAsIOException(@NonNull Throwable e) throws IOException {
        IOException ioException = new IOException(e.getMessage());
        //noinspection UnnecessaryInitCause
        ioException.initCause(e);
        throw ioException;
    }

    @NonNull
    public static <T> T requireNonNullElse(ThrowingRunnable<T> r, T defaultObj) {
        return ObjectsCompat.requireNonNullElse(exceptionAsNull(r), defaultObj);
    }

    @Nullable
    public static <T> T exceptionAsNull(ThrowingRunnable<T> r) {
        try {
            return r.run();
        } catch (Throwable th) {
            return null;
        }
    }

    @Contract("_ -> fail")
    public static <T> T rethrowFromSystemServer(@NonNull RemoteException e) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            throw e.rethrowFromSystemServer();
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && e instanceof DeadObjectException) {
            throw new RuntimeException(new DeadSystemException());
        } else {
            throw new RuntimeException(e);
        }
    }

    public interface ThrowingRunnable<T> {
        T run() throws Throwable;
    }

    public interface ThrowingRunnableNoReturn {
        void run() throws Throwable;
    }

    public static void exceptionAsIgnored(ThrowingRunnableNoReturn r) {
        try {
            r.run();
        } catch (Throwable th) {
            Log.w("ExUtils", "(Suppressed error)", th);
        }
    }
}
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.muntashirakon.AppManager.compat;

import android.app.usage.IUsageStatsManager;
import android.app.usage.UsageEvents;
import android.content.Context;
import android.os.RemoteException;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresPermission;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import io.github.muntashirakon.AppManager.ipc.ProxyBinder;
import io.github.muntashirakon.AppManager.self.SelfPermissions;
import io.github.muntashirakon.AppManager.users.Users;
import io.github.muntashirakon.AppManager.utils.ArrayUtils;
import io.github.muntashirakon.AppManager.utils.ExUtils;

public final class UsageStatsManagerCompat {
    private static final String SYS_USAGE_STATS_SERVICE = "usagestats";

    private static final String USAGE_STATS_SERVICE_NAME;

    static {
        USAGE_STATS_SERVICE_NAME = Context.USAGE_STATS_SERVICE;
    }

    @RequiresPermission("android.permission.PACKAGE_USAGE_STATS")
    @Nullable
    public static UsageEvents queryEvents(long beginTime, long endTime, int userId) {
        try {
            IUsageStatsManager usm = getUsageStatsManager();
            String callingPackage = SelfPermissions.getCallingPackage(Users.getSelfOrRemoteUid());
            return usm.queryEventsForUser(beginTime, endTime, userId, callingPackage);
        } catch (RemoteException e) {
            return ExUtils.rethrowFromSystemServer(e);
        }
    }

    /**
     * Note: This method should only be used when sorted entries are required as the operations done
     * here are expensive.
     */
    @RequiresPermission("android.permission.PACKAGE_USAGE_STATS")
    @NonNull
    public static List<UsageEvents.Event> queryEventsSorted(long beginTime, long endTime, int userId, int[] filterEvents) {
        List<UsageEvents.Event> filteredEvents = new ArrayList<>();
        UsageEvents events = queryEvents(beginTime, endTime, userId);
        if (events != null) {
            while (events.hasNextEvent()) {
                UsageEvents.Event event = new UsageEvents.Event();
                events.getNextEvent(event);
                if (ArrayUtils.contains(filterEvents, event.getEventType())) {
                    filteredEvents.add(event);
                }
            }
            Collections.sort(filteredEvents, (o1, o2) -> -Long.compare(o1.getTimeStamp(), o2.getTimeStamp()));
        }
        return filteredEvents;
    }

    public static IUsageStatsManager getUsageStatsManager() {
        return IUsageStatsManager.Stub.asInterface(ProxyBinder.getService(USAGE_STATS_SERVICE_NAME));
    }
}

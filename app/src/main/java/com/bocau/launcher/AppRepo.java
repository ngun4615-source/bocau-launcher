package com.bocau.launcher;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Handler;
import android.os.Looper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Danh sách app có thể mở (tải ở luồng nền). */
final class AppRepo {
    private AppRepo() {}

    static List<AppInfo> apps = new ArrayList<>();
    static Map<String, AppInfo> byKey = new HashMap<>();

    static void load(final Context ctx, final Runnable done) {
        final Context app = ctx.getApplicationContext();
        new Thread(new Runnable() {
            @Override public void run() {
                PackageManager pm = app.getPackageManager();
                Intent q = new Intent(Intent.ACTION_MAIN);
                q.addCategory(Intent.CATEGORY_LAUNCHER);
                List<ResolveInfo> ris = pm.queryIntentActivities(q, 0);
                final List<AppInfo> list = new ArrayList<>();
                final Map<String, AppInfo> map = new HashMap<>();
                for (ResolveInfo ri : ris) {
                    if (ri.activityInfo == null) continue;
                    if (app.getPackageName().equals(ri.activityInfo.packageName)) continue;
                    AppInfo a = new AppInfo();
                    a.pkg = ri.activityInfo.packageName;
                    a.cls = ri.activityInfo.name;
                    try {
                        CharSequence l = ri.loadLabel(pm);
                        a.label = l == null ? a.pkg : l.toString();
                        a.icon = ri.loadIcon(pm);
                    } catch (Exception e) {
                        a.label = a.pkg;
                    }
                    list.add(a);
                    map.put(a.key(), a);
                }
                Collections.sort(list, new Comparator<AppInfo>() {
                    @Override public int compare(AppInfo x, AppInfo y) {
                        return x.label.toLowerCase(Locale.ROOT).compareTo(y.label.toLowerCase(Locale.ROOT));
                    }
                });
                new Handler(Looper.getMainLooper()).post(new Runnable() {
                    @Override public void run() {
                        apps = list;
                        byKey = map;
                        if (done != null) done.run();
                    }
                });
            }
        }).start();
    }
}

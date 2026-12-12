package com.bocau.launcher;

import android.app.Notification;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

/** Lấy thông báo mới nhất để hiện ở ô "Thông báo hiện ở đây" trên trang chủ. */
public class NotifService extends NotificationListenerService {

    static volatile String lastPkg, lastLabel, lastTitle, lastText;
    static volatile Runnable onChange;

    static boolean isEnabled(Context c) {
        String s = Settings.Secure.getString(c.getContentResolver(), "enabled_notification_listeners");
        return s != null && s.contains(c.getPackageName());
    }

    @Override public void onListenerConnected() { refresh(); }

    @Override public void onNotificationPosted(StatusBarNotification sbn) {
        if (usable(sbn)) { take(sbn); fire(); }
    }

    @Override public void onNotificationRemoved(StatusBarNotification sbn) { refresh(); }

    private boolean usable(StatusBarNotification sbn) {
        if (sbn == null || sbn.getNotification() == null) return false;
        if (sbn.isOngoing()) return false;
        if (getPackageName().equals(sbn.getPackageName())) return false;
        if ((sbn.getNotification().flags & Notification.FLAG_GROUP_SUMMARY) != 0) return false;
        CharSequence t = sbn.getNotification().extras.getCharSequence(Notification.EXTRA_TITLE);
        CharSequence x = sbn.getNotification().extras.getCharSequence(Notification.EXTRA_TEXT);
        return (t != null && t.length() > 0) || (x != null && x.length() > 0);
    }

    private void take(StatusBarNotification sbn) {
        CharSequence t = sbn.getNotification().extras.getCharSequence(Notification.EXTRA_TITLE);
        CharSequence x = sbn.getNotification().extras.getCharSequence(Notification.EXTRA_TEXT);
        lastPkg = sbn.getPackageName();
        lastTitle = t == null ? "" : t.toString();
        lastText = x == null ? "" : x.toString();
        String label = lastPkg;
        try {
            PackageManager pm = getPackageManager();
            label = pm.getApplicationLabel(pm.getApplicationInfo(lastPkg, 0)).toString();
        } catch (Exception ignored) { }
        lastLabel = label;
    }

    private void refresh() {
        StatusBarNotification[] all;
        try { all = getActiveNotifications(); } catch (Exception e) { all = null; }
        StatusBarNotification newest = null;
        if (all != null) {
            for (StatusBarNotification s : all) {
                if (usable(s) && (newest == null || s.getPostTime() > newest.getPostTime())) newest = s;
            }
        }
        if (newest == null) {
            lastPkg = null; lastLabel = null; lastTitle = null; lastText = null;
        } else {
            take(newest);
        }
        fire();
    }

    private void fire() {
        new Handler(Looper.getMainLooper()).post(new Runnable() {
            @Override public void run() {
                Runnable r = onChange;
                if (r != null) r.run();
            }
        });
    }
}

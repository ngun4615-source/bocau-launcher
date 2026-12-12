package com.bocau.launcher;

import android.content.Context;
import android.content.SharedPreferences;

/** Đọc/ghi cài đặt. Mọi tùy chỉnh của launcher nằm ở đây. */
final class Prefs {
    private Prefs() {}

    static SharedPreferences sp(Context c) {
        return c.getSharedPreferences("cfg", Context.MODE_PRIVATE);
    }

    static int i(Context c, String k, int d) { return sp(c).getInt(k, d); }
    static boolean b(Context c, String k, boolean d) { return sp(c).getBoolean(k, d); }
    static String s(Context c, String k, String d) { return sp(c).getString(k, d); }

    static void putI(Context c, String k, int v) { sp(c).edit().putInt(k, v).apply(); }
    static void putB(Context c, String k, boolean v) { sp(c).edit().putBoolean(k, v).apply(); }
    static void putS(Context c, String k, String v) { sp(c).edit().putString(k, v).apply(); }
    static void remove(Context c, String k) { sp(c).edit().remove(k).apply(); }
}

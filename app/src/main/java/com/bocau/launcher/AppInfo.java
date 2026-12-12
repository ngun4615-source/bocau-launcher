package com.bocau.launcher;

import android.graphics.drawable.Drawable;

final class AppInfo {
    String label;
    String pkg;
    String cls;
    Drawable icon;
    /** true = ô "Cài đặt nâng cao" (hình bồ câu nhỏ), không phải app thật. */
    boolean settings;

    String key() { return pkg + "/" + cls; }

    /** Mỗi View cần một bản Drawable riêng, nếu dùng chung icon sẽ bị sai kích thước. */
    Drawable newIcon() {
        if (icon == null) return null;
        Drawable.ConstantState cs = icon.getConstantState();
        return cs == null ? icon : cs.newDrawable().mutate();
    }
}

package com.bocau.launcher;

import android.app.Activity;
import android.app.WallpaperManager;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

/** Setting nâng cao: chỉnh mọi thứ của launcher. Thay đổi có hiệu lực ngay khi quay lại trang chủ. */
public class SettingsActivity extends Activity {

    private static final int BG = 0xFF1E1B2E;
    private static final int ACCENT = 0xFF5A52D5;
    private static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT;
    private static final int WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;

    private LinearLayout col;

    private int dp(float v) { return Ui.dp(this, v); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);

        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(BG);
        col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(18), dp(22), dp(18), dp(40));
        sv.addView(col, new ViewGroup.LayoutParams(MATCH, WRAP));
        setContentView(sv);

        TextView title = new TextView(this);
        title.setText("Cài đặt nâng cao");
        title.setTextColor(Color.WHITE);
        title.setTextSize(26);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        col.addView(title);
        note("Chỉnh xong cứ bấm Back, trang chủ sẽ cập nhật ngay.");

        section("Hệ thống");
        button("Đặt làm launcher mặc định", new Runnable() {
            @Override public void run() {
                try {
                    startActivity(new Intent(Settings.ACTION_HOME_SETTINGS));
                } catch (Exception e) {
                    toast("Vào Cài đặt > Ứng dụng > Ứng dụng mặc định > Ứng dụng màn hình chính");
                }
            }
        });
        button("Cấp quyền đọc thông báo (cho ô thông báo)", new Runnable() {
            @Override public void run() {
                try {
                    startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
                } catch (Exception e) { toast("Không mở được"); }
            }
        });
        button("Mở thông tin app này (để bật \"Cho phép cài đặt bị hạn chế\")", new Runnable() {
            @Override public void run() {
                try {
                    startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.parse("package:" + getPackageName())));
                } catch (Exception e) { toast("Không mở được"); }
            }
        });
        button("Đổi hình nền", new Runnable() {
            @Override public void run() {
                try {
                    startActivity(Intent.createChooser(new Intent(Intent.ACTION_SET_WALLPAPER), "Chọn hình nền"));
                } catch (Exception e) { toast("Không mở được"); }
            }
        });
        button("Dùng hình nền núi tím mẫu", new Runnable() {
            @Override public void run() {
                try {
                    WallpaperManager.getInstance(SettingsActivity.this).setResource(R.drawable.wallpaper_default);
                    toast("Đã đặt hình nền");
                } catch (Exception e) { toast("Không đặt được hình nền"); }
            }
        });

        section("Trang chủ");
        sw("Hiện ô thông báo", "show_notif", true);
        sw("Hiện % pin", "show_battery", true);
        sw("Hiện chim xoài trên cành", "show_sticker", true);
        sw("Đồng hồ 24 giờ", "clock24", false);
        seek("Cỡ chữ đồng hồ", "clock_size", 36, 96, 60, "sp");
        seek("Số hàng ô app", "rows", 1, 3, 2, " hàng");
        sw("Hiện tên app dưới ô", "labels_home", false);
        seek("Cỡ icon app", "icon", 40, 72, 56, "dp");

        section("Thanh điều hướng 2 cạnh");
        note("Trái: mở app nhanh. Phải: ghi chú. Chạm hoặc vuốt vào trong để mở.");
        sw("Bật thanh bên trái", "bar_left", true);
        sw("Bật thanh bên phải", "bar_right", true);
        seek("Độ dày thanh", "bar_w", 6, 28, 14, "dp");
        seek("Chiều cao thanh", "bar_h", 10, 60, 30, "%");
        seek("Vị trí thanh (từ trên xuống)", "bar_y", 5, 70, 30, "%");
        colors("Màu thanh", "bar_color", 0xB3A66FA0,
                0xB3A66FA0, 0xB3FFFFFF, 0xB300B0FF, 0xB3FF5252, 0xB3FFD54F, 0xB369F0AE);

        section("Ngăn tất cả app");
        seek("Số cột", "d_cols", 3, 5, 4, " cột");
        seek("Số hàng mỗi trang", "d_rows", 3, 6, 4, " hàng");
        sw("Hiện tên app", "labels_drawer", true);
        colors("Màu nền ngăn app", "drawer_bg", 0xFF5A52D5,
                0xFF5A52D5, 0xFF1E1B2E, 0xFF263238, 0xFF1B5E20, 0xFF880E4F, 0xFFBF360C);

        section("Khác");
        button("Xem lại màn hình hướng dẫn (lần mở trang chủ tới)", new Runnable() {
            @Override public void run() {
                Prefs.putB(SettingsActivity.this, "intro_done", false);
                toast("Hướng dẫn sẽ hiện lại khi mở lại launcher");
            }
        });
        button("Đặt lại các ô app trang chủ về mặc định", new Runnable() {
            @Override public void run() {
                Prefs.putB(SettingsActivity.this, "slots_init", false);
                toast("Quay về trang chủ để nạp lại ô mặc định");
            }
        });
        button("Xóa ghi chú", new Runnable() {
            @Override public void run() {
                Prefs.putS(SettingsActivity.this, "note", "");
                toast("Đã xóa ghi chú");
            }
        });
    }

    // ---------------------------------------------------------------- helpers

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }

    private void section(String t) {
        TextView v = new TextView(this);
        v.setText(t);
        v.setTextColor(0xFFB9B3FF);
        v.setTextSize(15);
        v.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(WRAP, WRAP);
        lp.topMargin = dp(28);
        lp.bottomMargin = dp(6);
        col.addView(v, lp);
    }

    private void note(String t) {
        TextView v = new TextView(this);
        v.setText(t);
        v.setTextColor(0xAAFFFFFF);
        v.setTextSize(13);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(WRAP, WRAP);
        lp.topMargin = dp(4);
        col.addView(v, lp);
    }

    private void button(String label, final Runnable r) {
        Button bt = new Button(this);
        bt.setText(label);
        bt.setAllCaps(false);
        bt.setTextColor(Color.WHITE);
        bt.setBackground(Ui.round(this, ACCENT, 10));
        bt.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { r.run(); }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(MATCH, WRAP);
        lp.topMargin = dp(8);
        col.addView(bt, lp);
    }

    private void sw(String label, final String key, boolean def) {
        Switch s = new Switch(this);
        s.setText(label);
        s.setTextColor(Color.WHITE);
        s.setTextSize(16);
        s.setChecked(Prefs.b(this, key, def));
        s.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton b, boolean on) {
                Prefs.putB(SettingsActivity.this, key, on);
            }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(MATCH, WRAP);
        lp.topMargin = dp(12);
        col.addView(s, lp);
    }

    private void seek(final String label, final String key, final int min, int max, int def, final String unit) {
        final TextView t = new TextView(this);
        t.setTextColor(Color.WHITE);
        t.setTextSize(16);
        int cur = Prefs.i(this, key, def);
        cur = Math.max(min, Math.min(max, cur));
        t.setText(label + ": " + cur + unit);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(WRAP, WRAP);
        lp.topMargin = dp(14);
        col.addView(t, lp);

        SeekBar sb = new SeekBar(this);
        sb.setMax(max - min);
        sb.setProgress(cur - min);
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean user) {
                int v = p + min;
                t.setText(label + ": " + v + unit);
                if (user) Prefs.putI(SettingsActivity.this, key, v);
            }
            @Override public void onStartTrackingTouch(SeekBar s) { }
            @Override public void onStopTrackingTouch(SeekBar s) { }
        });
        col.addView(sb, new LinearLayout.LayoutParams(MATCH, WRAP));
    }

    private void colors(String label, final String key, int def, int... options) {
        TextView t = new TextView(this);
        t.setText(label);
        t.setTextColor(Color.WHITE);
        t.setTextSize(16);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(WRAP, WRAP);
        lp.topMargin = dp(14);
        col.addView(t, lp);

        final LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        col.addView(row, new LinearLayout.LayoutParams(MATCH, WRAP));

        final List<View> dots = new ArrayList<>();
        final int[] cols = options;
        final int cur = Prefs.i(this, key, def);
        for (int i = 0; i < cols.length; i++) {
            final int c = cols[i];
            View d = new View(this);
            d.setTag(c);
            LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(dp(38), dp(38));
            dl.topMargin = dp(8);
            dl.rightMargin = dp(10);
            row.addView(d, dl);
            dots.add(d);
            paintDot(d, c, c == cur);
            d.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Prefs.putI(SettingsActivity.this, key, c);
                    for (View o : dots) paintDot(o, (Integer) o.getTag(), ((Integer) o.getTag()) == c);
                }
            });
        }
    }

    private void paintDot(View d, int color, boolean selected) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(color);
        g.setStroke(dp(selected ? 3 : 1), selected ? Color.WHITE : 0x55FFFFFF);
        d.setBackground(g);
    }
}

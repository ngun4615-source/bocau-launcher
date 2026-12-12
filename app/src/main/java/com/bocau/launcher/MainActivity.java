package com.bocau.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.AdapterView;
import android.widget.TextClock;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class MainActivity extends Activity {

    private static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT;
    private static final int WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;
    private static final int MAX_SLOTS = 12; // 3 hàng x 4 cột

    // ---- khung chính
    private FrameLayout root;
    private FrameLayout homeView;
    private FrameLayout drawerView;
    private FrameLayout scrim;
    private FrameLayout introView;

    // ---- trang chủ
    private LinearLayout homeContent;
    private LinearLayout topBar;
    private TextView notifText;
    private TextView batteryText;
    private TextClock clock;
    private TextClock dateClock;
    private LinearLayout slotGrid;
    private FrameLayout bottomHome;
    private FrameLayout sticker;
    private FrameLayout.LayoutParams stickerLp;

    // ---- ngăn app
    private LinearLayout drawerCol;
    private Pager pager;
    private LinearLayout dots;
    private LinearLayout hintRow;
    private FrameLayout drawerBottom;
    private boolean drawerOpen = false;

    // ---- thanh cạnh + panel
    private FrameLayout barLeft;
    private FrameLayout barRight;
    private View barLeftVisual;
    private View barRightVisual;
    private LinearLayout leftPanel;
    private LinearLayout rightPanel;
    private AppAdapter leftAdapter;
    private EditText noteEdit;
    private boolean leftOpen = false;
    private boolean rightOpen = false;

    private int topInset = 0;
    private int botInset = 0;
    private int lastW = 0;
    private int lastH = 0;
    private boolean uiReady = false;

    // =====================================================================
    // vòng đời
    // =====================================================================

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);
        if (Build.VERSION.SDK_INT >= 29) {
            getWindow().setNavigationBarContrastEnforced(false);
        }
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);

        root = new FrameLayout(this);
        setContentView(root);
        root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override public WindowInsets onApplyWindowInsets(View v, WindowInsets ins) {
                topInset = ins.getStableInsetTop();
                botInset = ins.getStableInsetBottom();
                if (uiReady) applyInsets();
                return ins;
            }
        });
        root.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
            @Override public void onLayoutChange(View v, int l, int t, int r, int bt,
                                                 int ol, int ot, int or, int ob) {
                int w = r - l, h = bt - t;
                if (w != lastW || h != lastH) {
                    lastW = w;
                    lastH = h;
                    root.post(new Runnable() { @Override public void run() { layoutBars(); } });
                }
            }
        });

        buildHome();
        buildBars();
        buildDrawer();
        buildPanels();
        buildIntro();
        uiReady = true;
        applyInsets();
        root.requestApplyInsets();

        IntentFilter f = new IntentFilter();
        f.addAction(Intent.ACTION_PACKAGE_ADDED);
        f.addAction(Intent.ACTION_PACKAGE_REMOVED);
        f.addAction(Intent.ACTION_PACKAGE_CHANGED);
        f.addAction(Intent.ACTION_PACKAGE_REPLACED);
        f.addDataScheme("package");
        registerRx(pkgRx, f);

        reloadApps();
    }

    @Override protected void onResume() {
        super.onResume();
        IntentFilter bf = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
        Intent sticky = registerRx(batRx, bf);
        updateBattery(sticky);
        NotifService.onChange = new Runnable() {
            @Override public void run() { updateNotif(); }
        };
        applyConfig();
    }

    @Override protected void onPause() {
        super.onPause();
        try { unregisterReceiver(batRx); } catch (Exception ignored) { }
        NotifService.onChange = null;
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        try { unregisterReceiver(pkgRx); } catch (Exception ignored) { }
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        // bấm nút Home: về trang chủ, đóng mọi thứ đang mở
        closePanels(false);
        closeDrawer(false);
    }

    @Override public void onBackPressed() {
        if (leftOpen || rightOpen) {
            closePanels(true);
        } else if (drawerOpen) {
            closeDrawer(true);
        }
        // launcher: ở trang chủ thì bấm Back không làm gì
    }

    private Intent registerRx(BroadcastReceiver r, IntentFilter f) {
        if (Build.VERSION.SDK_INT >= 33) {
            return registerReceiver(r, f, Context.RECEIVER_EXPORTED);
        }
        return registerReceiver(r, f);
    }

    private final BroadcastReceiver batRx = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) { updateBattery(i); }
    };

    private final BroadcastReceiver pkgRx = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) { reloadApps(); }
    };

    // =====================================================================
    // dựng giao diện
    // =====================================================================

    private int dp(float v) { return Ui.dp(this, v); }

    private void buildHome() {
        homeView = new FrameLayout(this);
        root.addView(homeView, new FrameLayout.LayoutParams(MATCH, MATCH));
        homeView.setOnLongClickListener(new View.OnLongClickListener() {
            @Override public boolean onLongClick(View v) { openSettings(); return true; }
        });

        // sticker: chim xoài đứng trên cành cây (nằm dưới đồng hồ)
        sticker = new FrameLayout(this);
        ImageView branch = new ImageView(this);
        branch.setImageResource(R.drawable.branch);
        branch.setAdjustViewBounds(true);
        sticker.addView(branch, new FrameLayout.LayoutParams(dp(190), WRAP, Gravity.BOTTOM | Gravity.END));
        ImageView bird = new ImageView(this);
        bird.setImageResource(R.drawable.mango_bird);
        bird.setAdjustViewBounds(true);
        FrameLayout.LayoutParams bl = new FrameLayout.LayoutParams(dp(100), WRAP, Gravity.TOP | Gravity.END);
        bl.rightMargin = dp(48);
        sticker.addView(bird, bl);
        stickerLp = new FrameLayout.LayoutParams(dp(200), dp(150), Gravity.TOP | Gravity.END);
        stickerLp.rightMargin = dp(6);
        homeView.addView(sticker, stickerLp);

        homeContent = new LinearLayout(this);
        homeContent.setOrientation(LinearLayout.VERTICAL);
        homeView.addView(homeContent, new FrameLayout.LayoutParams(MATCH, MATCH));

        // hàng trên: ô thông báo + pin
        topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.TOP);
        notifText = new TextView(this);
        notifText.setTextColor(0xFFEDEDED);
        notifText.setTextSize(14);
        notifText.setMaxLines(2);
        notifText.setEllipsize(TextUtils.TruncateAt.END);
        notifText.setPadding(dp(16), dp(12), dp(16), dp(12));
        notifText.setBackground(Ui.round(this, 0xCC333333, 18));
        notifText.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { onNotifClick(); }
        });
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(0, WRAP, 1f);
        nlp.rightMargin = dp(12);
        topBar.addView(notifText, nlp);
        batteryText = new TextView(this);
        batteryText.setTextColor(Color.WHITE);
        batteryText.setTextSize(11);
        batteryText.setTypeface(Typeface.DEFAULT_BOLD);
        batteryText.setPadding(dp(8), dp(3), dp(8), dp(3));
        batteryText.setBackground(Ui.round(this, 0xFF00B050, 6));
        topBar.addView(batteryText, new LinearLayout.LayoutParams(WRAP, WRAP));
        homeContent.addView(topBar, new LinearLayout.LayoutParams(MATCH, WRAP));

        // đồng hồ + ngày
        LinearLayout clockBlock = new LinearLayout(this);
        clockBlock.setOrientation(LinearLayout.VERTICAL);
        clock = new TextClock(this);
        clock.setTextColor(Color.WHITE);
        clock.setTypeface(Typeface.DEFAULT_BOLD);
        clock.setShadowLayer(dp(6), 0, dp(2), 0x99000000);
        clock.setIncludeFontPadding(false);
        dateClock = new TextClock(this);
        dateClock.setTextColor(0xFFF1EAF6);
        dateClock.setTextSize(16);
        dateClock.setFormat12Hour("EEEE, d MMMM");
        dateClock.setFormat24Hour("EEEE, d MMMM");
        dateClock.setShadowLayer(dp(4), 0, dp(1), 0x99000000);
        clockBlock.addView(clock, new LinearLayout.LayoutParams(WRAP, WRAP));
        clockBlock.addView(dateClock, new LinearLayout.LayoutParams(WRAP, WRAP));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(WRAP, WRAP);
        clp.leftMargin = dp(28);
        clp.topMargin = dp(26);
        homeContent.addView(clockBlock, clp);

        homeContent.addView(spacer(1f));

        slotGrid = new LinearLayout(this);
        slotGrid.setOrientation(LinearLayout.VERTICAL);
        slotGrid.setPadding(dp(14), 0, dp(14), 0);
        homeContent.addView(slotGrid, new LinearLayout.LayoutParams(MATCH, WRAP));

        homeContent.addView(spacer(1.4f));

        // nút bồ câu: mở tất cả app
        bottomHome = new FrameLayout(this);
        bottomHome.addView(pigeonImage(), pigeonLp(Gravity.BOTTOM | Gravity.START));
        bottomHome.addView(pigeonLabel("Nhấn tôi để mở\ntất cả app"), labelLp());
        bottomHome.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { openDrawer(); }
        });
        homeContent.addView(bottomHome, new LinearLayout.LayoutParams(MATCH, dp(150)));
    }

    private View spacer(float weight) {
        View v = new View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(MATCH, 0, weight));
        return v;
    }

    private ImageView pigeonImage() {
        ImageView p = new ImageView(this);
        p.setImageResource(R.drawable.pigeon);
        p.setAdjustViewBounds(true);
        return p;
    }

    private FrameLayout.LayoutParams pigeonLp(int gravity) {
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(dp(112), WRAP, gravity);
        lp.leftMargin = dp(14);
        lp.bottomMargin = dp(8);
        return lp;
    }

    private TextView pigeonLabel(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextColor(Color.WHITE);
        t.setTextSize(16);
        t.setTypeface(Typeface.create(Typeface.SERIF, Typeface.BOLD));
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(16), dp(12), dp(16), dp(12));
        t.setBackground(Ui.round(this, 0xFF334155, 8));
        return t;
    }

    private FrameLayout.LayoutParams labelLp() {
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(WRAP, WRAP, Gravity.BOTTOM | Gravity.START);
        lp.leftMargin = dp(108);
        lp.bottomMargin = dp(34);
        return lp;
    }

    private void buildDrawer() {
        drawerView = new FrameLayout(this);
        drawerView.setVisibility(View.GONE);
        drawerView.setClickable(true);
        root.addView(drawerView, new FrameLayout.LayoutParams(MATCH, MATCH));

        drawerCol = new LinearLayout(this);
        drawerCol.setOrientation(LinearLayout.VERTICAL);
        drawerView.addView(drawerCol, new FrameLayout.LayoutParams(MATCH, MATCH));

        pager = new Pager(this);
        drawerCol.addView(pager, new LinearLayout.LayoutParams(MATCH, 0, 1f));
        pager.setOnPage(new Pager.OnPage() {
            @Override public void onPage(int page) { updateDots(page); }
        });

        dots = new LinearLayout(this);
        dots.setOrientation(LinearLayout.HORIZONTAL);
        dots.setGravity(Gravity.CENTER);
        drawerCol.addView(dots, new LinearLayout.LayoutParams(MATCH, dp(20)));

        hintRow = new LinearLayout(this);
        hintRow.setOrientation(LinearLayout.HORIZONTAL);
        hintRow.setGravity(Gravity.CENTER_VERTICAL | Gravity.END);
        hintRow.setPadding(dp(16), dp(6), dp(16), dp(6));
        TextView arrow = new TextView(this);
        arrow.setText("\u279C\u279C\u279C");
        arrow.setTextColor(0xFFDDE3EE);
        arrow.setTextSize(18);
        arrow.setGravity(Gravity.CENTER);
        arrow.setPadding(dp(14), dp(6), dp(14), dp(6));
        arrow.setBackground(Ui.round(this, 0xFF3E4A5C, 6));
        hintRow.addView(arrow, new LinearLayout.LayoutParams(WRAP, WRAP));
        TextView hint = new TextView(this);
        hint.setText("Lướt để xem app khác");
        hint.setTextColor(Color.WHITE);
        hint.setTextSize(14);
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(dp(14), dp(8), dp(14), dp(8));
        hint.setBackground(Ui.round(this, 0xFF3E4A5C, 6));
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(WRAP, WRAP);
        hlp.leftMargin = dp(10);
        hintRow.addView(hint, hlp);
        drawerCol.addView(hintRow, new LinearLayout.LayoutParams(MATCH, WRAP));

        drawerBottom = new FrameLayout(this);
        drawerBottom.addView(pigeonImage(), pigeonLp(Gravity.BOTTOM | Gravity.START));
        drawerBottom.addView(pigeonLabel("Nhấn tôi để trở lại\ntrang chủ"), labelLp());
        drawerBottom.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { closeDrawer(true); }
        });
        drawerCol.addView(drawerBottom, new LinearLayout.LayoutParams(MATCH, dp(140)));
    }

    private void buildBars() {
        barLeft = new FrameLayout(this);
        barRight = new FrameLayout(this);
        barLeftVisual = new View(this);
        barRightVisual = new View(this);
        barLeft.addView(barLeftVisual, new FrameLayout.LayoutParams(dp(14), MATCH, Gravity.START));
        barRight.addView(barRightVisual, new FrameLayout.LayoutParams(dp(14), MATCH, Gravity.END));
        barLeft.setOnTouchListener(new EdgeTouch(true));
        barRight.setOnTouchListener(new EdgeTouch(false));
        root.addView(barLeft, new FrameLayout.LayoutParams(dp(32), dp(200), Gravity.START | Gravity.TOP));
        root.addView(barRight, new FrameLayout.LayoutParams(dp(32), dp(200), Gravity.END | Gravity.TOP));
    }

    /** Chạm hoặc vuốt từ thanh vào trong để mở panel. */
    private final class EdgeTouch implements View.OnTouchListener {
        private final boolean left;
        private float dx, dy, downX, downY;
        private boolean fired;

        EdgeTouch(boolean left) { this.left = left; }

        @Override public boolean onTouch(View v, MotionEvent e) {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    downX = e.getRawX();
                    downY = e.getRawY();
                    dx = 0;
                    dy = 0;
                    fired = false;
                    return true;
                case MotionEvent.ACTION_MOVE:
                    dx = e.getRawX() - downX;
                    dy = e.getRawY() - downY;
                    if (!fired && ((left && dx > dp(36)) || (!left && dx < -dp(36)))) {
                        fired = true;
                        openPanel(left);
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                    if (!fired && Math.abs(dx) < dp(12) && Math.abs(dy) < dp(12)) {
                        openPanel(left);
                    }
                    return true;
                default:
                    return true;
            }
        }
    }

    private void buildPanels() {
        scrim = new FrameLayout(this);
        scrim.setBackgroundColor(0x66000000);
        scrim.setVisibility(View.GONE);
        scrim.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { closePanels(true); }
        });
        root.addView(scrim, new FrameLayout.LayoutParams(MATCH, MATCH));

        int pw = (int) (getResources().getDisplayMetrics().widthPixels * 0.78f);

        // --- panel trái: mở app nhanh
        leftPanel = new LinearLayout(this);
        leftPanel.setOrientation(LinearLayout.VERTICAL);
        leftPanel.setBackgroundColor(0xF01E1B2E);
        leftPanel.setVisibility(View.GONE);
        leftPanel.setClickable(true);
        TextView lt = panelTitle("Mở app nhanh");
        leftPanel.addView(lt, new LinearLayout.LayoutParams(MATCH, WRAP));
        ListView lv = new ListView(this);
        lv.setDivider(null);
        leftAdapter = new AppAdapter(new ArrayList<AppInfo>());
        lv.setAdapter(leftAdapter);
        lv.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override public void onItemClick(AdapterView<?> p, View v, int pos, long id) {
                AppInfo a = leftAdapter.get(pos);
                closePanels(false);
                launch(a);
            }
        });
        lv.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            @Override public boolean onItemLongClick(AdapterView<?> p, View v, int pos, long id) {
                appMenu(leftAdapter.get(pos));
                return true;
            }
        });
        leftPanel.addView(lv, new LinearLayout.LayoutParams(MATCH, 0, 1f));
        root.addView(leftPanel, new FrameLayout.LayoutParams(pw, MATCH, Gravity.START));

        // --- panel phải: ghi chú
        rightPanel = new LinearLayout(this);
        rightPanel.setOrientation(LinearLayout.VERTICAL);
        rightPanel.setBackgroundColor(0xF01E1B2E);
        rightPanel.setVisibility(View.GONE);
        rightPanel.setClickable(true);
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView rt = panelTitle("Ghi chú");
        head.addView(rt, new LinearLayout.LayoutParams(0, WRAP, 1f));
        TextView clear = new TextView(this);
        clear.setText("Xóa hết");
        clear.setTextColor(0xFFFFD54F);
        clear.setTextSize(14);
        clear.setPadding(dp(12), dp(12), dp(16), dp(12));
        clear.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { noteEdit.setText(""); }
        });
        head.addView(clear, new LinearLayout.LayoutParams(WRAP, WRAP));
        rightPanel.addView(head, new LinearLayout.LayoutParams(MATCH, WRAP));
        noteEdit = new EditText(this);
        noteEdit.setHint("Viết gì đó ở đây…");
        noteEdit.setHintTextColor(0x88FFFFFF);
        noteEdit.setTextColor(Color.WHITE);
        noteEdit.setTextSize(16);
        noteEdit.setGravity(Gravity.TOP | Gravity.START);
        noteEdit.setBackground(null);
        noteEdit.setPadding(dp(16), dp(8), dp(16), dp(8));
        noteEdit.setText(Prefs.s(this, "note", ""));
        noteEdit.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable e) {
                Prefs.putS(MainActivity.this, "note", e.toString());
            }
        });
        rightPanel.addView(noteEdit, new LinearLayout.LayoutParams(MATCH, 0, 1f));
        root.addView(rightPanel, new FrameLayout.LayoutParams(pw, MATCH, Gravity.END));
    }

    private TextView panelTitle(String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(Color.WHITE);
        t.setTextSize(20);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(dp(16), dp(12), dp(16), dp(12));
        return t;
    }

    /** Màn hình hướng dẫn: chỉ hiện đúng 1 lần. */
    private void buildIntro() {
        if (Prefs.b(this, "intro_done", false)) return;
        Prefs.putB(this, "intro_done", true); // đánh dấu ngay: lần đầu cũng là lần cuối

        introView = new FrameLayout(this);
        introView.setBackgroundColor(0xFFC0C0C0);
        introView.setClickable(true);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.setPadding(dp(24), dp(56), dp(24), dp(28));

        TextView title = new TextView(this);
        title.setText("Hướng dẫn dùng");
        title.setTextColor(Color.BLACK);
        title.setTextSize(26);
        col.addView(title, new LinearLayout.LayoutParams(WRAP, WRAP));

        col.addView(spacer(1f));

        TextView body = new TextView(this);
        body.setText("Bạn cách thích nhỉ\nBạn có thể chỉnh em nó\nVà nó có mẹo cả đấy");
        body.setTextColor(Color.BLACK);
        body.setTextSize(22);
        body.setGravity(Gravity.CENTER);
        col.addView(body, new LinearLayout.LayoutParams(WRAP, WRAP));

        TextView tips = new TextView(this);
        tips.setText("Mẹo:\n"
                + "• Chạm thanh tím bên trái: mở app nhanh\n"
                + "• Chạm thanh tím bên phải: ghi chú\n"
                + "• Chạm chú bồ câu: mở tất cả app / về trang chủ\n"
                + "• Giữ lâu vào nền trang chủ: cài đặt nâng cao\n"
                + "• Giữ lâu vào một ô app: đổi / xóa app");
        tips.setTextColor(0xFF222222);
        tips.setTextSize(14);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(WRAP, WRAP);
        tlp.topMargin = dp(28);
        col.addView(tips, tlp);

        col.addView(spacer(1f));

        TextView skip = new TextView(this);
        skip.setText("Bỏ qua hướng dẫn");
        skip.setTextColor(Color.BLACK);
        skip.setTextSize(24);
        skip.setBackgroundColor(Color.YELLOW);
        skip.setPadding(dp(4), dp(2), dp(4), dp(2));
        skip.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { hideIntro(); }
        });
        col.addView(skip, new LinearLayout.LayoutParams(WRAP, WRAP));

        col.addView(spacer(1f));

        TextView foot = new TextView(this);
        foot.setText("chỉ hiện đúng 1 lần và lần xuất hiện này là lần đầu cũng là lần cuối");
        foot.setTextColor(0xFF222222);
        foot.setTextSize(12);
        foot.setGravity(Gravity.CENTER);
        col.addView(foot, new LinearLayout.LayoutParams(MATCH, WRAP));

        introView.addView(col, new FrameLayout.LayoutParams(MATCH, MATCH));
        root.addView(introView, new FrameLayout.LayoutParams(MATCH, MATCH));
    }

    private void hideIntro() {
        if (introView == null) return;
        final View v = introView;
        introView = null;
        v.animate().alpha(0f).setDuration(200).withEndAction(new Runnable() {
            @Override public void run() { root.removeView(v); }
        }).start();
    }

    // =====================================================================
    // áp cài đặt
    // =====================================================================

    private void applyInsets() {
        topBar.setPadding(dp(16), topInset + dp(8), dp(16), 0);
        LinearLayout.LayoutParams blp = (LinearLayout.LayoutParams) bottomHome.getLayoutParams();
        blp.height = dp(150) + botInset;
        bottomHome.setLayoutParams(blp);
        bottomHome.setPadding(0, 0, 0, botInset);
        stickerLp.topMargin = topInset + dp(60);
        sticker.setLayoutParams(stickerLp);
        drawerCol.setPadding(0, topInset + dp(16), 0, 0);
        LinearLayout.LayoutParams dlp = (LinearLayout.LayoutParams) drawerBottom.getLayoutParams();
        dlp.height = dp(140) + botInset;
        drawerBottom.setLayoutParams(dlp);
        drawerBottom.setPadding(0, 0, 0, botInset);
    }

    private void applyConfig() {
        // đồng hồ
        boolean h24 = Prefs.b(this, "clock24", false);
        String fmt = h24 ? "HH:mm" : "h:mm a";
        clock.setFormat12Hour(fmt);
        clock.setFormat24Hour(fmt);
        clock.setTextSize(Prefs.i(this, "clock_size", 60));

        sticker.setVisibility(Prefs.b(this, "show_sticker", true) ? View.VISIBLE : View.GONE);
        batteryText.setVisibility(Prefs.b(this, "show_battery", true) ? View.VISIBLE : View.GONE);
        drawerView.setBackgroundColor(Prefs.i(this, "drawer_bg", 0xFF5A52D5));

        updateNotif();
        rebuildSlots();
        rebuildDrawer();
        leftAdapter.set(AppRepo.apps);
        layoutBars();
    }

    /** Thanh điều hướng 2 cạnh: bật/tắt, kích thước, vị trí, màu. */
    private void layoutBars() {
        if (root == null || root.getHeight() == 0) return;
        int h = root.getHeight();
        int w = root.getWidth();
        int barW = dp(Prefs.i(this, "bar_w", 14));
        int zoneW = barW + dp(18);
        int barH = Math.max(dp(60), h * Prefs.i(this, "bar_h", 30) / 100);
        int top = h * Prefs.i(this, "bar_y", 30) / 100;
        int color = Prefs.i(this, "bar_color", 0xB3A66FA0);

        barLeft.setVisibility(Prefs.b(this, "bar_left", true) && !drawerOpen ? View.VISIBLE : View.GONE);
        barRight.setVisibility(Prefs.b(this, "bar_right", true) && !drawerOpen ? View.VISIBLE : View.GONE);

        applyBar(barLeft, barLeftVisual, zoneW, barW, barH, top, color);
        applyBar(barRight, barRightVisual, zoneW, barW, barH, top, color);

        if (Build.VERSION.SDK_INT >= 29) {
            List<Rect> ex = new ArrayList<>();
            ex.add(new Rect(0, top, zoneW, top + barH));
            ex.add(new Rect(w - zoneW, top, w, top + barH));
            root.setSystemGestureExclusionRects(ex);
        }
    }

    private void applyBar(FrameLayout zone, View visual, int zoneW, int barW, int barH, int top, int color) {
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) zone.getLayoutParams();
        lp.width = zoneW;
        lp.height = barH;
        lp.topMargin = top;
        zone.setLayoutParams(lp);
        FrameLayout.LayoutParams vlp = (FrameLayout.LayoutParams) visual.getLayoutParams();
        vlp.width = barW;
        visual.setLayoutParams(vlp);
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(barW / 2f);
        visual.setBackground(g);
    }

    // =====================================================================
    // ô app trên trang chủ
    // =====================================================================

    private int slotCount() {
        int rows = Math.max(1, Math.min(3, Prefs.i(this, "rows", 2)));
        return rows * 4;
    }

    private void rebuildSlots() {
        slotGrid.removeAllViews();
        int rows = slotCount() / 4;
        int iconDp = Prefs.i(this, "icon", 56);
        boolean labels = Prefs.b(this, "labels_home", false);
        for (int r = 0; r < rows; r++) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            for (int c = 0; c < 4; c++) {
                final int idx = r * 4 + c;
                row.addView(slotView(idx, iconDp, labels), new LinearLayout.LayoutParams(0, WRAP, 1f));
            }
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(MATCH, WRAP);
            rlp.topMargin = dp(12);
            slotGrid.addView(row, rlp);
        }
    }

    private AppInfo slotApp(int idx) {
        String k = Prefs.s(this, "slot_" + idx, "");
        if (k == null || k.isEmpty()) return null;
        return AppRepo.byKey.get(k);
    }

    private View slotView(final int idx, int iconDp, boolean labels) {
        final AppInfo a = slotApp(idx);
        LinearLayout cell = new LinearLayout(this);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setGravity(Gravity.CENTER_HORIZONTAL);
        cell.setPadding(dp(2), dp(4), dp(2), dp(4));

        FrameLayout box = new FrameLayout(this);
        if (a == null) {
            box.setBackground(Ui.round(this, 0x99ADB8CB, 14));
            TextView plus = new TextView(this);
            plus.setText("+");
            plus.setTextColor(0xCCFFFFFF);
            plus.setTextSize(26);
            plus.setGravity(Gravity.CENTER);
            box.addView(plus, new FrameLayout.LayoutParams(MATCH, MATCH));
        } else {
            ImageView iv = new ImageView(this);
            iv.setImageDrawable(a.newIcon());
            box.addView(iv, new FrameLayout.LayoutParams(MATCH, MATCH));
        }
        cell.addView(box, new LinearLayout.LayoutParams(dp(iconDp), dp(iconDp)));

        if (labels) {
            TextView t = new TextView(this);
            t.setText(a == null ? "" : a.label);
            t.setTextColor(Color.WHITE);
            t.setTextSize(11);
            t.setMaxLines(1);
            t.setEllipsize(TextUtils.TruncateAt.END);
            t.setGravity(Gravity.CENTER);
            t.setShadowLayer(dp(3), 0, dp(1), 0xCC000000);
            cell.addView(t, new LinearLayout.LayoutParams(MATCH, WRAP));
        }

        cell.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                AppInfo cur = slotApp(idx);
                if (cur == null) pickAppForSlot(idx); else launch(cur);
            }
        });
        cell.setOnLongClickListener(new View.OnLongClickListener() {
            @Override public boolean onLongClick(View v) { slotMenu(idx); return true; }
        });
        return cell;
    }

    private void slotMenu(final int idx) {
        final AppInfo a = slotApp(idx);
        final List<String> items = new ArrayList<>();
        items.add("Đổi app");
        if (a != null) {
            items.add("Xóa khỏi ô này");
            items.add("Thông tin app");
        }
        new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                .setItems(items.toArray(new String[0]), new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int which) {
                        if (which == 0) pickAppForSlot(idx);
                        else if (which == 1) { Prefs.remove(MainActivity.this, "slot_" + idx); rebuildSlots(); }
                        else if (a != null) openAppInfo(a);
                    }
                }).show();
    }

    private void pickAppForSlot(final int idx) {
        if (AppRepo.apps.isEmpty()) {
            Toast.makeText(this, "Đang tải danh sách app…", Toast.LENGTH_SHORT).show();
            return;
        }
        final AppAdapter ad = new AppAdapter(AppRepo.apps);
        new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle("Chọn app cho ô này")
                .setAdapter(ad, new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int which) {
                        Prefs.putS(MainActivity.this, "slot_" + idx, ad.get(which).key());
                        rebuildSlots();
                    }
                }).show();
    }

    private void initDefaultSlots() {
        PackageManager pm = getPackageManager();
        List<Intent> probes = new ArrayList<>();
        probes.add(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:")));
        probes.add(new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")));
        probes.add(new Intent(MediaStore.ACTION_IMAGE_CAPTURE));
        Intent gallery = new Intent(Intent.ACTION_MAIN);
        gallery.addCategory(Intent.CATEGORY_APP_GALLERY);
        probes.add(gallery);
        probes.add(new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com")));

        List<String> keys = new ArrayList<>();
        Set<String> used = new HashSet<>();
        for (Intent in : probes) {
            try {
                ResolveInfo ri = pm.resolveActivity(in, PackageManager.MATCH_DEFAULT_ONLY);
                if (ri == null || ri.activityInfo == null) continue;
                String pkg = ri.activityInfo.packageName;
                if ("android".equals(pkg) || used.contains(pkg)) continue;
                for (AppInfo a : AppRepo.apps) {
                    if (a.pkg.equals(pkg)) {
                        keys.add(a.key());
                        used.add(pkg);
                        break;
                    }
                }
            } catch (Exception ignored) { }
        }
        for (AppInfo a : AppRepo.apps) {
            if (keys.size() >= 8) break;
            if (!used.contains(a.pkg)) { keys.add(a.key()); used.add(a.pkg); }
        }
        for (int i = 0; i < MAX_SLOTS; i++) {
            if (i < keys.size()) Prefs.putS(this, "slot_" + i, keys.get(i));
            else Prefs.remove(this, "slot_" + i);
        }
    }

    // =====================================================================
    // ngăn app
    // =====================================================================

    private void rebuildDrawer() {
        int cols = Math.max(3, Math.min(5, Prefs.i(this, "d_cols", 4)));
        int rows = Math.max(3, Math.min(6, Prefs.i(this, "d_rows", 4)));
        boolean labels = Prefs.b(this, "labels_drawer", true);
        int iconDp = Prefs.i(this, "icon", 56);

        List<AppInfo> all = new ArrayList<>();
        AppInfo set = new AppInfo();
        set.settings = true;
        set.label = "Cài đặt";
        set.pkg = "settings";
        set.cls = "settings";
        all.add(set);
        all.addAll(AppRepo.apps);

        int per = cols * rows;
        int pages = Math.max(1, (all.size() + per - 1) / per);
        List<View> pageViews = new ArrayList<>();
        for (int p = 0; p < pages; p++) {
            LinearLayout page = new LinearLayout(this);
            page.setOrientation(LinearLayout.VERTICAL);
            page.setPadding(dp(8), 0, dp(8), 0);
            for (int r = 0; r < rows; r++) {
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                for (int c = 0; c < cols; c++) {
                    int i = p * per + r * cols + c;
                    if (i < all.size()) {
                        row.addView(appCell(all.get(i), labels, iconDp),
                                new LinearLayout.LayoutParams(0, MATCH, 1f));
                    } else {
                        row.addView(new View(this), new LinearLayout.LayoutParams(0, MATCH, 1f));
                    }
                }
                page.addView(row, new LinearLayout.LayoutParams(MATCH, 0, 1f));
            }
            pageViews.add(page);
        }
        pager.setPages(pageViews);
        hintRow.setVisibility(pages > 1 ? View.VISIBLE : View.GONE);
        updateDots(0);
    }

    private void updateDots(int cur) {
        int n = pager.pageCount();
        dots.removeAllViews();
        if (n <= 1) return;
        for (int i = 0; i < n; i++) {
            View d = new View(this);
            d.setBackground(Ui.round(this, i == cur ? 0xFFFFFFFF : 0x66FFFFFF, 8));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(8), dp(8));
            lp.leftMargin = dp(4);
            lp.rightMargin = dp(4);
            dots.addView(d, lp);
        }
    }

    private View appCell(final AppInfo a, boolean labels, int iconDp) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(Gravity.CENTER);
        c.setPadding(dp(2), dp(4), dp(2), dp(4));

        ImageView iv = new ImageView(this);
        if (a.settings) {
            iv.setImageResource(R.drawable.pigeon);
            iv.setBackground(Ui.round(this, 0xFFADB8CB, 14));
            iv.setPadding(dp(8), dp(8), dp(8), dp(8));
        } else {
            iv.setImageDrawable(a.newIcon());
        }
        c.addView(iv, new LinearLayout.LayoutParams(dp(iconDp), dp(iconDp)));

        if (labels) {
            TextView t = new TextView(this);
            t.setText(a.label);
            t.setTextColor(Color.WHITE);
            t.setTextSize(11);
            t.setMaxLines(1);
            t.setEllipsize(TextUtils.TruncateAt.END);
            t.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(MATCH, WRAP);
            tl.topMargin = dp(4);
            c.addView(t, tl);
        }
        c.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { launch(a); }
        });
        c.setOnLongClickListener(new View.OnLongClickListener() {
            @Override public boolean onLongClick(View v) { appMenu(a); return true; }
        });
        return c;
    }

    private void appMenu(final AppInfo a) {
        if (a.settings) { openSettings(); return; }
        final String[] items = {"Thêm vào trang chủ", "Thông tin app", "Gỡ cài đặt"};
        new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle(a.label)
                .setItems(items, new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int which) {
                        if (which == 0) addToHome(a);
                        else if (which == 1) openAppInfo(a);
                        else uninstall(a);
                    }
                }).show();
    }

    private void addToHome(final AppInfo a) {
        int n = slotCount();
        for (int i = 0; i < n; i++) {
            if (slotApp(i) == null) {
                Prefs.putS(this, "slot_" + i, a.key());
                rebuildSlots();
                Toast.makeText(this, "Đã thêm vào ô " + (i + 1), Toast.LENGTH_SHORT).show();
                return;
            }
        }
        String[] names = new String[n];
        for (int i = 0; i < n; i++) names[i] = "Thay ô " + (i + 1);
        new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle("Trang chủ đã đầy, thay ô nào?")
                .setItems(names, new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int which) {
                        Prefs.putS(MainActivity.this, "slot_" + which, a.key());
                        rebuildSlots();
                    }
                }).show();
    }

    private void openDrawer() {
        if (drawerOpen) return;
        drawerOpen = true;
        layoutBars();
        drawerView.setAlpha(0f);
        drawerView.setTranslationY(dp(60));
        drawerView.setVisibility(View.VISIBLE);
        drawerView.animate().alpha(1f).translationY(0f).setDuration(220).setListener(null).start();
    }

    private void closeDrawer(boolean animate) {
        if (!drawerOpen) return;
        drawerOpen = false;
        layoutBars();
        drawerView.animate().cancel();
        if (animate) {
            drawerView.animate().alpha(0f).translationY(dp(60)).setDuration(180)
                    .withEndAction(new Runnable() {
                        @Override public void run() {
                            if (!drawerOpen) drawerView.setVisibility(View.GONE);
                        }
                    }).start();
        } else {
            drawerView.setVisibility(View.GONE);
        }
    }

    // =====================================================================
    // panel trái / phải
    // =====================================================================

    private void openPanel(boolean left) {
        if (leftOpen || rightOpen) return;
        LinearLayout p = left ? leftPanel : rightPanel;
        if (left) leftOpen = true; else rightOpen = true;
        scrim.setAlpha(0f);
        scrim.setVisibility(View.VISIBLE);
        scrim.animate().alpha(1f).setDuration(180).start();
        int w = p.getLayoutParams().width;
        p.setTranslationX(left ? -w : w);
        p.setVisibility(View.VISIBLE);
        p.animate().translationX(0f).setDuration(200).setListener(null).start();
    }

    private void closePanels(boolean animate) {
        if (!leftOpen && !rightOpen) return;
        final LinearLayout p = leftOpen ? leftPanel : rightPanel;
        int w = p.getLayoutParams().width;
        boolean wasLeft = leftOpen;
        leftOpen = false;
        rightOpen = false;
        hideKeyboard();
        p.animate().cancel();
        scrim.animate().cancel();
        if (animate) {
            scrim.animate().alpha(0f).setDuration(160).start();
            p.animate().translationX(wasLeft ? -w : w).setDuration(180)
                    .withEndAction(new Runnable() {
                        @Override public void run() {
                            if (!leftOpen && !rightOpen) {
                                p.setVisibility(View.GONE);
                                scrim.setVisibility(View.GONE);
                            }
                        }
                    }).start();
        } else {
            p.setVisibility(View.GONE);
            scrim.setVisibility(View.GONE);
        }
    }

    private void hideKeyboard() {
        try {
            android.view.inputmethod.InputMethodManager imm =
                    (android.view.inputmethod.InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            imm.hideSoftInputFromWindow(root.getWindowToken(), 0);
        } catch (Exception ignored) { }
    }

    // =====================================================================
    // thông báo + pin
    // =====================================================================

    private void updateNotif() {
        if (!Prefs.b(this, "show_notif", true)) {
            notifText.setVisibility(View.GONE);
            return;
        }
        notifText.setVisibility(View.VISIBLE);
        if (!NotifService.isEnabled(this)) {
            notifText.setText("Chạm để bật hiển thị thông báo");
        } else if (NotifService.lastPkg == null) {
            notifText.setText("Thông báo hiện ở đây");
        } else {
            String t = NotifService.lastTitle == null ? "" : NotifService.lastTitle;
            String x = NotifService.lastText == null ? "" : NotifService.lastText;
            String body = t.isEmpty() ? x : (x.isEmpty() ? t : t + ": " + x);
            notifText.setText(NotifService.lastLabel + " • " + body);
        }
    }

    private void onNotifClick() {
        try {
            if (!NotifService.isEnabled(this)) {
                startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
            } else if (NotifService.lastPkg != null) {
                Intent li = getPackageManager().getLaunchIntentForPackage(NotifService.lastPkg);
                if (li != null) startActivity(li);
            }
        } catch (Exception e) {
            Toast.makeText(this, "Không mở được", Toast.LENGTH_SHORT).show();
        }
    }

    private void updateBattery(Intent i) {
        if (i == null) return;
        int level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
        int status = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
        if (level < 0 || scale <= 0) return;
        int pct = level * 100 / scale;
        boolean charging = status == BatteryManager.BATTERY_STATUS_CHARGING
                || status == BatteryManager.BATTERY_STATUS_FULL;
        batteryText.setText((charging ? "\u26A1" : "") + pct + "%");
        batteryText.setBackground(Ui.round(this, pct <= 15 && !charging ? 0xFFD32F2F : 0xFF00B050, 6));
    }

    // =====================================================================
    // mở app / cài đặt
    // =====================================================================

    private void reloadApps() {
        AppRepo.load(this, new Runnable() {
            @Override public void run() { onAppsLoaded(); }
        });
    }

    private void onAppsLoaded() {
        if (!Prefs.b(this, "slots_init", false) && !AppRepo.apps.isEmpty()) {
            initDefaultSlots();
            Prefs.putB(this, "slots_init", true);
        }
        rebuildSlots();
        rebuildDrawer();
        leftAdapter.set(AppRepo.apps);
    }

    private void launch(AppInfo a) {
        if (a == null) return;
        if (a.settings) { openSettings(); return; }
        Intent i = new Intent(Intent.ACTION_MAIN);
        i.addCategory(Intent.CATEGORY_LAUNCHER);
        i.setClassName(a.pkg, a.cls);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        try {
            startActivity(i);
            closeDrawer(false);
        } catch (Exception e) {
            Toast.makeText(this, "Không mở được app này", Toast.LENGTH_SHORT).show();
            reloadApps();
        }
    }

    private void openSettings() {
        closePanels(false);
        startActivity(new Intent(this, SettingsActivity.class));
    }

    private void openAppInfo(AppInfo a) {
        try {
            startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + a.pkg)));
        } catch (Exception ignored) { }
    }

    private void uninstall(AppInfo a) {
        try {
            startActivity(new Intent(Intent.ACTION_DELETE, Uri.parse("package:" + a.pkg)));
        } catch (Exception e) {
            Toast.makeText(this, "Không gỡ được app này", Toast.LENGTH_SHORT).show();
        }
    }

    // =====================================================================
    // adapter danh sách app (panel trái + hộp chọn app)
    // =====================================================================

    private final class AppAdapter extends BaseAdapter {
        private List<AppInfo> items;

        AppAdapter(List<AppInfo> items) { this.items = items; }

        void set(List<AppInfo> l) { items = l; notifyDataSetChanged(); }

        AppInfo get(int i) { return items.get(i); }

        @Override public int getCount() { return items.size(); }
        @Override public Object getItem(int i) { return items.get(i); }
        @Override public long getItemId(int i) { return i; }

        @Override public View getView(int pos, View convert, ViewGroup parent) {
            LinearLayout row;
            ImageView iv;
            TextView tv;
            if (convert == null) {
                row = new LinearLayout(MainActivity.this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(dp(16), dp(8), dp(16), dp(8));
                iv = new ImageView(MainActivity.this);
                row.addView(iv, new LinearLayout.LayoutParams(dp(40), dp(40)));
                tv = new TextView(MainActivity.this);
                tv.setTextColor(Color.WHITE);
                tv.setTextSize(16);
                tv.setMaxLines(1);
                tv.setEllipsize(TextUtils.TruncateAt.END);
                LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, WRAP, 1f);
                tl.leftMargin = dp(14);
                row.addView(tv, tl);
                row.setTag(new View[]{iv, tv});
            } else {
                row = (LinearLayout) convert;
                View[] vs = (View[]) row.getTag();
                iv = (ImageView) vs[0];
                tv = (TextView) vs[1];
            }
            AppInfo a = items.get(pos);
            iv.setImageDrawable(a.newIcon());
            tv.setText(a.label);
            return row;
        }
    }
}

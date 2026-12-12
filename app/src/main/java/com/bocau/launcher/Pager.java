package com.bocau.launcher;

import android.content.Context;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;

import java.util.List;

/** Lướt ngang từng trang (dùng cho ngăn app), không cần thư viện ngoài. */
final class Pager extends HorizontalScrollView {

    interface OnPage { void onPage(int page); }

    private final LinearLayout strip;
    private int count = 0;
    private int shown = 0;
    private int pw = 0;
    private boolean flung = false;
    private OnPage listener;

    Pager(Context c) {
        super(c);
        setHorizontalScrollBarEnabled(false);
        setOverScrollMode(OVER_SCROLL_NEVER);
        setFillViewport(true);
        strip = new LinearLayout(c);
        strip.setOrientation(LinearLayout.HORIZONTAL);
        addView(strip, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    void setOnPage(OnPage l) { listener = l; }

    int pageCount() { return count; }

    void setPages(List<View> pages) {
        strip.removeAllViews();
        count = pages.size();
        for (View v : pages) {
            strip.addView(v, new LinearLayout.LayoutParams(Math.max(pw, 1), ViewGroup.LayoutParams.MATCH_PARENT));
        }
        shown = 0;
        scrollTo(0, 0);
        if (listener != null) listener.onPage(0);
    }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        pw = w;
        for (int i = 0; i < strip.getChildCount(); i++) {
            strip.getChildAt(i).getLayoutParams().width = Math.max(w, 1);
        }
        strip.requestLayout();
        final int target = shown * Math.max(w, 1);
        post(new Runnable() { @Override public void run() { scrollTo(target, 0); } });
    }

    private int nearest() {
        if (pw == 0 || count == 0) return 0;
        int p = Math.round(getScrollX() / (float) pw);
        return Math.max(0, Math.min(count - 1, p));
    }

    private void snapTo(int page) {
        page = Math.max(0, Math.min(Math.max(count - 1, 0), page));
        smoothScrollTo(page * pw, 0);
    }

    @Override protected void onScrollChanged(int l, int t, int ol, int ot) {
        super.onScrollChanged(l, t, ol, ot);
        int n = nearest();
        if (n != shown) {
            shown = n;
            if (listener != null) listener.onPage(n);
        }
    }

    @Override public void fling(int velocityX) {
        if (pw == 0) return;
        float pos = getScrollX() / (float) pw;
        int target = velocityX > 0 ? (int) Math.ceil(pos) : (int) Math.floor(pos);
        flung = true;
        snapTo(target);
    }

    @Override public boolean onTouchEvent(MotionEvent ev) {
        if (ev.getAction() == MotionEvent.ACTION_DOWN) flung = false;
        boolean r = super.onTouchEvent(ev);
        int a = ev.getAction();
        if ((a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) && !flung) {
            snapTo(nearest());
        }
        return r;
    }
}

package com.example.carlauncher;

import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.view.accessibility.AccessibilityEvent;
import android.widget.*;

public class NavService extends AccessibilityService {
    private LinearLayout bar;
    private WindowManager.LayoutParams params;
    private WindowManager windows;

    @Override protected void onServiceConnected() {
        if (bar != null) return;
        windows = (WindowManager) getSystemService(WINDOW_SERVICE);
        bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.VERTICAL);
        params = new WindowManager.LayoutParams(-2, -2,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.START;
        params.y = dp(150);

        TextView ball = key("●");
        TextView back = key("◁"), home = key("○"), recents = key("□");
        TextView[] keys = {back, home, recents};
        for (TextView k : keys) k.setVisibility(View.GONE);
        back.setOnClickListener(v -> performGlobalAction(GLOBAL_ACTION_BACK));
        home.setOnClickListener(v -> performGlobalAction(GLOBAL_ACTION_HOME));
        recents.setOnClickListener(v -> performGlobalAction(GLOBAL_ACTION_RECENTS));

        // 點一下展開或收起，按住拖曳移動
        ball.setOnTouchListener(new View.OnTouchListener() {
            float downX, downY;
            int startX, startY;
            boolean moved;
            @Override public boolean onTouch(View v, MotionEvent e) {
                float dx = e.getRawX() - downX, dy = e.getRawY() - downY;
                if (e.getAction() == MotionEvent.ACTION_DOWN) {
                    downX = e.getRawX(); downY = e.getRawY();
                    startX = params.x; startY = params.y;
                    moved = false;
                } else if (e.getAction() == MotionEvent.ACTION_MOVE) {
                    if (Math.abs(dx) > dp(10) || Math.abs(dy) > dp(10)) moved = true;
                    if (moved) {
                        params.x = startX + (int) dx; params.y = startY + (int) dy;
                        windows.updateViewLayout(bar, params);
                    }
                } else if (e.getAction() == MotionEvent.ACTION_UP && !moved) {
                    int show = back.getVisibility() == View.GONE ? View.VISIBLE : View.GONE;
                    for (TextView k : keys) k.setVisibility(show);
                }
                return true;
            }
        });
        windows.addView(bar, params);
    }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private TextView key(String label) {
        TextView t = new TextView(this);
        t.setText(label);
        t.setTextSize(22);
        t.setTextColor(Color.WHITE);
        t.setGravity(Gravity.CENTER);
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(0xAA222831);
        g.setStroke(dp(1), 0x88FFFFFF);
        t.setBackground(g);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(52), dp(52));
        lp.setMargins(0, 0, 0, dp(6));
        bar.addView(t, lp);
        return t;
    }

    @Override public boolean onUnbind(Intent intent) {
        if (bar != null) windows.removeView(bar);
        bar = null;
        return false;
    }
    @Override public void onAccessibilityEvent(AccessibilityEvent event) { }
    @Override public void onInterrupt() { }
}

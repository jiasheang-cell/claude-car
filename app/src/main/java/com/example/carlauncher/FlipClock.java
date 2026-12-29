package com.example.carlauncher;

import android.content.Context;
import android.graphics.*;
import android.view.View;
import java.text.SimpleDateFormat;
import java.util.*;

class FlipClock extends View {
    private static final long FLIP_MS = 600;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final boolean compact;
    private final String[] current = new String[2], previous = new String[2];
    private final long[] start = new long[2];
    private final Runnable tick = this::invalidate;

    FlipClock(Context context, boolean compact) {
        super(context);
        this.compact = compact;
        if (!compact) setBackgroundColor(Color.BLACK);
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), gap = compact ? h * 0.04f : w * 0.03f;
        float side = compact ? Math.min(w, (h - gap) / 2) : Math.min((w - gap * 3) / 2, h * 0.72f);
        float x = (w - (compact ? side : side * 2 + gap)) / 2;
        float y = compact ? (h - side * 2 - gap) / 2 : (h * 0.85f - side) / 2;
        Date now = new Date();
        boolean flipping = panel(c, 0, format("hh", now), x, y, side);
        flipping |= panel(c, 1, format("mm", now), compact ? x : x + side + gap, compact ? y + side + gap : y, side);

        p.setColor(compact ? 0xFFD0D4DC : 0xFFB8B8B8);
        p.setTypeface(Typeface.DEFAULT);
        p.setTextSize(side * 0.09f);
        p.setTextAlign(Paint.Align.LEFT);
        c.drawText(format("a", now), x + side * 0.05f, y + side * 0.12f, p);
        if (!compact) {
            p.setTextAlign(Paint.Align.RIGHT);
            c.drawText(format("ss", now), x + side * 1.95f + gap, y + side * 0.95f, p);
            p.setTextAlign(Paint.Align.CENTER);
            p.setTextSize(h * 0.075f);
            c.drawText(format("yyyy年M月d日 EEEE", now), w / 2, y + side + h * 0.11f, p);
        }
        removeCallbacks(tick);
        if (flipping) postInvalidateOnAnimation();
        else postDelayed(tick, 1000 - System.currentTimeMillis() % 1000);
    }

    private String format(String pattern, Date date) {
        return new SimpleDateFormat(pattern, Locale.TAIWAN).format(date);
    }

    // 上半片往下翻：前半段舊數字上半收起，後半段新數字下半展開
    private boolean panel(Canvas c, int i, String value, float x, float y, float side) {
        long time = System.currentTimeMillis();
        if (!value.equals(current[i])) {
            previous[i] = current[i] == null ? value : current[i];
            start[i] = current[i] == null ? 0 : time;
            current[i] = value;
        }
        float t = Math.min(1f, (time - start[i]) / (float) FLIP_MS);
        half(c, current[i], x, y, side, true, 1);
        half(c, t < 1 ? previous[i] : current[i], x, y, side, false, 1);
        if (t < 0.5f) half(c, previous[i], x, y, side, true, 1 - t * 2);
        else if (t < 1) half(c, current[i], x, y, side, false, t * 2 - 1);
        p.setColor(compact ? 0xFF050608 : Color.BLACK);
        float mid = y + side / 2;
        c.drawRect(x, mid - side * 0.006f, x + side, mid + side * 0.006f, p);
        return t < 1;
    }

    private void half(Canvas c, String digits, float x, float y, float side, boolean top, float scale) {
        float mid = y + side / 2;
        int save = c.save();
        c.scale(1, scale, x, mid);
        c.clipRect(x, top ? y : mid, x + side, top ? mid : y + side);
        p.setColor(compact ? (scale < 1 ? 0xFF262A33 : 0xFF13161C) : (scale < 1 ? 0xFF1C1C1C : 0xFF121212));
        c.drawRoundRect(new RectF(x, y, x + side, y + side), side * 0.06f, side * 0.06f, p);
        p.setColor(compact ? 0xFFF2F4F8 : 0xFFB8B8B8);
        p.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        p.setTextAlign(Paint.Align.CENTER);
        p.setTextSize(side * 0.82f);
        c.drawText(digits, x + side / 2, mid - (p.ascent() + p.descent()) / 2, p);
        c.restoreToCount(save);
    }
}

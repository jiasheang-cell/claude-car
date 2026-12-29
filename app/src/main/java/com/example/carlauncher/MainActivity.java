package com.example.carlauncher;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.Color;
import android.graphics.drawable.*;
import android.media.AudioManager;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = row();
        root.setBackgroundColor(Color.rgb(8, 10, 14));
        root.setPadding(dp(8), dp(8), dp(8), dp(8));

        // 左側捷徑列
        LinearLayout side = column();
        side.setBackground(glass(0xFF3A3D42));
        shortcut(side, "商店", "com.android.vending");
        shortcut(side, "地圖", "com.google.android.apps.maps");
        shortcut(side, "瀏覽器", "com.android.chrome");
        shortcut(side, "影片", "com.google.android.youtube");
        TextView mixer = text("音效", 14);
        mixer.setOnClickListener(v -> open(new Intent(Settings.ACTION_SOUND_SETTINGS)));
        side.addView(mixer, new LinearLayout.LayoutParams(-1, 0, 1));
        root.addView(side, new LinearLayout.LayoutParams(dp(80), -1));

        LinearLayout main = column();
        LinearLayout top = row(), bottom = row();

        add(top, card("導航\nNavigation", 0xFF4E6B1F), 1)
            .setOnClickListener(v -> open(new Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0"))));

        View radio = add(top, card("廣播電台\nRadio\n(長按指定 App)", 0xFF34367A), 1);
        radio.setOnClickListener(v -> {
            String pkg = getPreferences(0).getString("radio", null);
            if (pkg == null) pickApp(true); else launch(pkg);
        });
        radio.setOnLongClickListener(v -> { pickApp(true); return true; });

        add(top, card("藍牙\nBluetooth", 0xFF0F5570), 1)
            .setOnClickListener(v -> open(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS)));

        LinearLayout music = card("音樂\nMusic", 0xFF7A241C);
        LinearLayout keys = row();
        mediaKey(keys, "⏮", KeyEvent.KEYCODE_MEDIA_PREVIOUS);
        mediaKey(keys, "⏯", KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE);
        mediaKey(keys, "⏭", KeyEvent.KEYCODE_MEDIA_NEXT);
        music.addView(keys, new LinearLayout.LayoutParams(-1, dp(56)));
        add(top, music, 1).setOnClickListener(v ->
            open(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MUSIC)));

        LinearLayout clock = column();
        clock.setBackground(glass(0xFF2A2D33));
        clock.addView(clockText("HH:mm", 36));
        clock.addView(new AnalogClock(this), new LinearLayout.LayoutParams(-1, 0, 1));
        add(top, clock, 1);

        add(bottom, card("應用\nApplication", 0xFF2A2D33), 4).setOnClickListener(v -> pickApp(false));
        TextClock date = clockText("yyyy/MM/dd\nEEEE", 18);
        date.setBackground(glass(0xFF2A2D33));
        add(bottom, date, 1);

        main.addView(top, new LinearLayout.LayoutParams(-1, 0, 3));
        main.addView(bottom, new LinearLayout.LayoutParams(-1, 0, 1));
        root.addView(main, new LinearLayout.LayoutParams(0, -1, 1));
        setContentView(root);
    }

    // 身為桌面時，按返回鍵不離開
    @Override public void onBackPressed() { }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }
    private LinearLayout row() { return new LinearLayout(this); }
    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }
    private Drawable glass(int color) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{color, 0xFF101216});
        g.setCornerRadius(dp(14));
        g.setStroke(dp(1), 0x66FFFFFF);
        return g;
    }
    private TextView text(String s, int sp) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextSize(sp); t.setTextColor(Color.WHITE); t.setGravity(Gravity.CENTER);
        return t;
    }
    private TextClock clockText(String format, int sp) {
        TextClock t = new TextClock(this);
        t.setFormat12Hour(format); t.setFormat24Hour(format);
        t.setTextSize(sp); t.setTextColor(Color.WHITE); t.setGravity(Gravity.CENTER);
        return t;
    }
    private LinearLayout card(String title, int color) {
        LinearLayout c = column();
        c.setBackground(glass(color));
        c.setPadding(dp(8), dp(8), dp(8), dp(8));
        c.addView(text(title, 18), new LinearLayout.LayoutParams(-1, 0, 1));
        return c;
    }
    private View add(LinearLayout parent, View v, int weight) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -1, weight);
        p.setMargins(dp(4), dp(4), dp(4), dp(4));
        parent.addView(v, p);
        return v;
    }
    private void shortcut(LinearLayout side, String label, String pkg) {
        TextView t = text(label, 13);
        try {
            Drawable icon = getPackageManager().getApplicationIcon(pkg);
            icon.setBounds(0, 0, dp(40), dp(40));
            t.setCompoundDrawables(null, icon, null, null);
        } catch (PackageManager.NameNotFoundException ignored) { }
        t.setOnClickListener(v -> launch(pkg));
        side.addView(t, new LinearLayout.LayoutParams(-1, 0, 1));
    }
    private void mediaKey(LinearLayout parent, String label, int code) {
        TextView t = text(label, 26);
        t.setOnClickListener(v -> {
            AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
            am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, code));
            am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, code));
        });
        parent.addView(t, new LinearLayout.LayoutParams(0, -1, 1));
    }
    private void launch(String pkg) { open(getPackageManager().getLaunchIntentForPackage(pkg)); }
    private void open(Intent i) {
        try { startActivity(i); }
        catch (Exception e) { Toast.makeText(this, "找不到對應的 App", Toast.LENGTH_SHORT).show(); }
    }
    private void pickApp(boolean forRadio) {
        PackageManager pm = getPackageManager();
        List<ResolveInfo> apps = pm.queryIntentActivities(
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0);
        Collections.sort(apps, new ResolveInfo.DisplayNameComparator(pm));
        String[] names = new String[apps.size()];
        for (int i = 0; i < names.length; i++) names[i] = apps.get(i).loadLabel(pm).toString();
        new AlertDialog.Builder(this).setTitle(forRadio ? "選擇廣播 App" : "所有應用")
            .setItems(names, (d, i) -> {
                String pkg = apps.get(i).activityInfo.packageName;
                if (forRadio) getPreferences(0).edit().putString("radio", pkg).apply();
                launch(pkg);
            }).show();
    }
}

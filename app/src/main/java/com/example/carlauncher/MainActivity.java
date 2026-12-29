package com.example.carlauncher;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.media.AudioManager;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
    private LinearLayout recentBar, dock;
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout screen = column();
        screen.setBackgroundColor(Color.rgb(8, 10, 14));
        LinearLayout status = row();
        status.setPadding(dp(8), dp(4), dp(8), 0);
        pill(status, "Wi-Fi", () -> open(new Intent(Settings.ACTION_WIFI_SETTINGS)));
        pill(status, "藍牙", () -> open(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS)));
        pill(status, "音量 −", () -> volume(AudioManager.ADJUST_LOWER));
        pill(status, "音量 +", () -> volume(AudioManager.ADJUST_RAISE));
        pill(status, "熄屏", this::screenOff);
        pill(status, "一鍵清空", this::clearRecents);
        pill(status, "系統加速", this::boost);
        pill(status, "設定", () -> open(new Intent(Settings.ACTION_SETTINGS)));
        // 長按「設定」開啟無障礙設定（懸浮導覽球）
        status.getChildAt(status.getChildCount() - 1).setOnLongClickListener(v -> {
            open(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
            return true;
        });
        screen.addView(status, new LinearLayout.LayoutParams(-1, dp(48)));

        LinearLayout root = row();
        root.setBackgroundColor(Color.rgb(8, 10, 14));
        root.setPadding(dp(8), dp(8), dp(8), dp(8));

        // 左側：最近開啟
        recentBar = column();
        recentBar.setBackground(glass(0xFF3A3D42));
        recentBar.setPadding(dp(4), dp(6), dp(4), dp(6));
        root.addView(recentBar, new LinearLayout.LayoutParams(dp(88), -1));

        LinearLayout main = column();
        LinearLayout top = row(), bottom = row();

        bindApp(add(top, card("導航\nNavigation", 0xFF4E6B1F, 1), 1), "nav",
                new Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0")));
        bindApp(add(top, card("廣播電台\nRadio", 0xFF34367A, 2), 1), "radio", null);

        add(top, card("藍牙\nBluetooth", 0xFF0F5570, 3), 1)
            .setOnClickListener(v -> open(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS)));

        LinearLayout music = card("音樂\nMusic", 0xFF7A241C, 4);
        LinearLayout keys = row();
        mediaKey(keys, "⏮", KeyEvent.KEYCODE_MEDIA_PREVIOUS);
        mediaKey(keys, "⏯", KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE);
        mediaKey(keys, "⏭", KeyEvent.KEYCODE_MEDIA_NEXT);
        music.addView(keys, new LinearLayout.LayoutParams(-1, dp(56)));
        bindApp(add(top, music, 1), "music",
                Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MUSIC));

        LinearLayout clock = column();
        clock.setBackground(glass(0xFF3B404A));
        clock.setPadding(dp(8), dp(10), dp(8), dp(10));
        clock.addView(new FlipClock(this, true), new LinearLayout.LayoutParams(-1, 0, 1));
        clock.addView(clockText("M月d日\nEEEE", 22));
        add(top, clock, 1);

        dock = row();
        add(bottom, dock, 1);

        main.addView(top, new LinearLayout.LayoutParams(-1, 0, 3));
        main.addView(bottom, new LinearLayout.LayoutParams(-1, 0, 1));
        root.addView(main, new LinearLayout.LayoutParams(0, -1, 1));
        screen.addView(root, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(screen);
    }

    @Override protected void onResume() {
        super.onResume();
        refreshRecents();
        refreshDock();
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
    private Drawable glass(int color) { return new CardArt(color, 0); }
    private void clearRecents() {
        getPreferences(0).edit().remove("recent").apply();
        refreshRecents();
        Toast.makeText(this, "已清空最近開啟", Toast.LENGTH_SHORT).show();
    }
    // Android 14 起，系統不允許一般 App 關閉其他 App 的背景程序
    private void boost() {
        if (Build.VERSION.SDK_INT >= 34) {
            Toast.makeText(this, "此 Android 版本不支援清理其他 App", Toast.LENGTH_LONG).show();
            return;
        }
        ActivityManager am = (ActivityManager) getSystemService(ACTIVITY_SERVICE);
        for (ApplicationInfo app : getPackageManager().getInstalledApplications(0)) {
            if ((app.flags & ApplicationInfo.FLAG_SYSTEM) == 0 && !app.packageName.equals(getPackageName()))
                am.killBackgroundProcesses(app.packageName);
        }
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            ActivityManager.MemoryInfo info = new ActivityManager.MemoryInfo();
            am.getMemoryInfo(info);
            Toast.makeText(this, "已清理背景程序，可用記憶體 " + info.availMem / 1048576 + " MB",
                    Toast.LENGTH_LONG).show();
        }, 1000);
    }
    private void volume(int direction) {
        ((AudioManager) getSystemService(AUDIO_SERVICE)).adjustStreamVolume(
                AudioManager.STREAM_MUSIC, direction, AudioManager.FLAG_SHOW_UI);
    }
    private void pill(LinearLayout bar, String label, Runnable action) {
        TextView t = text(label, 15);
        t.setBackground(glass(0xFF333845));
        t.setOnClickListener(v -> action.run());
        add(bar, t, 1);
    }
    private class CardArt extends Drawable {
        private final int color, kind;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        CardArt(int color, int kind) { this.color = color; this.kind = kind; }
        @Override public void draw(Canvas c) {
            RectF r = new RectF(getBounds());
            r.inset(dp(2), dp(2));
            float round = dp(16), w = r.width(), h = r.height();
            p.setStyle(Paint.Style.FILL);
            p.setColor(Color.BLACK);
            c.drawRoundRect(r, round, round, p);
            r.bottom -= dp(3);
            p.setShader(new LinearGradient(0, r.top, 0, r.bottom,
                    new int[]{0xFF12151B, 0xFF0C0E12, color}, null, Shader.TileMode.CLAMP));
            c.drawRoundRect(r, round, round, p);
            p.setShader(null);

            int save = c.save();
            Path clip = new Path();
            clip.addRoundRect(r, round, round, Path.Direction.CW);
            c.clipPath(clip);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dp(2));
            p.setColor(0x55FFFFFF);
            float cx = r.centerX(), cy = r.top + h * 0.55f, u = Math.min(w, h) / 10;
            if (kind == 1) {            // 導航：路網與路線
                for (int i = -4; i < 8; i++) c.drawLine(r.left + i * u * 2, r.top, r.left + i * u * 2 + h / 2, r.bottom, p);
                p.setColor(0xFFC6F04D); p.setStrokeWidth(dp(4));
                c.drawLine(r.left, r.bottom - u, cx, cy, p);
                c.drawLine(cx, cy, cx + u * 2, cy - u, p);
                c.drawCircle(cx + u * 2, cy - u, dp(6), p);
            } else if (kind == 2) {     // 廣播：刻度盤
                for (int i = 0; i <= 12; i++) {
                    float x = r.left + w * (i + 1) / 14;
                    c.drawLine(x, cy - (i % 3 == 0 ? u : u / 2), x, cy + u / 2, p);
                }
                p.setColor(0xFF9AA8FF); p.setStrokeWidth(dp(3));
                c.drawLine(cx + u, cy - u * 2, cx + u, cy + u, p);
            } else if (kind == 3) {     // 藍牙：訊號波紋
                for (int i = 1; i <= 4; i++) {
                    p.setColor(Color.argb(220 - i * 45, 80, 200, 255));
                    c.drawCircle(cx, cy, u * i, p);
                }
            } else if (kind == 4) {     // 音樂：聲波
                p.setColor(0xFFFF7A5C); p.setStrokeWidth(dp(4));
                for (int i = 0; i < 11; i++) {
                    float x = r.left + w * (i + 1) / 12, len = u * (1 + (i * 7 % 5)) / 2;
                    c.drawLine(x, cy - len, x, cy + len, p);
                }
            }
            p.setStyle(Paint.Style.FILL);
            p.setShader(new LinearGradient(0, r.top, 0, r.top + h * 0.4f, 0x2EFFFFFF, 0, Shader.TileMode.CLAMP));
            c.drawRect(r.left, r.top, r.right, r.top + h * 0.4f, p);
            c.restoreToCount(save);

            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dp(1) + 1);
            p.setShader(new LinearGradient(0, r.top, 0, r.bottom, 0xCCFFFFFF, color | 0xFF000000, Shader.TileMode.CLAMP));
            c.drawRoundRect(r, round, round, p);
            p.setShader(null);
        }
        @Override public void setAlpha(int a) { }
        @Override public void setColorFilter(ColorFilter f) { }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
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
    private LinearLayout card(String title, int color, int kind) {
        LinearLayout c = column();
        c.setBackground(new CardArt(color, kind));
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
    private TextView appTile(String pkg) {
        try {
            PackageManager pm = getPackageManager();
            ApplicationInfo info = pm.getApplicationInfo(pkg, 0);
            TextView t = text(info.loadLabel(pm).toString(), 12);
            t.setMaxLines(1);
            Drawable icon = info.loadIcon(pm);
            icon.setBounds(0, 0, dp(40), dp(40));
            t.setCompoundDrawables(null, icon, null, null);
            t.setOnClickListener(v -> launch(pkg));
            return t;
        } catch (PackageManager.NameNotFoundException e) { return null; }
    }
    private void refreshRecents() {
        recentBar.removeAllViews();
        recentBar.addView(text("最近", 12));
        int count = 0;
        for (String pkg : getPreferences(0).getString("recent", "").split(",")) {
            TextView t = appTile(pkg);
            if (t == null) continue;
            recentBar.addView(t, new LinearLayout.LayoutParams(-1, 0, 1));
            if (++count == 5) break;
        }
        for (; count < 5; count++) recentBar.addView(new View(this), new LinearLayout.LayoutParams(-1, 0, 1));
    }
    private void refreshDock() {
        dock.removeAllViews();
        for (int i = 1; i <= 5; i++) {
            String key = "pin" + i;
            TextView t = appTile(getPreferences(0).getString(key, ""));
            if (t == null) {
                t = text("＋\n加入", 16);
                t.setOnClickListener(v -> pickApp(key));
            }
            t.setOnLongClickListener(v -> { pickApp(key); return true; });
            tile(t);
        }
        TextView all = text("▦\n更多應用", 16);
        all.setOnClickListener(v -> pickApp(null));
        tile(all);
        TextView original = text("⮌\n原車機", 16);
        original.setOnClickListener(v -> openOriginal());
        tile(original);
    }
    private void tile(TextView t) {
        t.setBackground(glass(0xFF3A4050));
        t.setPadding(dp(4), dp(8), dp(4), dp(4));
        add(dock, t, 1);
    }
    private void bindApp(View card, String key, Intent fallback) {
        card.setOnClickListener(v -> {
            String pkg = getPreferences(0).getString(key, null);
            if (pkg != null) launch(pkg);
            else if (fallback != null) open(fallback);
            else pickApp(key);
        });
        card.setOnLongClickListener(v -> { pickApp(key); return true; });
    }
    private void openOriginal() {
        for (ResolveInfo r : getPackageManager().queryIntentActivities(
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0)) {
            String pkg = r.activityInfo.packageName;
            if (pkg.equals(getPackageName()) || pkg.equals("com.android.settings")) continue;
            open(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
                    .setClassName(pkg, r.activityInfo.name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            return;
        }
        Toast.makeText(this, "找不到原車機桌面", Toast.LENGTH_SHORT).show();
    }
    private void screenOff() {
        Dialog black = new Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        View v = new FlipClock(this, false);
        v.setOnClickListener(x -> black.dismiss());
        black.setContentView(v);
        WindowManager.LayoutParams lp = black.getWindow().getAttributes();
        lp.screenBrightness = 0.05f;
        black.getWindow().setAttributes(lp);
        black.getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        black.show();
        black.getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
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
    private void launch(String pkg) {
        LinkedHashSet<String> recent = new LinkedHashSet<>();
        recent.add(pkg);
        recent.addAll(Arrays.asList(getPreferences(0).getString("recent", "").split(",")));
        getPreferences(0).edit().putString("recent", String.join(",", recent)).apply();
        open(getPackageManager().getLaunchIntentForPackage(pkg));
    }
    private void open(Intent i) {
        try { startActivity(i); }
        catch (Exception e) { Toast.makeText(this, "找不到對應的 App", Toast.LENGTH_SHORT).show(); }
    }
    private void pickApp(String key) {
        PackageManager pm = getPackageManager();
        List<ResolveInfo> apps = pm.queryIntentActivities(
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0);
        Collections.sort(apps, new ResolveInfo.DisplayNameComparator(pm));
        GridView grid = new GridView(this);
        grid.setNumColumns(6);
        grid.setVerticalSpacing(dp(16));
        grid.setAdapter(new BaseAdapter() {
            public int getCount() { return apps.size(); }
            public Object getItem(int i) { return apps.get(i); }
            public long getItemId(int i) { return i; }
            public View getView(int i, View old, ViewGroup parent) {
                TextView t = text(apps.get(i).loadLabel(pm).toString(), 13);
                t.setMaxLines(1);
                Drawable icon = apps.get(i).loadIcon(pm);
                icon.setBounds(0, 0, dp(52), dp(52));
                t.setCompoundDrawables(null, icon, null, null);
                return t;
            }
        });
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(key == null ? "全部應用" : "選擇 App").setView(grid).create();
        grid.setOnItemClickListener((a, v, i, id) -> {
            String pkg = apps.get(i).activityInfo.packageName;
            dialog.dismiss();
            if (key == null) { launch(pkg); return; }
            getPreferences(0).edit().putString(key, pkg).apply();
            refreshDock();
        });
        dialog.show();
    }
}

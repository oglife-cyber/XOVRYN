package com.xovryn.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.SearchManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ResolveInfo;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.*;
import android.view.animation.DecelerateInterpolator;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class HomeActivity extends Activity {
    private LinearLayout root, header, appGrid, dock;
    private EditText search;
    private TextView clock, date, greeting, battery, settingsButton;
    private final ArrayList<ResolveInfo> allApps = new ArrayList<>();
    private int columns = 4;
    private boolean labels = true;
    private SharedPreferences prefs;
    private final String[] dockPackages = new String[5];
    private final HandlerClock handlerClock = new HandlerClock();

    private class HandlerClock implements Runnable {
        private final android.os.Handler h = new android.os.Handler();
        public void start() { h.removeCallbacks(this); h.post(this); }
        public void stop() { h.removeCallbacks(this); }
        @Override public void run() {
            if (clock != null) {
                Calendar c = Calendar.getInstance();
                clock.setText(new SimpleDateFormat("HH:mm", Locale.getDefault()).format(c.getTime()));
                date.setText(new SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(c.getTime()));
                int hour = c.get(Calendar.HOUR_OF_DAY);
                greeting.setText(hour < 12 ? "GOOD MORNING" : hour < 17 ? "GOOD AFTERNOON" : hour < 21 ? "GOOD EVENING" : "WELCOME BACK");
                battery.setText("XOVRYN  /  " + batteryPercent() + "%");
            }
            h.postDelayed(this, 30000);
        }
    }

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Color.rgb(8, 10, 14));
        getWindow().setNavigationBarColor(Color.rgb(8, 10, 14));
        getWindow().getDecorView().setSystemUiVisibility(0);
        prefs = getSharedPreferences("xovryn", MODE_PRIVATE);
        columns = prefs.getInt("columns", 4);
        labels = prefs.getBoolean("labels", true);
        buildShell();
        loadApps();
        renderApps("");
    }

    private void buildShell() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(22), dp(16), dp(22), dp(12));
        root.setBackground(new LivingBackdrop());
        setContentView(root);

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setOrientation(LinearLayout.HORIZONTAL);
        battery = text("XOVRYN  /  --%", 10, 0xFF9DA5B2);
        battery.setLetterSpacing(.12f);
        top.addView(battery, new LinearLayout.LayoutParams(0, dp(32), 1));
        settingsButton = text("SETTINGS  ⋯", 10, 0xFFD5D9E0);
        settingsButton.setLetterSpacing(.10f);
        settingsButton.setPadding(dp(10), dp(8), dp(4), dp(8));
        settingsButton.setOnClickListener(v -> showSettings());
        top.addView(settingsButton);
        root.addView(top);

        greeting = text("WELCOME BACK", 10, 0xFF9EA7B5);
        greeting.setLetterSpacing(.24f);
        LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(-1, dp(24));
        gp.topMargin = dp(35);
        root.addView(greeting, gp);

        clock = text("09:41", 56, 0xFFF1F3F6);
        clock.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        clock.setLetterSpacing(-.04f);
        root.addView(clock);

        date = text("MONDAY, 17 DECEMBER", 12, 0xFF9EA7B5);
        date.setLetterSpacing(.08f);
        LinearLayout.LayoutParams dp = new LinearLayout.LayoutParams(-1, dp(26));
        dp.topMargin = dp(2);
        root.addView(date, dp);

        TextView section = text("YOUR APPLICATIONS", 10, 0xFF9DA5B2);
        section.setLetterSpacing(.18f);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, dp(24));
        sp.topMargin = dp(28);
        root.addView(section, sp);

        search = new EditText(this);
        search.setSingleLine(true);
        search.setTextSize(14);
        search.setHint("Search apps");
        search.setHintTextColor(0xFF77808E);
        search.setTextColor(0xFFF1F3F6);
        search.setPadding(dp(15), 0, dp(15), 0);
        search.setBackground(roundRect(0xFF171C24, dp(13)));
        root.addView(search, new LinearLayout.LayoutParams(-1, dp(48)));
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s,int st,int c,int a){}
            public void onTextChanged(CharSequence s,int st,int before,int count){ renderApps(s.toString()); }
            public void afterTextChanged(Editable e){}
        });

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(false);
        LinearLayout.LayoutParams scp = new LinearLayout.LayoutParams(-1, 0, 1);
        scp.topMargin = dp(16);
        root.addView(scroll, scp);
        appGrid = new LinearLayout(this);
        appGrid.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(appGrid);

        View separator = new View(this);
        separator.setBackgroundColor(0x334B5563);
        LinearLayout.LayoutParams sep = new LinearLayout.LayoutParams(-1, dp(1));
        sep.topMargin = dp(10);
        root.addView(separator, sep);

        TextView dockLabel = text("FREQUENT", 9, 0xFF818B99);
        dockLabel.setLetterSpacing(.20f);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(-1, dp(22));
        dlp.topMargin = dp(8);
        root.addView(dockLabel, dlp);

        dock = new LinearLayout(this);
        dock.setGravity(Gravity.CENTER);
        dock.setBackground(roundRect(0xCC171C24, dp(20)));
        dock.setPadding(dp(6), dp(8), dp(6), dp(8));
        root.addView(dock, new LinearLayout.LayoutParams(-1, dp(76)));
    }

    private void loadApps() {
        Intent intent = new Intent(Intent.ACTION_MAIN, null);
        intent.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> apps = getPackageManager().queryIntentActivities(intent, 0);
        Collections.sort(apps, (a,b) -> String.CASE_INSENSITIVE_ORDER.compare(
                String.valueOf(a.loadLabel(getPackageManager())),
                String.valueOf(b.loadLabel(getPackageManager()))));
        allApps.clear();
        allApps.addAll(apps);
    }

    private void renderApps(String query) {
        if (appGrid == null) return;
        appGrid.removeAllViews();
        ArrayList<ResolveInfo> filtered = new ArrayList<>();
        for (ResolveInfo ri : allApps) {
            String name = String.valueOf(ri.loadLabel(getPackageManager()));
            if (name.toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT))) filtered.add(ri);
        }
        LinearLayout row = null;
        int index = 0;
        for (ResolveInfo ri : filtered) {
            if (index % columns == 0) {
                row = new LinearLayout(this);
                row.setGravity(Gravity.TOP);
                row.setOrientation(LinearLayout.HORIZONTAL);
                appGrid.addView(row, new LinearLayout.LayoutParams(-1, dp(labels ? 100 : 78)));
            }
            row.addView(appCell(ri), new LinearLayout.LayoutParams(0, -2, 1));
            index++;
        }
        if (filtered.isEmpty()) {
            TextView empty = text("No applications found", 13, 0xFF8F99A8);
            empty.setGravity(Gravity.CENTER);
            appGrid.addView(empty, new LinearLayout.LayoutParams(-1, dp(70)));
        }
        renderDock();
    }

    private View appCell(ResolveInfo ri) {
        LinearLayout cell = new LinearLayout(this);
        cell.setGravity(Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setPadding(dp(2), dp(5), dp(2), dp(5));
        ImageView icon = new ImageView(this);
        try { icon.setImageDrawable(ri.loadIcon(getPackageManager())); } catch (Exception ignored) {}
        icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        cell.addView(icon, new LinearLayout.LayoutParams(dp(48), dp(48)));
        if (labels) {
            TextView name = text(String.valueOf(ri.loadLabel(getPackageManager())), 10, 0xFFE1E5EB);
            name.setGravity(Gravity.CENTER);
            name.setMaxLines(1);
            name.setEllipsize(android.text.TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(-1, dp(28));
            np.topMargin = dp(6);
            cell.addView(name, np);
        }
        cell.setContentDescription(String.valueOf(ri.loadLabel(getPackageManager())));
        cell.setOnClickListener(v -> launch(ri));
        cell.setOnLongClickListener(v -> {
            new AlertDialog.Builder(this).setTitle(ri.loadLabel(getPackageManager()))
                    .setItems(new String[]{"Open app info", "Add to frequent dock"}, (d, which) -> {
                        if (which == 0) {
                            Intent i = new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                            i.setData(android.net.Uri.parse("package:" + ri.activityInfo.packageName));
                            startActivity(i);
                        } else {
                            addToDock(ri.activityInfo.packageName);
                        }
                    }).show();
            return true;
        });
        return cell;
    }

    private void launch(ResolveInfo ri) {
        try {
            Intent i = new Intent(Intent.ACTION_MAIN);
            i.addCategory(Intent.CATEGORY_LAUNCHER);
            i.setComponent(new ComponentName(ri.activityInfo.packageName, ri.activityInfo.name));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Exception e) {
            Toast.makeText(this, "Unable to open application", Toast.LENGTH_SHORT).show();
        }
    }

    private void addToDock(String pkg) {
        String[] saved = prefs.getString("dock", "").split("\\|");
        ArrayList<String> list = new ArrayList<>(Arrays.asList(saved));
        list.remove("");
        list.remove(pkg);
        list.add(0, pkg);
        while (list.size() > 5) list.remove(list.size()-1);
        prefs.edit().putString("dock", android.text.TextUtils.join("|", list)).apply();
        renderDock();
    }

    private void renderDock() {
        if (dock == null) return;
        dock.removeAllViews();
        ArrayList<String> packages = new ArrayList<>();
        String raw = prefs.getString("dock", "");
        if (!raw.isEmpty()) packages.addAll(Arrays.asList(raw.split("\\|")));
        if (packages.isEmpty()) {
            for (int i=0; i<Math.min(5, allApps.size()); i++) packages.add(allApps.get(i).activityInfo.packageName);
        }
        for (String pkg : packages) {
            ResolveInfo match = null;
            for (ResolveInfo ri : allApps) if (ri.activityInfo.packageName.equals(pkg)) { match=ri; break; }
            if (match == null) continue;
            final ResolveInfo app = match;
            ImageView iv = new ImageView(this);
            try { iv.setImageDrawable(app.loadIcon(getPackageManager())); } catch (Exception ignored) {}
            iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            iv.setPadding(dp(7), dp(7), dp(7), dp(7));
            iv.setOnClickListener(v -> launch(app));
            iv.setOnLongClickListener(v -> { addToDock(app.activityInfo.packageName); return true; });
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(56), 1);
            dock.addView(iv, p);
        }
    }

    private void showSettings() {
        String[] options = {"Grid: 3 columns", "Grid: 4 columns", "Grid: 5 columns", "Grid: 6 columns",
                labels ? "Hide app labels" : "Show app labels", "Android Home settings"};
        new AlertDialog.Builder(this).setTitle("XOVRYN SETTINGS")
                .setItems(options, (dialog, which) -> {
                    if (which < 4) {
                        columns = new int[]{3,4,5,6}[which];
                        prefs.edit().putInt("columns", columns).apply();
                        renderApps(search.getText().toString());
                    } else if (which == 4) {
                        labels = !labels;
                        prefs.edit().putBoolean("labels", labels).apply();
                        renderApps(search.getText().toString());
                    } else {
                        try { startActivity(new Intent("android.settings.HOME_SETTINGS")); }
                        catch (Exception e) { Toast.makeText(this, "Choose XOVRYN in your device's Home app settings.", Toast.LENGTH_LONG).show(); }
                    }
                }).show();
    }

    private int batteryPercent() {
        android.content.IntentFilter f = new android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED);
        android.content.Intent i = registerReceiver(null, f);
        if (i == null) return 0;
        int level = i.getIntExtra("level", 0), scale = i.getIntExtra("scale", 100);
        return scale > 0 ? Math.round(level * 100f / scale) : 0;
    }

    private TextView text(String s, float size, int color) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextSize(size); t.setTextColor(color);
        t.setFontFeatureSettings("kern");
        return t;
    }
    private GradientDrawable roundRect(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color); d.setCornerRadius(radius); return d;
    }
    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density + .5f); }

    @Override protected void onResume() { super.onResume(); handlerClock.start(); if (root != null) root.invalidate(); }
    @Override protected void onPause() { handlerClock.stop(); super.onPause(); }

    private class LivingBackdrop extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final android.animation.ValueAnimator animator;
        private float phase = 0f;
        LivingBackdrop() {
            super(HomeActivity.this);
            setLayerType(View.LAYER_TYPE_HARDWARE, null);
            animator = android.animation.ValueAnimator.ofFloat(0f, 1f);
            animator.setDuration(18000);
            animator.setRepeatCount(android.animation.ValueAnimator.INFINITE);
            animator.setInterpolator(new android.view.animation.LinearInterpolator());
            animator.addUpdateListener(a -> { phase = (float)a.getAnimatedValue(); invalidate(); });
        }
        @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); animator.start(); }
        @Override protected void onDetachedFromWindow() { animator.cancel(); super.onDetachedFromWindow(); }
        @Override protected void onDraw(Canvas c) {
            super.onDraw(c);
            float w=getWidth(), h=getHeight();
            c.drawColor(Color.rgb(8,10,14));
            float x=w*(.18f + .12f*(float)Math.sin(phase*6.283));
            float y=h*(.22f + .06f*(float)Math.cos(phase*6.283));
            paint.setShader(new RadialGradient(x,y,w*.8f,
                    new int[]{0x443C536A,0x18232F40,0x00080A0E},
                    null, Shader.TileMode.CLAMP));
            c.drawRect(0,0,w,h,paint);
            paint.setShader(null);
            paint.setColor(0x18FFFFFF);
            paint.setStrokeWidth(1f);
            for(int i=0;i<36;i++){
                float sx=(i*137.7f)%w, sy=(i*251.3f)%h;
                c.drawCircle(sx,sy, (i%4==0)?1.4f:.7f, paint);
            }
        }
    }
}

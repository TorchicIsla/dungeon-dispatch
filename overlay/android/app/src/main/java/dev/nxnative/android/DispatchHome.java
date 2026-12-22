package dev.nxnative.android;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import dev.peanuts.GameReturn;
import dev.peanuts.PeanutsPrefs;

import java.io.File;
import java.io.IOException;

/**
 * Dungeon Dispatch's title screen, and the app's icon. It knows one game: it shows what is still missing (file access, keys, the game, its conversion), sends
 * the player to the runtime's own screens for those steps, and starts the game when it is ready. The runtime's Home (MainActivity) stays behind "Settings".
 *
 * It lives in this package only because the game list and the pack reader (Game, Pack, PackCheck) are package-private.
 */
public final class DispatchHome extends Activity {
    private static final String TITLE_ID = "01003D200BAA2000";
    private static final String PREFS = "dispatch", AUTO = "auto_start";
    private static final long AUTO_DELAY_MS = 1500;

    private static final int NIGHT = 0xFF14213D, PANEL = 0xFF1F3057, CREAM = 0xFFFFF4DC, MUTED = 0xFFB9C4DE, AMBER = 0xFFFFB545, GREEN = 0xFF7BD88F;

    private final Handler ui = new Handler(Looper.getMainLooper());
    private final Runnable autoStart = this::play;
    private TextView status, access, keys, game, converted;
    private Button main;
    private boolean ready, wantAuto;
    private int check;   // the newest status check: an older one that ends late changes nothing

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        setContentView(build());
        if (saved != null) return;
        if (GameReturn.back(this, getIntent())) return;   // the icon while the game runs: back to the game
        wantAuto = isIconStart(getIntent()) && prefs().getBoolean(AUTO, false);
    }

    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        setIntent(i);
        GameReturn.back(this, i);
    }

    @Override protected void onResume() { super.onResume(); refresh(); }

    @Override protected void onPause() { super.onPause(); cancelAuto(); }

    /** Any touch or button stops the automatic start, so the settings always stay in reach */
    @Override public boolean dispatchTouchEvent(MotionEvent e) { cancelAuto(); return super.dispatchTouchEvent(e); }
    @Override public boolean dispatchKeyEvent(KeyEvent e) { cancelAuto(); return super.dispatchKeyEvent(e); }

    private static boolean isIconStart(Intent i) {
        return i != null && Intent.ACTION_MAIN.equals(i.getAction()) && i.hasCategory(Intent.CATEGORY_LAUNCHER);
    }

    private SharedPreferences prefs() { return getSharedPreferences(PREFS, MODE_PRIVATE); }

    private void cancelAuto() {
        wantAuto = false;
        ui.removeCallbacks(autoStart);
        if (ready) status.setText("Ready to play");
    }

    // ---- What is ready ----

    /** What the background check found */
    private static final class Found {
        boolean access, keys, game, converted;
        String problem;   // why a finished conversion cannot be played, or null
    }

    private void refresh() {
        int mine = ++check;
        new Thread(() -> {
            Found f = look();
            ui.post(() -> { if (mine == check && !isFinishing() && !isDestroyed()) show(f); });
        }, "dispatch-check").start();
    }

    private Found look() {
        Found f = new Found();
        f.access = Environment.isExternalStorageManager();
        f.keys = PeanutsPrefs.hasKeys(this);
        for (Game g : Game.load(this)) {
            if (!TITLE_ID.equalsIgnoreCase(g.titleId)) continue;
            f.game = true;
            if (g.packDir == null || g.packDir.isEmpty()) continue;
            File dir = new File(g.packDir);
            if (!new File(dir, "pack.tsv").isFile()) continue;
            f.converted = true;
            try { f.problem = PackCheck.blocking(this, Pack.read(dir), new File(g.gameDir)); }
            catch (IOException e) { f.problem = e.getMessage() == null ? "The converted game cannot be read." : e.getMessage(); }
            if (f.problem == null) f.problem = Pack.libraryProblem(dir, g.titleId);
            if (f.problem == null) return f;
        }
        return f;
    }

    private void show(Found f) {
        ready = f.game && f.converted && f.problem == null;
        step(access, f.access, "File access");
        step(keys, f.keys || ready, "Your console keys and firmware");
        step(game, f.game, "Your game dump (version 1.0.0)");
        step(converted, ready, "Converted for this device");
        main.setText(ready ? "Play" : f.game ? "Continue setup" : "Set up");
        if (!ready) { status.setText(f.converted ? "The converted game needs attention: " + f.problem : "A few steps before the first rescue"); return; }
        if (!wantAuto) { status.setText("Ready to play"); return; }
        wantAuto = false;
        status.setText("Starting… touch anything to stop");
        ui.postDelayed(autoStart, AUTO_DELAY_MS);
    }

    private static void step(TextView v, boolean done, String text) {
        v.setText((done ? "✓  " : "○  ") + text);
        v.setTextColor(done ? GREEN : MUTED);
    }

    // ---- Where the buttons go ----

    /** The runtime's own entry for a known game: it checks the pack again, and opens its Home with the reason when the game cannot start */
    private void play() {
        startActivity(new Intent(this, FrontendLaunch.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).putExtra("title_id", TITLE_ID));
    }

    private void openRuntime() { startActivity(new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); }

    // ---- The screen ----

    private View build() {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.setPadding(dp(24), dp(20), dp(24), dp(20));

        ImageView icon = new ImageView(this);
        icon.setImageResource(R.drawable.ic_dispatch);
        col.addView(icon, new LinearLayout.LayoutParams(dp(112), dp(112)));

        TextView title = text(getString(R.string.app_name), 30, CREAM);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        col.addView(title);
        status = text("Checking…", 15, MUTED);
        status.setPadding(0, dp(4), 0, dp(16));
        col.addView(status);

        main = button("Set up", AMBER, NIGHT);
        main.setOnClickListener(v -> { if (ready) play(); else openRuntime(); });
        col.addView(main, wide(dp(56), 0));
        main.requestFocus();

        LinearLayout steps = new LinearLayout(this);
        steps.setOrientation(LinearLayout.VERTICAL);
        steps.setPadding(dp(18), dp(14), dp(18), dp(14));
        steps.setBackground(round(PANEL, 18));
        access = row(steps); keys = row(steps); game = row(steps); converted = row(steps);
        col.addView(steps, wide(LinearLayout.LayoutParams.WRAP_CONTENT, dp(14)));

        CheckBox auto = new CheckBox(this);
        auto.setText("Start the game when the app opens");
        auto.setTextColor(CREAM);
        auto.setButtonTintList(ColorStateList.valueOf(AMBER));
        auto.setMinHeight(dp(48));
        auto.setChecked(prefs().getBoolean(AUTO, false));
        auto.setOnCheckedChangeListener((b, on) -> prefs().edit().putBoolean(AUTO, on).apply());
        col.addView(auto, wide(LinearLayout.LayoutParams.WRAP_CONTENT, dp(10)));

        Button settings = button("Settings, saves and drivers", PANEL, CREAM);
        settings.setOnClickListener(v -> openRuntime());
        col.addView(settings, wide(dp(48), dp(6)));

        TextView about = text("Unofficial fan project. Built on Peanuts Native (GPL-3.0). No game files included.", 12, MUTED);
        about.setPadding(0, dp(14), 0, 0);
        col.addView(about);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(NIGHT);
        scroll.setFillViewport(true);
        col.setGravity(Gravity.CENTER);
        scroll.addView(col, new ScrollView.LayoutParams(ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));
        scroll.setOnApplyWindowInsetsListener((v, in) -> {   // drawn edge to edge: keep clear of the bars and the camera
            android.graphics.Insets i = in.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            v.setPadding(i.left, i.top, i.right, i.bottom);
            return in;
        });
        return scroll;
    }

    private TextView row(LinearLayout parent) {
        TextView t = new TextView(this);
        t.setTextSize(15);
        t.setPadding(0, dp(5), 0, dp(5));
        parent.addView(t);
        return t;
    }

    private TextView text(String s, int sp, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        return t;
    }

    private Button button(String s, int fill, int ink) {
        Button b = new Button(this);
        b.setText(s);
        b.setAllCaps(false);
        b.setTextSize(17);
        b.setTextColor(ink);
        b.setStateListAnimator(null);
        GradientDrawable normal = round(fill, 16), focused = round(fill, 16);
        focused.setStroke(dp(3), CREAM);   // the controller's focus
        android.graphics.drawable.StateListDrawable states = new android.graphics.drawable.StateListDrawable();
        states.addState(new int[] {android.R.attr.state_focused}, focused);
        states.addState(new int[0], normal);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(Color.argb(60, 255, 255, 255)), states, null));
        return b;
    }

    private GradientDrawable round(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }

    private LinearLayout.LayoutParams wide(int height, int top) {
        int width = Math.min(dp(420), getResources().getDisplayMetrics().widthPixels - dp(48));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(width, height);
        p.topMargin = top;
        return p;
    }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }
}

package com.zerobore.glass27;

import android.app.Activity;
import android.content.*;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.provider.Settings;
import android.text.*;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import androidx.viewpager.widget.*;
import java.util.*;
import com.zerobore.glass27.AppCatalog.Entry;

public final class HomeActivity extends Activity {
    private AppCatalog catalog;
    private List<Entry> apps = Collections.emptyList();
    private final List<Entry> matches = new ArrayList<>();
    private final List<String> recent = new ArrayList<>();
    private LinearLayout root, widgets, dock;
    private TextView battery, position;
    private EditText search;
    private ViewPager pager;
    private int columns = 4, rows = 4;
    private boolean ready, dirty = true;
    private final BroadcastReceiver power = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            int level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            boolean plugged = i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0;
            String percent = level < 0 || scale <= 0 ? "—" : Math.round(100f * level / scale) + "%";
            battery.setText((plugged ? "⚡ " : "") + percent);
            battery.setTextColor(level >= 0 && level * 5 < scale ? 0xffffb8a7 : 0xffa8ffe3);
        }
    };
    private final BroadcastReceiver packages = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) { dirty = true; reload(); }
    };

    private int dp(int n) { return Math.round(n * getResources().getDisplayMetrics().density); }
    private GradientDrawable glass(int radius) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0x58ffffff, 0x242d486a, 0x364da0bc});
        d.setCornerRadius(dp(radius));
        d.setStroke(dp(1), 0x74ffffff);
        return d;
    }
    private LinearLayout box(boolean vertical) {
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(vertical ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
        v.setGravity(Gravity.CENTER);
        return v;
    }
    private <T extends TextView> T style(T t, int size) {
        t.setTextSize(size);
        t.setTextColor(Color.WHITE);
        t.setGravity(Gravity.CENTER);
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
        t.setIncludeFontPadding(false);
        t.setShadowLayer(dp(3), 0, dp(1), 0xb000001c);
        return t;
    }
    private TextView text(String value, int size) {
        TextView t = style(new TextView(this), size);
        t.setText(value);
        return t;
    }
    private LinearLayout.LayoutParams share(float weight) {
        return new LinearLayout.LayoutParams(0, -1, weight);
    }
    private void addWidget(View top, View bottom, float width) {
        LinearLayout card = box(true);
        card.setBackground(glass(26));
        card.addView(top, -1, -2);
        card.addView(bottom, -1, -2);
        LinearLayout.LayoutParams p = share(width);
        p.setMargins(dp(4), 0, dp(4), 0);
        widgets.addView(card, p);
    }
    private TextClock clock(String twelve, String twentyFour, int size) {
        TextClock t = style(new TextClock(this), size);
        t.setFormat12Hour(twelve);
        t.setFormat24Hour(twentyFour);
        return t;
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        catalog = new AppCatalog(this);
        for (int n = 0; n < 4; n++) {
            String key = getPreferences(0).getString("dock" + n, null);
            if (key != null) recent.add(key);
        }
        root = box(true);
        root.setFocusableInTouchMode(true);
        root.setPadding(dp(12), dp(10), dp(12), dp(10));
        root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xa00b254c, 0x88402668, 0xbd072535}));
        widgets = box(false);
        addWidget(clock("h:mm a", "HH:mm", 30), clock("EEE, MMM d", "EEE, MMM d", 14), 5);
        battery = text("—", 26);
        addWidget(battery, text("Battery", 14), 3);
        root.addView(widgets, -1, dp(96));

        LinearLayout tools = box(false);
        tools.setPadding(dp(4), dp(8), dp(4), dp(8));
        search = style(new EditText(this), 16);
        search.setBackground(glass(24));
        search.setHint("Search apps");
        search.setHintTextColor(0xddeeffff);
        search.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        search.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        search.setPadding(dp(12), 0, dp(12), 0);
        tools.addView(search, share(1));
        TextView home = text("Set home", 14);
        home.setBackground(glass(24));
        home.setOnClickListener(v -> {
            try { startActivity(new Intent(Settings.ACTION_HOME_SETTINGS)); }
            catch (ActivityNotFoundException e) { startActivity(new Intent(Settings.ACTION_SETTINGS)); }
        });
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(dp(94), -1);
        hp.setMarginStart(dp(8));
        tools.addView(home, hp);
        root.addView(tools, -1, dp(64));
        pager = new ViewPager(this);
        pager.setPageTransformer(false, (page, offset) -> page.setAlpha(1f - .28f * Math.min(1f, Math.abs(offset))));
        pager.addOnPageChangeListener(new ViewPager.SimpleOnPageChangeListener() {
            @Override public void onPageSelected(int page) { indicate(page); }
        });
        root.addView(pager, new LinearLayout.LayoutParams(-1, 0, 1));
        position = text("Loading apps…", 13);
        root.addView(position, -1, dp(28));
        dock = box(false);
        dock.setBackground(glass(34));
        dock.setPadding(dp(8), 0, dp(8), 0);
        root.addView(dock, -1, dp(76));
        root.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob) -> {
            boolean compact = b - t < dp(480);
            widgets.setVisibility(compact ? View.GONE : View.VISIBLE);
            dock.setVisibility(compact ? View.GONE : View.VISIBLE);
        });
        pager.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob) -> {
            if (r <= l || b <= t) return;
            int x = Math.max(1, Math.min(7, (r-l) / dp(76)));
            int y = Math.max(1, Math.min(6, (b-t) / dp(88)));
            if (x != columns || y != rows) {
                int first = pager.getCurrentItem() * columns * rows;
                columns = x;
                rows = y;
                showPage(first / (x * y));
            }
        });
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            public void onTextChanged(CharSequence s, int start, int before, int count) {}
            public void afterTextChanged(Editable s) { filter(0); }
        });
        search.setOnEditorActionListener((v, action, event) -> {
            if (action != EditorInfo.IME_ACTION_SEARCH) return false;
            if (!matches.isEmpty()) launch(matches.get(0));
            return true;
        });
        setContentView(root);
        root.requestFocus();
    }

    @Override protected void onStart() {
        super.onStart();
        registerReceiver(power, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        IntentFilter changes = new IntentFilter(Intent.ACTION_PACKAGE_ADDED);
        changes.addAction(Intent.ACTION_PACKAGE_REMOVED);
        changes.addAction(Intent.ACTION_PACKAGE_CHANGED);
        changes.addDataScheme("package");
        registerReceiver(packages, changes);
        reload();
    }
    @Override protected void onStop() {
        unregisterReceiver(power);
        unregisterReceiver(packages);
        super.onStop();
    }
    @Override protected void onDestroy() { catalog.close(); super.onDestroy(); }

    private void reload() {
        boolean reset = dirty;
        dirty = false;
        catalog.refresh(reset, list -> {
            boolean changed = reset || !ready || list.size() != apps.size();
            for (int i = 0; !changed && i < list.size(); i++) {
                Entry old = apps.get(i), next = list.get(i);
                changed = !old.component.equals(next.component) || !old.label.equals(next.label);
            }
            if (!changed) return;
            apps = list;
            ready = true;
            filter(pager.getCurrentItem());
            updateDock();
        });
    }
    private void filter(int page) {
        String query = search.getText().toString().trim().toLowerCase(Locale.getDefault());
        matches.clear();
        for (Entry a : apps) if (a.label.toLowerCase(Locale.getDefault()).contains(query)) matches.add(a);
        showPage(page);
    }
    private int pageCount() { return Math.max(1, (matches.size() + rows * columns - 1) / (rows * columns)); }
    private void showPage(int page) {
        pager.setAdapter(new Pages());
        pager.setCurrentItem(Math.min(page, pageCount() - 1), false);
        indicate(pager.getCurrentItem());
    }
    private void indicate(int page) {
        position.setText(!ready ? "Loading apps…" : matches.isEmpty() ? "No matching apps" : (page + 1) + "   /   " + pageCount());
    }
    private final class Pages extends PagerAdapter {
        @Override public int getCount() { return pageCount(); }
        @Override public boolean isViewFromObject(View v, Object o) { return v == o; }
        @Override public Object instantiateItem(ViewGroup parent, int page) {
            LinearLayout grid = box(true);
            int index = page * rows * columns;
            for (int y = 0; y < rows; y++) {
                LinearLayout row = box(false);
                for (int x = 0; x < columns; x++, index++) {
                    View item = index < matches.size() ? tile(matches.get(index), true) : new Space(HomeActivity.this);
                    row.addView(item, share(1));
                }
                grid.addView(row, new LinearLayout.LayoutParams(-1, 0, 1));
            }
            parent.addView(grid);
            return grid;
        }
        @Override public void destroyItem(ViewGroup parent, int page, Object item) { parent.removeView((View) item); }
    }
    private View tile(Entry app, boolean label) {
        LinearLayout tile = box(true);
        ImageView icon = new ImageView(this);
        int size = dp(label ? 54 : 50);
        GradientDrawable mask = new GradientDrawable();
        mask.setColor(0xff243652);
        mask.setCornerRadius(dp(15));
        icon.setBackground(mask);
        icon.setClipToOutline(true);
        icon.setScaleType(ImageView.ScaleType.FIT_XY);
        catalog.bind(icon, app);
        tile.addView(icon, size, size);
        if (label) {
            TextView name = text(app.label, 12);
            name.setPadding(dp(2), dp(5), dp(2), 0);
            tile.addView(name, -1, -2);
        }
        tile.setContentDescription(app.label);
        tile.setOnClickListener(v -> launch(app));
        tile.setOnTouchListener((v, e) -> {
            float scale = e.getActionMasked() == MotionEvent.ACTION_DOWN ? .92f : 1f;
            if (e.getActionMasked() != MotionEvent.ACTION_MOVE)
                icon.animate().scaleX(scale).scaleY(scale).setDuration(95).start();
            return false;
        });
        return tile;
    }
    private void updateDock() {
        dock.removeAllViews();
        Set<Entry> pins = new LinkedHashSet<>();
        for (String key : recent) for (Entry app : apps)
            if (key.equals(app.component.flattenToString())) pins.add(app);
        for (Entry app : apps) { if (pins.size() >= 4) break; pins.add(app); }
        for (Entry app : pins) dock.addView(tile(app, false), share(1));
    }
    private void launch(Entry app) {
        try {
            startActivity(Intent.makeMainActivity(app.component).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED));
        } catch (ActivityNotFoundException | SecurityException ex) {
            Toast.makeText(this, "App unavailable", Toast.LENGTH_SHORT).show();
            dirty = true;
            reload();
            return;
        }
        String key = app.component.flattenToString();
        recent.remove(key);
        recent.add(0, key);
        if (recent.size() > 4) recent.remove(4);
        SharedPreferences.Editor editor = getPreferences(0).edit();
        for (int n = 0; n < recent.size(); n++) editor.putString("dock" + n, recent.get(n));
        editor.apply();
        updateDock();
        clearSearch();
    }
    private void clearSearch() {
        if (search.length() > 0) search.setText("");
        root.requestFocus();
        getSystemService(InputMethodManager.class).hideSoftInputFromWindow(search.getWindowToken(), 0);
    }
    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        clearSearch();
        pager.setCurrentItem(0, false);
    }
    @Override public void onBackPressed() {
        if (search.hasFocus() || search.length() > 0) clearSearch();
        else pager.setCurrentItem(0, true);
    }
}

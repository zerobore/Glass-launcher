package com.zerobore.glass27;

import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.os.*;
import android.util.LruCache;
import android.widget.ImageView;
import java.text.Collator;
import java.util.*;
import java.util.concurrent.*;

/** Only query user-launchable activities. Keep binder calls and icon rendering off the UI thread. */
final class AppCatalog {
    static final class Entry {
        final ComponentName component;
        final String label;
        Entry(ComponentName component, String label) {
            this.component = component;
            this.label = label;
        }
    }
    interface Listener { void loaded(List<Entry> apps); }
    private final PackageManager pm;
    private final String ownPackage;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
    private final LruCache<ComponentName, Bitmap> cache = new LruCache<ComponentName, Bitmap>(4 * 1024 * 1024) {
        @Override protected int sizeOf(ComponentName key, Bitmap image) { return image.getByteCount(); }
    };
    private final int pixels;
    private volatile boolean closed;

    AppCatalog(Context context) {
        pm = context.getPackageManager();
        ownPackage = context.getPackageName();
        pixels = Math.min(168, Math.round(56 * context.getResources().getDisplayMetrics().density));
    }

    void refresh(boolean resetIcons, Listener listener) {
        worker.execute(() -> {
            if (resetIcons) cache.evictAll();
            Intent query = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
            List<Entry> list = new ArrayList<>();
            Set<ComponentName> seen = new HashSet<>();
            for (ResolveInfo info : pm.queryIntentActivities(query, 0)) {
                ActivityInfo a = info.activityInfo;
                if (a == null || !a.exported || ownPackage.equals(a.packageName)) continue;
                ComponentName key = new ComponentName(a.packageName, a.name);
                if (seen.add(key)) list.add(new Entry(key, info.loadLabel(pm).toString()));
            }
            Collator collator = Collator.getInstance();
            Collections.sort(list, (a, b) -> collator.compare(a.label, b.label));
            main.post(() -> { if (!closed) listener.loaded(list); });
        });
    }

    void bind(ImageView view, Entry app) {
        Bitmap hit = cache.get(app.component);
        if (hit != null) { view.setImageBitmap(hit); return; }
        view.setImageResource(R.drawable.glass_icon);
        worker.execute(() -> {
            if (closed) return;
            Bitmap image = cache.get(app.component);
            if (image == null) {
                try {
                    Drawable icon = pm.getActivityIcon(app.component).mutate();
                    image = Bitmap.createBitmap(pixels, pixels, Bitmap.Config.ARGB_8888);
                    icon.setBounds(0, 0, pixels, pixels);
                    icon.draw(new Canvas(image));
                    cache.put(app.component, image);
                } catch (PackageManager.NameNotFoundException | RuntimeException removed) { return; }
            }
            Bitmap result = image;
            main.post(() -> { if (!closed) view.setImageBitmap(result); });
        });
    }

    void close() {
        closed = true;
        worker.shutdownNow();
        main.removeCallbacksAndMessages(null);
    }
}

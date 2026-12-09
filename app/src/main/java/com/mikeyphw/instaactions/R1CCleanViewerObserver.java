package com.mikeyphw.instaactions;

import android.app.Activity;
import android.content.pm.PackageInfo;
import android.graphics.Rect;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.view.View;
import android.view.ViewParent;
import java.io.File;
import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.concurrent.atomic.AtomicBoolean;

/** Exact IG459 passive hooks. No model field access, persistent IDs or actions. */
final class R1CCleanViewerObserver {
    private static final String TAG = "INA_R1C_CLEAN";
    private static final String PAGER = "androidx.viewpager2.widget.ViewPager2";
    private static final AtomicBoolean STARTED = new AtomicBoolean();
    private static final R1CCleanViewerPolicy POLICY = new R1CCleanViewerPolicy();
    // Accessed only on the main looper. No strong activity reference is retained.
    private static WeakReference<Activity> active = new WeakReference<>(null);

    interface Installer {
        void reels(Method method, Field pager, Field current) throws Throwable;
        void stories(Method method) throws Throwable;
    }

    private R1CCleanViewerObserver() { }

    static void resumed(Activity activity, String path, ClassLoader loader, Installer installer) {
        if (Looper.myLooper() != Looper.getMainLooper() || activity == null
                || !ModuleConstants.TARGET_PACKAGE.equals(activity.getPackageName())) return;
        if (active.get() != activity) {
            active = new WeakReference<>(activity);
            POLICY.resumed();
        }
        if (!STARTED.compareAndSet(false, true)) return;
        try {
            PackageInfo info = activity.getPackageManager().getPackageInfo(
                    ModuleConstants.TARGET_PACKAGE, 0);
            File file = path == null ? null : new File(path);
            if (file == null || loader == null || installer == null
                    || !R1CCleanBuild.metadataMatches(info.versionName,
                            info.getLongVersionCode(), file.length())) {
                state("REFUSED", "metadata");
                return;
            }
            Thread worker = new Thread(() -> prepare(file, loader, installer), "ina-clean-attest");
            worker.setDaemon(true);
            worker.setPriority(Thread.MIN_PRIORITY);
            worker.start();
        } catch (Throwable failure) {
            state("REFUSED", "preparation");
        }
    }

    static void paused(Activity activity) {
        if (Looper.myLooper() == Looper.getMainLooper() && active.get() == activity) {
            active.clear();
            POLICY.paused();
        }
    }

    private static void prepare(File apk, ClassLoader loader, Installer installer) {
        try {
            if (!R1CCleanBuild.attest(apk)) { state("REFUSED", "apk_sha256"); return; }
        } catch (Throwable failure) { state("REFUSED", "apk_read"); return; }
        state("PASS", "exact_build");
        // Resolve and install independent sites once. One optional failure cannot
        // prevent the other. No attempt is made to guess alternate descriptors.
        try {
            Class<?> owner = Class.forName("X.09Tw", false, loader);
            Class<?> pagerClass = Class.forName(PAGER, false, loader);
            Method method = R1CCleanReflection.method(owner, "Dz0", int.class);
            Field pager = R1CCleanReflection.field(owner, "A0H");
            Field current = R1CCleanReflection.field(pagerClass, "A00");
            if (method.getReturnType() != View.class || Modifier.isStatic(method.getModifiers())
                    || pager.getType() != pagerClass || current.getType() != int.class
                    || Modifier.isStatic(pager.getModifiers()) || Modifier.isStatic(current.getModifiers())
                    || !View.class.isAssignableFrom(pagerClass)) throw new ReflectiveOperationException();
            pager.setAccessible(true);
            current.setAccessible(true);
            installer.reels(method, pager, current);
            state("PASS", "reels_hook");
        } catch (Throwable failure) { state("REFUSED", "reels_hook"); }
        try {
            Class<?> owner = Class.forName("instagram.features.stories.fragment.ReelViewerFragment", false, loader);
            Class<?> item = Class.forName("com.instagram.model.reels.ReelItem", false, loader);
            Class<?> context = Class.forName("X.0aA7", false, loader);
            Method method = R1CCleanReflection.method(owner, "FOC", item, context);
            if (method.getReturnType() != void.class || Modifier.isStatic(method.getModifiers()))
                throw new ReflectiveOperationException();
            installer.stories(method);
            state("PASS", "stories_hook");
        } catch (Throwable failure) { state("REFUSED", "stories_hook"); }
    }

    private static Activity foreground() {
        if (Looper.myLooper() != Looper.getMainLooper()) return null;
        Activity activity = active.get();
        return activity != null && !activity.isFinishing() && !activity.isDestroyed()
                && activity.hasWindowFocus() ? activity : null;
    }

    static final class PageSample {
        final long token;
        final View pager;
        final int position;
        PageSample(long token, View pager, int position) {
            this.token = token; this.pager = pager; this.position = position;
        }
    }

    static PageSample beforePage(Object owner, Field pager, Field current) {
        try {
            if (foreground() == null || owner == null) return null;
            Object value = pager.get(owner);
            if (!(value instanceof View)) return null;
            return new PageSample(POLICY.token(), (View) value, current.getInt(value));
        } catch (Throwable failure) { return null; }
    }

    static void afterPage(PageSample sample, Object owner, Object argument, Object result,
            Field pager, Field current) {
        try {
            Activity activity = foreground();
            if (sample == null || activity == null || !(argument instanceof Integer)
                    || !(result instanceof View)) return;
            View view = (View) result;
            Object after = pager.get(owner);
            if (after != sample.pager) return;
            int position = current.getInt(after);
            Rect bounds = new Rect();
            boolean visible = sample.pager.isShown() && view.isShown() && view.isAttachedToWindow()
                    && view.getGlobalVisibleRect(bounds) && !bounds.isEmpty();
            boolean owned = activity.getWindow() != null
                    && view.getRootView() == activity.getWindow().getDecorView().getRootView()
                    && descendant(view, sample.pager);
            if (R1CCleanViewerPolicy.reelCandidate((Integer) argument, sample.position, position,
                    true, visible, owned) && POLICY.admit(sample.token, 0, SystemClock.elapsedRealtime()))
                event("reels_visible_page_candidate");
        } catch (Throwable failure) { /* Passive observation must not escape into Instagram. */ }
    }

    private static boolean descendant(View view, View ancestor) {
        ViewParent parent = view.getParent();
        for (int depth = 0; parent != null && depth < 64; depth++) {
            if (parent == ancestor) return true;
            parent = parent.getParent();
        }
        return false;
    }

    static long beforeStory() {
        try { return foreground() == null ? -1 : POLICY.token(); }
        catch (Throwable failure) { return -1; }
    }

    static void afterStory(long token, Object item, Object context) {
        try {
            if (foreground() != null && item != null && context != null
                    && POLICY.admit(token, 1, SystemClock.elapsedRealtime()))
                event("story_active_binding_candidate");
        } catch (Throwable failure) { /* No effect on the original callback. */ }
    }

    private static void state(String status, String site) {
        Log.i(TAG, "INA_R1C_CLEAN_GATE status=" + status + " site=" + site + " actions=off");
    }
    private static void event(String kind) {
        Log.i(TAG, "INA_R1C_CLEAN_VIEWER kind=" + kind + " media_id=unavailable actions=off");
    }
}

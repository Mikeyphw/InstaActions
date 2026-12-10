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

/** Exact IG459 passive viewer and bounded model-association observations. */
final class R1CCleanViewerObserver {
    private static final String TAG = "INA_R1C_CLEAN";
    private static final String PAGER = "androidx.viewpager2.widget.ViewPager2";
    private static final AtomicBoolean STARTED = new AtomicBoolean();
    private static final R1CCleanViewerPolicy POLICY = new R1CCleanViewerPolicy();
    private static final R1CMediaContext MEDIA = new R1CMediaContext();
    private static volatile R1CMediaBindings.Reels reelBindings;
    private static volatile R1CMediaBindings.Stories storyBindings;
    private static final ThreadLocal<StorySample> STORY_BIND = new ThreadLocal<>();
    // Accessed only on the main looper. No strong activity reference is retained.
    private static WeakReference<Activity> active = new WeakReference<>(null);

    interface Installer {
        void reels(Method method, Field pager, Field current) throws Throwable;
        void stories(Method method) throws Throwable;
        void storyActive(Method method) throws Throwable;
    }

    private R1CCleanViewerObserver() { }

    static void resumed(Activity activity, String path, ClassLoader loader, Installer installer) {
        if (Looper.myLooper() != Looper.getMainLooper() || activity == null
                || !ModuleConstants.TARGET_PACKAGE.equals(activity.getPackageName())) return;
        if (active.get() != activity) {
            active = new WeakReference<>(activity);
            POLICY.resumed();
            MEDIA.resumed();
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
            MEDIA.paused();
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
            try {
                reelBindings = new R1CMediaBindings.Reels(loader);
                state("PASS", "reels_media_binding");
            } catch (Throwable failure) { state("REFUSED", "reels_media_binding"); }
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
            try {
                R1CMediaBindings.Stories bindings = new R1CMediaBindings.Stories(loader, owner, item);
                Method activeItem = R1CCleanReflection.method(owner, "BbJ");
                if (activeItem.getReturnType() != item || Modifier.isStatic(activeItem.getModifiers()))
                    throw new ReflectiveOperationException();
                installer.storyActive(activeItem);
                storyBindings = bindings;
                state("PASS", "stories_media_binding");
            } catch (Throwable failure) { state("REFUSED", "stories_media_binding"); }
        } catch (Throwable failure) { state("REFUSED", "stories_hook"); }
    }

    private static Activity foreground() {
        if (Looper.myLooper() != Looper.getMainLooper()) return null;
        Activity activity = active.get();
        if (activity != null && !activity.isFinishing() && !activity.isDestroyed()
                && activity.hasWindowFocus()) return activity;
        MEDIA.navigation(R1CMediaContext.Surface.UNKNOWN);
        return null;
    }

    static final class PageSample {
        final long token;
        final View pager;
        final int position;
        final long mediaGeneration;
        PageSample(long token, View pager, int position, long mediaGeneration) {
            this.token = token; this.pager = pager; this.position = position;
            this.mediaGeneration = mediaGeneration;
        }
    }

    static PageSample beforePage(Object owner, Field pager, Field current) {
        try {
            if (foreground() == null || owner == null) return null;
            Object value = pager.get(owner);
            if (!(value instanceof View)) return null;
            return new PageSample(POLICY.token(), (View) value, current.getInt(value), MEDIA.token());
        } catch (Throwable failure) { return null; }
    }

    static void afterPage(PageSample sample, Object owner, Object argument, Object result,
            Field pager, Field current) {
        try {
            Activity activity = foreground();
            if (sample == null || activity == null || !(argument instanceof Integer)) return;
            if ((Integer) argument != sample.position) return; // prefetch is not navigation
            if (!(result instanceof View)) { invalidateReel(sample); return; }
            View view = (View) result;
            Object after = pager.get(owner);
            if (after != sample.pager) { invalidateReel(sample); return; }
            int position = current.getInt(after);
            Rect bounds = new Rect();
            boolean visible = sample.pager.isShown() && view.isShown() && view.isAttachedToWindow()
                    && view.getGlobalVisibleRect(bounds) && !bounds.isEmpty();
            boolean owned = activity.getWindow() != null
                    && view.getRootView() == activity.getWindow().getDecorView().getRootView()
                    && descendant(view, sample.pager);
            if (!R1CCleanViewerPolicy.reelCandidate((Integer) argument, sample.position, position,
                    true, visible, owned)) { invalidateReel(sample); return; }
            if (POLICY.admit(sample.token, 0, SystemClock.elapsedRealtime()))
                event("reels_visible_page_candidate");
            R1CMediaBindings.Reels bindings = reelBindings;
            if (bindings != null) {
                Object[] bound = bindings.bound(view, position);
                if (bound == null) {
                    invalidateReel(sample);
                } else association(sample.mediaGeneration, R1CMediaContext.Surface.REELS,
                        view, bound[0], bound[1]);
            }
        } catch (Throwable failure) { invalidateReel(sample); }
    }

    static void invalidateReel(PageSample sample) {
        if (sample != null && Looper.myLooper() == Looper.getMainLooper()
                && MEDIA.token() == sample.mediaGeneration && MEDIA.observed() == R1CMediaContext.Surface.REELS)
            MEDIA.invalidate();
    }

    private static boolean descendant(View view, View ancestor) {
        ViewParent parent = view.getParent();
        for (int depth = 0; parent != null && depth < 64; depth++) {
            if (parent == ancestor) return true;
            parent = parent.getParent();
        }
        return false;
    }

    static boolean visibleDescendant(View view, View ancestor) {
        Rect bounds = new Rect();
        return view.isAttachedToWindow() && view.isShown() && view.getGlobalVisibleRect(bounds)
                && !bounds.isEmpty() && (view == ancestor || descendant(view, ancestor));
    }

    static void navigation(View decor, R1BNavigationPolicy.Screen screen) {
        try {
            Activity activity = foreground();
            if (activity == null || activity.getWindow() == null
                    || activity.getWindow().getDecorView() != decor) return;
            R1CMediaContext.Surface surface = screen == R1BNavigationPolicy.Screen.REELS
                    ? R1CMediaContext.Surface.REELS : screen == R1BNavigationPolicy.Screen.STORY
                    ? R1CMediaContext.Surface.STORY : R1CMediaContext.Surface.UNKNOWN;
            MEDIA.navigation(surface);
            Object anchor = MEDIA.anchor();
            if (MEDIA.observed() != R1CMediaContext.Surface.UNKNOWN
                    && (!(anchor instanceof View) || !visibleDescendant((View) anchor, decor)))
                MEDIA.invalidate();
        } catch (Throwable failure) {
            if (Looper.myLooper() == Looper.getMainLooper()) MEDIA.invalidate();
        }
    }

    static final class StorySample {
        final long token, generation;
        final Object owner, item;
        final R1CMediaContext.ActiveItem activeItem;
        StorySample(long token, long generation, Object owner, Object item) {
            this.token = token; this.generation = generation; this.owner = owner; this.item = item;
            activeItem = new R1CMediaContext.ActiveItem(item);
        }
    }

    static StorySample beforeStory(Object owner, Object item) {
        try {
            if (foreground() == null) return null;
            StorySample existing = STORY_BIND.get();
            if (existing != null) { existing.activeItem.conflict(); return null; }
            StorySample sample = new StorySample(POLICY.token(), MEDIA.token(), owner, item);
            STORY_BIND.set(sample);
            return sample;
        } catch (Throwable failure) { return null; }
    }

    static void storyActive(Object owner, Object item) {
        try {
            if (Looper.myLooper() != Looper.getMainLooper()) return;
            StorySample sample = STORY_BIND.get();
            if (sample != null) {
                if (sample.owner != owner) sample.activeItem.conflict();
                else sample.activeItem.observe(item);
            }
        } catch (Throwable failure) { /* No effect on native getter. */ }
    }

    static void afterStory(StorySample sample, Object context, boolean completed) {
        if (sample == null) return;
        try {
            if (!completed || foreground() == null || sample.item == null || context == null) {
                invalidateStory(sample); return;
            }
            if (POLICY.admit(sample.token, 1, SystemClock.elapsedRealtime()))
                event("story_active_binding_candidate");
            R1CMediaBindings.Stories bindings = storyBindings;
            Activity activity = foreground();
            if (bindings == null || activity == null || activity.getWindow() == null) return;
            View root = bindings.root(sample.owner);
            Object media = bindings.media(sample.item);
            if (sample.activeItem.matches() && root != null && media != null
                    && visibleDescendant(root, activity.getWindow().getDecorView())) {
                association(sample.generation, R1CMediaContext.Surface.STORY, root, sample.item, media);
            } else invalidateStory(sample);
        } catch (Throwable failure) { invalidateStory(sample); }
        finally { STORY_BIND.remove(); }
    }

    private static void invalidateStory(StorySample sample) {
        if (MEDIA.token() == sample.generation && MEDIA.observed() == R1CMediaContext.Surface.STORY)
            MEDIA.invalidate();
    }

    private static void association(long generation, R1CMediaContext.Surface surface,
            View anchor, Object model, Object media) {
        long sequence = MEDIA.associate(generation, surface, anchor, model, media);
        if (sequence > 0) Log.i(TAG, "INA_R1C_MEDIA surface=" + surface
                + " association_seq=" + sequence + " root_model=bound actions=off");
    }

    private static void state(String status, String site) {
        Log.i(TAG, "INA_R1C_CLEAN_GATE status=" + status + " site=" + site + " actions=off");
    }
    private static void event(String kind) {
        Log.i(TAG, "INA_R1C_CLEAN_VIEWER kind=" + kind + " media_id=unavailable actions=off");
    }
}

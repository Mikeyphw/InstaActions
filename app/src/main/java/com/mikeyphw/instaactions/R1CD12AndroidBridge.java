package com.mikeyphw.instaactions;

import android.app.Activity;
import android.app.Application;
import android.os.Bundle;

/** Android framework ActivityLifecycleCallbacks, independent of Instagram
 * Repost and deliberately blind to account/session details.
 * Register once in the verified Instagram main process. No Activity retained.
 */
final class R1CD12AndroidBridge implements Application.ActivityLifecycleCallbacks {
    private static final R1CD12AndroidBridge INSTANCE=new R1CD12AndroidBridge();
    private static boolean registered;
    private R1CD12AndroidBridge() { }
    static synchronized void install(Activity activity) {
        if(registered || activity==null ||
           !ModuleConstants.TARGET_PACKAGE.equals(activity.getPackageName()))return;
        try {
            activity.getApplication().registerActivityLifecycleCallbacks(INSTANCE);
            registered=true;
            R1CD12AccountLifecycle.setLifecycleStatus(true);
            R1CD16FabEvents.emit(activity,"BRIDGE_READY","LIFECYCLE_CALLBACK_REGISTERED");
        } catch(Throwable ignored) {
            R1CD12AccountLifecycle.setLifecycleStatus(false);
        }
    }
    private boolean target(Activity activity) {
        return activity!=null && ModuleConstants.TARGET_PACKAGE.equals(activity.getPackageName());
    }
    @Override public void onActivityResumed(Activity activity) {
        if (!target(activity)) return;
        R1CD12AccountLifecycle.lifecycleResumed();
        R1CD16FabEvents.emit(activity,"FRAMEWORK_RESUME",activity.getClass().getName());
        // Independent framework path: future resumes retry a missing FAB even
        // when an optional InstaActions DexKit observer fails before UI setup.
        try { R1CRCA01Fab.onResumed(activity); }
        catch (Throwable failure) {
            android.util.Log.w("INA_FAB", "INA_FAB_FRAMEWORK_RETRY_FAILED type="
                    + failure.getClass().getSimpleName());
        }
    }
    @Override public void onActivityPaused(Activity activity) {
        if(target(activity)){R1CD12AccountLifecycle.lifecyclePaused();try { R1CRCA01Fab.onLeaving(activity); } catch(Throwable ignored) { }}
    }
    @Override public void onActivityDestroyed(Activity activity) {
        if(target(activity)){R1CD12AccountLifecycle.lifecycleDestroyed();try { R1CRCA01Fab.onLeaving(activity); } catch(Throwable ignored) { }}
    }
    @Override public void onActivityCreated(Activity activity,Bundle state) { }
    @Override public void onActivityStarted(Activity activity) { }
    @Override public void onActivityStopped(Activity activity) { }
    @Override public void onActivitySaveInstanceState(Activity activity,Bundle state) { }
}

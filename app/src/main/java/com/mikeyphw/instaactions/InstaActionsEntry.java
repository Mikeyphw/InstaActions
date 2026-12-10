package com.mikeyphw.instaactions;

import android.app.Activity;
import android.content.pm.ApplicationInfo;
import android.util.Log;
import java.lang.reflect.Method;
import java.util.concurrent.atomic.AtomicBoolean;
import io.github.libxposed.api.XposedModule;

/**
 * Vector API 102 R1B. Diagnostic callbacks are deliberately before any scope
 * guard. Hooks remain limited to Android lifecycle pass-through, actions off.
 */
public final class InstaActionsEntry extends XposedModule {
    private static final String DIAGNOSTIC_TAG = "INA_DIAG";
    private static final AtomicBoolean FIRST_RESUME = new AtomicBoolean(false);
    private String processName = "";
    private String moduleNativeLibDir;

    public InstaActionsEntry() { super(); }

    /** Android logcat and Xposed framework logging are independent evidence channels. */
    private void diagnostic(String event) {
        Log.i(DIAGNOSTIC_TAG, event);
        try {
            // Vector's module journal retains the framework tag "VectorContext",
            // not arbitrary module tags. Passing null invokes the stable
            // VectorContext route while Android logcat keeps INA_DIAG.
            log(Log.INFO, null, event);
        } catch (Throwable loggingUnavailable) {
            // Never interrupt app initialization merely because framework logging failed.
        }
    }

    @Override public void onModuleLoaded(ModuleLoadedParam param) {
        processName = param.getProcessName();
        diagnostic("INA_DIAG_MODULE_LOADED process_present=" + (processName != null)
                + " main=" + ModuleConstants.isMainInstagramProcess(processName));
        try {
            ApplicationInfo module = getModuleApplicationInfo();
            moduleNativeLibDir = module == null ? null : module.nativeLibraryDir;
            diagnostic("INA_DIAG_MODULE_INFO native_library_dir_present="
                    + (moduleNativeLibDir != null && !moduleNativeLibDir.isEmpty()));
        } catch (Throwable failure) {
            moduleNativeLibDir = null;
            diagnostic("INA_DIAG_MODULE_INFO_FAILED type="
                    + failure.getClass().getSimpleName());
        }
    }

    @Override public void onPackageLoaded(PackageLoadedParam param) {
        // Pre-ready callback proves Vector reached the package lifecycle boundary.
        diagnostic("INA_DIAG_PACKAGE_LOADED instagram="
                + ModuleConstants.TARGET_PACKAGE.equals(param.getPackageName())
                + " main=" + ModuleConstants.isMainInstagramProcess(processName));
    }

    @Override public void onPackageReady(PackageReadyParam param) {
        final boolean instagram = ModuleConstants.TARGET_PACKAGE.equals(param.getPackageName());
        final boolean mainProcess = ModuleConstants.isMainInstagramProcess(processName);
        diagnostic("INA_DIAG_PACKAGE_READY instagram=" + instagram
                + " main=" + mainProcess + " process_present=" + (processName != null));
        if (!instagram || !mainProcess) {
            diagnostic("INA_DIAG_GUARD_SKIP reason="
                    + (!instagram ? "package_mismatch" : "process_mismatch"));
            return;
        }
        final ApplicationInfo target = param.getApplicationInfo();
        final String targetApk = target == null ? null : target.sourceDir;
        final ClassLoader instagramLoader = param.getClassLoader();
        final R1CCleanViewerObserver.Installer viewers = new R1CCleanViewerObserver.Installer() {
            @Override public void reels(Method method, java.lang.reflect.Field pager,
                    java.lang.reflect.Field current) throws Throwable {
                hook(method).intercept(chain -> {
                    R1CCleanViewerObserver.PageSample sample = R1CCleanViewerObserver.beforePage(
                            chain.getThisObject(), pager, current);
                    Object result;
                    try { result = chain.proceed(); }
                    catch (Throwable failure) {
                        R1CCleanViewerObserver.invalidateReel(sample);
                        throw failure;
                    }
                    R1CCleanViewerObserver.afterPage(sample, chain.getThisObject(),
                            chain.getArg(0), result, pager, current);
                    return result;
                });
            }
            @Override public void stories(Method method) throws Throwable {
                hook(method).intercept(chain -> {
                    R1CCleanViewerObserver.StorySample sample = R1CCleanViewerObserver.beforeStory(
                            chain.getThisObject(), chain.getArg(0));
                    Object storyContext = chain.getArg(1);
                    boolean completed = false;
                    try {
                        Object result = chain.proceed();
                        completed = true;
                        return result;
                    } finally {
                        R1CCleanViewerObserver.afterStory(sample, storyContext, completed);
                    }
                });
            }
            @Override public void storyActive(Method method) throws Throwable {
                hook(method).intercept(chain -> {
                    Object result;
                    try { result = chain.proceed(); }
                    catch (Throwable failure) {
                        R1CCleanViewerObserver.storyActive(chain.getThisObject(), null);
                        throw failure;
                    }
                    R1CCleanViewerObserver.storyActive(chain.getThisObject(), result);
                    return result;
                });
            }
        };
        diagnostic("INA_DIAG_TARGET_APK_PRESENT value="
                + (targetApk != null && !targetApk.isEmpty()));
        try {
            Method resumed = Activity.class.getDeclaredMethod("onResume");
            hook(resumed).intercept(chain -> {
                // Preserve original behavior, result and exceptions exactly.
                Object result = chain.proceed();
                try {
                    Object owner = chain.getThisObject();
                    if (owner instanceof Activity) {
                        if (FIRST_RESUME.compareAndSet(false, true)) {
                            diagnostic("INA_DIAG_FIRST_ACTIVITY_RESUMED actions=off");
                        }
                        try {
                            R1ProbeController.onActivityResumed((Activity) owner,
                                    targetApk, moduleNativeLibDir);
                        } finally {
                            R1BContextMonitor.resumed((Activity) owner);
                            R1CCleanViewerObserver.resumed((Activity) owner, targetApk,
                                    instagramLoader, viewers);
                        }
                    }
                } catch (Throwable diagnosticFailure) {
                    diagnostic("INA_DIAG_RESUME_CALLBACK_FAILED type="
                            + diagnosticFailure.getClass().getSimpleName());
                }
                return result;
            });
            for (String method : new String[] {"onPause", "onDestroy"}) {
                Method leaving = Activity.class.getDeclaredMethod(method);
                hook(leaving).intercept(chain -> {
                    Object result = chain.proceed();
                    try {
                        Object owner = chain.getThisObject();
                        if (owner instanceof Activity) {
                            R1CCleanViewerObserver.paused((Activity) owner);
                            R1BContextMonitor.paused((Activity) owner);
                        }
                    } catch (Throwable diagnosticFailure) {
                        diagnostic("INA_DIAG_DETACH_CALLBACK_FAILED type="
                                + diagnosticFailure.getClass().getSimpleName());
                    }
                    return result;
                });
            }
            diagnostic("INA_DIAG_HOOKS_INSTALLED lifecycle=resume_pause_destroy actions=off");
            Log.i("INA_R1B", "INA_R1B_LIFECYCLE_READY hooks=resume_pause_destroy"
                    + " action_hooks=0");
            Log.i("INA_R1", "INA_R1_LIFECYCLE_HOOK_INSTALLED target=instagram_main"
                    + " action_hooks=0");
        } catch (Throwable failure) {
            diagnostic("INA_DIAG_HOOKS_FAILED type=" + failure.getClass().getSimpleName());
            Log.w("INA_R1", "INA_R1_LIFECYCLE_HOOK_FAILED type="
                    + failure.getClass().getSimpleName());
        }
    }
}

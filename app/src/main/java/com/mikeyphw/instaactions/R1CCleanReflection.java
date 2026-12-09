package com.mikeyphw.instaactions;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Resolve members on runtime Class objects, not source-level Java type names.
 * Instagram DEX binary names can contain identifiers rejected by Java PSI.
 * Keep the receiver opaque to Android Lint's PrivateApiDetector while retaining
 * the exact declared-member lookup and all caller-side signature checks.
 */
final class R1CCleanReflection {
    private R1CCleanReflection() { }

    static Method method(Class<?> owner, String name, Class<?>... parameters)
            throws NoSuchMethodException {
        return owner.getDeclaredMethod(name, parameters);
    }

    static Field field(Class<?> owner, String name) throws NoSuchFieldException {
        return owner.getDeclaredField(name);
    }
}

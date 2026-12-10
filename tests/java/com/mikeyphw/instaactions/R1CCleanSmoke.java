package com.mikeyphw.instaactions;

import java.io.File;

/** Host-independent assertions for the exact-build gate and capture boundary. */
public final class R1CCleanSmoke {
    private static int count;
    private static void check(boolean value) {
        if (!value) throw new AssertionError("assertion " + (count + 1));
        count++;
    }
    private static class Parent {
        @SuppressWarnings("unused") private void inherited() { }
    }
    private static final class LookupFixture extends Parent {
        private int value;
        private int exact(int argument) { return value + argument; }
        private String exact(String argument) { return argument; }
    }
    private static void checkReflection() throws Exception {
        Class<?> owner = LookupFixture.class;
        java.lang.reflect.Method method = R1CCleanReflection.method(owner, "exact", int.class);
        check(method.equals(owner.getDeclaredMethod("exact", int.class)));
        check(method.getReturnType() == int.class);
        check(R1CCleanReflection.method(owner, "exact", String.class).getReturnType() == String.class);
        java.lang.reflect.Field field = R1CCleanReflection.field(owner, "value");
        check(field.equals(owner.getDeclaredField("value")));
        check(field.getType() == int.class);
        check(java.lang.reflect.Modifier.isPrivate(field.getModifiers()));
        try {
            R1CCleanReflection.method(owner, "exact", long.class);
            throw new AssertionError("wrong descriptor admitted");
        } catch (NoSuchMethodException expected) { check(true); }
        try {
            R1CCleanReflection.method(owner, "inherited");
            throw new AssertionError("inherited member admitted");
        } catch (NoSuchMethodException expected) { check(true); }
        try {
            R1CCleanReflection.field(owner, "missing");
            throw new AssertionError("missing field admitted");
        } catch (NoSuchFieldException expected) { check(true); }
    }
    public static void main(String[] args) throws Exception {
        checkReflection();
        check(R1CCleanBuild.metadataMatches("459.0.0.0.54", 386505943L, 258786583L));
        check(!R1CCleanBuild.metadataMatches("459.0.0.0.55", 386505943L, 258786583L));
        check(!R1CCleanBuild.metadataMatches(null, 386505943L, 258786583L));
        check(!R1CCleanBuild.metadataMatches("459.0.0.0.54", 386505942L, 258786583L));
        check(!R1CCleanBuild.metadataMatches("459.0.0.0.54", 386505943L, 258786582L));
        check(!R1CCleanBuild.attest(null));
        check(!R1CCleanBuild.attest(new File("nonexistent-base.apk")));
        if (args.length > 0) check(R1CCleanBuild.attest(new File(args[0])));
        if (args.length > 1) check(!R1CCleanBuild.attest(new File(args[1])));
        check(R1CCleanViewerPolicy.reelCandidate(2, 2, 2, true, true, true));
        check(!R1CCleanViewerPolicy.reelCandidate(-1, -1, -1, true, true, true));
        check(!R1CCleanViewerPolicy.reelCandidate(1, 2, 2, true, true, true));
        check(!R1CCleanViewerPolicy.reelCandidate(2, 2, 3, true, true, true));
        check(!R1CCleanViewerPolicy.reelCandidate(2, 2, 2, false, true, true));
        check(!R1CCleanViewerPolicy.reelCandidate(2, 2, 2, true, false, true));
        check(!R1CCleanViewerPolicy.reelCandidate(2, 2, 2, true, true, false));
        R1CCleanViewerPolicy policy = new R1CCleanViewerPolicy();
        check(policy.token() == -1);
        check(!policy.admit(-1, 0, 0));
        policy.resumed(); long first = policy.token();
        check(first >= 0);
        check(!policy.admit(first, -1, 0));
        check(!policy.admit(first, 2, 0));
        check(!policy.admit(first, 0, -1));
        check(policy.admit(first, 0, 100));
        check(!policy.admit(first, 0, 849));
        check(!policy.admit(first, 0, 99));
        check(policy.admit(first, 1, 100));
        check(!policy.admit(first, 0, 850));
        policy.paused();
        check(policy.token() == -1);
        check(!policy.admit(first, 1, 1000));
        policy.resumed(); long second = policy.token();
        check(second != first);
        check(!policy.admit(first, 0, 2000));
        check(!policy.admit(second, 0, 2000));
        check(!policy.admit(second, 1, 3000));
        R1CCleanViewerPolicy isolated = new R1CCleanViewerPolicy();
        isolated.resumed();
        check(isolated.admit(isolated.token(), 0, 1));
        check(!isolated.admit(isolated.token(), 0, 10000));
        check(isolated.admit(isolated.token(), 1, 10001));
        check(!policy.admit(second, 0, 999999));
        policy.paused(); policy.resumed();
        check(!policy.admit(policy.token(), 0, 1000000));
        System.out.println("INA_CLEAN_SMOKE_PASS assertions=" + count);
    }
}

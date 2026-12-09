package com.mikeyphw.instaactions;

import java.io.File;

/** Host-independent assertions for the exact-build gate and capture boundary. */
public final class R1CCleanSmoke {
    private static int count;
    private static void check(boolean value) {
        if (!value) throw new AssertionError("assertion " + (count + 1));
        count++;
    }
    public static void main(String[] args) throws Exception {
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
        check(policy.admit(first, 0, 850));
        policy.paused();
        check(policy.token() == -1);
        check(!policy.admit(first, 1, 1000));
        policy.resumed(); long second = policy.token();
        check(second != first);
        check(!policy.admit(first, 0, 2000));
        check(policy.admit(second, 0, 2000));
        for (int i = 4; i < R1CCleanViewerPolicy.MAX_EVENTS; i++)
            check(policy.admit(second, 1, 3000 + (i * 1000L)));
        check(!policy.admit(second, 0, 999999));
        policy.paused(); policy.resumed();
        check(!policy.admit(policy.token(), 0, 1000000));
        System.out.println("INA_CLEAN_SMOKE_PASS assertions=" + count);
    }
}

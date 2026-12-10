package com.mikeyphw.instaactions;

/** Bounded candidate telemetry only, not a media identity or action gate. */
final class R1CCleanViewerPolicy {
    static final int MAX_EVENTS_PER_SURFACE = 1;
    private long generation;
    private boolean foreground;
    private final int[] events = {0, 0};

    synchronized void resumed() { generation++; foreground = true; }
    synchronized void paused() { generation++; foreground = false; }
    synchronized long token() { return foreground ? generation : -1; }

    static boolean reelCandidate(int requested, int before, int after,
            boolean samePager, boolean visible, boolean owned) {
        return requested >= 0 && requested == before && before == after
                && samePager && visible && owned;
    }

    /** Initial candidate evidence, once per surface per process. */
    synchronized boolean admit(long token, int surface, long now) {
        if (!foreground || token < 0 || token != generation || surface < 0
                || surface >= events.length || now < 0
                || events[surface] >= MAX_EVENTS_PER_SURFACE) return false;
        events[surface]++;
        return true;
    }
}

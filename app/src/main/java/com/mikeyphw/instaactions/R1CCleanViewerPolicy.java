package com.mikeyphw.instaactions;

/** Bounded candidate telemetry only, not a media identity or action gate. */
final class R1CCleanViewerPolicy {
    static final int MAX_EVENTS = 64;
    static final long MIN_INTERVAL_MS = 750L;
    private long generation;
    private boolean foreground;
    private int events;
    private final long[] last = {-1, -1};

    synchronized void resumed() { generation++; foreground = true; }
    synchronized void paused() { generation++; foreground = false; }
    synchronized long token() { return foreground ? generation : -1; }

    static boolean reelCandidate(int requested, int before, int after,
            boolean samePager, boolean visible, boolean owned) {
        return requested >= 0 && requested == before && before == after
                && samePager && visible && owned;
    }

    synchronized boolean admit(long token, int surface, long now) {
        if (!foreground || token < 0 || token != generation || surface < 0
                || surface >= last.length || now < 0 || events >= MAX_EVENTS) return false;
        if (last[surface] >= 0 && (now < last[surface]
                || now - last[surface] < MIN_INTERVAL_MS)) return false;
        last[surface] = now;
        events++;
        return true;
    }
}

package com.mikeyphw.instaactions;

import java.lang.ref.WeakReference;

/** Diagnostic association state only. No action capability and no raw media IDs. */
final class R1CMediaContext {
    enum Surface { UNKNOWN, REELS, STORY }
    static final int MAX_PER_SURFACE = 64;
    private final int[] emitted = new int[Surface.values().length];
    private long generation;
    private long sequence;
    private boolean resumed;
    private Surface navigation = Surface.UNKNOWN;
    private Surface observed = Surface.UNKNOWN;
    private WeakReference<Object> anchor = new WeakReference<>(null);
    private WeakReference<Object> model = new WeakReference<>(null);
    private WeakReference<Object> media = new WeakReference<>(null);

    void resumed() { resumed = true; navigation = Surface.UNKNOWN; invalidate(); }
    void paused() { resumed = false; navigation = Surface.UNKNOWN; invalidate(); }
    void navigation(Surface next) {
        if (next == null) next = Surface.UNKNOWN;
        if (next != navigation) { navigation = next; invalidate(); }
    }
    void invalidate() {
        generation++;
        observed = Surface.UNKNOWN;
        anchor.clear(); model.clear(); media.clear();
    }
    long token() { return resumed ? generation : -1L; }
    Object anchor() { return anchor.get(); }
    Surface observed() { return observed; }

    /** 0 means no new diagnostic; a positive value is an observation sequence,
     * not a stable Instagram identifier. No equality/hashCode calls on models. */
    long associate(long expected, Surface surface, Object visibleAnchor,
            Object boundModel, Object nativeMedia) {
        if (!resumed || expected < 0 || expected != generation || surface == null
                || surface == Surface.UNKNOWN || surface != navigation) return 0;
        if (visibleAnchor == null || boundModel == null || nativeMedia == null) {
            invalidate(); return 0;
        }
        if (surface == observed && anchor.get() == visibleAnchor
                && media.get() == nativeMedia) {
            model = new WeakReference<>(boundModel);
            return 0;
        }
        observed = surface;
        anchor = new WeakReference<>(visibleAnchor);
        model = new WeakReference<>(boundModel);
        media = new WeakReference<>(nativeMedia);
        if (emitted[surface.ordinal()] >= MAX_PER_SURFACE) return 0;
        emitted[surface.ordinal()]++;
        return ++sequence;
    }

    /** Native Story getter must naturally return the exact callback item,
     * consistently throughout the original bind. Nested binds are ambiguous. */
    static final class ActiveItem {
        private final Object expected;
        private boolean seen;
        private boolean conflict;
        ActiveItem(Object expected) { this.expected = expected; }
        void observe(Object actual) {
            if (expected == null || actual != expected) conflict = true;
            else seen = true;
        }
        void conflict() { conflict = true; }
        boolean matches() { return seen && !conflict; }
    }

    static boolean validHolder(int flags, int position, int preLayout, int current) {
        // RecyclerView.A0a rejects 0x20c and unbound holders. Also reject an
        // updated holder and divergent pre-layout position during transitions.
        return current >= 0 && position == current && (preLayout == -1 || preLayout == current)
                && (flags & 1) != 0 && (flags & 0x20e) == 0;
    }
}

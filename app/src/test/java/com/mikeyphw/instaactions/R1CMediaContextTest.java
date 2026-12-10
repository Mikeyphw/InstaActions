package com.mikeyphw.instaactions;

import static org.junit.Assert.*;
import org.junit.Test;

public class R1CMediaContextTest {
    @Test public void deduplicatesAndInvalidatesAcrossNavigation() {
        R1CMediaContext c = new R1CMediaContext();
        Object view = new Object(), model = new Object(), media = new Object();
        c.resumed(); c.navigation(R1CMediaContext.Surface.REELS);
        long token = c.token();
        assertEquals(1, c.associate(token, R1CMediaContext.Surface.REELS, view, model, media));
        assertEquals(0, c.associate(token, R1CMediaContext.Surface.REELS, view, new Object(), media));
        c.navigation(R1CMediaContext.Surface.UNKNOWN);
        assertNull(c.anchor());
        assertEquals(0, c.associate(token, R1CMediaContext.Surface.REELS, view, model, media));
        c.navigation(R1CMediaContext.Surface.STORY);
        assertEquals(2, c.associate(c.token(), R1CMediaContext.Surface.STORY, view, model, media));
        c.paused(); assertNull(c.anchor()); assertEquals(-1, c.token());
    }
    @Test public void independentBoundedSurfaceBudgets() {
        R1CMediaContext c = new R1CMediaContext(); Object a = new Object(), m = new Object();
        c.resumed(); c.navigation(R1CMediaContext.Surface.REELS);
        for (int i=1;i<=R1CMediaContext.MAX_PER_SURFACE;i++)
            assertEquals(i,c.associate(c.token(),R1CMediaContext.Surface.REELS,a,m,new Object()));
        assertEquals(0,c.associate(c.token(),R1CMediaContext.Surface.REELS,a,m,new Object()));
        c.navigation(R1CMediaContext.Surface.STORY);
        assertEquals(65,c.associate(c.token(),R1CMediaContext.Surface.STORY,a,m,new Object()));
    }
    @Test public void requiresExactActiveStoryAndBoundHolder() {
        Object item = new Object(); R1CMediaContext.ActiveItem active = new R1CMediaContext.ActiveItem(item);
        assertFalse(active.matches()); active.observe(item); assertTrue(active.matches());
        active.observe(null); assertFalse(active.matches()); active.observe(item); assertFalse(active.matches());
        assertTrue(R1CMediaContext.validHolder(1,4,-1,4));
        for(int flags : new int[]{0,3,5,9,513}) assertFalse(R1CMediaContext.validHolder(flags,4,4,4));
        assertFalse(R1CMediaContext.validHolder(1,4,3,4));
    }
}

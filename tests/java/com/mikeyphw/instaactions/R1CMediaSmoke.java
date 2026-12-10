package com.mikeyphw.instaactions;

/** Host-independent behavioral assertions; no Instagram content or runtime required. */
public final class R1CMediaSmoke {
    private static int count;
    private static void check(boolean value) {
        if (!value) throw new AssertionError("assertion " + (count + 1));
        count++;
    }
    public static void main(String[] args) {
        R1CMediaContext context = new R1CMediaContext();
        R1CMediaContext.Surface reels = R1CMediaContext.Surface.REELS;
        R1CMediaContext.Surface story = R1CMediaContext.Surface.STORY;
        R1CMediaContext.Surface unknown = R1CMediaContext.Surface.UNKNOWN;
        Object anchor = new Object(), model = new Object(), media = new Object();
        check(context.token() == -1);
        check(context.associate(-1, reels, anchor, model, media) == 0);
        context.resumed();
        check(context.associate(context.token(), reels, anchor, model, media) == 0);
        context.navigation(reels);
        long first = context.token();
        check(context.associate(first, reels, anchor, model, media) == 1);
        check(context.associate(first, reels, anchor, model, media) == 0);
        check(context.associate(first, reels, anchor, new Object(), media) == 0);
        check(context.associate(first, story, anchor, model, media) == 0);
        check(context.anchor() == anchor && context.observed() == reels);
        Object second = new Object();
        check(context.associate(first, reels, anchor, model, second) == 2);
        check(context.associate(first, reels, anchor, model, second) == 0);
        context.navigation(reels);
        check(context.token() == first);
        check(context.associate(first, reels, anchor, null, media) == 0);
        check(context.anchor() == null && context.observed() == unknown);
        check(context.token() != first);
        check(context.associate(first, reels, anchor, model, media) == 0);
        check(context.associate(context.token(), reels, anchor, model, media) == 3);
        context.navigation(story);
        check(context.anchor() == null && context.observed() == unknown);
        check(context.associate(first, story, anchor, model, media) == 0);
        check(context.associate(context.token(), story, anchor, model, media) == 4);
        long previous = context.token();
        context.paused();
        check(context.token() == -1 && context.anchor() == null);
        context.resumed(); context.navigation(story);
        check(context.associate(previous, story, anchor, model, media) == 0);
        check(context.associate(context.token(), story, anchor, model, media) == 5);
        context.navigation(null);
        check(context.anchor() == null && context.observed() == unknown);

        R1CMediaContext budgets = new R1CMediaContext();
        budgets.resumed(); budgets.navigation(reels);
        for (int i = 1; i <= R1CMediaContext.MAX_PER_SURFACE; i++)
            check(budgets.associate(budgets.token(), reels, anchor, model, new Object()) == i);
        check(budgets.associate(budgets.token(), reels, anchor, model, new Object()) == 0);
        budgets.navigation(story);
        for (int i = 1; i <= R1CMediaContext.MAX_PER_SURFACE; i++)
            check(budgets.associate(budgets.token(), story, anchor, model, new Object()) == 64 + i);
        check(budgets.associate(budgets.token(), story, anchor, model, new Object()) == 0);
        budgets.paused(); budgets.resumed(); budgets.navigation(story);
        check(budgets.associate(budgets.token(), story, anchor, model, media) == 0);

        check(R1CMediaContext.validHolder(1, 3, -1, 3));
        check(R1CMediaContext.validHolder(1, 3, 3, 3));
        check(!R1CMediaContext.validHolder(0, 3, 3, 3));
        check(!R1CMediaContext.validHolder(3, 3, 3, 3));
        check(!R1CMediaContext.validHolder(5, 3, 3, 3));
        check(!R1CMediaContext.validHolder(9, 3, 3, 3));
        check(!R1CMediaContext.validHolder(0x201, 3, 3, 3));
        check(!R1CMediaContext.validHolder(1, 2, 3, 3));
        check(!R1CMediaContext.validHolder(1, 3, 2, 3));
        check(!R1CMediaContext.validHolder(1, -1, -1, -1));

        R1CMediaContext.ActiveItem observed = new R1CMediaContext.ActiveItem(model);
        check(!observed.matches()); observed.observe(model); check(observed.matches());
        observed.observe(model); check(observed.matches()); observed.observe(new Object());
        check(!observed.matches()); observed.observe(model); check(!observed.matches());
        observed = new R1CMediaContext.ActiveItem(model);
        observed.observe(null); observed.observe(model); check(!observed.matches());
        observed = new R1CMediaContext.ActiveItem(model);
        observed.observe(model); observed.conflict(); check(!observed.matches());
        observed = new R1CMediaContext.ActiveItem(null);
        observed.observe(null); check(!observed.matches());
        System.out.println("INA_MID_SMOKE_PASS assertions=" + count);
    }
}

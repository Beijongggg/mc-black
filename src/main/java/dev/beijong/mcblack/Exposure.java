package dev.beijong.mcblack;

/** One survivor, one grace period per immersion. A new sweep can pause but never refill it. */
final class Exposure {
    enum Effect { NONE, BREATH, HURT, DIE }
    private static final int CLOSING_TICKS = 40;
    private int ticks;
    private int grace;
    private boolean litBefore;

    int ticks() { return ticks; }

    String warning(String name, boolean lit) {
        if (ticks < 60) return "";
        return (lit ? " §e灯下急撤 " : grace > 0 ? " §6回雾急撤 " : " §c急撤 ") + name;
    }

    Effect step(boolean immersed, boolean lit) {
        if (!immersed) {
            ticks = grace = 0;
            litBefore = false;
            return Effect.NONE;
        }
        if (lit && !litBefore) {
            litBefore = true;
            grace = CLOSING_TICKS;
        }
        if (lit && grace == CLOSING_TICKS) return Effect.NONE;
        if (grace > 0) {
            grace--;
            return Effect.NONE;
        }
        if (lit) return Effect.NONE;
        ticks++;
        if (ticks >= 160) return Effect.DIE;
        if (ticks >= 60 && ticks % 20 == 0) return Effect.HURT;
        if (ticks % (ticks < 60 ? 20 : 10) == 1) return Effect.BREATH;
        return Effect.NONE;
    }
}

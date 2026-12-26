package dev.beijong.mcblack;

/** Elapsed server ticks since the first assembly, dimension entry or team recovery. */
enum Chase {
    OVERWORLD, NETHER, END;

    BlackTide after(long tick) {
        double seconds = tick / 20.0;
        return switch (this) {
            case OVERWORLD -> new BlackTide(tick, -35 + 3 * seconds, 96 + .36 * seconds);
            case NETHER -> new BlackTide(tick, -55 + 2.5 * seconds, 34 + .33 * seconds);
            case END -> new BlackTide(tick, 512, 25);
        };
    }
}

package com.feuerschvenger.perlinsedge.tools;

import java.util.List;

/**
 * The timeline of the animated hero: a list of {@link HeroStep steps} that follow one another. The script holds
 * no clock but the seconds it is told about, so the same ticks always play the same
 * story. A step that ends hands the very tick it ended on to the next one.
 */
final class HeroScript {

    /** The steps, in the order they play. */
    private final List<HeroStep> steps;

    /** The position of the step that plays now, the number of steps when the script is over. */
    private int current;

    /** Whether the step that plays now has been begun. */
    private boolean begun;

    /** The ticks the step that plays now has been playing, counted whole so no error piles up. */
    private int elapsedTicks;

    /** The ticks the whole script has been played, counted whole. */
    private int totalTicks;

    /** The seconds of game time of a tick, as the last tick was given. */
    private double tickSeconds;

    /**
     * Creates a script.
     *
     * @param steps the steps, in the order they play
     */
    HeroScript(List<HeroStep> steps) {
        this.steps = List.copyOf(steps);
    }

    /** @return true once the last step is over */
    boolean isOver() {
        return current >= steps.size();
    }

    /** @return the position of the step that plays now, counted from 0, which is the number of steps once it is over */
    int position() {
        return current;
    }

    /** @return the seconds of game time the script has played, which is its whole ticks times the length of a tick */
    double playedSeconds() {
        return totalTicks * tickSeconds;
    }

    /**
     * Plays one tick: the step that is on advances, and when it ends the next one begins in the same tick. The ticks
     * are counted as whole numbers and the seconds a step is told are the count times the length of a tick, so a
     * pause cannot end a tick early or late through the error of adding a fraction of a second over and over. Every
     * tick of a script must have the same length.
     *
     * @param game    the game the steps play in
     * @param seconds the seconds of game time of the tick
     */
    void tick(HeroGame game, double seconds) {
        tickSeconds = seconds;
        while (!isOver()) {
            final var step = steps.get(current);
            if (!begun) {
                step.begin(game);
                begun = true;
                elapsedTicks = 0;
            }
            if (!step.advance(game, elapsedTicks * seconds)) {
                elapsedTicks++;
                totalTicks++;
                return;
            }
            current++;
            begun = false;
        }
    }
}

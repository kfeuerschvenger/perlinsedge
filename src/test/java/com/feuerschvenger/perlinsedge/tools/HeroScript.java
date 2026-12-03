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

    /** The seconds the step that plays now has been playing. */
    private double elapsed;

    /** The seconds the whole script has been played. */
    private double total;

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

    /** @return the seconds of game time the script has played */
    double playedSeconds() {
        return total;
    }

    /**
     * Plays one tick: the step that is on advances, and when it ends the next one begins in the same tick.
     *
     * @param game    the game the steps play in
     * @param seconds the seconds of game time of the tick
     */
    void tick(HeroGame game, double seconds) {
        while (!isOver()) {
            final var step = steps.get(current);
            if (!begun) {
                step.begin(game);
                begun = true;
                elapsed = 0;
            }
            if (!step.advance(game, elapsed)) {
                elapsed += seconds;
                total += seconds;
                return;
            }
            current++;
            begun = false;
        }
    }
}

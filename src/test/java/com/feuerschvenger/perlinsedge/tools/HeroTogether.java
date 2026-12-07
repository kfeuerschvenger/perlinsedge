package com.feuerschvenger.perlinsedge.tools;

import java.util.ArrayList;
import java.util.List;

/**
 * Steps that play at the same time: all of them begin together and each is advanced on every tick until it is over,
 * and the whole is over when the last of them is.
 */
final class HeroTogether implements HeroStep {

    /** The steps that play together. */
    private final List<HeroStep> steps;

    /** The steps that are not over yet. */
    private final List<HeroStep> running = new ArrayList<>();

    /**
     * Creates the step.
     *
     * @param steps the steps that play together
     */
    HeroTogether(List<HeroStep> steps) {
        this.steps = List.copyOf(steps);
    }

    /** {@inheritDoc} */
    @Override
    public void begin(HeroGame game) {
        running.clear();
        running.addAll(steps);
        steps.forEach(step -> step.begin(game));
    }

    /** {@inheritDoc} */
    @Override
    public boolean advance(HeroGame game, double seconds) {
        running.removeIf(step -> step.advance(game, seconds));
        return running.isEmpty();
    }
}

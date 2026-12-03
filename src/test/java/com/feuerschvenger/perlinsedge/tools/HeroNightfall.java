package com.feuerschvenger.perlinsedge.tools;

import com.feuerschvenger.perlinsedge.domain.world.time.DayCycleSettings;

/**
 * The sky moves on fast for a while: the hours of the clock that pass are spread over the seconds of the step, as the
 * fast time of the game does, while everything else keeps its pace. The sky goes back to its own pace when the step is
 * over.
 */
final class HeroNightfall implements HeroStep {

    /** How many hours of the clock pass. */
    private final double hours;

    /** How long the step lasts, in seconds of game time. */
    private final double duration;

    /**
     * Creates the step.
     *
     * @param hours    how many hours of the clock pass
     * @param duration how long the step lasts, in seconds of game time
     */
    HeroNightfall(double hours, double duration) {
        this.hours = hours;
        this.duration = duration;
    }

    /** {@inheritDoc} */
    @Override
    public void begin(HeroGame game) {
        final var secondsOfSky = hours * game.state().getDayCycle().settings().cycleSeconds()
                / DayCycleSettings.HOURS_PER_DAY;
        game.setSkyRate(secondsOfSky / duration);
    }

    /** {@inheritDoc} */
    @Override
    public boolean advance(HeroGame game, double seconds) {
        if (!HeroTime.hasElapsed(seconds, duration)) {
            return false;
        }
        game.setSkyRate(1.0);
        return true;
    }
}

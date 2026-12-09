package com.feuerschvenger.perlinsedge.tools;

/** A beat in which nothing is asked of the player: the game goes on and the world moves for a while. */
final class HeroPause implements HeroStep {

    /** How long the pause lasts, in seconds of game time. */
    private final double duration;

    /**
     * Creates a pause.
     *
     * @param duration how long it lasts, in seconds of game time
     */
    HeroPause(double duration) {
        this.duration = duration;
    }

    /** {@inheritDoc} */
    @Override
    public boolean advance(HeroGame game, double seconds) {
        return HeroTime.hasElapsed(seconds, duration);
    }
}

package com.feuerschvenger.perlinsedge.tools;

/** The player waits until the nearest creature has come within a distance, or until none is left. */
final class HeroAwait implements HeroStep {

    /** How close the creature must be, in tiles. */
    private final double distance;

    /**
     * Creates the step.
     *
     * @param distance how close the creature must be, in tiles
     */
    HeroAwait(double distance) {
        this.distance = distance;
    }

    /** {@inheritDoc} */
    @Override
    public boolean advance(HeroGame game, double seconds) {
        return game.nearestCreature().map(creature -> game.distanceToPlayer(creature) <= distance).orElse(true);
    }
}

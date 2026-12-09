package com.feuerschvenger.perlinsedge.tools;

import com.feuerschvenger.perlinsedge.domain.entities.creatures.Species;
import com.feuerschvenger.perlinsedge.domain.utils.Rgba;

/** A creature turns up on the nearest free tile of its habitat to a place, and goes about its business from there. */
final class HeroSpawn implements HeroStep {

    /** The kind of creature. */
    private final Species species;

    /** The column of the place, in tiles from the anchor of the stage. */
    private final int dx;

    /** The row of the place, in tiles from the anchor of the stage. */
    private final int dy;

    /** The colour of the creature, which the game picks at random. */
    private final Rgba colour;

    /**
     * Creates the step.
     *
     * @param species the kind of creature
     * @param dx      the column of the place, in tiles from the anchor of the stage
     * @param dy      the row of the place, in tiles from the anchor of the stage
     * @param colour  the colour of the creature, named so the same ticks give the same game
     */
    HeroSpawn(Species species, int dx, int dy, Rgba colour) {
        this.species = species;
        this.dx = dx;
        this.dy = dy;
        this.colour = colour;
    }

    /** {@inheritDoc} */
    @Override
    public void begin(HeroGame game) {
        game.stage().spawn(species, dx, dy, colour);
    }

    /** {@inheritDoc} */
    @Override
    public boolean advance(HeroGame game, double seconds) {
        return true;
    }
}

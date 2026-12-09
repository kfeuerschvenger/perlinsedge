package com.feuerschvenger.perlinsedge.tools;

import com.feuerschvenger.perlinsedge.domain.entities.items.ItemType;

/** Units of an item are fed to the station on a tile, one click for each, so a campfire burns and gives light. */
final class HeroFuel implements HeroStep {

    /** The column of the station, in tiles from the anchor of the stage. */
    private final int dx;

    /** The row of the station, in tiles from the anchor of the stage. */
    private final int dy;

    /** The kind of item to load. */
    private final ItemType item;

    /** How many units to load. */
    private final int units;

    /**
     * Creates the step.
     *
     * @param dx    the column of the station, in tiles from the anchor of the stage
     * @param dy    the row of the station, in tiles from the anchor of the stage
     * @param item  the kind of item to load
     * @param units how many units to load
     */
    HeroFuel(int dx, int dy, ItemType item, int units) {
        this.dx = dx;
        this.dy = dy;
        this.item = item;
        this.units = units;
    }

    /** {@inheritDoc} */
    @Override
    public void begin(HeroGame game) {
        game.stage().load(dx, dy, item, units);
    }

    /** {@inheritDoc} */
    @Override
    public boolean advance(HeroGame game, double seconds) {
        return true;
    }
}

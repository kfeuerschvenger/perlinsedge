package com.feuerschvenger.perlinsedge.tools;

/**
 * The player clicks a resource with the tool in hand and keeps clicking it until it is gone: the click walks the player
 * to the resource, and each click that lands is a hit of the tool, with the number it takes off floating up.
 */
final class HeroChop implements HeroStep {

    /** The column of the resource, in tiles from the anchor of the stage. */
    private final int dx;

    /** The row of the resource, in tiles from the anchor of the stage. */
    private final int dy;

    /**
     * Creates the step.
     *
     * @param dx the column of the resource, in tiles from the anchor of the stage
     * @param dy the row of the resource, in tiles from the anchor of the stage
     */
    HeroChop(int dx, int dy) {
        this.dx = dx;
        this.dy = dy;
    }

    /** {@inheritDoc} */
    @Override
    public boolean advance(HeroGame game, double seconds) {
        final var tile = game.stage().at(dx, dy);
        if (!game.state().getCurrentMap().getTile(tile.x(), tile.y()).hasResource()) {
            return true;
        }
        if (!game.isBusy()) {
            game.click(tile.x(), tile.y());
        }
        return false;
    }
}

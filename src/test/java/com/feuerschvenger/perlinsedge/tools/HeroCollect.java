package com.feuerschvenger.perlinsedge.tools;

import com.feuerschvenger.perlinsedge.domain.entities.items.Item;
import com.feuerschvenger.perlinsedge.domain.entities.items.ItemType;

/** The player walks onto the tile where something fell and picks it up, until the pack holds enough of it. */
final class HeroCollect implements HeroStep {

    /** The column of the tile, in tiles from the anchor of the stage. */
    private final int dx;

    /** The row of the tile, in tiles from the anchor of the stage. */
    private final int dy;

    /** The kind of item to pick up. */
    private final ItemType item;

    /** How many of the item the pack must hold for the step to be over. */
    private final int quantity;

    /**
     * Creates the step.
     *
     * @param dx       the column of the tile, in tiles from the anchor of the stage
     * @param dy       the row of the tile, in tiles from the anchor of the stage
     * @param item     the kind of item to pick up
     * @param quantity how many of the item the pack must hold for the step to be over
     */
    HeroCollect(int dx, int dy, ItemType item, int quantity) {
        this.dx = dx;
        this.dy = dy;
        this.item = item;
        this.quantity = quantity;
    }

    /** {@inheritDoc} */
    @Override
    public void begin(HeroGame game) {
        final var tile = game.stage().at(dx, dy);
        if (!game.walkTo(tile.x(), tile.y()) && !isDone(game)) {
            throw new IllegalStateException("The player cannot walk to " + tile);
        }
    }

    /** {@inheritDoc} */
    @Override
    public boolean advance(HeroGame game, double seconds) {
        return isDone(game);
    }

    /** Tells whether the pack holds enough of the item. */
    private boolean isDone(HeroGame game) {
        return game.player().getItemCount(new Item(item, 1)) >= quantity;
    }
}

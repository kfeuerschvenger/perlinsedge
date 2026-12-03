package com.feuerschvenger.perlinsedge.tools;

import com.feuerschvenger.perlinsedge.domain.entities.items.ItemType;

/** The player takes an item of the hotbar in hand, as a press of its number does. */
final class HeroHold implements HeroStep {

    /** The item to hold. */
    private final ItemType item;

    /**
     * Creates the step.
     *
     * @param item the kind of item to hold, which the hotbar must carry
     */
    HeroHold(ItemType item) {
        this.item = item;
    }

    /** {@inheritDoc} */
    @Override
    public void begin(HeroGame game) {
        game.stage().hold(item);
    }

    /** {@inheritDoc} */
    @Override
    public boolean advance(HeroGame game, double seconds) {
        return true;
    }
}

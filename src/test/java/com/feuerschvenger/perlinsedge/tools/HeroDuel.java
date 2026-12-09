package com.feuerschvenger.perlinsedge.tools;

/**
 * The player clicks the nearest creature with the weapon in hand and keeps clicking until it is gone: the click turns
 * the player toward it, chases it while it moves and strikes when it is within reach, and each strike is a blow with
 * the damage of the weapon.
 */
final class HeroDuel implements HeroStep {

    /** {@inheritDoc} */
    @Override
    public boolean advance(HeroGame game, double seconds) {
        final var target = game.nearestCreature();
        if (target.isEmpty()) {
            return true;
        }
        if (!game.isBusy()) {
            game.click(target.get().getCurrentTileX(), target.get().getCurrentTileY());
        }
        return false;
    }
}

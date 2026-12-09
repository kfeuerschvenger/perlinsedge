package com.feuerschvenger.perlinsedge.domain.combat;

import com.feuerschvenger.perlinsedge.domain.entities.items.ItemType;

import java.util.function.Consumer;

/**
 * The policy of ammunition a player can pick up again: a shot that missed always leaves its ammunition where it
 * stopped, and a shot that hit leaves it only {@link #HIT_RECOVERY_CHANCE} of the time, since it breaks on the target.
 *
 * @param ammo the item type the shot gives back
 */
public record RecoverableAmmo(ItemType ammo) implements AmmoRecovery {

    /** The chance that ammunition survives a hit, from 0 to 1. */
    public static final double HIT_RECOVERY_CHANCE = 0.30;

    /** {@inheritDoc} */
    @Override
    public void onHit(double roll, Consumer<ItemType> drop) {
        if (roll < HIT_RECOVERY_CHANCE) {
            drop.accept(ammo);
        }
    }

    /** {@inheritDoc} */
    @Override
    public void onMiss(Consumer<ItemType> drop) {
        drop.accept(ammo);
    }
}

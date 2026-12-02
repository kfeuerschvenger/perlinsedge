package com.feuerschvenger.perlinsedge.domain.combat;

import com.feuerschvenger.perlinsedge.domain.entities.items.ItemType;

import java.util.function.Consumer;

/**
 * What becomes of the ammunition of a shot once the shot is over. Each shot carries one policy, so the code that ends a
 * shot never asks which kind of shooter fired it: a policy that gives nothing back simply never offers an item.
 */
public interface AmmoRecovery {

    /**
     * Decides what the ammunition of a shot that hit its target gives back.
     *
     * @param roll a number from 0 up to but excluding 1 that the caller draws from a seed, so the outcome is
     *             repeatable
     * @param drop receives the item type to put back into the world, at most once
     */
    void onHit(double roll, Consumer<ItemType> drop);

    /**
     * Decides what the ammunition of a shot that hit nothing gives back.
     *
     * @param drop receives the item type to put back into the world, at most once
     */
    void onMiss(Consumer<ItemType> drop);
}

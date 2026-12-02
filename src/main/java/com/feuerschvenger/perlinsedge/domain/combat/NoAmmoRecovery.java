package com.feuerschvenger.perlinsedge.domain.combat;

import com.feuerschvenger.perlinsedge.domain.entities.items.ItemType;

import java.util.function.Consumer;

/** The policy of a shot whose ammunition is gone for good, as with the arrows monsters shoot. */
public enum NoAmmoRecovery implements AmmoRecovery {
    /** The one instance, since the policy holds no state. */
    INSTANCE;

    /** {@inheritDoc} */
    @Override
    public void onHit(double roll, Consumer<ItemType> drop) {
        // Nothing is given back
    }

    /** {@inheritDoc} */
    @Override
    public void onMiss(Consumer<ItemType> drop) {
        // Nothing is given back
    }
}

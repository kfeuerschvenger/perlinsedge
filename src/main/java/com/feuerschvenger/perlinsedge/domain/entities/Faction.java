package com.feuerschvenger.perlinsedge.domain.entities;

import com.feuerschvenger.perlinsedge.domain.combat.ShotTargeting;

/**
 * The side an entity fights for. Every entity answers it through {@link Entity#faction()}, so code that depends on
 * who dealt a blow, such as a boar deciding whether it was provoked, asks the source instead of testing its type.
 * Projectiles carry the faction of their shooter, which decides what they can hit.
 */
public enum Faction {
    /** The player and anything that acts for the player, whose shots hit creatures. */
    PLAYER {
        /** {@inheritDoc} */
        @Override
        public ShotTargeting targeting() {
            return ShotTargeting.CREATURES;
        }
    },
    /** The hostile creatures that hunt the player, whose shots hit only the player. */
    MONSTER {
        /** {@inheritDoc} */
        @Override
        public ShotTargeting targeting() {
            return ShotTargeting.PLAYER_ONLY;
        }
    },
    /** The animals that live in the world and only fight back when hurt, whose shots hit only the player. */
    WILDLIFE {
        /** {@inheritDoc} */
        @Override
        public ShotTargeting targeting() {
            return ShotTargeting.PLAYER_ONLY;
        }
    };

    /**
     * Tells what the shots of this side can hit.
     *
     * @return the targeting of a projectile fired by this side
     */
    public abstract ShotTargeting targeting();
}

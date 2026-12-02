package com.feuerschvenger.perlinsedge.domain.strategies;

import com.feuerschvenger.perlinsedge.domain.entities.Entity;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Creature;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.CreatureContext;

/**
 * Defines the contract for creature movement behavior.
 * Each species implements its own movement strategy.
 */
public interface CreatureMovementStrategy {
    /**
     * Updates the movement logic for a creature. A creature never starts a move to a tile another creature holds, and
     * reserves the tile it moves to before it starts.
     *
     * @param self      the creature whose movement is being updated
     * @param deltaTime time since last update in seconds
     * @param context   what the creature can see of the world: the map, the player and the occupancy
     */
    void updateMovement(Creature self, double deltaTime, CreatureContext context);

    /**
     * Reacts to the creature being hurt, before the damage is applied: a strategy that wakes up, chases or flees
     * does it here. It does nothing by default, for a strategy whose creature takes the damage without a reaction.
     *
     * @param self   the creature that was hurt
     * @param source who dealt the damage, or null when the source is not known
     */
    default void onHurt(Creature self, Entity source) {
        // No reaction by default
    }

    /**
     * Tells whether the creature is on the move at its fastest, running away or charging, which a drawing shows with
     * a pose of its own. It is false by default, for a strategy that has one pace.
     *
     * @return true while the creature hurries
     */
    default boolean isRushing() {
        return false;
    }

    /**
     * Tells whether the creature is in the air during a hop, which a drawing shows with a stretched body and a
     * smaller shadow. It is false by default, for a strategy that keeps its creature on the ground.
     *
     * @return true while the creature is in the air
     */
    default boolean isJumping() {
        return false;
    }

    /**
     * Gives how far the hop in the air has gone. It is zero by default, for a strategy that never leaves the ground.
     *
     * @return from 0.0 at take-off to 1.0 at landing, 0.0 on the ground
     */
    default double getJumpPhase() {
        return 0.0;
    }
}

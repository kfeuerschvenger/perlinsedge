package com.feuerschvenger.perlinsedge.domain.combat;

import com.feuerschvenger.perlinsedge.domain.entities.Player;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Creature;

/**
 * What the world does when a shot lands on something. A shot gives itself to the entity it hit, see
 * {@link com.feuerschvenger.perlinsedge.domain.entities.Entity#receive(Projectile, ShotImpacts)}, and the entity calls
 * the method that matches what it is, so no code has to ask the type of the target.
 */
public interface ShotImpacts {

    /**
     * Handles a shot that hit a creature.
     *
     * @param creature the creature that was hit
     * @param shot     the shot that hit it
     */
    void onCreatureHit(Creature creature, Projectile shot);

    /**
     * Handles a shot that hit the player.
     *
     * @param player the player that was hit
     * @param shot   the shot that hit the player
     */
    void onPlayerHit(Player player, Projectile shot);
}

package com.feuerschvenger.perlinsedge.domain.strategies;

import com.feuerschvenger.perlinsedge.domain.entities.creatures.Creature;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.CreatureContext;

/**
 * A melee strike on the player within a reach, once per cooldown. It is the attack the skeleton and the boar share; a
 * subclass narrows when the strike is allowed by overriding {@link #canAttack(Creature, CreatureContext)}.
 */
public class MeleeAttackStrategy implements CreatureAttackStrategy {
    private final double reachTiles;

    /**
     * Creates a melee attack.
     *
     * @param reachTiles distance in tiles from which the creature hits
     */
    public MeleeAttackStrategy(double reachTiles) {
        this.reachTiles = reachTiles;
    }

    /**
     * Strikes the player when the creature can attack, and starts its cooldown.
     *
     * @param self      the attacker
     * @param deltaTime time since last update in seconds
     * @param context   what the attacker can see of the world: the map, the player and the occupancy
     */
    @Override
    public void updateAttack(Creature self, double deltaTime, CreatureContext context) {
        if (canAttack(self, context)) {
            strike(self, context);
        }
    }

    /**
     * Strikes the player and starts the cooldown of the creature, without asking whether it may: a subclass that
     * decides for itself when to strike calls it once it has.
     *
     * @param self    the attacker
     * @param context what the attacker can see of the world: the map, the player and the occupancy
     */
    protected static void strike(Creature self, CreatureContext context) {
        context.player().takeDamage(self.getAttackDamage());
        self.resetAttackCooldown();
    }

    /**
     * Tells whether the creature may strike now: its cooldown is over and a living player is within reach.
     *
     * @param self    the attacker
     * @param context what the attacker can see of the world: the map, the player and the occupancy
     * @return true when the player is alive and within the reach of this attack
     */
    @Override
    public boolean canAttack(Creature self, CreatureContext context) {
        final var player = context.player();
        if (!self.isReadyToAttack() || player.isDead()) {
            return false;
        }
        final double distance = Math.hypot((double) player.getCurrentTileX() - self.getCurrentTileX(),
                (double) player.getCurrentTileY() - self.getCurrentTileY());
        return distance <= reachTiles;
    }
}

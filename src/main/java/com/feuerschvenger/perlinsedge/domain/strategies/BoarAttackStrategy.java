package com.feuerschvenger.perlinsedge.domain.strategies;

import com.feuerschvenger.perlinsedge.domain.entities.creatures.Creature;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.CreatureContext;

/**
 * The defensive melee of a boar: the strike of {@link MeleeAttackStrategy}, allowed only while the boar is chasing,
 * which it does only after it was hurt. A boar the player walks past, or stands next to, is never struck by it.
 */
public class BoarAttackStrategy extends MeleeAttackStrategy {
    /** Distance in tiles from which a boar hits. */
    public static final double ATTACK_RANGE_TILES = 1.5;

    private final BoarMovementStrategy movement;

    /**
     * Creates the attack of a boar, which reads the chase of the movement of the same boar.
     *
     * @param movement the movement strategy of the same boar, which tells whether it fights back
     */
    public BoarAttackStrategy(BoarMovementStrategy movement) {
        super(ATTACK_RANGE_TILES);
        this.movement = movement;
    }

    /**
     * Tells whether the boar may strike now: it is chasing the player, its cooldown is over and the player is within
     * reach.
     *
     * @param self    the boar
     * @param context what the boar can see of the world: the map, the player and the occupancy
     * @return true when the boar fights back and can hit
     */
    @Override
    public boolean canAttack(Creature self, CreatureContext context) {
        return movement.isChasing() && super.canAttack(self, context);
    }
}

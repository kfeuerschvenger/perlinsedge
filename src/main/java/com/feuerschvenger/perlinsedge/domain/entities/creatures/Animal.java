package com.feuerschvenger.perlinsedge.domain.entities.creatures;

import com.feuerschvenger.perlinsedge.domain.entities.Faction;
import com.feuerschvenger.perlinsedge.domain.strategies.CreatureAttackStrategy;
import com.feuerschvenger.perlinsedge.domain.strategies.CreatureMovementStrategy;
import com.feuerschvenger.perlinsedge.domain.strategies.NoAttack;

/**
 * The branch of creatures that live in the world without hunting the player: they are not hostile. An animal that
 * does not fight is built with {@link NoAttack} and no attack numbers, so it never needs a fake attack to stand in the
 * hierarchy; one that fights back, the boar, brings an attack strategy of its own, which only ever strikes after the
 * animal was hurt. Its health comes from its {@link Species}, which the animal reports as its own.
 */
public abstract class Animal extends Creature {
    private static final double NO_DAMAGE = 0.0;
    private static final double NO_COOLDOWN = 0.0;
    private static final double RENDER_OFFSET_Y = 0.0;

    private final Species species;

    /**
     * Creates an animal that does not attack.
     *
     * @param startX           initial x-coordinate (tile position)
     * @param startY           initial y-coordinate (tile position)
     * @param species          the species of the animal, which gives its health
     * @param movementStrategy movement behaviour
     */
    protected Animal(int startX, int startY, Species species, CreatureMovementStrategy movementStrategy) {
        this(startX, startY, species, NO_DAMAGE, NO_COOLDOWN, movementStrategy, NoAttack.INSTANCE);
    }

    /**
     * Creates an animal that fights back.
     *
     * @param startX           initial x-coordinate (tile position)
     * @param startY           initial y-coordinate (tile position)
     * @param species          the species of the animal, which gives its health
     * @param attackDamage     base damage per attack
     * @param attackCooldown   time between attacks (seconds)
     * @param movementStrategy movement behaviour
     * @param attackStrategy   attack behaviour
     */
    protected Animal(int startX, int startY, Species species, double attackDamage, double attackCooldown,
                     CreatureMovementStrategy movementStrategy, CreatureAttackStrategy attackStrategy) {
        super(startX, startY, species.maxHealth(), attackDamage, attackCooldown, movementStrategy, attackStrategy);
        this.species = species;
    }

    /**
     * Gives the species of the animal.
     *
     * @return the species this animal was built for
     */
    @Override
    public Species species() {
        return species;
    }

    /**
     * Animals are not hostile.
     *
     * @return always false
     */
    @Override
    public boolean isHostile() {
        return false;
    }

    /**
     * Animals are wildlife.
     *
     * @return always {@link Faction#WILDLIFE}
     */
    @Override
    public Faction faction() {
        return Faction.WILDLIFE;
    }

    /**
     * Gives the vertical render offset of an animal.
     *
     * @return always 0, animals render at standard height
     */
    @Override
    public double getRenderOffsetY() {
        return RENDER_OFFSET_Y;
    }
}

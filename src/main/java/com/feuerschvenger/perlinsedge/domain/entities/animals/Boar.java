package com.feuerschvenger.perlinsedge.domain.entities.animals;

import com.feuerschvenger.perlinsedge.domain.entities.creatures.Animal;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Species;
import com.feuerschvenger.perlinsedge.domain.strategies.BoarAttackStrategy;
import com.feuerschvenger.perlinsedge.domain.strategies.BoarMovementStrategy;
import com.feuerschvenger.perlinsedge.domain.strategies.SpawnSeed;
import com.feuerschvenger.perlinsedge.domain.utils.Rgba;

/**
 * A heavy animal of the woods. It wanders and ignores the player until it is hurt, then chases the player and fights
 * back with a melee strike, see {@link BoarMovementStrategy} and {@link BoarAttackStrategy}. It is the only animal
 * with attack numbers, and it is still not hostile: it never starts a fight.
 */
public class Boar extends Animal {
    private static final double ATTACK_DAMAGE = 8.0;
    private static final double ATTACK_COOLDOWN = 1.5;
    /** The colour of the circle a boar is drawn as while it has no sprite. */
    private static final Rgba PLACEHOLDER_COLOUR = Rgba.BROWN;

    /**
     * Creates a boar that rests on a tile, which is also the home it wanders around.
     *
     * @param startX tile column it starts on
     * @param startY tile row it starts on
     */
    public Boar(int startX, int startY) {
        this(startX, startY, 0);
    }

    /**
     * Creates a boar that rests on a tile, with a walk and a chase that depend on how many creatures spawned before it.
     *
     * @param startX     tile column it starts on
     * @param startY     tile row it starts on
     * @param spawnIndex how many animals of the kind spawned before this one, so a respawn on the same tile walks
     *                   another way
     */
    public Boar(int startX, int startY, int spawnIndex) {
        this(startX, startY, new BoarMovementStrategy(startX, startY,
                SpawnSeed.of(startX, startY, spawnIndex, SpawnSeed.Purpose.WANDER),
                SpawnSeed.of(startX, startY, spawnIndex, SpawnSeed.Purpose.CHASE)));
    }

    /** Wires the attack of the boar to the chase it shares its provocation with. */
    private Boar(int startX, int startY, BoarMovementStrategy movement) {
        super(startX, startY, Species.BOAR, ATTACK_DAMAGE, ATTACK_COOLDOWN, movement,
                new BoarAttackStrategy(movement));
        setColor(PLACEHOLDER_COLOUR);
    }
}

package com.feuerschvenger.perlinsedge.domain.entities.animals;

import com.feuerschvenger.perlinsedge.domain.entities.creatures.Animal;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Species;
import com.feuerschvenger.perlinsedge.domain.strategies.AnimalMovementStrategy;
import com.feuerschvenger.perlinsedge.domain.strategies.SpawnSeed;
import com.feuerschvenger.perlinsedge.domain.utils.Rgba;

/**
 * A bird of the water and its shores that runs from the player, onto the water when it can.
 * It never attacks: it is built with the null attack of every animal that does not fight. Its movement is the
 * shared {@link AnimalMovementStrategy}, with the numbers and the habitat of {@link Species#DUCK}.
 */
public class Duck extends Animal {
    /** The colour of the circle a duck is drawn as while it has no sprite. */
    private static final Rgba PLACEHOLDER_COLOUR = Rgba.YELLOW;

    /**
     * Creates a duck that rests on a tile, which is also the home it wanders around.
     *
     * @param startX tile column it starts on
     * @param startY tile row it starts on
     */
    public Duck(int startX, int startY) {
        this(startX, startY, 0);
    }

    /**
     * Creates a duck that rests on a tile, with a walk that depends on how many creatures spawned before it.
     *
     * @param startX     tile column it starts on
     * @param startY     tile row it starts on
     * @param spawnIndex how many animals of the kind spawned before this one, so a respawn on the same tile walks
     *                   another way
     */
    public Duck(int startX, int startY, int spawnIndex) {
        super(startX, startY, Species.DUCK, new AnimalMovementStrategy(Species.DUCK, startX, startY,
                SpawnSeed.of(startX, startY, spawnIndex, SpawnSeed.Purpose.WANDER)));
        setColor(PLACEHOLDER_COLOUR);
    }
}

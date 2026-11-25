package com.feuerschvenger.perlinsedge.domain.entities.animals;

import com.feuerschvenger.perlinsedge.domain.entities.creatures.Animal;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Species;
import com.feuerschvenger.perlinsedge.domain.strategies.AnimalMovementStrategy;
import com.feuerschvenger.perlinsedge.domain.strategies.SpawnSeed;

/**
 * A bird of the water and its shores that runs from the player, onto the water when it can.
 * It never attacks: it is built with the null attack of every animal that does not fight. Its movement is the
 * shared {@link AnimalMovementStrategy}, with the numbers and the habitat of {@link Species#DUCK}.
 */
public class Duck extends Animal {

    /**
     * Creates a duck that rests on a tile, which is also the home it wanders around.
     *
     * @param startX tile column it starts on
     * @param startY tile row it starts on
     */
    public Duck(int startX, int startY) {
        super(startX, startY, Species.DUCK,
                new AnimalMovementStrategy(Species.DUCK, startX, startY, SpawnSeed.of(startX, startY)));
    }
}

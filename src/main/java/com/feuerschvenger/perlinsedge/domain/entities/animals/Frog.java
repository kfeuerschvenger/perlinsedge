package com.feuerschvenger.perlinsedge.domain.entities.animals;

import com.feuerschvenger.perlinsedge.domain.entities.creatures.Animal;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Species;
import com.feuerschvenger.perlinsedge.domain.strategies.AnimalMovementStrategy;
import com.feuerschvenger.perlinsedge.domain.strategies.SpawnSeed;

/**
 * A small animal that never leaves the water's edge and runs only when the player is very close.
 * It never attacks: it is built with the null attack of every animal that does not fight. Its movement is the
 * shared {@link AnimalMovementStrategy}, with the numbers and the habitat of {@link Species#FROG}.
 */
public class Frog extends Animal {

    /**
     * Creates a frog that rests on a tile, which is also the home it wanders around.
     *
     * @param startX tile column it starts on
     * @param startY tile row it starts on
     */
    public Frog(int startX, int startY) {
        super(startX, startY, Species.FROG,
                new AnimalMovementStrategy(Species.FROG, startX, startY, SpawnSeed.of(startX, startY)));
    }
}

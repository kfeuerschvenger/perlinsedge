package com.feuerschvenger.perlinsedge.domain.world.fauna;

import com.feuerschvenger.perlinsedge.domain.entities.creatures.Species;

/**
 * How many animals of each species a map type starts with, per 100 000 tiles: one row of the {@link FaunaTable}.
 *
 * @param rabbits rabbits per 100 000 tiles
 * @param boars   boars per 100 000 tiles
 * @param ducks   ducks per 100 000 tiles
 * @param frogs   frogs per 100 000 tiles
 */
public record FaunaRow(int rabbits, int boars, int ducks, int frogs) {

    /**
     * Gives the density of a species. A monster has no place in the fauna table, so its density is zero.
     *
     * @param species the species to ask about
     * @return animals of the species per 100 000 tiles, 0 for a monster
     */
    public int per100kTiles(Species species) {
        return switch (species) {
            case RABBIT -> rabbits;
            case BOAR -> boars;
            case DUCK -> ducks;
            case FROG -> frogs;
            case SLIME, SKELETON, MIMIC -> 0;
        };
    }
}

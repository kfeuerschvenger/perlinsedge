package com.feuerschvenger.perlinsedge.domain.world.fauna;

import com.feuerschvenger.perlinsedge.config.AppConfig;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Species;
import com.feuerschvenger.perlinsedge.domain.world.model.MapType;

import java.util.List;

/**
 * The animals each map type starts with, in one table so balancing is a matter of editing numbers. Densities are given
 * per 100 000 tiles and scaled to the area of the map like the monsters, so a larger map holds proportionally more
 * animals. Rabbits live on every type, which guarantees leather everywhere. The table lives next to the map recipes but
 * outside the generation pipeline, because animals are runtime entities and the pipeline works on tile arrays.
 */
public final class FaunaTable {
    // Dense forest
    private static final int DENSE_FOREST_RABBITS = 40;
    private static final int DENSE_FOREST_BOARS = 22;
    private static final int DENSE_FOREST_DUCKS = 6;
    private static final int DENSE_FOREST_FROGS = 10;
    // Swamp
    private static final int SWAMP_RABBITS = 10;
    private static final int SWAMP_BOARS = 8;
    private static final int SWAMP_DUCKS = 25;
    private static final int SWAMP_FROGS = 45;
    // Islands
    private static final int ISLANDS_RABBITS = 30;
    private static final int ISLANDS_BOARS = 8;
    private static final int ISLANDS_DUCKS = 25;
    // Desert
    private static final int DESERT_RABBITS = 25;
    private static final int DESERT_BOARS = 4;
    private static final int DESERT_DUCKS = 6;
    // Tundra
    private static final int TUNDRA_RABBITS = 30;
    private static final int TUNDRA_BOARS = 12;
    // Rivers
    private static final int RIVERS_RABBITS = 30;
    private static final int RIVERS_BOARS = 15;
    private static final int RIVERS_DUCKS = 25;
    private static final int RIVERS_FROGS = 15;
    // Mediterranean
    private static final int MEDITERRANEAN_RABBITS = 35;
    private static final int MEDITERRANEAN_BOARS = 15;
    private static final int MEDITERRANEAN_DUCKS = 10;
    private static final int MEDITERRANEAN_FROGS = 8;
    // Mountainous
    private static final int MOUNTAINOUS_RABBITS = 25;
    private static final int MOUNTAINOUS_BOARS = 10;
    /** The density of a species a map type does not hold. */
    private static final int NONE = 0;

    private static final FaunaRow DENSE_FOREST = new FaunaRow(DENSE_FOREST_RABBITS, DENSE_FOREST_BOARS,
            DENSE_FOREST_DUCKS, DENSE_FOREST_FROGS);
    private static final FaunaRow SWAMP = new FaunaRow(SWAMP_RABBITS, SWAMP_BOARS, SWAMP_DUCKS, SWAMP_FROGS);
    private static final FaunaRow ISLANDS = new FaunaRow(ISLANDS_RABBITS, ISLANDS_BOARS, ISLANDS_DUCKS, NONE);
    private static final FaunaRow DESERT = new FaunaRow(DESERT_RABBITS, DESERT_BOARS, DESERT_DUCKS, NONE);
    private static final FaunaRow TUNDRA = new FaunaRow(TUNDRA_RABBITS, TUNDRA_BOARS, NONE, NONE);
    private static final FaunaRow RIVERS = new FaunaRow(RIVERS_RABBITS, RIVERS_BOARS, RIVERS_DUCKS, RIVERS_FROGS);
    private static final FaunaRow MEDITERRANEAN = new FaunaRow(MEDITERRANEAN_RABBITS, MEDITERRANEAN_BOARS,
            MEDITERRANEAN_DUCKS, MEDITERRANEAN_FROGS);
    private static final FaunaRow MOUNTAINOUS = new FaunaRow(MOUNTAINOUS_RABBITS, MOUNTAINOUS_BOARS, NONE, NONE);

    /** The animal species in the order they spawn, which also fixes how the seeds of the species are salted. */
    private static final List<Species> ANIMALS = List.of(Species.RABBIT, Species.BOAR, Species.DUCK, Species.FROG);

    /** Not instantiable: the table is read through its static methods. */
    private FaunaTable() {
    }

    /**
     * Gives the row of a map type. The switch has no default, so a new map type does not compile until it has a row.
     *
     * @param type the map type
     * @return the densities of the type
     */
    public static FaunaRow rowFor(MapType type) {
        return switch (type) {
            case DENSE_FOREST -> DENSE_FOREST;
            case SWAMP -> SWAMP;
            case ISLANDS -> ISLANDS;
            case DESERT -> DESERT;
            case TUNDRA -> TUNDRA;
            case RIVERS -> RIVERS;
            case MEDITERRANEAN -> MEDITERRANEAN;
            case MOUNTAINOUS -> MOUNTAINOUS;
        };
    }

    /**
     * Gives how many animals of a species a map of a type and a size starts with, at most: a species whose habitat is
     * smaller than this spawns fewer.
     *
     * @param type    the map type
     * @param species the species
     * @param width   map width in tiles
     * @param height  map height in tiles
     * @return the density of the species on the type, scaled to the area of the map
     */
    public static int countFor(MapType type, Species species, int width, int height) {
        return AppConfig.WorldConfig.countFor(rowFor(type).per100kTiles(species), width, height);
    }

    /**
     * Lists the animal species the table holds, in spawn order.
     *
     * @return an unmodifiable list of the four animal species
     */
    public static List<Species> animals() {
        return ANIMALS;
    }
}

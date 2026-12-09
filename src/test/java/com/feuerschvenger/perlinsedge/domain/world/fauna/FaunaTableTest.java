package com.feuerschvenger.perlinsedge.domain.world.fauna;

import com.feuerschvenger.perlinsedge.domain.entities.creatures.Species;
import com.feuerschvenger.perlinsedge.domain.world.model.MapType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The fauna table: the densities of every map type, how they scale to the area and which species it holds. */
class FaunaTableTest {
    /** The side of a default map, in tiles. */
    private static final int DEFAULT_SIDE = 300;
    /** The side of a map with a quarter of the area of a default one, in tiles. */
    private static final int HALF_SIDE = 150;
    /** The share of the area a quarter-size map has, which a density must follow. */
    private static final int QUARTER = 4;

    @ParameterizedTest
    @EnumSource(MapType.class)
    void everyMapTypeHasARowWithRabbitsSoLeatherIsAvailableEverywhere(MapType type) {
        assertTrue(FaunaTable.rowFor(type).per100kTiles(Species.RABBIT) > 0);
    }

    @Test
    void theRowsCarryTheDensitiesOfTheDesignTable() {
        assertEquals(new FaunaRow(40, 22, 6, 10), FaunaTable.rowFor(MapType.DENSE_FOREST));
        assertEquals(new FaunaRow(10, 8, 25, 45), FaunaTable.rowFor(MapType.SWAMP));
        assertEquals(new FaunaRow(30, 8, 25, 0), FaunaTable.rowFor(MapType.ISLANDS));
        assertEquals(new FaunaRow(25, 4, 6, 0), FaunaTable.rowFor(MapType.DESERT));
        assertEquals(new FaunaRow(30, 12, 0, 0), FaunaTable.rowFor(MapType.TUNDRA));
        assertEquals(new FaunaRow(30, 15, 25, 15), FaunaTable.rowFor(MapType.RIVERS));
        assertEquals(new FaunaRow(35, 15, 10, 8), FaunaTable.rowFor(MapType.MEDITERRANEAN));
        assertEquals(new FaunaRow(25, 10, 0, 0), FaunaTable.rowFor(MapType.MOUNTAINOUS));
    }

    @Test
    void frogsLiveOnDenseForestAndMediterraneanNearWater() {
        assertEquals(10, FaunaTable.rowFor(MapType.DENSE_FOREST).per100kTiles(Species.FROG));
        assertEquals(8, FaunaTable.rowFor(MapType.MEDITERRANEAN).per100kTiles(Species.FROG));
    }

    @Test
    void aRowAnswersZeroForEveryMonster() {
        final var row = FaunaTable.rowFor(MapType.SWAMP);

        assertEquals(0, row.per100kTiles(Species.SLIME));
        assertEquals(0, row.per100kTiles(Species.SKELETON));
        assertEquals(0, row.per100kTiles(Species.MIMIC));
    }

    @Test
    void theCountsOfADefaultMapAreTheDensitiesScaledToItsArea() {
        assertEquals(36, FaunaTable.countFor(MapType.DENSE_FOREST, Species.RABBIT, DEFAULT_SIDE, DEFAULT_SIDE));
        assertEquals(20, FaunaTable.countFor(MapType.DENSE_FOREST, Species.BOAR, DEFAULT_SIDE, DEFAULT_SIDE));
        assertEquals(41, FaunaTable.countFor(MapType.SWAMP, Species.FROG, DEFAULT_SIDE, DEFAULT_SIDE));
        assertEquals(0, FaunaTable.countFor(MapType.TUNDRA, Species.DUCK, DEFAULT_SIDE, DEFAULT_SIDE));
    }

    @Test
    void theCountFollowsTheAreaOfTheMap() {
        final int full = FaunaTable.countFor(MapType.RIVERS, Species.DUCK, DEFAULT_SIDE, DEFAULT_SIDE);
        final int quarter = FaunaTable.countFor(MapType.RIVERS, Species.DUCK, HALF_SIDE, HALF_SIDE);

        assertEquals(Math.round((double) full / QUARTER), quarter);
    }

    @ParameterizedTest
    @EnumSource(MapType.class)
    void aDefaultMapStartsWithAtMostEightyAnimals(MapType type) {
        var total = 0;
        for (var species : FaunaTable.animals()) {
            total += FaunaTable.countFor(type, species, DEFAULT_SIDE, DEFAULT_SIDE);
        }

        assertTrue(total > 0 && total <= 80, type + " starts with " + total);
    }

    @Test
    void theTableHoldsTheFourAnimalSpeciesAndNoMonster() {
        assertEquals(List.of(Species.RABBIT, Species.BOAR, Species.DUCK, Species.FROG), FaunaTable.animals());
    }
}

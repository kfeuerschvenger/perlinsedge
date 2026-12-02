package com.feuerschvenger.perlinsedge.domain.world.fauna;

import com.feuerschvenger.perlinsedge.config.AppConfig;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Creature;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Species;
import com.feuerschvenger.perlinsedge.domain.pathfinding.CreatureOccupancy;
import com.feuerschvenger.perlinsedge.domain.world.generation.support.FixedSeeds;
import com.feuerschvenger.perlinsedge.domain.world.generation.support.InvariantRunner;
import com.feuerschvenger.perlinsedge.domain.world.generation.support.MapInvariant;
import com.feuerschvenger.perlinsedge.domain.world.generation.support.MapSource;
import com.feuerschvenger.perlinsedge.domain.world.generation.support.MapSpec;
import com.feuerschvenger.perlinsedge.domain.world.model.MapType;
import com.feuerschvenger.perlinsedge.domain.world.model.TileMap;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The fauna of every generated map type on the fixed seeds, at the two sizes the map tests use: every animal stands on
 * its habitat, none in the start safe radius, none shares a tile, the counts follow the table where the habitat allows
 * it, rabbits live on every type, and the same seed gives the same creatures. A failure dumps the map through the
 * {@link InvariantRunner}.
 */
class FaunaInvariantsTest {
    /** The side of the smaller test map, in tiles. */
    private static final int SIZE = 150;
    /** The side of the larger test map, in tiles, which is the default size. */
    private static final int BIG_SIZE = 300;
    /** The share of the table count a species must reach where its habitat has room for it. */
    private static final double MIN_SHARE = 0.8;
    /** How many times the table count of eligible tiles a habitat needs before the count is required. */
    private static final int ROOM_FACTOR = 2;

    private static Stream<Arguments> typesAndSizes() {
        return Arrays.stream(MapType.values())
                .flatMap(type -> Stream.of(SIZE, BIG_SIZE).map(size -> Arguments.of(type, size)));
    }

    /** Spawns the animals of a map the way the game does at the start of a world, with the player on the spawn. */
    private static List<Creature> animalsOf(TileMap map, MapSpec spec) {
        final var spawn = map.getSpawn().orElseThrow();
        final var radius = AppConfig.getInstance().world().getStartSafeRadius(spec.size(), spec.size());
        final var keepOut = new KeepOut(spawn.x(), spawn.y(), radius);
        final var spawner = new FaunaSpawner(map, new CreatureOccupancy(), spec.seed());
        final var animals = new ArrayList<Creature>();
        for (var species : FaunaTable.animals()) {
            animals.addAll(spawner.spawn(species, FaunaTable.countFor(spec.type(), species, spec.size(), spec.size()),
                    0, keepOut));
        }
        return animals;
    }

    /** Counts the tiles of a map a species could spawn on, ignoring the room to move and the other creatures. */
    private static long habitatTiles(TileMap map, MapSpec spec, Species species) {
        final var spawn = map.getSpawn().orElseThrow();
        final var radius = AppConfig.getInstance().world().getStartSafeRadius(spec.size(), spec.size());
        final var keepOut = new KeepOut(spawn.x(), spawn.y(), radius);
        var tiles = 0L;
        for (var y = 0; y < spec.size(); y++) {
            for (var x = 0; x < spec.size(); x++) {
                if (species.habitat().accepts(map, x, y) && !keepOut.contains(x, y)) {
                    tiles++;
                }
            }
        }
        return tiles;
    }

    /** Every animal stands on its habitat, outside the start safe radius, on a tile of its own. */
    private static final MapInvariant PLACEMENT = (map, spec) -> {
        final var spawn = map.getSpawn().orElseThrow();
        final var radius = AppConfig.getInstance().world().getStartSafeRadius(spec.size(), spec.size());
        final var tiles = new HashSet<String>();
        for (var animal : animalsOf(map, spec)) {
            final int x = animal.getCurrentTileX();
            final int y = animal.getCurrentTileY();
            assertTrue(animal.species().habitat().accepts(map, x, y),
                    animal.species() + " stands off its habitat at " + x + "," + y);
            assertTrue(Math.hypot(x - spawn.x(), y - spawn.y()) >= radius,
                    animal.species() + " stands inside the start safe radius at " + x + "," + y);
            assertTrue(tiles.add(x + "," + y), "two creatures share the tile " + x + "," + y);
        }
    };

    /** Each species reaches 80-100% of its scaled table count where its habitat has room for it, and never exceeds it. */
    private static final MapInvariant COUNTS = (map, spec) -> {
        final var animals = animalsOf(map, spec);
        for (var species : FaunaTable.animals()) {
            final int wanted = FaunaTable.countFor(spec.type(), species, spec.size(), spec.size());
            final long placed = animals.stream().filter(a -> a.species() == species).count();
            assertTrue(placed <= wanted, species + " placed " + placed + " of " + wanted);
            if (habitatTiles(map, spec, species) >= (long) ROOM_FACTOR * wanted) {
                assertTrue(placed >= MIN_SHARE * wanted, species + " placed " + placed + " of " + wanted
                        + " with room for more");
            }
        }
    };

    /** Rabbits live on every map type, which guarantees leather everywhere. */
    private static final MapInvariant RABBITS_EVERYWHERE = (map, spec) -> assertTrue(
            animalsOf(map, spec).stream().anyMatch(a -> a.species() == Species.RABBIT),
            "no rabbit on a " + spec.type() + " map");

    @ParameterizedTest
    @MethodSource("typesAndSizes")
    void theFaunaOfEveryTypeKeepsItsInvariantsOnTheFixedSeeds(MapType type, int size) {
        final var runner = new InvariantRunner(MapSource.current());
        final var invariants = List.of(PLACEMENT, COUNTS, RABBITS_EVERYWHERE);

        var checked = 0;
        for (var seed : FixedSeeds.ALL) {
            checked += runner.run(new MapSpec(type, seed, size), invariants);
        }

        assertEquals(FixedSeeds.ALL.size() * invariants.size(), checked);
    }

    @ParameterizedTest
    @MethodSource("typesAndSizes")
    void theSameSeedGivesTheSameCreaturesAndAnotherSeedGivesOthers(MapType type, int size) {
        final var source = MapSource.current();
        final var spec = new MapSpec(type, FixedSeeds.ALL.get(0), size);
        final var other = new MapSpec(type, FixedSeeds.ALL.get(1), size);

        final var first = describe(animalsOf(source.generate(spec), spec));
        final var second = describe(animalsOf(source.generate(spec), spec));

        assertFalse(first.isEmpty());
        assertEquals(first, second);
        assertNotEquals(first, describe(animalsOf(source.generate(other), other)));
    }

    @Test
    void theStartingAnimalsOfTheDefaultMapNeverPassTheTableTotalOfTheType() {
        final var source = MapSource.current();
        for (var type : MapType.values()) {
            final var spec = new MapSpec(type, FixedSeeds.ALL.get(0), BIG_SIZE);

            assertTrue(animalsOf(source.generate(spec), spec).size() <= tableTotal(type, BIG_SIZE),
                    type + " starts with too many animals");
        }
    }

    /** Sums the table counts of every animal species of a map type at a size, scaled to the area. */
    private static int tableTotal(MapType type, int size) {
        var total = 0;
        for (var species : FaunaTable.animals()) {
            total += FaunaTable.countFor(type, species, size, size);
        }
        return total;
    }

    /** Lists the species and the tile of every creature in placement order, so two worlds compare by value. */
    private static List<String> describe(List<Creature> creatures) {
        return creatures.stream()
                .map(c -> c.species() + "@" + c.getCurrentTileX() + "," + c.getCurrentTileY())
                .toList();
    }
}

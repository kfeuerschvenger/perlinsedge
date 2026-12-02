package com.feuerschvenger.perlinsedge.domain.combat;

import com.feuerschvenger.perlinsedge.domain.entities.buildings.Fence;
import com.feuerschvenger.perlinsedge.domain.entities.buildings.FenceGate;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.TerrainGrid;
import com.feuerschvenger.perlinsedge.domain.world.model.Resource;
import com.feuerschvenger.perlinsedge.domain.world.model.ResourceType;
import com.feuerschvenger.perlinsedge.domain.world.model.TileMap;
import com.feuerschvenger.perlinsedge.domain.world.model.TileType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.Random;
import java.util.function.Consumer;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The line of sight over small hand built maps, table driven, and from either end of every line. */
class LineOfSightTest {

    /** The side of the square test map. */
    private static final int SIDE = 9;
    /** How many random lines the symmetry property checks. */
    private static final int RANDOM_LINES = 3000;
    /** The odds of a blocker on a tile of the random maps, in percent. */
    private static final int BLOCKER_PERCENT = 25;

    /** A grass map with whatever the decoration stands on it. */
    private static TileMap grass(Consumer<TileMap> decoration) {
        final TileMap map = TerrainGrid.filled(SIDE, SIDE, TileType.GRASS);
        decoration.accept(map);
        return map;
    }

    private static Consumer<TileMap> tree(int x, int y) {
        return map -> map.getTile(x, y).setWorldResource(new Resource(ResourceType.TREE, 1L));
    }

    private static Consumer<TileMap> fence(int x, int y) {
        return map -> map.getTile(x, y).setBuilding(new Fence(x, y));
    }

    private static Consumer<TileMap> closedGate(int x, int y) {
        return map -> map.getTile(x, y).setBuilding(new FenceGate(x, y));
    }

    private static Consumer<TileMap> openGate(int x, int y) {
        return map -> {
            final var gate = new FenceGate(x, y);
            map.getTile(x, y).setBuilding(gate);
            gate.toggleOpen(map.getTile(x, y));
        };
    }

    private static Consumer<TileMap> ground(int x, int y, TileType type) {
        return map -> map.getTile(x, y).setType(type);
    }

    private static Consumer<TileMap> all(Consumer<TileMap> first, Consumer<TileMap> second) {
        return first.andThen(second);
    }

    private static Arguments line(String name, Consumer<TileMap> decoration, int x0, int y0, int x1, int y1,
                                  boolean clear) {
        return Arguments.of(name, decoration, x0, y0, x1, y1, clear);
    }

    static Stream<Arguments> lines() {
        return Stream.of(
                line("open grass along a row", map -> { }, 0, 4, 8, 4, true),
                line("open grass along a diagonal", map -> { }, 0, 0, 8, 8, true),
                line("a tree on the line", tree(4, 4), 0, 4, 8, 4, false),
                line("a tree beside the line", tree(4, 5), 0, 4, 8, 4, true),
                line("a tree on the shooter tile", tree(0, 4), 0, 4, 8, 4, true),
                line("a tree on the target tile", tree(8, 4), 0, 4, 8, 4, true),
                line("a fence on the line", fence(3, 3), 0, 0, 6, 6, false),
                line("a closed gate on the line", closedGate(4, 2), 0, 2, 8, 2, false),
                line("an open gate on the line", openGate(4, 2), 0, 2, 8, 2, true),
                line("a mountain on the line", ground(2, 6, TileType.MOUNTAIN), 2, 0, 2, 8, false),
                line("shallow water on the line", ground(4, 4, TileType.SHALLOW_WATER), 0, 4, 8, 4, true),
                line("a whole river on the line", all(ground(4, 3, TileType.RIVER),
                        all(ground(4, 4, TileType.RIVER), ground(4, 5, TileType.RIVER))), 0, 4, 8, 4, true),
                line("a tile outside the map on the line", map -> { }, 0, 0, 0, 12, false),
                line("a shot at its own tile", tree(4, 4), 4, 4, 4, 4, true),
                line("a shot at the next tile", tree(5, 4), 4, 4, 5, 4, true),
                line("an exact diagonal grazing a tree at one corner", tree(1, 0), 0, 0, 3, 3, false),
                line("an exact diagonal grazing a tree at the other corner", tree(0, 1), 0, 0, 3, 3, false),
                line("an exact diagonal grazing a tree at a later corner", tree(2, 1), 0, 0, 3, 3, false),
                line("an exact diagonal with a tree off the corners", tree(3, 1), 0, 0, 3, 3, true),
                line("a diagonal between two trees that touch at a corner", all(tree(4, 3), tree(3, 4)),
                        0, 0, 8, 8, false),
                line("a diagonal one step long grazing a tree", tree(1, 0), 0, 0, 1, 1, false),
                line("a shallow line beside a tree", tree(2, 0), 0, 0, 4, 2, true),
                line("a shallow line over the tile it crosses", tree(2, 1), 0, 0, 4, 2, false),
                line("a steep line over the tile it crosses", tree(1, 2), 0, 0, 2, 4, false),
                line("a line going up and left", tree(3, 3), 6, 6, 0, 0, false)
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("lines")
    void theLineIsClearOrBlockedAsTheMapSays(String name, Consumer<TileMap> decoration, int x0, int y0, int x1,
                                            int y1, boolean clear) {
        final TileMap map = grass(decoration);

        assertEquals(clear, LineOfSight.clear(map, x0, y0, x1, y1), name);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("lines")
    void theAnswerIsTheSameFromTheOtherEnd(String name, Consumer<TileMap> decoration, int x0, int y0, int x1, int y1,
                                          boolean clear) {
        final TileMap map = grass(decoration);

        assertEquals(clear, LineOfSight.clear(map, x1, y1, x0, y0), name + " reversed");
    }

    @Test
    void randomLinesOverRandomMapsAreSymmetric() {
        final var random = new Random(7L);
        final TileMap map = grass(m -> {
            for (var x = 0; x < SIDE; x++) {
                for (var y = 0; y < SIDE; y++) {
                    if (random.nextInt(100) < BLOCKER_PERCENT) {
                        tree(x, y).accept(m);
                    }
                }
            }
        });
        var blocked = 0;

        for (var i = 0; i < RANDOM_LINES; i++) {
            final int x0 = random.nextInt(SIDE);
            final int y0 = random.nextInt(SIDE);
            final int x1 = random.nextInt(SIDE);
            final int y1 = random.nextInt(SIDE);
            final boolean forward = LineOfSight.clear(map, x0, y0, x1, y1);
            assertEquals(forward, LineOfSight.clear(map, x1, y1, x0, y0), x0 + "," + y0 + " to " + x1 + "," + y1);
            blocked += forward ? 0 : 1;
        }

        assertTrue(blocked > 0 && blocked < RANDOM_LINES, "the random map must block some lines and clear others");
    }

    @Test
    void blockersBesideARowDoNotBlockIt() {
        final TileMap map = grass(all(tree(4, 3), tree(4, 5)));

        assertTrue(LineOfSight.clear(map, 0, 4, 8, 4));
        assertFalse(LineOfSight.clear(map, 4, 0, 4, 8));
    }
}

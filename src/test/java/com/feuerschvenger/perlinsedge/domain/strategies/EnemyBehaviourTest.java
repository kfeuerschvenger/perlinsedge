package com.feuerschvenger.perlinsedge.domain.strategies;

import com.feuerschvenger.perlinsedge.domain.entities.Player;
import com.feuerschvenger.perlinsedge.domain.entities.buildings.Fence;
import com.feuerschvenger.perlinsedge.domain.entities.enemies.Mimic;
import com.feuerschvenger.perlinsedge.domain.entities.enemies.Skeleton;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.CreatureContext;
import com.feuerschvenger.perlinsedge.domain.pathfinding.CreatureOccupancy;
import com.feuerschvenger.perlinsedge.domain.pathfinding.PathNode;
import com.feuerschvenger.perlinsedge.domain.pathfinding.Pathfinder;
import com.feuerschvenger.perlinsedge.domain.world.model.Tile;
import com.feuerschvenger.perlinsedge.domain.world.model.TileMap;
import com.feuerschvenger.perlinsedge.domain.world.model.TileType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EnemyBehaviourTest {

    private static final double STEP = 1.0 / 60.0;

    private static TileMap grass(int size) {
        TileMap map = new TileMap(size, size);
        for (int x = 0; x < size; x++) {
            for (int y = 0; y < size; y++) {
                map.setTile(x, y, new Tile(x, y, TileType.GRASS));
            }
        }
        return map;
    }

    /** A map where the 3x3 block around the given tile is walled in, so nothing outside can reach it. */
    private static void wallIn(TileMap map, int cx, int cy) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                if (dx != 0 || dy != 0) {
                    map.getTile(cx + dx, cy + dy).setBuilding(new Fence(cx + dx, cy + dy));
                }
            }
        }
    }

    // ------------------------------------------------------------------ pathfinder cap

    @Test
    void searchGivesUpAtTheNodeCapWhenTheTargetIsUnreachable() {
        TileMap map = grass(60);
        wallIn(map, 50, 50);
        Pathfinder bounded = new Pathfinder(map);

        assertFalse(bounded.findPath(5, 5, 50, 50, 200).reachable());
        assertEquals(201, bounded.getLastExpandedNodes(), "stops right after the cap instead of flooding the map");

        Pathfinder unbounded = new Pathfinder(map);
        assertFalse(unbounded.findPath(5, 5, 50, 50).reachable());
        assertTrue(unbounded.getLastExpandedNodes() > 3000, "without a cap every reachable tile is expanded");
    }

    @Test
    void reachableTargetWithinTheCapStillGetsAPath() {
        List<PathNode> path = new Pathfinder(grass(60)).findPath(5, 5, 20, 20, 5000).requireNodes();

        assertNotNull(path);
        assertEquals(15, path.size());
    }

    // ------------------------------------------------------------------ planner backoff

    @Test
    void plannerBacksOffAfterAFailedSearchAndDoublesTheWaitUpToTheLimit() {
        TileMap map = grass(60);
        wallIn(map, 50, 50);
        PathPlanner planner = new PathPlanner();

        assertFalse(planner.findPath(map, 5, 5, 50, 50).reachable());
        assertTrue(planner.isBackingOff());

        planner.tick(PathPlanner.initialBackoffSeconds() - 0.01);
        assertTrue(planner.isBackingOff());
        planner.tick(0.02);
        assertFalse(planner.isBackingOff());

        assertFalse(planner.findPath(map, 5, 5, 50, 50).reachable());
        planner.tick(PathPlanner.initialBackoffSeconds() + 0.01);
        assertTrue(planner.isBackingOff(), "the second wait is longer than the first");

        for (int i = 0; i < 10; i++) {
            planner.tick(PathPlanner.maxBackoffSeconds());
            planner.findPath(map, 5, 5, 50, 50);
        }
        planner.tick(PathPlanner.maxBackoffSeconds());
        assertFalse(planner.isBackingOff(), "the wait never exceeds the limit");
    }

    @Test
    void plannerDoesNotSearchWhileBackingOffAndResetsAfterSuccess() {
        TileMap map = grass(60);
        wallIn(map, 50, 50);
        PathPlanner planner = new PathPlanner();
        planner.findPath(map, 5, 5, 50, 50);

        assertFalse(planner.findPath(map, 5, 5, 6, 6).reachable(),
                "a reachable target is not searched during the backoff");

        planner.tick(PathPlanner.maxBackoffSeconds());
        assertTrue(planner.findPath(map, 5, 5, 6, 6).reachable());
        assertFalse(planner.isBackingOff());
    }

    // ------------------------------------------------------------------ mimic

    @Test
    void mimicStaysStillWhenThePlayerIsFarAway() {
        TileMap map = grass(30);
        Mimic mimic = new Mimic(10, 10);
        Player player = new Player(25, 25);

        for (int i = 0; i < 120; i++) {
            mimic.update(STEP, new CreatureContext(map, player, new CreatureOccupancy()));
        }

        assertEquals(10, mimic.getCurrentTileX());
        assertEquals(10.0, mimic.getPosX());
        assertFalse(((MimicMovementStrategy) mimic.getMovementStrategy()).isAggroed());
    }

    @Test
    void mimicActivatesAndChasesWhenThePlayerApproaches() {
        TileMap map = grass(30);
        Mimic mimic = new Mimic(10, 10);
        Player player = new Player(10, 12);

        mimic.update(STEP, new CreatureContext(map, player, new CreatureOccupancy()));

        assertTrue(((MimicMovementStrategy) mimic.getMovementStrategy()).isAggroed());
        double before = Math.hypot(player.getCurrentTileX() - mimic.getPosX(), player.getCurrentTileY() - mimic.getPosY());
        for (int i = 0; i < 30; i++) {
            mimic.update(STEP, new CreatureContext(map, player, new CreatureOccupancy()));
        }
        double after = Math.hypot(player.getCurrentTileX() - mimic.getPosX(), player.getCurrentTileY() - mimic.getPosY());
        assertTrue(after < before, "the active mimic closes the distance");
    }

    @Test
    void mimicWakesWhenHitFromOutsideItsRange() {
        Mimic mimic = new Mimic(10, 10);

        mimic.takeDamage(1);

        assertTrue(((MimicMovementStrategy) mimic.getMovementStrategy()).isAggroed());
    }

    @Test
    void activeMimicStrikesAnAdjacentPlayer() {
        TileMap map = grass(30);
        Mimic mimic = new Mimic(10, 10);
        Player player = new Player(10, 11);
        double before = player.getHealth();

        mimic.update(STEP, new CreatureContext(map, player, new CreatureOccupancy()));
        mimic.update(STEP, new CreatureContext(map, player, new CreatureOccupancy()));

        assertTrue(player.getHealth() < before);
    }

    // ------------------------------------------------------------------ skeleton

    @Test
    void skeletonIgnoresAPlayerBeyondItsAggroRange() {
        TileMap map = grass(40);
        Skeleton skeleton = ChasingSkeleton.at(5, 5);
        Player player = new Player(30, 30);

        for (int i = 0; i < 120; i++) {
            skeleton.update(STEP, new CreatureContext(map, player, new CreatureOccupancy()));
        }

        assertEquals(5, skeleton.getCurrentTileX());
        assertEquals(5, skeleton.getCurrentTileY());
    }

    @Test
    void skeletonWalksTowardsANearbyPlayer() {
        TileMap map = grass(40);
        Skeleton skeleton = ChasingSkeleton.at(5, 5);
        Player player = new Player(12, 5);

        for (int i = 0; i < 60 * 10; i++) {
            skeleton.update(STEP, new CreatureContext(map, player, new CreatureOccupancy()));
        }

        double distance = Math.hypot(player.getCurrentTileX() - skeleton.getCurrentTileX(),
                player.getCurrentTileY() - skeleton.getCurrentTileY());
        assertTrue(distance <= 1.5, "the skeleton ends up next to the player, was " + distance);
    }

    @Test
    void skeletonStopsOnADiagonalNeighbourAndNeverEntersThePlayersTile() {
        TileMap map = grass(40);
        Skeleton skeleton = ChasingSkeleton.at(5, 5);
        Player player = new Player(9, 9);

        for (int i = 0; i < 60 * 10; i++) {
            skeleton.update(STEP, new CreatureContext(map, player, new CreatureOccupancy()));
            assertFalse(skeleton.getCurrentTileX() == 9 && skeleton.getCurrentTileY() == 9, "on the player's tile");
            assertTrue(Math.hypot(skeleton.getPosX() - 9, skeleton.getPosY() - 9) >= 1.0,
                    "closer than a tile to the player at step " + i);
        }

        int chebyshev = Math.max(Math.abs(9 - skeleton.getCurrentTileX()), Math.abs(9 - skeleton.getCurrentTileY()));
        assertEquals(1, chebyshev);
        assertEquals(skeleton.getCurrentTileX(), skeleton.getPosX(), 1e-9);
        assertEquals(skeleton.getCurrentTileY(), skeleton.getPosY(), 1e-9);
    }

    @Test
    void skeletonStaysOffThePlayersTileWhileThePlayerKeepsMoving() {
        TileMap map = grass(40);
        Skeleton skeleton = ChasingSkeleton.at(5, 5);
        Player player = new Player(10, 5);

        for (int i = 0; i < 60 * 12; i++) {
            if (i % 45 == 0) {
                // The player walks back and forth across the skeleton's approach line
                int targetX = 10 - (i / 45) % 3;
                int targetY = 5 + (i / 45) % 2;
                // The test never teleports the player onto the skeleton itself
                if (targetX != skeleton.getCurrentTileX() || targetY != skeleton.getCurrentTileY()) {
                    player.setPosition(targetX, targetY);
                }
            }
            skeleton.update(STEP, new CreatureContext(map, player, new CreatureOccupancy()));
            assertFalse(skeleton.getCurrentTileX() == player.getCurrentTileX()
                    && skeleton.getCurrentTileY() == player.getCurrentTileY(), "on the player's tile at step " + i);
            assertTrue(Math.hypot(skeleton.getPosX() - player.getCurrentTileX(),
                            skeleton.getPosY() - player.getCurrentTileY()) >= 1.0 - 1e-9,
                    "physically overlapping the player at step " + i);
        }
    }

    @Test
    void skeletonFinishesItsStepOnATileCentreWhenThePlayerLeavesTheAggroRange() {
        TileMap map = grass(40);
        Skeleton skeleton = ChasingSkeleton.at(5, 5);
        Player player = new Player(12, 5);

        for (int i = 0; i < 10; i++) {
            skeleton.update(STEP, new CreatureContext(map, player, new CreatureOccupancy()));
        }
        assertTrue(skeleton.getPosX() > 5 && skeleton.getPosX() < 6, "precondition: mid-step");
        player.setPosition(39, 39);
        for (int i = 0; i < 60; i++) {
            skeleton.update(STEP, new CreatureContext(map, player, new CreatureOccupancy()));
        }

        assertEquals(Math.rint(skeleton.getPosX()), skeleton.getPosX(), 1e-9);
        assertEquals(Math.rint(skeleton.getPosY()), skeleton.getPosY(), 1e-9);
    }

    @Test
    void skeletonStrikesInMeleeOncePerCooldown() {
        TileMap map = grass(40);
        Skeleton skeleton = ChasingSkeleton.at(5, 5);
        Player player = new Player(6, 5);
        double start = player.getHealth();

        skeleton.update(STEP, new CreatureContext(map, player, new CreatureOccupancy()));
        double afterFirst = player.getHealth();
        skeleton.update(STEP, new CreatureContext(map, player, new CreatureOccupancy()));

        assertEquals(start - skeleton.getAttackDamage(), afterFirst, 1e-9);
        assertEquals(afterFirst, player.getHealth(), 1e-9, "the cooldown blocks the second strike");
    }

    @Test
    void skeletonCannotStrikeFromFarAway() {
        TileMap map = grass(40);
        Skeleton skeleton = ChasingSkeleton.at(5, 5);
        Player player = new Player(9, 5);
        double start = player.getHealth();

        skeleton.update(STEP, new CreatureContext(map, player, new CreatureOccupancy()));

        assertEquals(start, player.getHealth(), 1e-9);
    }

    @Test
    void skeletonSurvivesAnUnreachablePlayerWithoutFloodingTheMap() {
        TileMap map = grass(40);
        wallIn(map, 12, 5);
        Skeleton skeleton = ChasingSkeleton.at(5, 5);
        Player player = new Player(12, 5);

        for (int i = 0; i < 300; i++) {
            skeleton.update(STEP, new CreatureContext(map, player, new CreatureOccupancy()));
        }

        assertTrue(skeleton.getCurrentTileX() <= 11);
    }
}

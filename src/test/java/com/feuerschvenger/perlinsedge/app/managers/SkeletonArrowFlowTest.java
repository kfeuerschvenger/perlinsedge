package com.feuerschvenger.perlinsedge.app.managers;

import com.feuerschvenger.perlinsedge.domain.entities.Player;
import com.feuerschvenger.perlinsedge.domain.entities.animals.Rabbit;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.TerrainGrid;
import com.feuerschvenger.perlinsedge.domain.entities.enemies.Skeleton;
import com.feuerschvenger.perlinsedge.domain.entities.items.DroppedItem;
import com.feuerschvenger.perlinsedge.domain.entities.items.ItemType;
import com.feuerschvenger.perlinsedge.domain.strategies.SkeletonAttackStrategy;
import com.feuerschvenger.perlinsedge.domain.world.model.Resource;
import com.feuerschvenger.perlinsedge.domain.world.model.ResourceType;
import com.feuerschvenger.perlinsedge.domain.world.model.TileType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A skeleton in the running world: its arrows reach the player only along a clear line, and it drops arrows. */
class SkeletonArrowFlowTest {

    /** The side of the test map. */
    private static final int SIDE = 16;
    /** The row everything stands on. */
    private static final int LANE = 5;
    /** The column the skeleton stands on. */
    private static final int HOME = 2;
    /** The fixed step of the game, in seconds. */
    private static final double TICK = 1.0 / 60.0;
    /** How many worlds the arrow loot is counted over. */
    private static final int WORLDS = 60;
    /** A damage no creature of the game survives. */
    private static final double LETHAL = 1000.0;

    /** The game state of the test world. */
    private GameStateManager state;
    /** The combat manager that ticks the creatures and the shots. */
    private CombatManager combat;
    /** The skeleton under test. */
    private Skeleton skeleton;

    @BeforeEach
    void setUp() {
        state = newWorld(1L);
        combat = new CombatManager(state);
        skeleton = addSkeleton(state);
    }

    private static GameStateManager newWorld(long seed) {
        final var world = new GameStateManager();
        world.setCurrentMap(TerrainGrid.filled(SIDE, SIDE, TileType.GRASS));
        world.setPlayer(new Player(HOME + 5, LANE));
        world.setWorldSeed(seed);
        return world;
    }

    private static Skeleton addSkeleton(GameStateManager world) {
        final var added = new Skeleton(HOME, LANE);
        world.getCreatures().add(added);
        world.getCreatureOccupancy().sync(added);
        return added;
    }

    private void tickFor(double seconds) {
        for (var elapsed = 0.0; elapsed < seconds; elapsed += TICK) {
            state.incrementGameTime(TICK);
            combat.updateCreatures(TICK);
            combat.updateProjectiles(TICK);
        }
    }

    private static int drops(GameStateManager world, ItemType type) {
        return world.getDroppedItems().stream().filter(drop -> drop.getItemType() == type)
                .mapToInt(DroppedItem::getQuantity).sum();
    }

    @Test
    void aSkeletonWithAClearLineHurtsThePlayerWithItsArrow() {
        final double before = state.getPlayer().getHealth();

        tickFor(1.0);

        assertEquals(before - SkeletonAttackStrategy.ARROW_DAMAGE, state.getPlayer().getHealth(), 1e-9);
        assertTrue(state.getProjectiles().isEmpty());
        assertTrue(state.getDroppedItems().isEmpty(), "the arrow of a monster is lost");
    }

    @Test
    void aSkeletonWithAWallInTheWayNeverHurtsThePlayer() {
        for (var y = LANE - 1; y <= LANE + 1; y++) {
            state.getCurrentMap().getTile(HOME + 2, y).setWorldResource(new Resource(ResourceType.TREE, y));
        }
        final double before = state.getPlayer().getHealth();

        tickFor(0.5);

        assertEquals(before, state.getPlayer().getHealth(), 1e-9);
        assertTrue(state.getProjectiles().isEmpty());
    }

    @Test
    void theArrowOfASkeletonFliesPastACreatureInItsWayAndHurtsOnlyThePlayer() {
        final var rabbit = new Rabbit(HOME + 2, LANE);
        state.getCreatures().add(rabbit);
        state.getCreatureOccupancy().sync(rabbit);
        final double before = state.getPlayer().getHealth();

        tickFor(0.8);

        assertEquals(rabbit.getMaxHealth(), rabbit.getHealth(), 1e-9, "no friendly fire");
        assertEquals(before - SkeletonAttackStrategy.ARROW_DAMAGE, state.getPlayer().getHealth(), 1e-9);
    }

    @Test
    void aSkeletonKeepsShootingEveryCooldownWhileThePlayerStaysInSight() {
        final double before = state.getPlayer().getHealth();

        tickFor(3.2);

        assertEquals(before - 2 * SkeletonAttackStrategy.ARROW_DAMAGE, state.getPlayer().getHealth(), 1e-9);
        assertFalse(skeleton.isDead());
    }

    @Test
    void aSkeletonThatDiesDropsItsBonesAndSometimesArrowsAndNeverMoreThanThree() {
        var withArrows = 0;
        for (var seed = 0L; seed < WORLDS; seed++) {
            final var world = newWorld(seed);
            final var dying = addSkeleton(world);

            new CombatManager(world).damage(dying, LETHAL, world.getPlayer());

            assertTrue(dying.isDead());
            assertTrue(drops(world, ItemType.BONE) >= 2, "bones with seed " + seed);
            assertTrue(drops(world, ItemType.ARROW) <= 3, "at most three arrows with seed " + seed);
            withArrows += drops(world, ItemType.ARROW) > 0 ? 1 : 0;
        }

        assertTrue(withArrows > 0 && withArrows < WORLDS, "arrows drop in some worlds only: " + withArrows);
    }

    @Test
    void theArrowsAWorldDropsFollowFromItsSeed() {
        final var first = newWorld(99L);
        final var second = newWorld(99L);

        new CombatManager(first).damage(addSkeleton(first), LETHAL, first.getPlayer());
        new CombatManager(second).damage(addSkeleton(second), LETHAL, second.getPlayer());

        assertEquals(drops(first, ItemType.ARROW), drops(second, ItemType.ARROW));
    }
}

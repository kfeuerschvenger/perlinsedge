package com.feuerschvenger.perlinsedge.app.managers;

import com.feuerschvenger.perlinsedge.domain.combat.Projectile;
import com.feuerschvenger.perlinsedge.domain.combat.ProjectileProfile;
import com.feuerschvenger.perlinsedge.domain.entities.Player;
import com.feuerschvenger.perlinsedge.domain.entities.animals.Boar;
import com.feuerschvenger.perlinsedge.domain.entities.animals.Rabbit;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Creature;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.TerrainGrid;
import com.feuerschvenger.perlinsedge.domain.entities.enemies.Skeleton;
import com.feuerschvenger.perlinsedge.domain.entities.items.DroppedItem;
import com.feuerschvenger.perlinsedge.domain.entities.items.ItemType;
import com.feuerschvenger.perlinsedge.domain.utils.DamageNumbers;
import com.feuerschvenger.perlinsedge.domain.world.model.Resource;
import com.feuerschvenger.perlinsedge.domain.world.model.ResourceType;
import com.feuerschvenger.perlinsedge.domain.world.model.TileType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The projectile manager: the cap, who a shot hurts, and what the ammunition becomes. */
class ProjectileManagerTest {

    /** The side of the test map. */
    private static final int SIDE = 16;
    /** The seed of the test world. */
    private static final long SEED = 21L;
    /** The fixed step of the game, in seconds. */
    private static final double TICK = 1.0 / 60.0;
    /** The row the test shots fly along. */
    private static final int LANE = 2;
    /** The damage of the test arrows. */
    private static final double DAMAGE = 14.0;
    /** The range of the test arrows. */
    private static final double RANGE = 9.0;
    /** A damage no creature of the game survives. */
    private static final double LETHAL = 1000.0;
    /** The damage of the arrows that only scratch a boar, so it can be hit again and again. */
    private static final double SCRATCH = 0.01;
    /** How many arrows the recovery draws are counted over. */
    private static final int SHOTS = 300;

    /** The game state of the test world. */
    private GameStateManager state;
    /** The combat manager whose damage path the arrows use. */
    private CombatManager combat;
    /** The manager under test. */
    private ProjectileManager manager;

    @BeforeEach
    void setUp() {
        state = newWorld(SEED);
        combat = new CombatManager(state);
        manager = new ProjectileManager(state, combat);
    }

    private static GameStateManager newWorld(long seed) {
        final var world = new GameStateManager();
        world.setCurrentMap(TerrainGrid.filled(SIDE, SIDE, TileType.GRASS));
        world.setPlayer(new Player(SIDE - 2, SIDE - 2));
        world.setWorldSeed(seed);
        return world;
    }

    private static ProjectileProfile playerArrow(double damage) {
        return ProjectileProfile.playerArrow(damage, RANGE, ItemType.STONE);
    }

    private Projectile playerShot(double damage) {
        return new Projectile(state.getPlayer(), 2.0, LANE, 1.0, 0.0, playerArrow(damage));
    }

    private static Projectile monsterShot(double damage) {
        return new Projectile(new Skeleton(2, LANE), 2.0, LANE, 1.0, 0.0, ProjectileProfile.monsterArrow(damage, RANGE));
    }

    private void addCreature(Creature creature) {
        state.getCreatures().add(creature);
        state.getCreatureOccupancy().sync(creature);
    }

    /** Ticks the manager until every shot is gone or ten seconds have passed. */
    private static void flyEverything(ProjectileManager shotManager, GameStateManager world) {
        for (var tick = 0; tick < 600 && !world.getProjectiles().isEmpty(); tick++) {
            shotManager.update(TICK);
        }
    }

    private void flyEverything() {
        flyEverything(manager, state);
    }

    private int stoneOnTheGround() {
        return state.getDroppedItems().stream().filter(d -> d.getItemType() == ItemType.STONE)
                .mapToInt(DroppedItem::getQuantity).sum();
    }

    @Test
    void aShotBeyondTheCapIsRefusedAndTheOnesInFlightStay() {
        for (var i = 0; i < ProjectileManager.MAX_PROJECTILES; i++) {
            assertTrue(manager.launch(playerShot(DAMAGE)), "shot " + i);
        }

        assertFalse(manager.launch(playerShot(DAMAGE)));

        assertEquals(ProjectileManager.MAX_PROJECTILES, state.getProjectiles().size());
    }

    @Test
    void aSlotFreesUpWhenAShotEnds() {
        for (var i = 0; i < ProjectileManager.MAX_PROJECTILES; i++) {
            manager.launch(playerShot(DAMAGE));
        }

        flyEverything();

        assertTrue(state.getProjectiles().isEmpty());
        assertTrue(manager.launch(playerShot(DAMAGE)));
    }

    @Test
    void aPlayerArrowThatKillsACreatureGoesThroughTheSamePathAsAMeleeBlow() {
        final Rabbit rabbit = new Rabbit(6, LANE);
        addCreature(rabbit);
        manager.launch(playerShot(LETHAL));

        flyEverything();

        assertTrue(rabbit.isDead());
        assertFalse(state.getCreatures().contains(rabbit), "the dead creature leaves the world");
        assertNull(state.getCreatureOccupancy().ownerOf(6, LANE), "its tile is let go");
        assertTrue(state.getDroppedItems().stream().anyMatch(d -> d.getItemType() == ItemType.RAW_MEAT),
                "its loot is dropped");
        assertEquals(DamageNumbers.Kind.CREATURE, state.getDamageNumbers().get(0).getKind());
    }

    @Test
    void anArrowThatWoundsACreatureShowsTheDamageAndProvokesIt() {
        final Boar boar = new Boar(6, LANE);
        addCreature(boar);
        manager.launch(playerShot(DAMAGE));

        flyEverything();

        assertEquals(boar.getMaxHealth() - DAMAGE, boar.getHealth(), 1.0e-9);
        assertEquals(1, state.getDamageNumbers().countActive(state.getGameTime()));
        assertTrue(state.getProjectiles().isEmpty());
    }

    @Test
    void aMonsterArrowHurtsThePlayerAndNothingElse() {
        final Rabbit rabbit = new Rabbit(5, LANE);
        addCreature(rabbit);
        state.getPlayer().setPosition(8, LANE);
        manager.launch(monsterShot(6.0));
        final double before = state.getPlayer().getHealth();

        flyEverything();

        assertEquals(before - 6.0, state.getPlayer().getHealth(), 1.0e-9);
        assertEquals(rabbit.getMaxHealth(), rabbit.getHealth(), 1.0e-9, "no friendly fire");
        assertTrue(state.getDroppedItems().isEmpty(), "a monster arrow leaves nothing");
    }

    @Test
    void aMonsterArrowFliesThroughACreatureWithoutHurtingIt() {
        final Boar boar = new Boar(6, LANE);
        addCreature(boar);
        manager.launch(monsterShot(6.0));

        flyEverything();

        assertEquals(boar.getMaxHealth(), boar.getHealth(), 1.0e-9);
        assertEquals(0, state.getDamageNumbers().countActive(state.getGameTime()));
    }

    @Test
    void aPlayerArrowNeverHurtsThePlayer() {
        state.getPlayer().setPosition(4, LANE);
        manager.launch(playerShot(DAMAGE));
        final double before = state.getPlayer().getHealth();

        flyEverything();

        assertEquals(before, state.getPlayer().getHealth(), 1.0e-9);
    }

    @Test
    void aMissedArrowLiesOnTheGroundWhereItStopped() {
        manager.launch(playerShot(DAMAGE));

        flyEverything();

        assertEquals(1, stoneOnTheGround());
        final DroppedItem drop = state.getDroppedItems().get(0);
        assertEquals(LANE, drop.getTileY());
        assertEquals(2 + (int) RANGE, drop.getTileX());
        assertEquals(DroppedItem.DropSource.OTHER, drop.getSource());
    }

    @Test
    void anArrowThatHitsATreeLiesOnTheLastOpenTileBeforeIt() {
        state.getCurrentMap().getTile(6, LANE).setWorldResource(new Resource(ResourceType.TREE, 1L));
        manager.launch(playerShot(DAMAGE));

        flyEverything();

        assertEquals(1, stoneOnTheGround());
        assertEquals(5, state.getDroppedItems().get(0).getTileX());
    }

    @Test
    void missedArrowsOnTheSameTileJoinOnePile() {
        manager.launch(playerShot(DAMAGE));
        manager.launch(playerShot(DAMAGE));

        flyEverything();

        assertEquals(2, stoneOnTheGround());
        assertEquals(1, state.getDroppedItems().size());
    }

    @Test
    void anArrowThatEndsOnWaterIsLost() {
        for (var x = 9; x < SIDE; x++) {
            state.getCurrentMap().getTile(x, LANE).setType(TileType.SHALLOW_WATER);
        }
        manager.launch(playerShot(DAMAGE));

        flyEverything();

        assertTrue(state.getProjectiles().isEmpty());
        assertEquals(0, stoneOnTheGround());
    }

    @Test
    void anArrowFliesOverWaterAndLiesOnTheGroundBeyond() {
        for (var x = 4; x < 8; x++) {
            state.getCurrentMap().getTile(x, LANE).setType(TileType.DEEP_WATER);
        }
        manager.launch(playerShot(DAMAGE));

        flyEverything();

        assertEquals(1, stoneOnTheGround());
        assertEquals(2 + (int) RANGE, state.getDroppedItems().get(0).getTileX());
    }

    /** Hits a boar again and again with arrows that only scratch it and counts the ammunition that comes back. */
    private static int recoveredAfterManyHits(long seed) {
        final GameStateManager world = newWorld(seed);
        final ProjectileManager shots = new ProjectileManager(world, new CombatManager(world));
        final Boar boar = new Boar(6, LANE);
        world.getCreatures().add(boar);
        world.getCreatureOccupancy().sync(boar);
        for (var i = 0; i < SHOTS; i++) {
            shots.launch(new Projectile(world.getPlayer(), 2.0, LANE, 1.0, 0.0, playerArrow(SCRATCH)));
            flyEverything(shots, world);
        }
        assertFalse(boar.isDead());
        return world.getDroppedItems().stream().mapToInt(DroppedItem::getQuantity).sum();
    }

    @Test
    void aboutAThirdOfTheArrowsThatHitComeBack() {
        final int recovered = recoveredAfterManyHits(SEED);

        assertTrue(recovered > SHOTS * 0.2 && recovered < SHOTS * 0.4, "recovered " + recovered + " of " + SHOTS);
    }

    @Test
    void theArrowsThatComeBackFollowFromTheSeedOfTheWorld() {
        assertEquals(recoveredAfterManyHits(SEED), recoveredAfterManyHits(SEED));
    }

    @Test
    void clearingForgetsTheShotsInFlight() {
        manager.launch(playerShot(DAMAGE));
        manager.launch(monsterShot(DAMAGE));

        manager.clear();

        assertTrue(state.getProjectiles().isEmpty());
    }

    @Test
    void aStepWithNoPlayerOrNoMapChangesNothing() {
        manager.launch(playerShot(DAMAGE));
        state.setPlayer(null);
        manager.update(TICK);
        state.setPlayer(new Player(1, 1));
        state.setCurrentMap(null);
        manager.update(TICK);

        assertEquals(1, state.getProjectiles().size());
    }

    @Test
    void aShotThatIsStillFlyingStaysInTheWorld() {
        final Projectile shot = playerShot(DAMAGE);
        manager.launch(shot);

        manager.update(TICK);

        assertEquals(1, state.getProjectiles().size());
        assertFalse(shot.isDone());
    }
}

package com.feuerschvenger.perlinsedge.app.managers;

import com.feuerschvenger.perlinsedge.config.RecipeManager;
import com.feuerschvenger.perlinsedge.domain.combat.Projectile;
import com.feuerschvenger.perlinsedge.domain.entities.Player;
import com.feuerschvenger.perlinsedge.domain.entities.animals.Boar;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.TerrainGrid;
import com.feuerschvenger.perlinsedge.domain.entities.items.DroppedItem;
import com.feuerschvenger.perlinsedge.domain.entities.items.Item;
import com.feuerschvenger.perlinsedge.domain.entities.items.ItemType;
import com.feuerschvenger.perlinsedge.domain.entities.items.ToolStats;
import com.feuerschvenger.perlinsedge.domain.world.model.Resource;
import com.feuerschvenger.perlinsedge.domain.world.model.ResourceType;
import com.feuerschvenger.perlinsedge.domain.world.model.TileMap;
import com.feuerschvenger.perlinsedge.domain.world.model.TileType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A click on a creature with the bow in hand: it shoots when it can, walks into place when it cannot. */
class BowFlowTest {

    /** The side of the test map. */
    private static final int SIDE = 12;
    /** The row the player and the targets stand on. */
    private static final int LANE = 5;
    /** The fixed step of the game, in seconds. */
    private static final double STEP = 1.0 / 60.0;
    /** The arrows the player starts with. */
    private static final int ARROWS = 10;
    /** The most ticks a test runs while it waits for something. */
    private static final int LIMIT = 900;

    /** The game state of the test world. */
    private GameStateManager state;
    /** The combat manager the clicks shoot through, and whose shots the test flies. */
    private CombatManager combat;
    /** The manager under test. */
    private InteractionManager interactions;
    /** The player, who holds the bow in the first hotbar slot. */
    private Player player;
    /** What the game told the player. */
    private final List<String> hints = new ArrayList<>();

    @BeforeEach
    void setUp() {
        state = new GameStateManager();
        state.setCurrentMap(TerrainGrid.filled(SIDE, SIDE, TileType.GRASS));
        player = new Player(0, LANE);
        state.setPlayer(player);
        state.setWorldSeed(7L);
        player.setItemAt(0, new Item(ItemType.BOW, 1));
        player.setItemAt(1, new Item(ItemType.ARROW, ARROWS));
        combat = new CombatManager(state);
        final var containers = new ContainerManager();
        interactions = new InteractionManager(state, new BuildingManager(state, new RecipeManager(), containers),
                new ResourceManager(state, hints::add), combat, containers,
                InteractionManager.OpenViews.containerOnly(() -> { }), hints::add);
    }

    private Boar boarAt(int x, int y) {
        final var boar = new Boar(x, y);
        state.getCreatures().add(boar);
        state.getCreatureOccupancy().sync(boar);
        return boar;
    }

    private int arrows() {
        return player.getItemCount(new Item(ItemType.ARROW, 1));
    }

    private TileMap map() {
        return state.getCurrentMap();
    }

    /** Runs the ticks of the game loop that matter here: the player, the pending click, the shots and the clock. */
    private void tick(int ticks) {
        for (var i = 0; i < ticks; i++) {
            state.incrementGameTime(STEP);
            player.update(STEP);
            interactions.update();
            combat.updateProjectiles(STEP);
        }
    }

    private void tickUntilIdle() {
        for (var i = 0; i < LIMIT && interactions.hasPending(); i++) {
            tick(1);
        }
    }

    private void tickUntilShotsLand() {
        for (var i = 0; i < LIMIT && !state.getProjectiles().isEmpty(); i++) {
            tick(1);
        }
    }

    private int arrowsOnTheGround() {
        return state.getDroppedItems().stream().filter(drop -> drop.getItemType() == ItemType.ARROW)
                .mapToInt(DroppedItem::getQuantity).sum();
    }

    @Test
    void withNoArrowsAClickOnACreatureHintsAndDoesNothingElse() {
        player.setItemAt(1, null);
        final Boar boar = boarAt(4, LANE);

        assertEquals(InteractionManager.Outcome.REFUSED, interactions.interact(4, LANE));

        assertEquals(List.of("No arrows"), hints);
        assertTrue(state.getProjectiles().isEmpty());
        assertFalse(interactions.hasPending());
        assertFalse(player.isMoving());
        assertFalse(player.isAttacking());
        assertEquals(boar.getMaxHealth(), boar.getHealth(), 1e-9);
    }

    @Test
    void aCreatureInRangeAndInSightIsShotAtOnceAndOneArrowIsSpent() {
        boarAt(5, LANE);

        assertEquals(InteractionManager.Outcome.ACCEPTED, interactions.interact(5, LANE));

        assertEquals(1, state.getProjectiles().size());
        assertEquals(ARROWS - 1, arrows());
        assertTrue(player.isAttacking());
        assertFalse(interactions.hasPending());
        assertTrue(hints.isEmpty());
    }

    @Test
    void theArrowFliesToTheCreatureAndHurtsItForTheDamageOfTheBow() {
        final Boar boar = boarAt(5, LANE);
        interactions.interact(5, LANE);

        tickUntilShotsLand();

        assertEquals(boar.getMaxHealth() - ToolStats.BOW_DAMAGE, boar.getHealth(), 1e-9);
        assertTrue(state.getProjectiles().isEmpty());
    }

    @Test
    void aClickDuringTheDrawTimeStaysPendingAndShootsOnceTheBowIsReady() {
        boarAt(5, LANE);
        interactions.interact(5, LANE);

        assertEquals(InteractionManager.Outcome.IGNORED, interactions.interact(5, LANE));

        assertTrue(interactions.hasPending());
        assertEquals(ARROWS - 1, arrows(), "no second arrow while the bow is not drawn");
        tickUntilIdle();
        assertEquals(ARROWS - 2, arrows());
        assertFalse(interactions.hasPending());
    }

    @Test
    void aCreatureOutOfRangeIsWalkedTowardAndShotAsSoonAsItIsInRange() {
        boarAt(SIDE - 1, LANE);

        assertEquals(InteractionManager.Outcome.ACCEPTED, interactions.interact(SIDE - 1, LANE));

        assertTrue(interactions.hasPending());
        assertTrue(player.isMoving());
        assertTrue(state.getProjectiles().isEmpty(), "nothing is shot from out of range");
        assertEquals(ARROWS, arrows());
        tickUntilIdle();
        assertEquals(ARROWS - 1, arrows());
        assertFalse(player.isMoving());
        final double reach = ToolStats.BOW_RANGE_TILES;
        assertTrue(SIDE - 1 - player.getCurrentTileX() <= reach, "shot from within the range of the bow");
        assertTrue(player.getCurrentTileX() >= 1, "the player walked up before shooting");
    }

    @Test
    void aCreatureBehindATreeIsWalkedTowardUntilItIsInSight() {
        map().getTile(3, LANE).setWorldResource(new Resource(ResourceType.TREE, 1L));
        boarAt(6, LANE);

        assertEquals(InteractionManager.Outcome.ACCEPTED, interactions.interact(6, LANE));

        assertTrue(state.getProjectiles().isEmpty(), "the tree is in the way, so nothing is shot");
        assertTrue(interactions.hasPending());
        tickUntilIdle();
        assertEquals(ARROWS - 1, arrows());
    }

    @Test
    void aClickOnTheGroundWithTheBowShootsNothing() {
        boarAt(5, LANE);

        assertEquals(InteractionManager.Outcome.REFUSED, interactions.interact(3, 2));

        assertTrue(state.getProjectiles().isEmpty());
        assertEquals(ARROWS, arrows());
        assertFalse(interactions.hasPending());
    }

    @Test
    void aCreatureThatRunsOutOfTheWayLeavesTheMissedArrowOnTheGround() {
        final Boar boar = boarAt(5, LANE);
        interactions.interact(5, LANE);
        boar.setPosition(5, LANE + 4);
        state.getCreatureOccupancy().sync(boar);

        tickUntilShotsLand();

        assertEquals(boar.getMaxHealth(), boar.getHealth(), 1e-9);
        assertEquals(1, arrowsOnTheGround());
        final DroppedItem drop = state.getDroppedItems().get(0);
        assertEquals(LANE, drop.getTileY());
        assertEquals((int) ToolStats.BOW_RANGE_TILES, drop.getTileX());
    }

    @Test
    void aMissedArrowThatLandsOnWaterIsLost() {
        for (var x = 8; x < SIDE; x++) {
            map().getTile(x, LANE).setType(TileType.SHALLOW_WATER);
        }
        final Boar boar = boarAt(5, LANE);
        interactions.interact(5, LANE);
        boar.setPosition(5, LANE + 4);
        state.getCreatureOccupancy().sync(boar);

        tickUntilShotsLand();

        assertTrue(state.getProjectiles().isEmpty());
        assertEquals(0, arrowsOnTheGround());
    }

    @Test
    void whenTheArrowsRunOutOnTheWayTheWalkEndsWithAHint() {
        boarAt(SIDE - 1, LANE);
        interactions.interact(SIDE - 1, LANE);
        player.setItemAt(1, null);

        tick(1);

        assertFalse(interactions.hasPending());
        assertEquals(List.of("No arrows"), hints);
        tick(30);
        assertFalse(player.isMoving(), "the player stops on the tile it was stepping to");
    }

    @Test
    void aSwordInHandStillSwingsAtACreatureAndNeverShoots() {
        player.setItemAt(0, new Item(ItemType.SWORD, 1));
        final Boar boar = boarAt(1, LANE);

        assertEquals(InteractionManager.Outcome.ACCEPTED, interactions.interact(1, LANE));

        assertEquals(boar.getMaxHealth() - ToolStats.combatDamage(ItemType.SWORD), boar.getHealth(), 1e-9);
        assertTrue(state.getProjectiles().isEmpty());
        assertEquals(ARROWS, arrows());
    }

    @Test
    void theBowAsALauncherFiresThroughTheCombatManagerAndRespectsTheCap() {
        final Boar boar = boarAt(5, LANE);
        final var bow = ToolStats.rangedWeapon(ItemType.BOW).orElseThrow();
        for (var i = 0; i < ProjectileManager.MAX_PROJECTILES; i++) {
            assertTrue(combat.launch(Projectile.aimedAt(player, 5, LANE, bow.projectile())));
        }

        assertEquals(CombatManager.Strike.REFUSED, combat.shootCreature(boar, bow));
        assertEquals(ARROWS, arrows(), "a refused shot spends nothing");
    }
}

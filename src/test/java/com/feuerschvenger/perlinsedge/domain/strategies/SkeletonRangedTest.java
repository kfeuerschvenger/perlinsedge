package com.feuerschvenger.perlinsedge.domain.strategies;

import com.feuerschvenger.perlinsedge.domain.combat.Projectile;
import com.feuerschvenger.perlinsedge.domain.combat.ProjectileProfile;
import com.feuerschvenger.perlinsedge.domain.combat.ProjectileSink;
import com.feuerschvenger.perlinsedge.domain.entities.Player;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.CreatureAction;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.CreatureContext;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.TerrainGrid;
import com.feuerschvenger.perlinsedge.domain.entities.enemies.Skeleton;
import com.feuerschvenger.perlinsedge.domain.entities.items.ItemType;
import com.feuerschvenger.perlinsedge.domain.pathfinding.CreatureOccupancy;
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

/** A skeleton shoots from 2 to 7 tiles with a clear line, holds its ground while it sees the player, and strikes. */
class SkeletonRangedTest {

    /** The side of the test map. */
    private static final int SIDE = 16;
    /** The row everything stands on. */
    private static final int LANE = 5;
    /** The column the skeleton starts on. */
    private static final int HOME = 2;
    /** The fixed step of the game, in seconds. */
    private static final double TICK = 1.0 / 60.0;

    /** The map of the test world. */
    private TileMap map;
    /** The shots the skeleton fired. */
    private final List<Projectile> shots = new ArrayList<>();
    /** Where the skeleton puts its shots: it takes every one. */
    private final ProjectileSink sink = shots::add;

    @BeforeEach
    void setUp() {
        map = TerrainGrid.filled(SIDE, SIDE, TileType.GRASS);
    }

    private CreatureContext contextWithPlayerAt(int tileX) {
        return new CreatureContext(map, new Player(tileX, LANE), new CreatureOccupancy(), sink);
    }

    private static void run(Skeleton skeleton, CreatureContext context, int ticks) {
        for (var i = 0; i < ticks; i++) {
            skeleton.update(TICK, context);
        }
    }

    @Test
    void aSkeletonThatSeesThePlayerInTheShootingBandShootsOneArrowAndStartsItsCooldown() {
        final var skeleton = new Skeleton(HOME, LANE);

        run(skeleton, contextWithPlayerAt(HOME + 4), 1);

        assertEquals(1, shots.size());
        final Projectile arrow = shots.get(0);
        assertEquals(SkeletonAttackStrategy.ARROW_DAMAGE, arrow.damage(), 1e-9);
        assertEquals(1.0, arrow.directionX(), 1e-9, "the arrow flies toward the player");
        assertFalse(skeleton.isReadyToAttack());
        assertEquals(CreatureAction.STRIKE, skeleton.getAction(), "the bow is drawn for the moment after the shot");
    }

    @Test
    void theArrowOfASkeletonIsSixDamageAtNineTilesAPerSecondAndIsNeverRecovered() {
        final var skeleton = new Skeleton(HOME, LANE);
        final CreatureContext context = contextWithPlayerAt(HOME + 4);

        run(skeleton, context, 1);

        final Projectile arrow = shots.get(0);
        assertEquals(6.0, arrow.damage(), 1e-9);
        assertTrue(arrow.distanceLeft() >= SkeletonAttackStrategy.SHOT_MAX_TILES);
        final double fromX = arrow.getX();
        arrow.fly(0.1, context);
        assertEquals(ProjectileProfile.MONSTER_ARROW_SPEED * 0.1, arrow.getX() - fromX, 1e-9);
        final List<ItemType> dropped = new ArrayList<>();
        arrow.recovery().onMiss(dropped::add);
        arrow.recovery().onHit(0.0, dropped::add);
        assertTrue(dropped.isEmpty());
        assertEquals(2.5, skeleton.getAttackCooldown(), 1e-9);
    }

    @Test
    void aSkeletonShootsFromTwoTilesAndFromSevenButNotFromEight() {
        for (final int distance : new int[]{2, 7}) {
            shots.clear();
            run(new Skeleton(HOME, LANE), contextWithPlayerAt(HOME + distance), 1);
            assertEquals(1, shots.size(), "at " + distance + " tiles");
        }

        shots.clear();
        run(new Skeleton(HOME, LANE), contextWithPlayerAt(HOME + 8), 1);

        assertTrue(shots.isEmpty(), "at 8 tiles");
    }

    @Test
    void aTreeBetweenTheSkeletonAndThePlayerStopsTheShot() {
        map.getTile(HOME + 2, LANE).setWorldResource(new Resource(ResourceType.TREE, 1L));
        final var skeleton = new Skeleton(HOME, LANE);
        final CreatureContext context = contextWithPlayerAt(HOME + 4);
        final var attack = new SkeletonAttackStrategy();

        for (var i = 0; i < 120; i++) {
            attack.updateAttack(skeleton, TICK, context);
        }

        assertTrue(shots.isEmpty());
        assertTrue(skeleton.isReadyToAttack());
    }

    @Test
    void theSkeletonShootsAgainOnlyWhenItsCooldownIsOver() {
        final var skeleton = new Skeleton(HOME, LANE);
        final CreatureContext context = contextWithPlayerAt(HOME + 4);

        run(skeleton, context, 120);
        assertEquals(1, shots.size(), "two seconds are less than the cooldown");

        run(skeleton, context, 60);
        assertEquals(2, shots.size(), "the cooldown is over after two and a half seconds");
    }

    @Test
    void aSkeletonNextToThePlayerStillStrikesInMeleeAndShootsNothing() {
        final var skeleton = new Skeleton(HOME, LANE);
        final CreatureContext context = contextWithPlayerAt(HOME + 1);
        final double before = context.player().getHealth();

        run(skeleton, context, 1);

        assertEquals(before - skeleton.getAttackDamage(), context.player().getHealth(), 1e-9);
        assertTrue(shots.isEmpty());
        assertFalse(skeleton.isReadyToAttack());
    }

    @Test
    void aShotTheWorldRefusesSpendsNoCooldown() {
        final var skeleton = new Skeleton(HOME, LANE);
        final var context = new CreatureContext(map, new Player(HOME + 4, LANE), new CreatureOccupancy(),
                ProjectileSink.none());

        run(skeleton, context, 1);

        assertTrue(skeleton.isReadyToAttack());
    }

    @Test
    void aDeadPlayerIsNotShotAt() {
        final CreatureContext context = contextWithPlayerAt(HOME + 4);
        context.player().takeDamage(context.player().getMaxHealth());

        run(new Skeleton(HOME, LANE), context, 60);

        assertTrue(shots.isEmpty());
    }

    @Test
    void theLineOfSightIsWalkedAtMostEveryQuarterOfASecondEvenWhenMovementAndAttackShareIt() {
        final var lookout = new Lookout(SkeletonAttackStrategy.SHOT_MAX_TILES);
        final var skeleton = new Skeleton(HOME, LANE, new SkeletonMovementStrategy(1L, lookout),
                new SkeletonAttackStrategy(lookout));

        run(skeleton, contextWithPlayerAt(HOME + 4), 60);

        assertTrue(lookout.looks() >= 3 && lookout.looks() <= 5, "looks in a second: " + lookout.looks());
    }

    @Test
    void aSkeletonDoesNotWalkTheLineWhileThePlayerIsBeyondItsRange() {
        final var lookout = new Lookout(SkeletonAttackStrategy.SHOT_MAX_TILES);
        final var skeleton = new Skeleton(HOME, LANE, new SkeletonMovementStrategy(1L, lookout),
                new SkeletonAttackStrategy(lookout));

        run(skeleton, contextWithPlayerAt(HOME + 12), 60);

        assertEquals(0, lookout.looks());
        assertFalse(lookout.seesPlayer());
    }

    @Test
    void aSkeletonThatSeesThePlayerWithinSixTilesHoldsItsGround() {
        final var skeleton = new Skeleton(HOME, LANE);
        final CreatureContext context = contextWithPlayerAt(HOME + 5);

        run(skeleton, context, 60);
        final double heldAt = skeleton.getPosX();
        run(skeleton, context, 240);

        assertTrue(heldAt <= HOME + 1, "at most the step in progress was finished before it saw the player");
        assertEquals(heldAt, skeleton.getPosX(), 1e-9, "and it stays where it is");
        assertEquals(LANE, skeleton.getPosY(), 1e-9);
    }

    @Test
    void aSkeletonBeyondSixTilesClosesInUntilItIsWithinSixAndThenHolds() {
        final var skeleton = new Skeleton(HOME, LANE);
        final CreatureContext context = contextWithPlayerAt(HOME + 7);

        run(skeleton, context, 180);
        final double heldAt = skeleton.getPosX();

        run(skeleton, context, 180);

        assertTrue(heldAt > HOME, "it walked toward the player");
        assertTrue(context.player().getCurrentTileX() - heldAt <= SkeletonMovementStrategy.HOLD_TILES + 1,
                "it stopped about six tiles away");
        assertEquals(heldAt, skeleton.getPosX(), 1e-9, "and it stays there");
    }

    @Test
    void aSkeletonThatCannotSeeThePlayerKeepsChasingAsBefore() {
        map.getTile(HOME + 2, LANE).setWorldResource(new Resource(ResourceType.TREE, 1L));
        final var skeleton = new Skeleton(HOME, LANE);

        run(skeleton, contextWithPlayerAt(HOME + 5), 240);

        assertTrue(skeleton.getPosX() != HOME || skeleton.getPosY() != LANE, "it walked around the tree");
    }
}

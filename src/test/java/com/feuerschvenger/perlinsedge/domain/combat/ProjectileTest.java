package com.feuerschvenger.perlinsedge.domain.combat;

import com.feuerschvenger.perlinsedge.domain.entities.Faction;
import com.feuerschvenger.perlinsedge.domain.entities.Player;
import com.feuerschvenger.perlinsedge.domain.entities.animals.Rabbit;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Creature;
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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The flight of a shot over a hand built map: what stops it, what it hits and what it never touches. */
class ProjectileTest {

    /** The side of the test map. */
    private static final int SIDE = 16;
    /** The fixed step of the game, in seconds. */
    private static final double TICK = 1.0 / 60.0;
    /** The damage of the test arrows. */
    private static final double DAMAGE = 14.0;
    /** The range of the test arrows, in tiles. */
    private static final double RANGE = 9.0;
    /** The row the test shots fly along. */
    private static final int LANE = 2;
    /** Precision of the position checks. */
    private static final double EPSILON = 1.0e-9;

    /** The map the shots fly over. */
    private TileMap map;
    /** Which creature holds which tile. */
    private CreatureOccupancy occupancy;
    /** The player, far from every lane. */
    private Player player;
    /** What the shot can see of the world. */
    private CreatureContext world;

    @BeforeEach
    void setUp() {
        map = TerrainGrid.filled(SIDE, SIDE, TileType.GRASS);
        occupancy = new CreatureOccupancy();
        player = new Player(SIDE - 2, SIDE - 2);
        world = new CreatureContext(map, player, occupancy);
    }

    private static ProjectileProfile arrow() {
        return ProjectileProfile.playerArrow(DAMAGE, RANGE, ItemType.WOOD_LOG);
    }

    private void tree(int x, int y) {
        map.getTile(x, y).setWorldResource(new Resource(ResourceType.TREE, 1L));
    }

    /** Puts a creature on a point, as its movement would, and records the tiles it holds. */
    private void place(Creature creature, double posX, double posY) {
        creature.setPosX(posX);
        creature.setPosY(posY);
        final int tileX = (int) Math.round(posX);
        final int tileY = (int) Math.round(posY);
        creature.setCurrentTileX(tileX);
        creature.setCurrentTileY(tileY);
        creature.setTargetTileX(tileX);
        creature.setTargetTileY(tileY);
        occupancy.sync(creature);
    }

    /** Fires a player shot along the lane from a tile toward +x. */
    private Projectile shotAlongTheLane() {
        return new Projectile(player, 2.0, LANE, 1.0, 0.0, arrow());
    }

    /** Flies a shot tick by tick until it is done or it has flown for ten seconds. */
    private void flyUntilDone(Projectile shot) {
        for (var tick = 0; tick < 600 && !shot.isDone(); tick++) {
            shot.fly(TICK, world);
        }
    }

    @Test
    void aShotAdvancesAlongItsUnitDirectionBySpeedTimesTime() {
        final Projectile shot = new Projectile(player, 2.0, 2.0, 3.0, 4.0, arrow());

        shot.fly(TICK, world);

        final double travelled = ProjectileProfile.PLAYER_ARROW_SPEED * TICK;
        assertEquals(2.0 + 0.6 * travelled, shot.getX(), EPSILON);
        assertEquals(2.0 + 0.8 * travelled, shot.getY(), EPSILON);
        assertEquals(1.0, Math.hypot(shot.directionX(), shot.directionY()), EPSILON);
        assertEquals(RANGE - travelled, shot.distanceLeft(), EPSILON);
    }

    @Test
    void theStartOfTheUpdateIsKeptForInterpolation() {
        final Projectile shot = shotAlongTheLane();

        shot.fly(TICK, world);
        final double afterFirst = shot.getX();
        shot.fly(TICK, world);

        assertEquals(afterFirst, shot.getPrevX(), EPSILON);
        assertEquals(LANE, shot.getPrevY(), EPSILON);
        assertEquals((shot.getPrevX() + shot.getX()) / 2.0, shot.getInterpolatedX(0.5), EPSILON);
        assertEquals(shot.getX(), shot.getInterpolatedX(1.0), EPSILON);
    }

    @Test
    void aShotStopsOnTheLastOpenPointBeforeTheFirstBlockingTile() {
        tree(6, LANE);
        tree(9, LANE);
        final Projectile shot = shotAlongTheLane();

        flyUntilDone(shot);

        assertEquals(Projectile.Outcome.BLOCKED, shot.outcome());
        assertEquals(5, shot.tileX());
        assertTrue(shot.getX() < 5.5 && shot.getX() > 5.5 - Projectile.MAX_STEP);
        assertTrue(shot.target().isEmpty());
    }

    @Test
    void aShotThatStartsBesideAWallStopsAtItAndAShotAtTheEdgeOfTheMapIsBlocked() {
        tree(3, LANE);
        final Projectile intoTheTree = shotAlongTheLane();
        final Projectile outOfTheMap = new Projectile(player, 0.0, 0.0, -1.0, 0.0, arrow());

        flyUntilDone(intoTheTree);
        flyUntilDone(outOfTheMap);

        assertEquals(Projectile.Outcome.BLOCKED, intoTheTree.outcome());
        assertEquals(2, intoTheTree.tileX());
        assertEquals(Projectile.Outcome.BLOCKED, outOfTheMap.outcome());
        assertEquals(0, outOfTheMap.tileX());
    }

    @Test
    void aFastShotNeverTunnelsThroughAThinWall() {
        tree(5, LANE);
        final ProjectileProfile bolt = new ProjectileProfile(1000.0, 50.0, DAMAGE, NoAmmoRecovery.INSTANCE);
        final Projectile shot = new Projectile(player, 2.0, LANE, 1.0, 0.0, bolt);

        shot.fly(1.0, world);

        assertEquals(Projectile.Outcome.BLOCKED, shot.outcome());
        assertEquals(4, shot.tileX());
    }

    @Test
    void aShotThatCoversManyTilesInOneUpdateStillHitsACreatureOnTheWay() {
        final Rabbit rabbit = new Rabbit(7, LANE);
        occupancy.sync(rabbit);
        final ProjectileProfile bolt = new ProjectileProfile(1000.0, 50.0, DAMAGE, NoAmmoRecovery.INSTANCE);
        final Projectile shot = new Projectile(player, 2.0, LANE, 1.0, 0.0, bolt);

        shot.fly(1.0, world);

        assertEquals(Projectile.Outcome.HIT, shot.outcome());
        assertSame(rabbit, shot.target().orElseThrow());
    }

    @Test
    void aShotThatFliesItsWholeRangeExpiresWhereItIs() {
        final Projectile shot = shotAlongTheLane();

        flyUntilDone(shot);

        assertEquals(Projectile.Outcome.EXPIRED, shot.outcome());
        assertEquals(2.0 + RANGE, shot.getX(), 1.0e-6);
        assertTrue(shot.isDone());
    }

    @Test
    void aShotThatIsDoneDoesNotMoveAgain() {
        tree(4, LANE);
        final Projectile shot = shotAlongTheLane();
        flyUntilDone(shot);
        final double stoppedAt = shot.getX();

        shot.fly(1.0, world);

        assertEquals(stoppedAt, shot.getX(), EPSILON);
    }

    @Test
    void aShotHitsACreatureThatCrossesItsPath() {
        final Rabbit rabbit = new Rabbit(6, 4);
        place(rabbit, 6.0, 4.0);
        final Projectile shot = shotAlongTheLane();

        for (var tick = 0; tick < 60 && !shot.isDone(); tick++) {
            place(rabbit, 6.0, 4.0 - 0.095 * tick);
            shot.fly(TICK, world);
        }

        assertEquals(Projectile.Outcome.HIT, shot.outcome());
        assertSame(rabbit, shot.target().orElseThrow());
    }

    @Test
    void aShotMissesACreatureThatMovedAwayFromWhereItWasAimed() {
        final Rabbit rabbit = new Rabbit(6, LANE);
        place(rabbit, 6.0, LANE);
        final Projectile shot = shotAlongTheLane();

        for (var tick = 0; tick < 60 && !shot.isDone(); tick++) {
            place(rabbit, 6.0, LANE + 0.1 * tick);
            shot.fly(TICK, world);
        }

        assertEquals(Projectile.Outcome.EXPIRED, shot.outcome());
        assertTrue(shot.target().isEmpty());
    }

    @Test
    void aShotAtTheEdgeOfATileHitsTheNearerOfTwoCreaturesOnTwoTiles() {
        final Rabbit far = new Rabbit(6, LANE);
        final Rabbit near = new Rabbit(5, LANE);
        place(far, 5.6, LANE);
        place(near, 5.45, LANE);
        final Projectile shot = new Projectile(player, 5.5, LANE, 1.0, 0.0, arrow());

        assertSame(near, ShotTargeting.CREATURES.find(shot, world).orElseThrow());
    }

    @Test
    void aShotSeesACreatureOnTheNeighbouringTileAndNotOneBeyondReach() {
        final Rabbit neighbour = new Rabbit(5, LANE);
        final Rabbit distant = new Rabbit(8, LANE);
        place(neighbour, 5.45, LANE);
        place(distant, 7.9, LANE);
        final Projectile shot = new Projectile(player, 5.5, LANE, 1.0, 0.0, arrow());

        assertSame(neighbour, ShotTargeting.CREATURES.find(shot, world).orElseThrow());
        neighbour.handleDeath();
        assertTrue(ShotTargeting.CREATURES.find(shot, world).isEmpty());
    }

    @Test
    void aDeadCreatureIsNotHit() {
        final Rabbit rabbit = new Rabbit(6, LANE);
        place(rabbit, 6.0, LANE);
        rabbit.handleDeath();
        final Projectile shot = shotAlongTheLane();

        flyUntilDone(shot);

        assertTrue(shot.target().isEmpty());
    }

    @Test
    void aShotNeverHitsItsOwnShooter() {
        final Rabbit shooter = new Rabbit(5, LANE);
        place(shooter, 5.0, LANE);
        final Projectile shot = new Projectile(shooter, 5.0, LANE, 1.0, 0.0, arrow());

        assertTrue(shot.isShooter(shooter));
        assertTrue(shot.reaches(shooter));
        assertTrue(ShotTargeting.CREATURES.find(shot, world).isEmpty());
        assertTrue(ShotTargeting.PLAYER_ONLY.find(playerShotAtThePlayer(), world).isEmpty());
    }

    private Projectile playerShotAtThePlayer() {
        return new Projectile(player, player.getPosX(), player.getPosY(), 1.0, 0.0, arrow());
    }

    @Test
    void aMonsterShotNeverHitsACreatureAndPassesThroughIt() {
        final Rabbit rabbit = new Rabbit(6, LANE);
        place(rabbit, 6.0, LANE);
        final Skeleton skeleton = new Skeleton(2, LANE);
        final Projectile shot = new Projectile(skeleton, 2.0, LANE, 1.0, 0.0,
                ProjectileProfile.monsterArrow(6.0, RANGE));

        flyUntilDone(shot);

        assertEquals(Projectile.Outcome.EXPIRED, shot.outcome());
        assertTrue(shot.target().isEmpty());
        assertEquals(Faction.MONSTER, shot.faction());
    }

    @Test
    void aMonsterShotHitsThePlayerWhoStandsInItsPath() {
        player.setPosition(7, LANE);
        final Skeleton skeleton = new Skeleton(2, LANE);
        final Projectile shot = new Projectile(skeleton, 2.0, LANE, 1.0, 0.0,
                ProjectileProfile.monsterArrow(6.0, RANGE));

        flyUntilDone(shot);

        assertEquals(Projectile.Outcome.HIT, shot.outcome());
        assertSame(player, shot.target().orElseThrow());
    }

    @Test
    void aMonsterShotPassesADeadPlayer() {
        player.setPosition(7, LANE);
        player.handleDeath();
        final Skeleton skeleton = new Skeleton(2, LANE);
        final Projectile shot = new Projectile(skeleton, 2.0, LANE, 1.0, 0.0,
                ProjectileProfile.monsterArrow(6.0, RANGE));

        flyUntilDone(shot);

        assertEquals(Projectile.Outcome.EXPIRED, shot.outcome());
    }

    @Test
    void aPlayerShotNeverHitsThePlayerThatFiredIt() {
        player.setPosition(3, LANE);
        final Projectile shot = new Projectile(player, 3.0, LANE, 1.0, 0.0, arrow());

        flyUntilDone(shot);

        assertEquals(Projectile.Outcome.EXPIRED, shot.outcome());
    }

    @ParameterizedTest
    @EnumSource(Faction.class)
    void everyFactionHasATargeting(Faction faction) {
        final ShotTargeting expected = faction == Faction.PLAYER ? ShotTargeting.CREATURES : ShotTargeting.PLAYER_ONLY;

        assertSame(expected, faction.targeting());
    }

    @Test
    void aShotAimedAtAPointLeavesTheShooterTowardIt() {
        final Skeleton skeleton = new Skeleton(2, 2);

        final Projectile shot = Projectile.aimedAt(skeleton, 2.0, 7.0, ProjectileProfile.monsterArrow(6.0, RANGE));

        assertEquals(0.0, shot.directionX(), EPSILON);
        assertEquals(1.0, shot.directionY(), EPSILON);
        assertEquals(2.0, shot.getX(), EPSILON);
        assertEquals(2.0, shot.getY(), EPSILON);
    }

    @Test
    void aShotWithNoDirectionIsRefused() {
        final Skeleton skeleton = new Skeleton(2, 2);
        final ProjectileProfile profile = arrow();

        assertThrows(IllegalArgumentException.class, () -> Projectile.aimedAt(skeleton, 2.0, 2.0, profile));
    }

    @Test
    void theProfilesCarryTheSpeedsOfTheirShooters() {
        assertEquals(12.0, arrow().speed(), EPSILON);
        assertEquals(9.0, ProjectileProfile.monsterArrow(6.0, 7.0).speed(), EPSILON);
        assertEquals(7.0, ProjectileProfile.monsterArrow(6.0, 7.0).range(), EPSILON);
    }

    @Test
    void aProfileWithNoSpeedOrRangeOrNegativeDamageIsRefused() {
        assertThrows(IllegalArgumentException.class,
                () -> new ProjectileProfile(0.0, 1.0, 1.0, NoAmmoRecovery.INSTANCE));
        assertThrows(IllegalArgumentException.class,
                () -> new ProjectileProfile(1.0, 0.0, 1.0, NoAmmoRecovery.INSTANCE));
        assertThrows(IllegalArgumentException.class,
                () -> new ProjectileProfile(1.0, 1.0, -1.0, NoAmmoRecovery.INSTANCE));
    }

    @Test
    void theTileOfAShotIsTheOneWhoseCentreIsNearest() {
        final Projectile shot = new Projectile(player, 2.49, 2.51, 1.0, 0.0, arrow());

        assertEquals(2, shot.tileX());
        assertEquals(3, shot.tileY());
        assertFalse(shot.isDone());
    }

    @ParameterizedTest
    @ValueSource(doubles = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void aShotWithADirectionThatIsNotAFiniteNumberIsRefused(double aim) {
        final var profile = arrow();

        assertThrows(IllegalArgumentException.class, () -> new Projectile(player, 2.0, 2.0, aim, 1.0, profile));
    }

    @Test
    void aShotThatSlipsBetweenTwoBlockersTouchingAtACornerIsStopped() {
        tree(3, 2);
        tree(2, 3);
        final var shot = new Projectile(player, 2.0, 2.0, 1.0, 1.0, arrow());

        flyUntilDone(shot);

        assertEquals(Projectile.Outcome.BLOCKED, shot.outcome());
        assertEquals(2, shot.tileX());
        assertEquals(2, shot.tileY());
    }

    @Test
    void aShotThatClipsTheCornerOfASingleBlockerIsStoppedWhereTheLineOfSightIsBlocked() {
        tree(3, 2);
        final var shot = new Projectile(player, 2.0, 2.0, 1.0, 1.0, arrow());

        flyUntilDone(shot);

        assertFalse(LineOfSight.clear(map, 2, 2, 4, 4));
        assertEquals(Projectile.Outcome.BLOCKED, shot.outcome());
    }

    @Test
    void aShotThatPassesTheCornerOfABlockerByAHairIsStoppedLikeTheLineOfSight() {
        tree(3, 2);
        final var shot = new Projectile(player, 2.0, 2.0, 1.0, 1.0 + 1.0e-12, arrow());

        flyUntilDone(shot);

        assertEquals(Projectile.Outcome.BLOCKED, shot.outcome());
    }

    @Test
    void aShotThatPassesAWholeStepFromTheCornerOfABlockerIsNotStopped() {
        tree(3, 2);
        final var shot = new Projectile(player, 2.0, 2.0, 1.0, 1.1, arrow());

        flyUntilDone(shot);

        assertEquals(Projectile.Outcome.EXPIRED, shot.outcome());
    }

    @Test
    void aCreatureBetweenTwoSamplesOfTheFlightAndNearTheEdgeOfReachIsHit() {
        final var rabbit = new Rabbit(6, LANE);
        place(rabbit, 6.125, LANE + 0.44);
        final var shot = shotAlongTheLane();

        flyUntilDone(shot);

        assertEquals(Projectile.Outcome.HIT, shot.outcome());
        assertSame(rabbit, shot.target().orElseThrow());
    }

    @Test
    void aCreatureJustBeyondReachOfTheLineIsNotHit() {
        final var rabbit = new Rabbit(6, LANE);
        place(rabbit, 6.125, LANE + 0.46);
        final var shot = shotAlongTheLane();

        flyUntilDone(shot);

        assertTrue(shot.target().isEmpty());
    }

    @Test
    void aShotAimedAtATileStopsBeforeItWheneverALineOfSightToItIsBlocked() {
        final int[][] targets = {{8, 5}, {5, 8}, {5, 5}, {8, 2}, {2, 7}, {6, 3}, {9, 5}, {8, 8}};
        for (final int[] target : targets) {
            for (var blockerX = 2; blockerX <= 9; blockerX++) {
                for (var blockerY = 2; blockerY <= 9; blockerY++) {
                    assertStopsBeforeTargetWhenBlocked(target[0], target[1], blockerX, blockerY);
                }
            }
        }
    }

    /** Puts one blocker on a fresh map and checks that the shot at the target stops whenever the line of sight does. */
    private void assertStopsBeforeTargetWhenBlocked(int targetX, int targetY, int blockerX, int blockerY) {
        final boolean isEndTile = blockerX == 2 && blockerY == 2 || blockerX == targetX && blockerY == targetY;
        if (isEndTile) {
            return;
        }
        setUp();
        tree(blockerX, blockerY);
        final var shot = new Projectile(player, 2.0, 2.0, targetX - 2.0, targetY - 2.0, arrow());

        flyUntilDone(shot);

        if (!LineOfSight.clear(map, 2, 2, targetX, targetY)) {
            assertEquals(Projectile.Outcome.BLOCKED, shot.outcome(),
                    "target " + targetX + "," + targetY + " blocker " + blockerX + "," + blockerY);
        }
    }
}

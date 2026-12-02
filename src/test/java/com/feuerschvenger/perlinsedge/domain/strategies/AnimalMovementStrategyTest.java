package com.feuerschvenger.perlinsedge.domain.strategies;

import com.feuerschvenger.perlinsedge.domain.entities.Player;
import com.feuerschvenger.perlinsedge.domain.entities.animals.Duck;
import com.feuerschvenger.perlinsedge.domain.entities.animals.Rabbit;
import com.feuerschvenger.perlinsedge.domain.entities.buildings.BuildingFactory;
import com.feuerschvenger.perlinsedge.domain.entities.buildings.BuildingType;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Animal;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Creature;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.CreatureAction;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.CreatureContext;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Habitat;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Species;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.TerrainGrid;
import com.feuerschvenger.perlinsedge.domain.pathfinding.CreatureOccupancy;
import com.feuerschvenger.perlinsedge.domain.world.model.Resource;
import com.feuerschvenger.perlinsedge.domain.world.model.ResourceType;
import com.feuerschvenger.perlinsedge.domain.world.model.TileMap;
import com.feuerschvenger.perlinsedge.domain.world.model.TileType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Idle, wander and flee of the animals: where they may stand, how far they stray and how they run. */
class AnimalMovementStrategyTest {
    private static final double STEP = 1.0 / 60.0;
    private static final int TEN_MINUTES = 60 * 60 * 10;
    private static final int ONE_SECOND = 60;
    private static final double EPSILON = 1e-9;
    private static final int OPEN_SIDE = 41;
    private static final int HOME = 20;
    private static final int FAR = 0;
    /** The design numbers of the movement, kept here so the tests do not read them from the class. */
    private static final int HOME_RADIUS_TILES = 6;
    private static final int CALM_RADIUS_TILES = 9;
    private static final double CALM_SECONDS = 3.0;

    /** A movement-only animal, so a test picks the strategy and its seed. */
    private static final class TestAnimal extends Animal {
        private TestAnimal(Species species, int x, int y, CreatureMovementStrategy movement) {
            super(x, y, species, movement);
        }
    }

    private static TileMap grass() {
        return TerrainGrid.filled(OPEN_SIDE, OPEN_SIDE, TileType.GRASS);
    }

    private static CreatureContext context(TileMap map, Player player) {
        return new CreatureContext(map, player, new CreatureOccupancy());
    }

    private static Creature rabbitWithSeed(long seed) {
        return new TestAnimal(Species.RABBIT, HOME, HOME, new AnimalMovementStrategy(Species.RABBIT, HOME, HOME, seed));
    }

    private static double distance(Creature creature, Player player) {
        return Math.hypot(creature.getPosX() - player.getCurrentTileX(), creature.getPosY() - player.getCurrentTileY());
    }

    // ------------------------------------------------------------------ wander

    @Test
    void aWanderingRabbitNeverLeavesItsHabitatEvenWhenThePatchIsSmall() {
        final TileMap map = TerrainGrid.filled(OPEN_SIDE, OPEN_SIDE, TileType.BEACH);
        for (int x = HOME - 2; x <= HOME + 2; x++) {
            for (int y = HOME - 2; y <= HOME + 2; y++) {
                map.getTile(x, y).setType(TileType.GRASS);
            }
        }
        final CreatureContext context = context(map, new Player(FAR, FAR));
        final Creature rabbit = new Rabbit(HOME, HOME);
        final Set<Long> visited = new HashSet<>();

        for (int i = 0; i < TEN_MINUTES; i++) {
            rabbit.update(STEP, context);
            assertTrue(Habitat.OPEN_LAND.accepts(map, rabbit.getCurrentTileX(), rabbit.getCurrentTileY()));
            assertTrue(Habitat.OPEN_LAND.accepts(map, rabbit.getTargetTileX(), rabbit.getTargetTileY()));
            visited.add((long) rabbit.getCurrentTileX() * OPEN_SIDE + rabbit.getCurrentTileY());
        }

        assertTrue(visited.size() >= 10, "it does wander over the patch: " + visited.size());
    }

    @Test
    void aWanderingAnimalStaysWithinTheHomeRadiusButDoesWanderAway() {
        final TileMap map = grass();
        final CreatureContext context = context(map, new Player(FAR, FAR));
        final Creature rabbit = new Rabbit(HOME, HOME);
        double farthest = 0;

        for (int i = 0; i < TEN_MINUTES; i++) {
            rabbit.update(STEP, context);
            farthest = Math.max(farthest, Math.hypot(rabbit.getCurrentTileX() - HOME, rabbit.getCurrentTileY() - HOME));
            assertTrue(farthest <= HOME_RADIUS_TILES, "strayed to " + farthest);
        }

        assertTrue(farthest >= 3, "it wandered away from home: " + farthest);
    }

    @Test
    void anAnimalAlwaysWalksTileCentreToTileCentreAndRestsOnACentre() {
        final CreatureContext context = context(grass(), new Player(FAR, FAR));
        final Creature rabbit = new Rabbit(HOME, HOME);
        int atRest = 0;

        for (int i = 0; i < TEN_MINUTES; i++) {
            rabbit.update(STEP, context);
            if (rabbit.reachedPathTarget()) {
                atRest++;
                assertEquals(rabbit.getCurrentTileX(), rabbit.getPosX(), EPSILON);
                assertEquals(rabbit.getCurrentTileY(), rabbit.getPosY(), EPSILON);
            }
        }

        assertTrue(atRest > 0);
    }

    @Test
    void theSameSeedGivesTheSameWalkAndAnotherSeedGivesAnother() {
        final CreatureContext context = context(grass(), new Player(FAR, FAR));
        final Creature first = rabbitWithSeed(5L);
        final Creature again = rabbitWithSeed(5L);
        final Creature other = rabbitWithSeed(6L);
        final CreatureContext contextAgain = context(grass(), new Player(FAR, FAR));
        final CreatureContext contextOther = context(grass(), new Player(FAR, FAR));
        boolean differs = false;

        for (int i = 0; i < TEN_MINUTES / 10; i++) {
            first.update(STEP, context);
            again.update(STEP, contextAgain);
            other.update(STEP, contextOther);
            assertEquals(first.getPosX(), again.getPosX(), 0.0);
            assertEquals(first.getPosY(), again.getPosY(), 0.0);
            differs |= first.getPosX() != other.getPosX() || first.getPosY() != other.getPosY();
        }

        assertTrue(differs, "another seed walks another way");
    }

    @ParameterizedTest
    @EnumSource(value = Species.class, names = {"RABBIT", "BOAR", "DUCK", "FROG"})
    void everySpeciesStaysOnTheTilesOfItsOwnHabitatOnAMixedMap(Species species) {
        final TileType[] kinds = {TileType.GRASS, TileType.SWAMP, TileType.SHALLOW_WATER, TileType.DEEP_WATER,
                TileType.BEACH, TileType.FOREST, TileType.RIVER};
        final TileMap map = TerrainGrid.filled(OPEN_SIDE, OPEN_SIDE, TileType.GRASS);
        final Random random = new Random(3L);
        for (int x = 0; x < OPEN_SIDE; x++) {
            for (int y = 0; y < OPEN_SIDE; y++) {
                map.getTile(x, y).setType(kinds[random.nextInt(kinds.length)]);
            }
        }
        final int[] start = firstTileOf(species.habitat(), map);
        final Creature animal = new TestAnimal(species, start[0], start[1],
                new AnimalMovementStrategy(species, start[0], start[1], 1L));
        final CreatureContext context = context(map, new Player(FAR, FAR));

        for (int i = 0; i < TEN_MINUTES / 10; i++) {
            animal.update(STEP, context);
            assertTrue(species.habitat().accepts(map, animal.getCurrentTileX(), animal.getCurrentTileY()),
                    species + " stands on "
                            + map.getTile(animal.getCurrentTileX(), animal.getCurrentTileY()).getType());
        }
    }

    private static int[] firstTileOf(Habitat habitat, TileMap map) {
        for (int x = HOME; x < OPEN_SIDE; x++) {
            for (int y = HOME; y < OPEN_SIDE; y++) {
                if (habitat.accepts(map, x, y)) {
                    return new int[]{x, y};
                }
            }
        }
        throw new IllegalStateException("the mixed map has no tile for " + habitat);
    }

    @Test
    void animalsNeverShareATile() {
        final TileMap map = TerrainGrid.filled(OPEN_SIDE, OPEN_SIDE, TileType.BEACH);
        for (int x = HOME - 2; x <= HOME + 2; x++) {
            for (int y = HOME - 2; y <= HOME + 2; y++) {
                map.getTile(x, y).setType(TileType.GRASS);
            }
        }
        final CreatureContext context = context(map, new Player(FAR, FAR));
        final List<Creature> rabbits = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            rabbits.add(new Rabbit(HOME - 2 + i % 5, HOME - 2 + i / 5 * 2));
        }

        for (int tick = 0; tick < TEN_MINUTES / 10; tick++) {
            final Set<Long> held = new HashSet<>();
            for (Creature rabbit : rabbits) {
                rabbit.update(STEP, context);
                assertTrue(held.add((long) rabbit.getCurrentTileX() * OPEN_SIDE + rabbit.getCurrentTileY()),
                        "two rabbits on one tile at tick " + tick);
            }
        }
    }

    // ------------------------------------------------------------------ flee

    @Test
    void aRabbitWithThePlayerInsideItsFleeRadiusRunsAndNeverGetsCloserToAStillPlayer() {
        final Player player = new Player(HOME - 2, HOME);
        final CreatureContext context = context(grass(), player);
        final Creature rabbit = new Rabbit(HOME, HOME);
        final double before = distance(rabbit, player);
        double previous = before;

        for (int i = 0; i < ONE_SECOND; i++) {
            rabbit.update(STEP, context);
            final double now = distance(rabbit, player);
            assertTrue(now >= previous - EPSILON, "got closer at tick " + i);
            previous = now;
        }

        assertTrue(previous >= before + 3.0, "ran " + (previous - before) + " tiles away");
        assertTrue(((AnimalMovementStrategy) rabbit.getMovementStrategy()).isFleeing());
    }

    @Test
    void aRabbitRushesWhileItFleesAndNotWhileItRests() {
        final Player player = new Player(HOME - 2, HOME);
        final CreatureContext context = context(grass(), player);
        final Creature rabbit = new Rabbit(HOME, HOME);
        final var movement = rabbit.getMovementStrategy();

        assertFalse(movement.isRushing(), "at rest");
        for (int i = 0; i < ONE_SECOND; i++) {
            rabbit.update(STEP, context);
        }

        assertTrue(movement.isRushing(), "fleeing");
        assertEquals(CreatureAction.RUSH, rabbit.getAction());
    }

    @Test
    void aRabbitFleesAtItsRunPaceNotItsWanderPace() {
        final Player player = new Player(HOME - 2, HOME);
        final Creature rabbit = new Rabbit(HOME, HOME);
        final CreatureContext context = context(grass(), player);
        final double startX = rabbit.getPosX();
        final double startY = rabbit.getPosY();

        for (int i = 0; i < ONE_SECOND; i++) {
            rabbit.update(STEP, context);
        }

        final double walked = Math.hypot(rabbit.getPosX() - startX, rabbit.getPosY() - startY);
        assertEquals(Species.RABBIT.speeds().run(), walked, 0.2);
    }

    @Test
    void aRabbitWithThePlayerBeyondItsFleeRadiusStaysCalm() {
        final Player player = new Player(HOME - 6, HOME);
        final CreatureContext context = context(grass(), player);
        final Creature rabbit = new Rabbit(HOME, HOME);

        for (int i = 0; i < ONE_SECOND; i++) {
            rabbit.update(STEP, context);
        }

        assertFalse(((AnimalMovementStrategy) rabbit.getMovementStrategy()).isFleeing());
        assertEquals(HOME, rabbit.getPosX(), 0.0);
        assertEquals(HOME, rabbit.getPosY(), 0.0);
    }

    @Test
    void aFrogOnlyRunsWhenThePlayerIsWithinThreeTiles() {
        final TileMap map = TerrainGrid.filled(OPEN_SIDE, OPEN_SIDE, TileType.SWAMP);
        final Creature near = new TestAnimal(Species.FROG, HOME, HOME,
                new AnimalMovementStrategy(Species.FROG, HOME, HOME, 1L));
        final Creature far = new TestAnimal(Species.FROG, HOME, HOME,
                new AnimalMovementStrategy(Species.FROG, HOME, HOME, 1L));

        near.update(STEP, context(map, new Player(HOME - 3, HOME)));
        far.update(STEP, context(map, new Player(HOME - 4, HOME)));

        assertTrue(((AnimalMovementStrategy) near.getMovementStrategy()).isFleeing());
        assertFalse(((AnimalMovementStrategy) far.getMovementStrategy()).isFleeing());
    }

    @Test
    void aFleeingAnimalCalmsDownOnceThePlayerStaysBeyondTheCalmRadiusForTheCalmTime() {
        final Player player = new Player(HOME - 2, HOME);
        final CreatureContext context = context(grass(), player);
        final Creature rabbit = new Rabbit(HOME, HOME);
        final AnimalMovementStrategy movement = (AnimalMovementStrategy) rabbit.getMovementStrategy();
        rabbit.update(STEP, context);
        assertTrue(movement.isFleeing(), "precondition: it runs");

        player.setPosition(0, 0);
        final int justBefore = (int) (CALM_SECONDS / STEP) - 2;
        for (int i = 0; i < justBefore; i++) {
            rabbit.update(STEP, context);
        }
        assertTrue(movement.isFleeing(), "still running before the calm time");

        for (int i = 0; i < ONE_SECOND; i++) {
            rabbit.update(STEP, context);
        }
        assertFalse(movement.isFleeing(), "calm after the calm time");
    }

    @Test
    void aPlayerComingBackWithinTheCalmRadiusRestartsTheCalmTime() {
        final Player player = new Player(0, 0);
        final CreatureContext context = context(grass(), player);
        final Creature rabbit = new Rabbit(HOME, HOME);
        final AnimalMovementStrategy movement = (AnimalMovementStrategy) rabbit.getMovementStrategy();
        rabbit.takeDamage(1.0, player);
        final int twoSeconds = 2 * ONE_SECOND;
        for (int i = 0; i < twoSeconds; i++) {
            rabbit.update(STEP, context);
        }
        player.setPosition(rabbit.getCurrentTileX() - CALM_RADIUS_TILES,
                rabbit.getCurrentTileY());

        for (int i = 0; i < twoSeconds; i++) {
            rabbit.update(STEP, context);
        }

        assertTrue(movement.isFleeing(), "the calm time started again");
    }

    @Test
    void aHurtRabbitFleesFromAFarPlayerAndAHurtBoarMovementDoesNot() {
        final Player player = new Player(0, 0);
        final CreatureContext context = context(grass(), player);
        final Creature rabbit = new Rabbit(HOME, HOME);
        final AnimalMovementStrategy rabbitMovement = (AnimalMovementStrategy) rabbit.getMovementStrategy();
        final AnimalMovementStrategy boarMovement = new AnimalMovementStrategy(Species.BOAR, HOME, HOME, 1L);
        final Creature boar = new TestAnimal(Species.BOAR, HOME, HOME, boarMovement);

        rabbit.takeDamage(1.0, player);
        boar.takeDamage(1.0, player);
        boar.update(STEP, context);

        assertTrue(rabbitMovement.isFleeing());
        assertFalse(boarMovement.isFleeing());
    }

    @Test
    void aSpeciesWithNoFleeRadiusNeverFleesEvenWithThePlayerOnTheNextTile() {
        final TileMap map = grass();
        final Player player = new Player(HOME + 1, HOME);
        final CreatureContext context = context(map, player);
        final AnimalMovementStrategy movement = new AnimalMovementStrategy(Species.BOAR, HOME, HOME, 1L);
        final Creature boar = new TestAnimal(Species.BOAR, HOME, HOME, movement);

        for (int i = 0; i < ONE_SECOND; i++) {
            boar.update(STEP, context);
        }

        assertFalse(movement.isFleeing());
    }

    @Test
    void aFleeingAnimalDoesNotCutTheCornerOfABlockedTile() {
        final TileMap map = TerrainGrid.filled(12, 12, TileType.GRASS);
        map.getTile(6, 5).setWorldResource(new Resource(ResourceType.TREE, 1));
        final Creature rabbit = new TestAnimal(Species.RABBIT, 5, 5,
                new AnimalMovementStrategy(Species.RABBIT, 5, 5, 1L));

        rabbit.update(STEP, context(map, new Player(4, 4)));

        // Without the corner rule the farthest neighbour is the diagonal (6, 6), which passes the tree at (6, 5)
        assertEquals(5, rabbit.getTargetTileX());
        assertEquals(6, rabbit.getTargetTileY());
    }

    @Test
    void aFleeingAnimalNeverEntersATreeOrCutsACornerAmongScatteredTrees() {
        final TileMap map = TerrainGrid.filled(30, 30, TileType.GRASS);
        final Random random = new Random(9L);
        for (int x = 0; x < 30; x++) {
            for (int y = 0; y < 30; y++) {
                if (random.nextInt(100) < 18 && (Math.abs(x - 15) > 1 || Math.abs(y - 15) > 1)) {
                    map.getTile(x, y).setWorldResource(new Resource(ResourceType.TREE, 1));
                }
            }
        }
        final Player player = new Player(14, 15);
        final Creature rabbit = new TestAnimal(Species.RABBIT, 15, 15,
                new AnimalMovementStrategy(Species.RABBIT, 15, 15, 1L));
        final CreatureContext context = context(map, player);
        int previousX = 15;
        int previousY = 15;
        int steps = 0;

        for (int i = 0; i < TEN_MINUTES / 10; i++) {
            rabbit.update(STEP, context);
            final int x = rabbit.getCurrentTileX();
            final int y = rabbit.getCurrentTileY();
            assertTrue(Habitat.OPEN_LAND.accepts(map, x, y), "standing on a tree at " + x + "," + y);
            if (x != previousX || y != previousY) {
                steps++;
                if (x != previousX && y != previousY) {
                    assertTrue(Habitat.OPEN_LAND.accepts(map, x, previousY), "cut a corner at " + x + "," + y);
                    assertTrue(Habitat.OPEN_LAND.accepts(map, previousX, y), "cut a corner at " + x + "," + y);
                }
                previousX = x;
                previousY = y;
            }
        }

        assertTrue(steps > 0, "it ran");
    }

    @Test
    void aCorneredAnimalStaysWhereItIs() {
        final TileMap map = TerrainGrid.filled(10, 10, TileType.GRASS);
        final Creature rabbit = new TestAnimal(Species.RABBIT, 0, 0,
                new AnimalMovementStrategy(Species.RABBIT, 0, 0, 1L));
        final CreatureContext context = context(map, new Player(1, 1));

        for (int i = 0; i < 2 * ONE_SECOND; i++) {
            rabbit.update(STEP, context);
        }

        assertEquals(0, rabbit.getPosX(), 0.0);
        assertEquals(0, rabbit.getPosY(), 0.0);
        assertTrue(((AnimalMovementStrategy) rabbit.getMovementStrategy()).isFleeing());
    }

    @Test
    void aCorneredAnimalRunsAgainAsSoonAsAFlightStepOpensUp() {
        final TileMap map = TerrainGrid.filled(10, 10, TileType.GRASS);
        final Player player = new Player(1, 1);
        final Creature rabbit = new TestAnimal(Species.RABBIT, 0, 0,
                new AnimalMovementStrategy(Species.RABBIT, 0, 0, 1L));
        final CreatureContext context = context(map, player);
        for (int i = 0; i < 2 * ONE_SECOND; i++) {
            rabbit.update(STEP, context);
        }
        assertEquals(0, rabbit.getPosY(), 0.0, "precondition: cornered");

        player.setPosition(1, 0);
        for (int i = 0; i < ONE_SECOND; i++) {
            rabbit.update(STEP, context);
        }

        assertTrue(rabbit.getPosY() >= 1, "it ran from the player once a step opened: " + rabbit.getPosY());
    }

    @Test
    void aFleeingAnimalAgainstAWallSlidesAlongItInOneDirectionInsteadOfShaking() {
        final TileMap map = TerrainGrid.filled(30, 10, TileType.GRASS);
        final Creature rabbit = new TestAnimal(Species.RABBIT, 15, 0,
                new AnimalMovementStrategy(Species.RABBIT, 15, 0, 1L));
        final CreatureContext context = context(map, new Player(15, 3));
        double previousX = rabbit.getPosX();

        for (int i = 0; i < 2 * ONE_SECOND; i++) {
            rabbit.update(STEP, context);
            assertTrue(rabbit.getPosX() >= previousX - EPSILON, "turned back at tick " + i);
            assertEquals(0, rabbit.getPosY(), EPSILON);
            previousX = rabbit.getPosX();
        }

        assertTrue(previousX >= 15 + 5, "it ran along the wall: " + previousX);
    }

    @Test
    void aDuckFleesOntoTheWaterWhereThePlayerCannotFollowAndARabbitDoesNot() {
        final TileMap map = TerrainGrid.of(
                "ggggsrggggggg",
                "ggggsrggggggg",
                "ggggsrggggggg",
                "ggggsrggggggg",
                "ggggsrggggggg");
        final Player player = new Player(1, 2);
        final Creature duck = new Duck(3, 2);
        final Creature rabbit = new Rabbit(3, 2);
        final CreatureContext duckContext = context(map, player);
        final CreatureContext rabbitContext = context(map, player);
        boolean duckOnWater = false;
        int rabbitFarthestX = 0;

        for (int i = 0; i < 3 * ONE_SECOND; i++) {
            duck.update(STEP, duckContext);
            rabbit.update(STEP, rabbitContext);
            final var duckTile = map.getTile(duck.getCurrentTileX(), duck.getCurrentTileY());
            if (duckTile.getType().isWater()) {
                duckOnWater = true;
                assertFalse(duckTile.isWalkable(), "the player could follow onto this tile");
            }
            assertTrue(Habitat.WATERSIDE.accepts(map, duck.getCurrentTileX(), duck.getCurrentTileY()));
            rabbitFarthestX = Math.max(rabbitFarthestX, rabbit.getCurrentTileX());
        }

        assertTrue(duckOnWater, "the duck swam");
        assertTrue(duck.getCurrentTileX() >= 6, "the duck crossed to the far bank: " + duck.getCurrentTileX());
        assertTrue(rabbitFarthestX <= 3, "the rabbit stopped at the water: " + rabbitFarthestX);
    }

    @Test
    void aDuckOnTheShoreTakesTheWaterEvenWhenALandTileIsFartherFromThePlayer() {
        final TileMap map = TerrainGrid.of(
                "ggggggg",
                "ggggggg",
                "gggggsg",
                "ggggggg",
                "ggggggg");
        final Player player = new Player(4, 0);
        final Creature duck = new Duck(4, 2);
        assertTrue(Habitat.WATERSIDE.accepts(map, 5, 3), "precondition: the farther land tile is open to the duck");
        assertTrue(Habitat.WATERSIDE.accepts(map, 5, 2), "precondition: the water tile is open to the duck");

        duck.update(STEP, context(map, player));

        assertEquals(5, duck.getTargetTileX(), "it steps to the water, not to the farther land");
        assertEquals(2, duck.getTargetTileY());
    }

    @Test
    void aRabbitOnTheSameShoreTakesTheFarthestTileWhateverItIs() {
        final TileMap map = TerrainGrid.of(
                "ggggggg",
                "ggggggg",
                "gggggsg",
                "ggggggg",
                "ggggggg");
        final Creature rabbit = new TestAnimal(Species.RABBIT, 4, 2,
                new AnimalMovementStrategy(Species.RABBIT, 4, 2, 1L));

        rabbit.update(STEP, context(map, new Player(4, 0)));

        assertEquals(3, rabbit.getTargetTileY(), "it runs straight away from the player");
    }

    @Test
    void aBoarLeftOnASandPatchOutsideItsHabitatWalksBackIntoTheWoodland() {
        final TileMap map = grass();
        for (int x = HOME + 2; x <= HOME + 6; x++) {
            for (int y = HOME - 2; y <= HOME + 2; y++) {
                map.getTile(x, y).setType(TileType.SAND);
            }
        }
        final Creature boar = new TestAnimal(Species.BOAR, HOME + 4, HOME,
                new AnimalMovementStrategy(Species.BOAR, HOME, HOME, 1L));
        final CreatureContext context = context(map, new Player(FAR, FAR));
        assertFalse(Habitat.WOODLAND.accepts(map, boar.getCurrentTileX(), boar.getCurrentTileY()),
                "precondition: it stands on sand");

        for (int i = 0; i < 60 * ONE_SECOND; i++) {
            boar.update(STEP, context);
        }

        assertTrue(Habitat.WOODLAND.accepts(map, boar.getCurrentTileX(), boar.getCurrentTileY()),
                "it is back in the woodland at " + boar.getCurrentTileX() + ", " + boar.getCurrentTileY());
    }

    @Test
    void aStrandedBoarKeepsWanderingOnceItIsBackInTheWoodland() {
        final TileMap map = grass();
        for (int x = HOME + 2; x <= HOME + 6; x++) {
            for (int y = HOME - 2; y <= HOME + 2; y++) {
                map.getTile(x, y).setType(TileType.SAND);
            }
        }
        final Creature boar = new TestAnimal(Species.BOAR, HOME + 4, HOME,
                new AnimalMovementStrategy(Species.BOAR, HOME, HOME, 1L));
        final CreatureContext context = context(map, new Player(FAR, FAR));
        final Set<Long> visited = new HashSet<>();

        for (int i = 0; i < TEN_MINUTES; i++) {
            boar.update(STEP, context);
            visited.add((long) boar.getCurrentTileX() * OPEN_SIDE + boar.getCurrentTileY());
        }

        assertTrue(visited.size() >= 10, "it wandered on: " + visited.size());
        assertTrue(Habitat.WOODLAND.accepts(map, boar.getCurrentTileX(), boar.getCurrentTileY()));
    }

    @Test
    void aBoarOnTheMiddleOfABridgeWalksOffItBackToTheLand() {
        final TileMap map = TerrainGrid.filled(OPEN_SIDE, OPEN_SIDE, TileType.GRASS);
        for (int x = HOME + 3; x <= HOME + 5; x++) {
            for (int y = 0; y < OPEN_SIDE; y++) {
                map.getTile(x, y).setType(TileType.SHALLOW_WATER);
            }
            map.getTile(x, HOME).setFloor(BuildingFactory.create(BuildingType.BRIDGE, x, HOME));
        }
        final Creature boar = new TestAnimal(Species.BOAR, HOME + 4, HOME,
                new AnimalMovementStrategy(Species.BOAR, HOME, HOME, 1L));
        final CreatureContext context = context(map, new Player(FAR, FAR));
        assertFalse(Habitat.WOODLAND.accepts(map, boar.getCurrentTileX(), boar.getCurrentTileY()),
                "precondition: it stands on the bridge");

        for (int i = 0; i < 60 * ONE_SECOND; i++) {
            boar.update(STEP, context);
        }

        assertTrue(Habitat.WOODLAND.accepts(map, boar.getCurrentTileX(), boar.getCurrentTileY()),
                "it left the bridge for the land at " + boar.getCurrentTileX() + ", " + boar.getCurrentTileY());
    }

    @Test
    void aDuckOnAOneTileBridgeOverWaterSwimsBackToTheWater() {
        final TileMap map = TerrainGrid.filled(OPEN_SIDE, OPEN_SIDE, TileType.GRASS);
        for (int x = HOME - 1; x <= HOME + 1; x++) {
            for (int y = HOME - 1; y <= HOME + 1; y++) {
                map.getTile(x, y).setType(TileType.SHALLOW_WATER);
            }
        }
        map.getTile(HOME, HOME).setFloor(BuildingFactory.create(BuildingType.BRIDGE, HOME, HOME));
        final Creature duck = new TestAnimal(Species.DUCK, HOME, HOME,
                new AnimalMovementStrategy(Species.DUCK, HOME, HOME, 1L));
        final CreatureContext context = context(map, new Player(FAR, FAR));

        for (int i = 0; i < 60 * ONE_SECOND; i++) {
            duck.update(STEP, context);
        }

        final var tile = map.getTile(duck.getCurrentTileX(), duck.getCurrentTileY());
        assertTrue(Habitat.WATERSIDE.accepts(map, duck.getCurrentTileX(), duck.getCurrentTileY()),
                "it is back on a tile of its habitat");
        assertFalse(tile.hasFloor(), "it left the bridge");
    }

    @ParameterizedTest
    @EnumSource(value = Species.class, names = {"RABBIT", "BOAR"})
    void anAnimalInsideAnAreaThatWasFlooredWalksOutOfIt(Species species) {
        final TileMap map = grass();
        for (int x = HOME - 1; x <= HOME + 1; x++) {
            for (int y = HOME - 1; y <= HOME + 1; y++) {
                map.getTile(x, y).setFloor(BuildingFactory.create(BuildingType.BRIDGE, x, y));
            }
        }
        final Creature animal = new TestAnimal(species, HOME, HOME,
                new AnimalMovementStrategy(species, HOME, HOME, 1L));
        final CreatureContext context = context(map, new Player(FAR, FAR));

        for (int i = 0; i < 60 * ONE_SECOND; i++) {
            animal.update(STEP, context);
        }

        assertTrue(species.habitat().accepts(map, animal.getCurrentTileX(), animal.getCurrentTileY()),
                species + " is out of the floored area at " + animal.getCurrentTileX() + ", "
                        + animal.getCurrentTileY());
    }

    @Test
    void aRabbitSpawnedOnTheSameTileWithAnotherSpawnIndexWalksAnotherWayAndTheSameIndexRepeatsTheWalk() {
        final Creature first = new Rabbit(HOME, HOME, 0);
        final Creature again = new Rabbit(HOME, HOME, 0);
        final Creature respawn = new Rabbit(HOME, HOME, 1);
        final CreatureContext firstContext = context(grass(), new Player(FAR, FAR));
        final CreatureContext againContext = context(grass(), new Player(FAR, FAR));
        final CreatureContext respawnContext = context(grass(), new Player(FAR, FAR));
        boolean respawnDiffers = false;

        for (int i = 0; i < TEN_MINUTES / 10; i++) {
            first.update(STEP, firstContext);
            again.update(STEP, againContext);
            respawn.update(STEP, respawnContext);
            assertEquals(first.getPosX(), again.getPosX(), 0.0);
            assertEquals(first.getPosY(), again.getPosY(), 0.0);
            respawnDiffers |= first.getPosX() != respawn.getPosX() || first.getPosY() != respawn.getPosY();
        }

        assertTrue(respawnDiffers, "a respawn on the same tile does not repeat the walk");
    }

    @Test
    void aFleeingAnimalNeverStepsOntoTheTileOfThePlayerOrOfAnotherCreature() {
        final TileMap map = grass();
        final Player player = new Player(HOME - 1, HOME);
        final CreatureOccupancy occupancy = new CreatureOccupancy();
        final CreatureContext context = new CreatureContext(map, player, occupancy);
        final Creature blocker = new Rabbit(HOME + 1, HOME);
        final Creature rabbit = new Rabbit(HOME, HOME);
        occupancy.sync(blocker);

        for (int i = 0; i < ONE_SECOND; i++) {
            rabbit.update(STEP, context);
            assertNotEquals(blocker.getCurrentTileX() * OPEN_SIDE + blocker.getCurrentTileY(),
                    rabbit.getCurrentTileX() * OPEN_SIDE + rabbit.getCurrentTileY(), "stepped on the blocker");
            assertFalse(rabbit.getCurrentTileX() == player.getCurrentTileX()
                    && rabbit.getCurrentTileY() == player.getCurrentTileY(), "stepped on the player");
        }
    }
}

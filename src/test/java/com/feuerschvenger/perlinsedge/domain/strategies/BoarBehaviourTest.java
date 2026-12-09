package com.feuerschvenger.perlinsedge.domain.strategies;

import com.feuerschvenger.perlinsedge.domain.entities.Faction;
import com.feuerschvenger.perlinsedge.domain.entities.Player;
import com.feuerschvenger.perlinsedge.domain.entities.animals.Boar;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Creature;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.CreatureContext;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.CreatureFactory;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Species;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.TerrainGrid;
import com.feuerschvenger.perlinsedge.domain.entities.enemies.Slime;
import com.feuerschvenger.perlinsedge.domain.pathfinding.CreatureOccupancy;
import com.feuerschvenger.perlinsedge.domain.world.model.TileMap;
import com.feuerschvenger.perlinsedge.domain.world.model.TileType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The boar ignores the player until it is hurt and then fights back; the other animals never attack. */
class BoarBehaviourTest {
    private static final double STEP = 1.0 / 60.0;
    private static final int ONE_SECOND = 60;
    private static final int SIDE = 120;
    private static final int HOME = 20;

    private final TileMap map = TerrainGrid.filled(SIDE, SIDE, TileType.GRASS);

    private static void run(Creature creature, CreatureContext context, int ticks) {
        for (int i = 0; i < ticks; i++) {
            creature.update(STEP, context);
        }
    }

    private CreatureContext context(Player player) {
        return new CreatureContext(map, player, new CreatureOccupancy());
    }

    @Test
    void aBoarHasTheNumbersOfTheDesignTable() {
        final Boar boar = new Boar(HOME, HOME);

        assertEquals(40.0, boar.getHealth(), 0.0);
        assertEquals(8.0, boar.getAttackDamage(), 0.0);
        assertEquals(1.5, boar.getAttackCooldown(), 0.0);
        assertEquals(Species.BOAR, boar.species());
        assertFalse(boar.isHostile());
    }

    @Test
    void aBoarIgnoresAPlayerStandingNextToItForTenSeconds() {
        final Player player = new Player(HOME + 1, HOME);
        final Boar boar = new Boar(HOME, HOME);
        final double healthBefore = player.getHealth();

        run(boar, context(player), 10 * ONE_SECOND);

        assertEquals(healthBefore, player.getHealth(), 0.0);
        assertFalse(((BoarMovementStrategy) boar.getMovementStrategy()).isChasing());
    }

    @Test
    void aBoarThePlayerWalksPastIsNeverStruck() {
        final Player player = new Player(HOME - 5, HOME);
        final Boar boar = new Boar(HOME, HOME);
        final CreatureContext context = context(player);
        final double healthBefore = player.getHealth();

        for (int i = 0; i < 10 * ONE_SECOND; i++) {
            player.setPosition(HOME - 5 + i / ONE_SECOND, HOME + (i / 20) % 2);
            boar.update(STEP, context);
        }

        assertEquals(healthBefore, player.getHealth(), 0.0);
    }

    @Test
    void aHurtBoarFightsBackAtOnceWhenThePlayerIsNextToIt() {
        final Player player = new Player(HOME + 1, HOME);
        final Boar boar = new Boar(HOME, HOME);
        final CreatureContext context = context(player);
        final double healthBefore = player.getHealth();

        boar.takeDamage(1.0, player);
        run(boar, context, ONE_SECOND / 2);

        assertTrue(((BoarMovementStrategy) boar.getMovementStrategy()).isChasing());
        assertEquals(healthBefore - 8.0, player.getHealth(), 0.0);
    }

    @Test
    void theBoarStrikesAgainOnlyWhenItsCooldownIsOver() {
        final Player player = new Player(HOME + 1, HOME);
        final Boar boar = new Boar(HOME, HOME);
        final CreatureContext context = context(player);
        final double healthBefore = player.getHealth();
        boar.takeDamage(1.0, player);

        run(boar, context, (int) (1.4 * ONE_SECOND));
        assertEquals(healthBefore - 8.0, player.getHealth(), 0.0, "one strike inside the cooldown");

        run(boar, context, ONE_SECOND / 2);
        assertEquals(healthBefore - 16.0, player.getHealth(), 0.0, "the second strike after 1.5 s");
    }

    @Test
    void aBoarHurtFromAFarWalksToThePlayerAndStrikes() {
        final Player player = new Player(HOME + 9, HOME);
        final Boar boar = new Boar(HOME, HOME);
        final CreatureContext context = context(player);
        final double healthBefore = player.getHealth();

        boar.takeDamage(1.0, player);
        run(boar, context, 5 * ONE_SECOND);

        assertTrue(player.getHealth() < healthBefore, "the boar reached the player and hit it");
        assertTrue(Math.abs(boar.getCurrentTileX() - player.getCurrentTileX()) <= 1);
    }

    @Test
    void aBoarHurtWithoutAKnownSourceIsNotProvoked() {
        final Boar boar = new Boar(HOME, HOME);

        boar.takeDamage(1.0);
        boar.takeDamage(1.0, null);

        assertFalse(((BoarMovementStrategy) boar.getMovementStrategy()).isChasing());
    }

    @Test
    void aBoarHurtByAnotherCreatureIsNotProvokedAndOnePlayerHitProvokesIt() {
        final Boar boar = new Boar(HOME, HOME);
        final BoarMovementStrategy movement = (BoarMovementStrategy) boar.getMovementStrategy();

        boar.takeDamage(1.0, new Slime(HOME + 3, HOME));
        assertFalse(movement.isChasing(), "a monster's hit is not the player's blow");

        boar.takeDamage(1.0, new Player(HOME + 3, HOME));
        assertTrue(movement.isChasing(), "the player's blow provokes it");
    }

    @Test
    void aBoarRushesOnlyWhileItChargesAtThePlayer() {
        final Boar boar = new Boar(HOME, HOME);

        assertFalse(boar.getMovementStrategy().isRushing(), "unprovoked");
        boar.takeDamage(1.0, new Player(HOME + 3, HOME));
        assertTrue(boar.getMovementStrategy().isRushing(), "provoked");
    }

    @Test
    void aBoarHurtByAnotherAnimalIsNotProvoked() {
        final Boar boar = new Boar(HOME, HOME);

        boar.takeDamage(1.0, new Boar(HOME + 3, HOME));

        assertFalse(((BoarMovementStrategy) boar.getMovementStrategy()).isChasing(), "wildlife does not provoke");
    }

    @Test
    void everyEntityAnswersTheFactionOfItsKind() {
        assertEquals(Faction.PLAYER, new Player(HOME, HOME).faction());
        assertEquals(Faction.MONSTER, new Slime(HOME, HOME).faction());
        assertEquals(Faction.WILDLIFE, new Boar(HOME, HOME).faction());
    }

    @Test
    void theWanderAndTheChaseOfABoarDrawFromDifferentSeeds() {
        final var movement = (BoarMovementStrategy) new Boar(HOME, HOME, 3).getMovementStrategy();

        assertEquals(SpawnSeed.of(HOME, HOME, 3, SpawnSeed.Purpose.WANDER), movement.wanderSeed());
        assertEquals(SpawnSeed.of(HOME, HOME, 3, SpawnSeed.Purpose.CHASE), movement.chaseSeed());
        assertNotEquals(movement.wanderSeed(), movement.chaseSeed());
    }

    @Test
    void aBoarHitInTheMiddleOfAWanderStepNextToThePlayerFinishesTheStepOnATileCentre() {
        final Player player = new Player(SIDE - 1, SIDE - 1);
        final CreatureOccupancy occupancy = new CreatureOccupancy();
        final CreatureContext context = new CreatureContext(map, player, occupancy);
        final Boar boar = new Boar(HOME, HOME);
        for (int i = 0; i < 60 * ONE_SECOND && boar.reachedPathTarget(); i++) {
            boar.update(STEP, context);
        }
        assertFalse(boar.reachedPathTarget(), "precondition: the boar is between two tiles");
        final int fromX = boar.getCurrentTileX();
        final int fromY = boar.getCurrentTileY();
        final int toX = boar.getTargetTileX();
        final int toY = boar.getTargetTileY();
        // A tile next to both the tile the boar left and the one it walks to, so it has nowhere to go once it arrives
        final boolean diagonal = fromX != toX && fromY != toY;
        if (diagonal) {
            player.setPosition(toX, fromY);
        } else if (fromY == toY) {
            player.setPosition(fromX, fromY + 1);
        } else {
            player.setPosition(fromX + 1, fromY);
        }

        boar.takeDamage(1.0, player);
        run(boar, context, 2 * ONE_SECOND);

        assertTrue(((BoarMovementStrategy) boar.getMovementStrategy()).isChasing());
        assertTrue(boar.reachedPathTarget(), "it does not stay between two tiles");
        assertEquals(toX, boar.getPosX(), 0.0);
        assertEquals(toY, boar.getPosY(), 0.0);
        assertSame(boar, occupancy.ownerOf(toX, toY), "it holds the tile it stands on");
        assertTrue(occupancy.isFreeFor(new Slime(fromX, fromY), fromX, fromY), "it let the tile it left go");
    }

    @Test
    void aBoarGivesUpWhenThePlayerGetsFarAndGoesBackToWandering() {
        final Player player = new Player(HOME + 2, HOME);
        final Boar boar = new Boar(HOME, HOME);
        final CreatureContext context = context(player);
        final BoarMovementStrategy movement = (BoarMovementStrategy) boar.getMovementStrategy();
        boar.takeDamage(1.0, player);
        run(boar, context, ONE_SECOND);
        assertTrue(movement.isChasing(), "precondition: chasing");

        player.setPosition(SIDE - 1, SIDE - 1);
        run(boar, context, 6 * ONE_SECOND);
        assertFalse(movement.isChasing(), "the player is far beyond the leash");

        final int tileX = boar.getCurrentTileX();
        final int tileY = boar.getCurrentTileY();
        boolean wandered = false;
        for (int i = 0; i < 60 * ONE_SECOND && !wandered; i++) {
            boar.update(STEP, context);
            wandered = boar.getCurrentTileX() != tileX || boar.getCurrentTileY() != tileY;
        }
        assertTrue(wandered, "it wanders again once the chase is over");
    }

    @Test
    void aBoarNeverFleesNoMatterHowHardItIsHit() {
        final Player player = new Player(HOME + 1, HOME);
        final Boar boar = new Boar(HOME, HOME);
        final CreatureContext context = context(player);

        boar.takeDamage(5.0, player);
        run(boar, context, ONE_SECOND);

        assertEquals(HOME, boar.getCurrentTileX(), "it holds its ground next to the player");
        assertEquals(HOME, boar.getCurrentTileY());
    }

    @Test
    void aBoarMovementAndAttackAreWiredToEachOther() {
        final Boar boar = new Boar(HOME, HOME);

        assertInstanceOf(BoarMovementStrategy.class, boar.getMovementStrategy());
        assertInstanceOf(BoarAttackStrategy.class, boar.getAttackStrategy());
        assertFalse(boar.getAttackStrategy().canAttack(boar, context(new Player(HOME + 1, HOME))),
                "calm, it cannot attack even next to the player");
    }

    @ParameterizedTest
    @EnumSource(value = Species.class, names = {"RABBIT", "DUCK", "FROG"})
    void aPassiveAnimalNeverAttacksEvenWhenHurtWithThePlayerNextToIt(Species species) {
        final TileMap wet = TerrainGrid.filled(SIDE, SIDE, TileType.SWAMP);
        final Creature animal = CreatureFactory.create(species, HOME, HOME);
        final Player player = new Player(HOME + 1, HOME);
        final CreatureContext context = new CreatureContext(wet, player, new CreatureOccupancy());
        final double healthBefore = player.getHealth();

        animal.takeDamage(1.0, player);
        run(animal, context, 5 * ONE_SECOND);

        assertSame(NoAttack.INSTANCE, animal.getAttackStrategy());
        assertEquals(healthBefore, player.getHealth(), 0.0);
        assertFalse(animal.getAttackStrategy().canAttack(animal, context));
    }
}

package com.feuerschvenger.perlinsedge.app.managers;

import com.feuerschvenger.perlinsedge.domain.entities.Player;
import com.feuerschvenger.perlinsedge.domain.entities.animals.Boar;
import com.feuerschvenger.perlinsedge.domain.entities.animals.Rabbit;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Animal;
import com.feuerschvenger.perlinsedge.domain.entities.items.ItemType;
import com.feuerschvenger.perlinsedge.domain.utils.DamageNumbers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@link CombatManager#damage} is the one path every blow on a creature takes, whoever deals it. */
class CombatDamagePathTest {
    /** The seed of the world the drops follow from. */
    private static final long WORLD_SEED = 9L;
    /** A damage that kills any creature. */
    private static final double LETHAL = 1000.0;
    /** The tile the creatures and the player stand on. */
    private static final int TILE = 5;

    /** The game state of the test world. */
    private GameStateManager state;
    /** The combat manager under test. */
    private CombatManager combat;

    @BeforeEach
    void setUp() {
        state = new GameStateManager();
        state.setWorldSeed(WORLD_SEED);
        state.setPlayer(new Player(TILE, TILE));
        combat = new CombatManager(state);
    }

    private Animal addRabbit() {
        final var rabbit = new Rabbit(TILE, TILE);
        state.getCreatures().add(rabbit);
        state.getCreatureOccupancy().sync(rabbit);
        return rabbit;
    }

    private List<ItemType> droppedTypes() {
        return state.getDroppedItems().stream().map(d -> d.getItem().getType()).toList();
    }

    @Test
    void aBlowFromAnySourceKillsDropsLootAndLetsGoOfTheTile() {
        final var rabbit = addRabbit();

        combat.damage(rabbit, LETHAL, state.getPlayer());

        assertTrue(rabbit.isDead());
        assertFalse(state.getCreatures().contains(rabbit));
        assertNull(state.getCreatureOccupancy().ownerOf(TILE, TILE));
        assertTrue(droppedTypes().contains(ItemType.RAW_MEAT));
        assertEquals(DamageNumbers.Kind.CREATURE, state.getDamageNumbers().get(0).getKind());
    }

    @Test
    void theNumberShowsWhatTheBlowTookOffNotWhatItCouldHaveDone() {
        final var rabbit = addRabbit();
        final double health = rabbit.getHealth();

        combat.damage(rabbit, LETHAL, state.getPlayer());

        assertEquals((int) Math.round(health), state.getDamageNumbers().get(0).getValue());
    }

    @Test
    void aMeleeSwingRunsThroughTheSamePathAsADirectBlow() {
        final var swung = addRabbit();
        combat.strikeCreature(swung);
        final double afterSwing = swung.getHealth();
        final var struck = new Rabbit(TILE, TILE);

        combat.damage(struck, state.getPlayer().getAttackDamage(), state.getPlayer());

        assertEquals(afterSwing, struck.getHealth(), 1.0e-9);
        assertEquals(2, state.getDamageNumbers().countActive(state.getGameTime()));
    }

    @Test
    void aBlowWithNoSourceStillHurtsAndKills() {
        final var rabbit = addRabbit();

        combat.damage(rabbit, LETHAL, null);

        assertTrue(rabbit.isDead());
        assertTrue(droppedTypes().contains(ItemType.RAW_MEAT));
    }

    @Test
    void aCreatureThatIsAlreadyDeadIsNotHurtOrLootedAgain() {
        final var rabbit = addRabbit();
        combat.damage(rabbit, LETHAL, state.getPlayer());
        final int drops = state.getDroppedItems().size();
        final int numbers = state.getDamageNumbers().countActive(state.getGameTime());

        combat.damage(rabbit, LETHAL, state.getPlayer());

        assertEquals(drops, state.getDroppedItems().size());
        assertEquals(numbers, state.getDamageNumbers().countActive(state.getGameTime()));
    }

    @Test
    void aBlowThatDoesNotKillLeavesTheCreatureInTheWorldWithTheHealthItHadLeft() {
        final var boar = new Boar(TILE, TILE);
        state.getCreatures().add(boar);
        state.getCreatureOccupancy().sync(boar);

        combat.damage(boar, 1.0, state.getPlayer());

        assertFalse(boar.isDead());
        assertTrue(state.getCreatures().contains(boar));
        assertEquals(boar.getMaxHealth() - 1.0, boar.getHealth(), 1.0e-9);
    }
}

package com.feuerschvenger.perlinsedge.app.managers;

import com.feuerschvenger.perlinsedge.domain.entities.Player;
import com.feuerschvenger.perlinsedge.domain.entities.animals.Boar;
import com.feuerschvenger.perlinsedge.domain.entities.animals.Rabbit;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Animal;
import com.feuerschvenger.perlinsedge.domain.entities.items.ItemType;
import com.feuerschvenger.perlinsedge.domain.utils.DamageNumbers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Killing an animal drops the meat and leather of its species and shows a creature damage number. */
class AnimalKillTest {
    /** The seed of the world the drops follow from. */
    private static final long WORLD_SEED = 5L;

    /** The game state of the test world. */
    private GameStateManager state;
    /** The combat manager under test. */
    private CombatManager combat;

    @BeforeEach
    void setUp() {
        state = new GameStateManager();
        state.setWorldSeed(WORLD_SEED);
        state.setPlayer(new Player(5, 5));
        combat = new CombatManager(state);
    }

    /** Hits the animal with bare hands until it is dead, waiting out the swing cooldown between blows. */
    private void kill(Animal animal) {
        state.getCreatures().add(animal);
        for (var blow = 0; blow < 100 && !animal.isDead(); blow++) {
            combat.strikeCreature(animal);
            for (var tick = 0; tick < 60; tick++) {
                state.getPlayer().update(1.0 / 60.0);
            }
        }
    }

    @Test
    void aKilledRabbitDropsRawMeat() {
        final var rabbit = new Rabbit(5, 5);

        kill(rabbit);

        assertTrue(rabbit.isDead());
        assertFalse(state.getCreatures().contains(rabbit));
        assertTrue(state.getDroppedItems().stream().anyMatch(d -> d.getItem().getType() == ItemType.RAW_MEAT));
    }

    @Test
    void aKilledBoarDropsMeatAndLeather() {
        final var boar = new Boar(5, 5);

        kill(boar);

        assertTrue(boar.isDead());
        final var types = state.getDroppedItems().stream().map(d -> d.getItem().getType()).toList();
        assertTrue(types.contains(ItemType.RAW_MEAT));
        assertTrue(types.contains(ItemType.LEATHER));
    }

    @Test
    void hittingAnAnimalShowsACreatureDamageNumber() {
        final var rabbit = new Rabbit(5, 5);
        state.getCreatures().add(rabbit);

        combat.strikeCreature(rabbit);

        assertEquals(DamageNumbers.Kind.CREATURE, state.getDamageNumbers().get(0).getKind());
    }
}

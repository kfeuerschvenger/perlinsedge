package com.feuerschvenger.perlinsedge.app.managers;

import com.feuerschvenger.perlinsedge.domain.entities.Player;
import com.feuerschvenger.perlinsedge.domain.entities.enemies.Slime;
import com.feuerschvenger.perlinsedge.domain.entities.items.Item;
import com.feuerschvenger.perlinsedge.domain.entities.items.ItemType;
import com.feuerschvenger.perlinsedge.domain.entities.items.ToolStats;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CombatManagerTest {

    private GameStateManager state;
    private CombatManager combat;
    private Player player;
    private Slime slime;

    @BeforeEach
    void setUp() {
        state = new GameStateManager();
        combat = new CombatManager(state);
        player = new Player(5, 5);
        slime = new Slime(5, 5);
        state.setPlayer(player);
        state.getCreatures().add(slime);
    }

    @Test
    void firstAttackDamagesAnEnemyInRange() {
        double before = slime.getHealth();

        combat.strikeCreature(slime);

        assertEquals(before - player.getAttackDamage(), slime.getHealth(), 1e-9);
    }

    @Test
    void aBareHandDealsTheBaseDamage() {
        double before = slime.getHealth();

        combat.strikeCreature(slime);

        assertEquals(before - ToolStats.HAND_COMBAT_DAMAGE, slime.getHealth(), 1e-9);
    }

    @Test
    void theSwordInHandDealsTwiceTheDamageOfAHand() {
        player.setItemAt(0, new Item(ItemType.SWORD, 1));
        double before = slime.getHealth();

        combat.strikeCreature(slime);

        assertEquals(before - 2 * ToolStats.HAND_COMBAT_DAMAGE, slime.getHealth(), 1e-9);
    }

    @Test
    void theAxeInHandHitsABitHarderThanAHandAndThePickaxeLikeAHand() {
        player.setItemAt(0, new Item(ItemType.AXE, 1));
        double before = slime.getHealth();
        combat.strikeCreature(slime);
        double axeDamage = before - slime.getHealth();

        assertTrue(axeDamage > ToolStats.HAND_COMBAT_DAMAGE && axeDamage < 2 * ToolStats.HAND_COMBAT_DAMAGE);

        for (int i = 0; i < 60; i++) {
            player.update(1.0 / 60.0);
        }
        player.setItemAt(0, new Item(ItemType.PICKAXE, 1));
        double afterAxe = slime.getHealth();
        combat.strikeCreature(slime);
        assertEquals(ToolStats.HAND_COMBAT_DAMAGE, afterAxe - slime.getHealth(), 1e-9);
    }

    @Test
    void aSwordInTheBagButNotInHandDoesNothing() {
        player.setItemAt(12, new Item(ItemType.SWORD, 1));
        double before = slime.getHealth();

        combat.strikeCreature(slime);

        assertEquals(before - ToolStats.HAND_COMBAT_DAMAGE, slime.getHealth(), 1e-9);
    }

    @Test
    void attackingAgainDuringTheCooldownDealsNoDamage() {
        combat.strikeCreature(slime);
        double afterFirst = slime.getHealth();

        combat.strikeCreature(slime);
        combat.strikeCreature(slime);

        assertEquals(afterFirst, slime.getHealth(), 1e-9);
    }

    @Test
    void attackWorksAgainOnceTheCooldownHasPassed() {
        combat.strikeCreature(slime);
        double afterFirst = slime.getHealth();

        for (int i = 0; i < 60; i++) {
            player.update(1.0 / 60.0);
        }
        combat.strikeCreature(slime);

        assertTrue(slime.getHealth() < afterFirst);
    }

    @Test
    void theLootSeedFollowsTheWorldSeedAndTheSameWorldGivesTheSameSequence() {
        state.setWorldSeed(42L);
        final CombatManager other = new CombatManager(state);

        for (int death = 0; death < 5; death++) {
            assertEquals(combat.nextLootSeed(), other.nextLootSeed(), "the death number " + death);
        }
    }

    @Test
    void theLootSeedStepsOnEveryDeathAndAnotherWorldSeedGivesAnotherSequence() {
        state.setWorldSeed(42L);
        final Set<Long> seeds = new HashSet<>();
        final int deaths = 100;
        for (int death = 0; death < deaths; death++) {
            seeds.add(combat.nextLootSeed());
        }
        assertEquals(deaths, seeds.size(), "no two deaths draw from the same seed");

        state.setWorldSeed(43L);
        assertFalse(seeds.contains(new CombatManager(state).nextLootSeed()), "another world draws other quantities");
    }

    @Test
    void noAttackWhilePaused() {
        state.setGamePaused(true);
        double before = slime.getHealth();

        combat.strikeCreature(slime);

        assertEquals(before, slime.getHealth(), 1e-9);
        assertFalse(player.isAttacking());
    }
}

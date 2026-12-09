package com.feuerschvenger.perlinsedge.domain.entities.creatures;

import com.feuerschvenger.perlinsedge.domain.entities.Player;
import com.feuerschvenger.perlinsedge.domain.entities.enemies.Mimic;
import com.feuerschvenger.perlinsedge.domain.entities.enemies.Skeleton;
import com.feuerschvenger.perlinsedge.domain.entities.enemies.Slime;
import com.feuerschvenger.perlinsedge.domain.strategies.AnimalMovementStrategy;
import com.feuerschvenger.perlinsedge.domain.strategies.BoarMovementStrategy;
import com.feuerschvenger.perlinsedge.domain.strategies.NoAttack;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The numbers of each species are one table, and the creatures built from it take their health from it. */
class SpeciesTest {
    private static final double EXACT = 0.0;
    private static final int FAR = 90;

    @ParameterizedTest
    @CsvSource({
            "RABBIT, 8.0, 1.0, 4.5, 5.0, PASSIVE, OPEN_LAND",
            "BOAR, 40.0, 0.8, 3.0, 0.0, DEFENSIVE, WOODLAND",
            "DUCK, 8.0, 0.8, 3.5, 5.0, PASSIVE, WATERSIDE",
            "FROG, 4.0, 0.6, 3.0, 3.0, PASSIVE, WETLAND"
    })
    void eachAnimalHasTheNumbersOfTheDesignTable(Species species, double health, double wander, double run,
                                                 double flee, Temperament temperament, Habitat habitat) {
        assertEquals(health, species.maxHealth(), EXACT);
        assertEquals(wander, species.speeds().wander(), EXACT);
        assertEquals(run, species.speeds().run(), EXACT);
        assertEquals(flee, species.fleeRadiusTiles(), EXACT);
        assertSame(temperament, species.temperament());
        assertSame(habitat, species.habitat());
    }

    @ParameterizedTest
    @CsvSource({"SLIME, 30.0", "SKELETON, 30.0", "MIMIC, 50.0"})
    void theMonstersKeepTheHealthTheyAlwaysHad(Species species, double health) {
        final Creature monster = CreatureFactory.create(species, 1, 1);

        assertEquals(health, species.maxHealth(), EXACT);
        assertEquals(health, monster.getMaxHealth(), EXACT);
        assertSame(Temperament.HOSTILE, species.temperament());
        assertSame(Habitat.ANYWHERE, species.habitat());
    }

    @Test
    void theMonsterClassesReadTheirHealthFromTheTable() {
        assertEquals(Species.SLIME.maxHealth(), new Slime(1, 1).getMaxHealth(), EXACT);
        assertEquals(Species.SKELETON.maxHealth(), new Skeleton(1, 1).getMaxHealth(), EXACT);
        assertEquals(Species.MIMIC.maxHealth(), new Mimic(1, 1).getMaxHealth(), EXACT);
    }

    @ParameterizedTest
    @EnumSource(value = Species.class, names = {"RABBIT", "BOAR", "DUCK", "FROG"})
    void everyAnimalReportsItsSpeciesAndIsNeverHostile(Species species) {
        final Creature animal = CreatureFactory.create(species, 1, 1);

        assertEquals(species, animal.species());
        assertEquals(species.temperament() == Temperament.HOSTILE, animal.isHostile());
        assertEquals(species.maxHealth(), animal.getHealth(), EXACT);
    }

    @Test
    void aSpeciesFleesExactlyWhenItIsPassive() {
        for (Species species : Species.values()) {
            final boolean flees = species.fleeRadiusTiles() > 0;

            assertEquals(species.temperament() == Temperament.PASSIVE, flees, species.name());
        }
    }

    @ParameterizedTest
    @EnumSource(Species.class)
    void theBehaviourOfEverySpeciesMatchesItsTemperament(Species species) {
        final Creature creature = CreatureFactory.create(species, 1, 1);
        final Player player = new Player(FAR, FAR);

        creature.takeDamage(1.0, player);

        switch (species.temperament()) {
            case HOSTILE -> {
                assertTrue(creature.isHostile(), species.name());
                assertEquals(0.0, species.fleeRadiusTiles(), EXACT, species.name());
            }
            case PASSIVE -> {
                final var movement = assertInstanceOf(AnimalMovementStrategy.class, creature.getMovementStrategy());
                assertTrue(movement.isFleeing(), species + " runs when hurt");
                assertTrue(species.fleeRadiusTiles() > 0, species + " has a flee radius");
                assertSame(NoAttack.INSTANCE, creature.getAttackStrategy(), species.name());
            }
            case DEFENSIVE -> {
                final var movement = assertInstanceOf(BoarMovementStrategy.class, creature.getMovementStrategy());
                assertTrue(movement.isChasing(), species + " fights back when hurt");
                assertEquals(0.0, species.fleeRadiusTiles(), EXACT, species.name());
            }
        }
    }

    @Test
    void aSpeedCannotBeNegative() {
        assertThrows(IllegalArgumentException.class, () -> new Speeds(-1.0, 1.0));
        assertThrows(IllegalArgumentException.class, () -> new Speeds(1.0, -0.1));
        assertEquals(0.0, Speeds.NONE.run(), EXACT);
    }
}

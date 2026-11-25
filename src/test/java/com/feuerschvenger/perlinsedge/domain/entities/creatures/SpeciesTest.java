package com.feuerschvenger.perlinsedge.domain.entities.creatures;

import com.feuerschvenger.perlinsedge.domain.entities.enemies.Mimic;
import com.feuerschvenger.perlinsedge.domain.entities.enemies.Skeleton;
import com.feuerschvenger.perlinsedge.domain.entities.enemies.Slime;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** The numbers of each species are one table, and the creatures built from it take their health from it. */
class SpeciesTest {
    private static final double EXACT = 0.0;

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

    @Test
    void aSpeedCannotBeNegative() {
        assertThrows(IllegalArgumentException.class, () -> new Speeds(-1.0, 1.0));
        assertThrows(IllegalArgumentException.class, () -> new Speeds(1.0, -0.1));
        assertEquals(0.0, Speeds.NONE.run(), EXACT);
    }
}

package com.feuerschvenger.perlinsedge.domain.combat;

import com.feuerschvenger.perlinsedge.domain.entities.items.ItemType;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What the two ammunition policies give back when a shot is over. */
class AmmoRecoveryTest {

    /** What a policy offered. */
    private final List<ItemType> offered = new ArrayList<>();

    @Test
    void recoverableAmmoAlwaysComesBackFromAMiss() {
        new RecoverableAmmo(ItemType.STONE).onMiss(offered::add);

        assertEquals(List.of(ItemType.STONE), offered);
    }

    @Test
    void recoverableAmmoComesBackFromAHitOnlyBelowTheChance() {
        final var ammo = new RecoverableAmmo(ItemType.STONE);

        ammo.onHit(RecoverableAmmo.HIT_RECOVERY_CHANCE - 0.01, offered::add);
        ammo.onHit(RecoverableAmmo.HIT_RECOVERY_CHANCE, offered::add);
        ammo.onHit(0.99, offered::add);

        assertEquals(List.of(ItemType.STONE), offered);
    }

    @Test
    void recoverableAmmoSurvivesAboutAThirdOfTheHitsOverAUniformRoll() {
        final var ammo = new RecoverableAmmo(ItemType.STONE);
        final int rolls = 1000;

        for (var i = 0; i < rolls; i++) {
            ammo.onHit((double) i / rolls, offered::add);
        }

        assertEquals((int) (rolls * RecoverableAmmo.HIT_RECOVERY_CHANCE), offered.size());
    }

    @Test
    void ammunitionOfAMonsterNeverComesBack() {
        NoAmmoRecovery.INSTANCE.onMiss(offered::add);
        NoAmmoRecovery.INSTANCE.onHit(0.0, offered::add);

        assertTrue(offered.isEmpty());
    }
}

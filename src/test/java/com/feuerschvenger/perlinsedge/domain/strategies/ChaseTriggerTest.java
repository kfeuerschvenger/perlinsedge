package com.feuerschvenger.perlinsedge.domain.strategies;

import com.feuerschvenger.perlinsedge.config.AppConfig.EnemyConfig.ChaseRange;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What starts a chase: the player coming close for the monsters, only an alert for a creature that fights back. */
class ChaseTriggerTest {
    private static final double STEP = 1.0 / 60.0;
    private static final ChaseRange RANGE = new ChaseRange(6, 12, 4);

    @Test
    void theProximityTriggerStartsWithinTheAggroRangeAndNotBeyondIt() {
        assertTrue(ChaseTrigger.PROXIMITY.startsAt(6, RANGE));
        assertFalse(ChaseTrigger.PROXIMITY.startsAt(6.1, RANGE));
    }

    @Test
    void theProvokedTriggerNeverStartsByProximityNoMatterHowClose() {
        assertFalse(ChaseTrigger.PROVOKED.startsAt(0, RANGE));
        assertFalse(ChaseTrigger.PROVOKED.startsAt(1, RANGE));
    }

    @Test
    void aProvokedLeashStaysCalmWithThePlayerOnTopOfIt() {
        final ChaseLeash leash = new ChaseLeash(RANGE, ChaseTrigger.PROVOKED);

        for (int i = 0; i < 600; i++) {
            assertFalse(leash.update(0, false, STEP));
        }
    }

    @Test
    void anAlertStartsAProvokedChaseThatHoldsForTheLoseTimeWhateverTheDistance() {
        final ChaseLeash leash = new ChaseLeash(RANGE, ChaseTrigger.PROVOKED);

        leash.alert();

        assertTrue(leash.update(20, false, 3.9), "held for the lose time even beyond the leash");
        assertTrue(leash.update(20, false, 0.2), "the last update of the hold");
        assertFalse(leash.update(20, false, STEP), "beyond the leash after the hold it gives up");
    }

    @Test
    void aProvokedChaseGivesUpUnderTheSameLeashRulesAsAnyOther() {
        final ChaseLeash leash = new ChaseLeash(RANGE, ChaseTrigger.PROVOKED);
        leash.alert();
        leash.update(3, false, 4.1);

        assertTrue(leash.update(8, false, 3.9), "outside the aggro range but inside the leash and the lose time");
        assertFalse(leash.update(8, false, 0.2), "the lose time is over");
        assertFalse(leash.update(0, false, STEP), "and a player on top of it does not start a new chase");
    }

    @Test
    void aDeadPlayerEndsAProvokedChase() {
        final ChaseLeash leash = new ChaseLeash(RANGE, ChaseTrigger.PROVOKED);
        leash.alert();

        assertFalse(leash.update(1, true, STEP));
        assertFalse(leash.isChasing());
    }

    @Test
    void theLeashOfTheMonstersStillStartsByProximity() {
        assertTrue(new ChaseLeash(RANGE).update(5, false, STEP));
    }
}

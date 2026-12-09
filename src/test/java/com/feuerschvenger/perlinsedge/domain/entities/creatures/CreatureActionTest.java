package com.feuerschvenger.perlinsedge.domain.entities.creatures;

import com.feuerschvenger.perlinsedge.domain.entities.Player;
import com.feuerschvenger.perlinsedge.domain.pathfinding.CreatureOccupancy;
import com.feuerschvenger.perlinsedge.domain.strategies.CreatureMovementStrategy;
import com.feuerschvenger.perlinsedge.domain.strategies.NoAttack;
import com.feuerschvenger.perlinsedge.domain.world.model.TileType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** What a creature reports about how it looks: its action, its facing and the distance it has walked. */
class CreatureActionTest {

    private static final double STEP = 1.0 / 60.0;
    private static final double EPSILON = 1e-9;
    private static final int SIDE = 21;
    private static final int HOME = 10;
    private static final double COOLDOWN = 2.0;
    private static final double LONG_AFTER_THE_STRIKE = 1.0;
    private static final double SHORT_COOLDOWN = 0.2;

    /** A creature that moves by a step the test chooses, and that hurries when the test says so. */
    private static final class Mover implements CreatureMovementStrategy {
        private double stepX;
        private double stepY;
        private boolean rushing;

        @Override
        public void updateMovement(Creature self, double deltaTime, CreatureContext context) {
            self.setPosX(self.getPosX() + stepX);
            self.setPosY(self.getPosY() + stepY);
        }

        @Override
        public boolean isRushing() {
            return rushing;
        }
    }

    /** An animal with the strategies and the cooldown a test chooses. */
    private static final class TestAnimal extends Animal {
        private TestAnimal(Mover mover, double attackCooldown) {
            super(HOME, HOME, Species.RABBIT, 1.0, attackCooldown, mover, NoAttack.INSTANCE);
        }
    }

    /** A context with its own occupancy, so the creatures of two tests never meet. */
    private static CreatureContext context() {
        return new CreatureContext(TerrainGrid.filled(SIDE, SIDE, TileType.GRASS), new Player(0, 0),
                new CreatureOccupancy());
    }

    @Test
    void aCreatureThatHasNotMovedIsIdleAndFacesDownAndToTheRight() {
        final CreatureContext context = context();
        final TestAnimal animal = new TestAnimal(new Mover(), 0.0);

        animal.update(STEP, context);

        assertEquals(CreatureAction.IDLE, animal.getAction());
        assertEquals(Facing.DOWN_RIGHT, animal.getFacing());
        assertEquals(0.0, animal.getDistanceWalked(), EPSILON);
    }

    @Test
    void aCreatureThatMovesWalksAndFacesTheWayOfItsStep() {
        final CreatureContext context = context();
        final Mover mover = new Mover();
        final TestAnimal animal = new TestAnimal(mover, 0.0);
        mover.stepX = -0.05;

        animal.update(STEP, context);

        assertEquals(CreatureAction.MOVE, animal.getAction());
        assertEquals(Facing.UP_LEFT, animal.getFacing());
        mover.stepX = 0.0;
        mover.stepY = 0.05;
        animal.update(STEP, context);
        assertEquals(Facing.DOWN_LEFT, animal.getFacing());
        mover.stepY = -0.05;
        animal.update(STEP, context);
        assertEquals(Facing.UP_RIGHT, animal.getFacing());
        assertEquals(0.15, animal.getDistanceWalked(), EPSILON);
    }

    @Test
    void aCreatureThatStopsKeepsItsFacingAndStaysInMotionForAMomentBeforeItIdles() {
        final CreatureContext context = context();
        final Mover mover = new Mover();
        final TestAnimal animal = new TestAnimal(mover, 0.0);
        mover.stepY = -0.05;
        animal.update(STEP, context);
        mover.stepY = 0.0;

        animal.update(STEP, context);
        assertEquals(CreatureAction.MOVE, animal.getAction(), "one still tick is not a stop");

        for (int i = 0; i < 20; i++) {
            animal.update(STEP, context);
        }
        assertEquals(CreatureAction.IDLE, animal.getAction());
        assertEquals(Facing.UP_RIGHT, animal.getFacing());
    }

    @Test
    void aCreatureWhoseMovementHurriesRushes() {
        final CreatureContext context = context();
        final Mover mover = new Mover();
        final TestAnimal animal = new TestAnimal(mover, 0.0);
        mover.stepX = 0.1;
        mover.rushing = true;

        animal.update(STEP, context);

        assertEquals(CreatureAction.RUSH, animal.getAction());
    }

    @Test
    void aBlowShowsForAMomentAndThenTheCreatureIsIdleAgain() {
        final TestAnimal animal = new TestAnimal(new Mover(), COOLDOWN);

        animal.resetAttackCooldown();
        assertEquals(CreatureAction.STRIKE, animal.getAction());

        animal.updateAttackCooldown(LONG_AFTER_THE_STRIKE);
        assertEquals(CreatureAction.IDLE, animal.getAction());
    }

    @Test
    void aCooldownShorterThanTheShowTimeShowsTheBlowOnlyWhileItRuns() {
        final TestAnimal animal = new TestAnimal(new Mover(), SHORT_COOLDOWN);

        assertEquals(CreatureAction.IDLE, animal.getAction(), "no blow has been struck yet");

        animal.resetAttackCooldown();
        assertEquals(CreatureAction.STRIKE, animal.getAction());

        animal.updateAttackCooldown(SHORT_COOLDOWN);
        assertEquals(CreatureAction.IDLE, animal.getAction(), "the cooldown is over, so is the blow");
    }

    @Test
    void aCreatureWithNoAttackNeverStrikes() {
        final TestAnimal animal = new TestAnimal(new Mover(), 0.0);

        animal.resetAttackCooldown();

        assertEquals(CreatureAction.IDLE, animal.getAction());
    }
}

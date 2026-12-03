package com.feuerschvenger.perlinsedge.tools;

import com.feuerschvenger.perlinsedge.domain.entities.creatures.Species;
import com.feuerschvenger.perlinsedge.domain.utils.Rgba;
import org.junit.jupiter.api.Test;

import static com.feuerschvenger.perlinsedge.tools.HeroGames.ANCHOR;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The camera of the animated hero: it eases toward what it follows and rests while that stays close. */
class HeroCameraTest {

    /** The seconds of game time of a step of the camera. */
    private static final double STEP = HeroSession.STEP_SECONDS;

    /** How many steps make a few seconds, which is long enough for the camera to come to rest. */
    private static final int SETTLE_STEPS = 400;

    /** The tolerance of the tests, in tiles. */
    private static final double TOLERANCE = 1e-9;

    /** Moves a camera for a number of steps. */
    private static void follow(HeroCamera camera, HeroGame game, int steps) {
        for (var step = 0; step < steps; step++) {
            camera.follow(game, STEP);
        }
    }

    /** The camera stays where it is placed while the player is within the dead zone. */
    @Test
    void theCameraStaysStillWhileThePlayerIsWithinTheDeadZone() {
        final var game = HeroGames.start(stage -> stage.clearGround(2));
        final var camera = new HeroCamera(ANCHOR.x() + HeroCamera.DEAD_ZONE / 2, ANCHOR.y());

        follow(camera, game, SETTLE_STEPS);

        assertEquals(ANCHOR.x() + HeroCamera.DEAD_ZONE / 2, camera.x(), TOLERANCE);
        assertEquals(ANCHOR.y(), camera.y(), TOLERANCE);
    }

    /** The camera goes toward a player that is outside the dead zone and comes to rest at the edge of it. */
    @Test
    void theCameraComesToRestAtTheEdgeOfTheDeadZone() {
        final var game = HeroGames.start(stage -> stage.clearGround(2));
        final var camera = new HeroCamera(ANCHOR.x() + 5, ANCHOR.y());

        follow(camera, game, SETTLE_STEPS);

        final var gap = Math.hypot(game.player().getPosX() - camera.x(), game.player().getPosY() - camera.y());
        assertEquals(HeroCamera.DEAD_ZONE, gap, 0.01);
        assertTrue(camera.x() < ANCHOR.x() + 5, "it moved toward the player");
    }

    /** The camera moves a little at a time, never straight to the target. */
    @Test
    void theCameraEasesInsteadOfJumping() {
        final var game = HeroGames.start(stage -> stage.clearGround(2));
        final var camera = new HeroCamera(ANCHOR.x() + 5, ANCHOR.y());

        camera.follow(game, STEP);

        assertTrue(camera.x() < ANCHOR.x() + 5);
        assertTrue(camera.x() > ANCHOR.x() + 5 - 1.0, "x: " + camera.x());
    }

    /** A creature near the player pulls the camera toward it, so a fight stays in view. */
    @Test
    void aCreatureNearThePlayerPullsTheCameraTowardIt() {
        final var game = HeroGames.start(stage -> stage.clearGround(8).spawn(Species.SLIME, 6, 0,
                Rgba.LIGHT_GREEN));
        final var creature = game.nearestCreature().orElseThrow();
        final var camera = new HeroCamera(ANCHOR.x(), ANCHOR.y());

        follow(camera, game, SETTLE_STEPS);

        assertTrue(camera.x() > ANCHOR.x() + 1.0, "x: " + camera.x());
        assertTrue(Math.hypot(creature.getPosX() - camera.x(), creature.getPosY() - camera.y())
                < game.distanceToPlayer(creature));
    }

    /** A creature too far away is ignored by the camera. */
    @Test
    void aCreatureTooFarAwayIsIgnored() {
        final var game = HeroGames.start(stage -> stage.clearGround(2));
        final var camera = new HeroCamera(ANCHOR.x(), ANCHOR.y());

        follow(camera, game, SETTLE_STEPS);

        assertEquals(ANCHOR.x(), camera.x(), TOLERANCE);
        assertEquals(ANCHOR.y(), camera.y(), TOLERANCE);
    }

    /** The same moves of the camera give the same place. */
    @Test
    void theSameMovesGiveTheSamePlace() {
        final var game = HeroGames.start(stage -> stage.clearGround(2));
        final var first = new HeroCamera(ANCHOR.x() + 4, ANCHOR.y() - 3);
        final var second = new HeroCamera(ANCHOR.x() + 4, ANCHOR.y() - 3);

        follow(first, game, SETTLE_STEPS);
        follow(second, game, SETTLE_STEPS);

        assertEquals(first.x(), second.x(), 0.0);
        assertEquals(first.y(), second.y(), 0.0);
    }
}

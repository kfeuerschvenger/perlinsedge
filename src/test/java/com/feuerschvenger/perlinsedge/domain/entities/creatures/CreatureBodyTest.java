package com.feuerschvenger.perlinsedge.domain.entities.creatures;

import com.feuerschvenger.perlinsedge.domain.entities.Player;
import com.feuerschvenger.perlinsedge.domain.entities.animals.Rabbit;
import com.feuerschvenger.perlinsedge.domain.entities.enemies.Slime;
import com.feuerschvenger.perlinsedge.domain.pathfinding.CreatureOccupancy;
import com.feuerschvenger.perlinsedge.domain.world.model.TileMap;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The still body of the creatures that do not wind up, breathe or hop, and the body of a slime that does all three. */
class CreatureBodyTest {

    private static final double STEP = 1.0 / 60.0;

    private static TileMap grass() {
        final var rows = new String[20];
        Arrays.fill(rows, "g".repeat(30));
        return TerrainGrid.of(rows);
    }

    private static void run(Slime slime, TileMap map, Player player, int ticks) {
        for (int i = 0; i < ticks; i++) {
            slime.update(STEP, new CreatureContext(map, player, new CreatureOccupancy()));
        }
    }

    @Test
    void theStillBodyNeverWindsUpBreathesOrLeavesTheGround() {
        final var body = CreatureBody.still();

        assertEquals(0.0, body.getWindupProgress());
        assertEquals(0.0, body.getBreathPhase());
        assertFalse(body.isJumping());
        assertEquals(0.0, body.getJumpPhase());
    }

    @Test
    void theStillBodyIsOneSharedInstance() {
        assertSame(CreatureBody.still(), CreatureBody.still());
    }

    @Test
    void aCreatureThatGivesItsBodyNothingToDoKeepsTheStillBody() {
        assertSame(CreatureBody.still(), new Rabbit(5, 5, 0).body());
    }

    @Test
    void theBodyOfASlimeBreathesFromItsSpawnTile() {
        final var slime = new Slime(12, 7);

        assertEquals(slime.getBreathPhase(), slime.body().getBreathPhase(), 0.0);
        assertEquals(new Slime(12, 7).body().getBreathPhase(), slime.body().getBreathPhase(), 0.0);
    }

    @Test
    void theBodyOfASlimeWindsUpWithItsStrikeAndRestsWhenTheStrikeIsDone() {
        final var map = grass();
        final var slime = new Slime(5, 5);
        final var player = new Player(6, 5);

        run(slime, map, player, 30);
        assertTrue(slime.body().getWindupProgress() > 0.5, "the squash is under way");
        assertEquals(slime.getAttackStrategy().getWindupProgress(), slime.body().getWindupProgress(), 0.0);

        run(slime, map, player, 12);
        assertEquals(0.0, slime.body().getWindupProgress(), "no squash after the strike");
    }

    @Test
    void theBodyOfASlimeFollowsItsHop() {
        final var map = grass();
        final var slime = new Slime(5, 5);
        final var player = new Player(15, 5);
        final var hop = slime.getMovementStrategy();

        assertFalse(slime.body().isJumping());
        assertEquals(0.0, slime.body().getJumpPhase());
        var sawAir = false;
        for (int i = 0; i < 60 * 10 && !sawAir; i++) {
            run(slime, map, player, 1);
            assertEquals(hop.isJumping(), slime.body().isJumping());
            assertEquals(hop.getJumpPhase(), slime.body().getJumpPhase(), 0.0);
            sawAir = slime.body().isJumping();
        }
        assertTrue(sawAir, "precondition: the slime hops");
        assertTrue(slime.body().getJumpPhase() >= 0.0 && slime.body().getJumpPhase() < 1.0);
    }
}

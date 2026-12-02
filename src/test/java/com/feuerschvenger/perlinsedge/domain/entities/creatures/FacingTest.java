package com.feuerschvenger.perlinsedge.domain.entities.creatures;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** How a step along the map turns into the way a creature looks on screen. */
class FacingTest {

    @Test
    void aStepAlongEachTileAxisPointsToItsOwnScreenCorner() {
        assertEquals(Facing.DOWN_RIGHT, Facing.after(Facing.UP_LEFT, 1, 0));
        assertEquals(Facing.DOWN_LEFT, Facing.after(Facing.UP_LEFT, 0, 1));
        assertEquals(Facing.UP_LEFT, Facing.after(Facing.DOWN_RIGHT, -1, 0));
        assertEquals(Facing.UP_RIGHT, Facing.after(Facing.DOWN_RIGHT, 0, -1));
    }

    @Test
    void aStepAlongATileDiagonalKeepsTheSideItWasLookingTo() {
        // Down the screen: the side does not change
        assertEquals(Facing.DOWN_LEFT, Facing.after(Facing.DOWN_LEFT, 1, 1));
        assertEquals(Facing.DOWN_RIGHT, Facing.after(Facing.UP_RIGHT, 1, 1));
        // Up the screen
        assertEquals(Facing.UP_LEFT, Facing.after(Facing.DOWN_LEFT, -1, -1));
        // Along the screen: the half that looks up or down does not change
        assertEquals(Facing.UP_RIGHT, Facing.after(Facing.UP_LEFT, 1, -1));
        assertEquals(Facing.DOWN_LEFT, Facing.after(Facing.DOWN_RIGHT, -1, 1));
    }

    @Test
    void noStepChangesNothing() {
        for (Facing facing : Facing.values()) {
            assertEquals(facing, Facing.after(facing, 0, 0));
        }
    }

    @Test
    void theBackIsShownWhenLookingUpAndTheMirrorWhenLookingLeft() {
        assertFalse(Facing.DOWN_RIGHT.facesAway());
        assertFalse(Facing.DOWN_RIGHT.facesLeft());
        assertFalse(Facing.DOWN_LEFT.facesAway());
        assertTrue(Facing.DOWN_LEFT.facesLeft());
        assertTrue(Facing.UP_LEFT.facesAway());
        assertTrue(Facing.UP_LEFT.facesLeft());
        assertTrue(Facing.UP_RIGHT.facesAway());
        assertFalse(Facing.UP_RIGHT.facesLeft());
    }
}

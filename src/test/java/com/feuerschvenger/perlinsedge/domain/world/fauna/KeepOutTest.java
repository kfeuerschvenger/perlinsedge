package com.feuerschvenger.perlinsedge.domain.world.fauna;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The keep out disc: closer than the radius is inside, exactly the radius away is allowed. */
class KeepOutTest {
    /** A disc of five tiles around the tile 10, 10. */
    private static final KeepOut DISC = new KeepOut(10, 10, 5.0);

    @Test
    void aTileCloserThanTheRadiusIsInside() {
        assertTrue(DISC.contains(10, 10));
        assertTrue(DISC.contains(13, 13));
    }

    @Test
    void aTileExactlyTheRadiusAwayIsAllowed() {
        assertFalse(DISC.contains(15, 10));
        assertFalse(DISC.contains(10, 5));
    }

    @Test
    void theNoneDiscExcludesNothing() {
        assertFalse(KeepOut.NONE.contains(0, 0));
        assertFalse(KeepOut.NONE.contains(50, 50));
    }
}

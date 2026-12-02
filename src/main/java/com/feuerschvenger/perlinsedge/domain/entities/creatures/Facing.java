package com.feuerschvenger.perlinsedge.domain.entities.creatures;

/**
 * The four diagonal directions a creature can face on screen. The isometric projection turns the map by 45 degrees, so
 * a step along a tile axis points to one of these corners: a step to the larger X heads down and to the right on
 * screen, to the larger Y down and to the left, to the smaller X up and to the left, and to the smaller Y up and to the
 * right. A step along a tile diagonal points straight along a screen axis and keeps the other half of the facing.
 */
public enum Facing {
    /** Down and to the right on screen: the front of the creature, as drawn. */
    DOWN_RIGHT(false, false),
    /** Down and to the left on screen: the front of the creature, mirrored. */
    DOWN_LEFT(false, true),
    /** Up and to the left on screen: the back of the creature, mirrored. */
    UP_LEFT(true, true),
    /** Up and to the right on screen: the back of the creature, as drawn. */
    UP_RIGHT(true, false);

    /**
     * Smallest share of the length of a step that a component along a screen axis must reach to count as a step along
     * that axis. A step within about 4 degrees of a screen axis keeps the other half of the facing, so a creature that
     * heads nearly straight up or down does not flip from side to side with every small wobble of its path.
     */
    private static final double DEAD_ZONE_RATIO = 0.1;

    /** Whether the creature shows its back to the viewer. */
    private final boolean away;
    /** Whether the creature looks to the left of the screen. */
    private final boolean left;

    /**
     * Creates a facing.
     *
     * @param away whether the creature shows its back to the viewer
     * @param left whether the creature looks to the left of the screen
     */
    Facing(boolean away, boolean left) {
        this.away = away;
        this.left = left;
    }

    /** @return true when the creature shows its back to the viewer, which is drawn without its face */
    public boolean facesAway() {
        return away;
    }

    /** @return true when the creature looks to the left of the screen, which is the mirror of the drawn side */
    public boolean facesLeft() {
        return left;
    }

    /**
     * Gives the facing after a step. A component of the step along a screen axis that is too small a share of the step
     * to count keeps that half of the current facing, so a creature that steps along a tile diagonal keeps looking to
     * the same side, and a step that is no step at all changes nothing.
     *
     * @param current the facing before the step
     * @param tileDx  the step along the tile X axis
     * @param tileDy  the step along the tile Y axis
     * @return the facing after the step
     */
    public static Facing after(Facing current, double tileDx, double tileDy) {
        final double screenDx = tileDx - tileDy;
        final double screenDy = tileDx + tileDy;
        final double deadZone = DEAD_ZONE_RATIO * Math.hypot(tileDx, tileDy);
        final boolean toTheLeft = Math.abs(screenDx) > deadZone ? screenDx < 0 : current.left;
        final boolean upwards = Math.abs(screenDy) > deadZone ? screenDy < 0 : current.away;
        return of(upwards, toTheLeft);
    }

    /** Finds the facing that looks up or down and to the left or right. */
    private static Facing of(boolean away, boolean left) {
        if (away) {
            return left ? UP_LEFT : UP_RIGHT;
        }
        return left ? DOWN_LEFT : DOWN_RIGHT;
    }
}

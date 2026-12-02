package com.feuerschvenger.perlinsedge.domain.entities.creatures;

/**
 * The heading of the last step of a creature, as one of the four isometric diagonals. The headings are given in the
 * axes of the isometric view, which turns the map by 45 degrees, so a step along a tile axis points to one of these
 * corners: a step to the larger X heads down and to the right, to the larger Y down and to the left, to the smaller X
 * up and to the left, and to the smaller Y up and to the right. A step along a tile diagonal points straight along a
 * view axis and keeps the other half of the heading.
 */
public enum Facing {
    /** Heading down and to the right. */
    DOWN_RIGHT(false, false),
    /** Heading down and to the left. */
    DOWN_LEFT(false, true),
    /** Heading up and to the left. */
    UP_LEFT(true, true),
    /** Heading up and to the right. */
    UP_RIGHT(true, false);

    /**
     * Smallest share of the length of a step that a component along a view axis must reach to count as a step along
     * that axis. A step within about 4 degrees of a view axis keeps the other half of the facing, so a creature that
     * heads nearly straight up or down does not flip from side to side with every small wobble of its path.
     */
    private static final double DEAD_ZONE_RATIO = 0.1;

    /** Whether the creature heads up along the view axis. */
    private final boolean away;
    /** Whether the creature heads to the left along the view axis. */
    private final boolean left;

    /**
     * Creates a facing.
     *
     * @param away whether the creature heads up along the view axis
     * @param left whether the creature heads to the left along the view axis
     */
    Facing(boolean away, boolean left) {
        this.away = away;
        this.left = left;
    }

    /** @return true when the creature heads up along the view axis, false when it heads down */
    public boolean facesAway() {
        return away;
    }

    /** @return true when the creature heads to the left along the view axis, false when it heads to the right */
    public boolean facesLeft() {
        return left;
    }

    /**
     * Gives the facing after a step. A component of the step along a view axis that is too small a share of the step
     * to count keeps that half of the current facing, so a creature that steps along a tile diagonal keeps heading to
     * the same side, and a step that is no step at all changes nothing.
     *
     * @param current the facing before the step
     * @param tileDx  the step along the tile X axis
     * @param tileDy  the step along the tile Y axis
     * @return the facing after the step
     */
    public static Facing after(Facing current, double tileDx, double tileDy) {
        final double viewDx = tileDx - tileDy;
        final double viewDy = tileDx + tileDy;
        final double deadZone = DEAD_ZONE_RATIO * Math.hypot(tileDx, tileDy);
        final boolean toTheLeft = Math.abs(viewDx) > deadZone ? viewDx < 0 : current.left;
        final boolean upwards = Math.abs(viewDy) > deadZone ? viewDy < 0 : current.away;
        return of(upwards, toTheLeft);
    }

    /** Finds the facing that heads up or down and to the left or right. */
    private static Facing of(boolean away, boolean left) {
        if (away) {
            return left ? UP_LEFT : UP_RIGHT;
        }
        return left ? DOWN_LEFT : DOWN_RIGHT;
    }
}

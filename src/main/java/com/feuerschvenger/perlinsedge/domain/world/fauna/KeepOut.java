package com.feuerschvenger.perlinsedge.domain.world.fauna;

/**
 * A disc of tiles in which nothing spawns, which keeps creatures from appearing next to the player.
 *
 * @param centerX tile column of the centre
 * @param centerY tile row of the centre
 * @param radius  how many tiles from the centre are kept clear; a tile exactly that far away is allowed
 */
public record KeepOut(int centerX, int centerY, double radius) {

    /** A keep out that excludes no tile, for a spawn that has no player to keep away from. */
    public static final KeepOut NONE = new KeepOut(0, 0, 0.0);

    /**
     * Tells whether a tile lies inside the disc.
     *
     * @param x tile column
     * @param y tile row
     * @return true when the tile is closer to the centre than the radius
     */
    public boolean contains(int x, int y) {
        final double dx = (double) x - centerX;
        final double dy = (double) y - centerY;
        return dx * dx + dy * dy < radius * radius;
    }
}

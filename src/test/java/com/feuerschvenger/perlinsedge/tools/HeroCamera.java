package com.feuerschvenger.perlinsedge.tools;

/**
 * The eye of the animated hero: a point of the map the camera is centred on, which eases toward the player instead of
 * jumping, and leans toward the nearest creature so a fight stays in view. It stays still while what it follows is
 * within a few tiles of it, so a player who shuffles about does not scroll the whole view with every step, which also
 * keeps the frames alike and the animation light. It moves by the seconds it is told about and reads no clock, so the
 * same ticks give the same shots.
 */
final class HeroCamera {

    /** The seconds the camera takes to cover most of the way to what it follows. */
    static final double EASE_SECONDS = 0.45;

    /** How far from the player a creature may be, in tiles, for the camera to lean toward it. */
    static final double LEAN_REACH = 9.0;

    /** The share of the way from the player to the creature the camera leans. */
    static final double LEAN_SHARE = 0.5;

    /** How far, in tiles, what the camera follows may stray from its centre before the camera moves. */
    static final double DEAD_ZONE = 1.2;

    /** The column the camera is centred on. */
    private double x;

    /** The row the camera is centred on. */
    private double y;

    /**
     * Places the camera on a point.
     *
     * @param x the column
     * @param y the row
     */
    HeroCamera(double x, double y) {
        this.x = x;
        this.y = y;
    }

    /** @return the column the camera is centred on, which may lie between two tiles */
    double x() {
        return x;
    }

    /** @return the row the camera is centred on, which may lie between two tiles */
    double y() {
        return y;
    }

    /**
     * Moves the camera toward what it follows, the player and a nearby creature, for the seconds of a tick.
     *
     * @param game    the game being followed
     * @param seconds the seconds of game time of the tick
     */
    void follow(HeroGame game, double seconds) {
        final var player = game.player();
        var targetX = player.getPosX();
        var targetY = player.getPosY();
        final var creature = game.nearestCreature().filter(near -> game.distanceToPlayer(near) <= LEAN_REACH);
        if (creature.isPresent()) {
            targetX += (creature.get().getPosX() - targetX) * LEAN_SHARE;
            targetY += (creature.get().getPosY() - targetY) * LEAN_SHARE;
        }
        final var distance = Math.hypot(targetX - x, targetY - y);
        if (distance <= DEAD_ZONE) {
            return;
        }
        // The camera is pulled by how far the target is outside the dead zone, so it comes to rest at the edge of it
        final var pull = (distance - DEAD_ZONE) / distance * (1.0 - Math.exp(-seconds / EASE_SECONDS));
        x += (targetX - x) * pull;
        y += (targetY - y) * pull;
    }
}

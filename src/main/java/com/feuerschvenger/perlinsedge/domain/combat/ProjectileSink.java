package com.feuerschvenger.perlinsedge.domain.combat;

/** Where a shooter puts the shots it fires, so a shooter never knows how the world keeps its projectiles. */
public interface ProjectileSink {

    /**
     * Puts a shot into flight.
     *
     * @param projectile the shot
     * @return true when the shot is in flight, false when the world refused it because it holds too many already
     */
    boolean launch(Projectile projectile);
}

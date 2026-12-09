package com.feuerschvenger.perlinsedge.domain.entities.creatures;

/**
 * The state of the body of a creature that is not about where it is or what it does: how far its strike has wound up,
 * where it is in its breath, and whether it is in the air during a hop. A creature whose body does none of this keeps
 * the still body, {@link #still()}.
 */
public interface CreatureBody {
    /**
     * Gives the body that never winds up, never breathes and never leaves the ground.
     *
     * @return the shared still body
     */
    static CreatureBody still() {
        return StillBody.INSTANCE;
    }

    /**
     * Gives how far the windup that comes before the next strike has gone.
     *
     * @return 0 when the creature is not winding up, rising to 1 at the moment of the strike
     */
    double getWindupProgress();

    /**
     * Gives where in its breath the creature is at clock zero, in breaths.
     *
     * @return the phase, from 0 up to but not including 1
     */
    double getBreathPhase();

    /**
     * Tells whether the creature is in the air during a hop.
     *
     * @return true while the creature is in the air
     */
    boolean isJumping();

    /**
     * Gives how far the hop in the air has gone.
     *
     * @return from 0.0 at take-off to 1.0 at landing, 0.0 on the ground
     */
    double getJumpPhase();
}

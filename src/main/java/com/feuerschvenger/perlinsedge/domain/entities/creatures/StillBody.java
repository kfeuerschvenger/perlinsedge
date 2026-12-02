package com.feuerschvenger.perlinsedge.domain.entities.creatures;

/** The body of a creature that does not wind up, does not breathe and stays on the ground. */
enum StillBody implements CreatureBody {
    /** The one instance, since the body holds no state. */
    INSTANCE;

    /** {@inheritDoc} */
    @Override
    public double getWindupProgress() {
        return 0.0;
    }

    /** {@inheritDoc} */
    @Override
    public double getBreathPhase() {
        return 0.0;
    }

    /** {@inheritDoc} */
    @Override
    public boolean isJumping() {
        return false;
    }

    /** {@inheritDoc} */
    @Override
    public double getJumpPhase() {
        return 0.0;
    }
}

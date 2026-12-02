package com.feuerschvenger.perlinsedge.domain.entities.enemies;

import com.feuerschvenger.perlinsedge.domain.entities.creatures.CreatureBody;
import com.feuerschvenger.perlinsedge.domain.strategies.SlimeAttackStrategy;
import com.feuerschvenger.perlinsedge.domain.strategies.SlimeMovementStrategy;

/**
 * The body of a slime: its windup is the one of its strike, its jump is the hop of its movement, and its breath phase
 * is fixed when it spawns.
 */
final class SlimeBody implements CreatureBody {
    /** The hop of the slime. */
    private final SlimeMovementStrategy movement;
    /** The strike of the slime. */
    private final SlimeAttackStrategy strike;
    /** Where in its breath the slime is at clock zero. */
    private final double breathPhase;

    /**
     * Creates the body of a slime.
     *
     * @param movement    the hop of the slime
     * @param strike      the strike of the slime
     * @param breathPhase where in its breath the slime is at clock zero, from 0 up to but not including 1
     */
    SlimeBody(SlimeMovementStrategy movement, SlimeAttackStrategy strike, double breathPhase) {
        this.movement = movement;
        this.strike = strike;
        this.breathPhase = breathPhase;
    }

    /** {@inheritDoc} */
    @Override
    public double getWindupProgress() {
        return strike.getWindupProgress();
    }

    /** {@inheritDoc} */
    @Override
    public double getBreathPhase() {
        return breathPhase;
    }

    /** {@inheritDoc} */
    @Override
    public boolean isJumping() {
        return movement.isJumping();
    }

    /** {@inheritDoc} */
    @Override
    public double getJumpPhase() {
        return movement.getJumpPhase();
    }
}

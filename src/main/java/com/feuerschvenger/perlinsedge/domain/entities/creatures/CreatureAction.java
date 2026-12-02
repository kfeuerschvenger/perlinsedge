package com.feuerschvenger.perlinsedge.domain.entities.creatures;

/**
 * What a creature is doing right now: still, moving or just struck, whatever the species. The creature answers it from
 * its own state, so a caller never asks which strategy it runs.
 */
public enum CreatureAction {
    /** Standing still. */
    IDLE,
    /** On the move at its ordinary pace: walking, hopping, paddling. */
    MOVE,
    /** On the move at its fastest, which is fleeing or charging. */
    RUSH,
    /** Just struck, for the short moment after the blow. */
    STRIKE
}

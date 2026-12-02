package com.feuerschvenger.perlinsedge.domain.entities.creatures;

/**
 * What a creature is doing right now, as far as how it looks: the one thing a drawing needs to pick a pose, whatever
 * the species. The creature answers it from its own state, so a drawing never asks which strategy it runs.
 */
public enum CreatureAction {
    /** Standing still. */
    IDLE,
    /** On the move at its ordinary pace: walking, hopping, paddling. */
    MOVE,
    /** On the move at its fastest, which is fleeing or charging. */
    RUSH,
    /** Just struck, for the short moment the blow shows. */
    STRIKE
}

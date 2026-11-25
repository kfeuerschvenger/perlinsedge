package com.feuerschvenger.perlinsedge.domain.entities;

/**
 * Marks an entity whose blows provoke an animal that fights back, such as a boar: the animal turns on whoever
 * implements this once hurt by them. A hit from any other source, or from a source that is not known, provokes
 * nothing. Only the player is one today, so a boar answers the player's blows and no other damage.
 */
public interface AnimalProvoker {
}

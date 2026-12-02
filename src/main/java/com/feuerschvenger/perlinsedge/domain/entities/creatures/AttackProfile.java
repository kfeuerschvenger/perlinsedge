package com.feuerschvenger.perlinsedge.domain.entities.creatures;

/**
 * How hard and how often a creature strikes.
 *
 * @param damage   base damage per attack
 * @param cooldown time between attacks, in seconds
 */
public record AttackProfile(double damage, double cooldown) {
}

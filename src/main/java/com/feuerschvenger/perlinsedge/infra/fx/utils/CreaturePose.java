package com.feuerschvenger.perlinsedge.infra.fx.utils;

import com.feuerschvenger.perlinsedge.domain.entities.creatures.Creature;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.CreatureAction;

/**
 * What a sheet needs to pick a row for a creature: what it is doing, which leg of the stride it is on, and whether it
 * stands on water.
 *
 * @param action the action of the creature
 * @param stride 0 or 1, which of the two steps of a walk or a hop is shown
 * @param afloat whether the creature is on a water tile
 */
public record CreaturePose(CreatureAction action, int stride, boolean afloat) {

    /** How many steps a creature takes for each tile it walks, which sets how fast the legs alternate. */
    private static final double STRIDES_PER_TILE = 2.0;

    /** The number of different steps in a stride. */
    private static final int STEPS = 2;

    /**
     * Reads the pose of a creature. The stride follows the distance walked, so the legs keep pace with the ground at
     * every speed and a creature that stands still keeps its step.
     *
     * @param creature the creature
     * @param afloat   whether it is on a water tile
     * @return the pose
     */
    public static CreaturePose of(Creature creature, boolean afloat) {
        final int stride = (int) (creature.getDistanceWalked() * STRIDES_PER_TILE) % STEPS;
        return new CreaturePose(creature.getAction(), stride, afloat);
    }
}

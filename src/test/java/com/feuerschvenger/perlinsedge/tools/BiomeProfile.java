package com.feuerschvenger.perlinsedge.tools;

import java.util.List;

/**
 * What a view should hold to make a map type recognisable: for some features, how much of the view they should fill and
 * how much that matters. A window scores high when its composition is close to the ideal shares, when the ground is not
 * all of one kind and when it does not hang over the edge of the map.
 *
 * @param targets the features the view should show
 */
record BiomeProfile(List<Target> targets) {

    /**
     * The least distance a share can be from its ideal before the feature adds nothing to the score. A feature with a
     * larger ideal tolerates a distance as large as the ideal itself.
     */
    static final double MIN_TOLERANCE = 0.1;

    /** The share of one kind of ground above which a window counts as uniform and is marked down. */
    static final double UNIFORM_LIMIT = 0.85;

    /** How much a fully uniform window is marked down. */
    static final double UNIFORM_PENALTY = 0.5;

    /** How much a window that is entirely beyond the edge of the map is marked down. */
    static final double OUTSIDE_PENALTY = 2.0;

    /** Keeps the list of targets safe from later changes and checks that there is at least one. */
    BiomeProfile {
        if (targets.isEmpty()) {
            throw new IllegalArgumentException("A profile needs at least one target");
        }
        targets = List.copyOf(targets);
    }

    /**
     * Builds a profile from targets.
     *
     * @param targets the features the view should show
     * @return the profile
     */
    static BiomeProfile of(Target... targets) {
        return new BiomeProfile(List.of(targets));
    }

    /**
     * Scores a window: the weighted closeness of every feature to its ideal share, from 0 to 1, less the marks down
     * for uniform ground and for the part beyond the edge of the map.
     *
     * @param composition what the window is made of
     * @return the score, higher is better
     */
    double score(Composition composition) {
        var weighted = 0.0;
        var weights = 0.0;
        for (var target : targets) {
            weighted += target.weight() * target.closeness(composition.share(target.feature()));
            weights += target.weight();
        }
        return weighted / weights - uniformPenalty(composition.dominantShare())
                - OUTSIDE_PENALTY * composition.outsideShare();
    }

    /** Marks a window down in proportion to how far its commonest ground is past the uniform limit. */
    private static double uniformPenalty(double dominantShare) {
        if (dominantShare <= UNIFORM_LIMIT) {
            return 0;
        }
        return UNIFORM_PENALTY * (dominantShare - UNIFORM_LIMIT) / (1 - UNIFORM_LIMIT);
    }

    /**
     * One feature a view should show.
     *
     * @param feature the feature
     * @param ideal   the share of the view the feature should fill, from 0 to 1
     * @param weight  how much the feature matters next to the others, above 0
     */
    record Target(Feature feature, double ideal, double weight) {

        /** Checks that the ideal is a share and that the weight is positive. */
        Target {
            if (ideal < 0 || ideal > 1 || weight <= 0) {
                throw new IllegalArgumentException("An ideal is a share from 0 to 1 and a weight is above 0: "
                        + ideal + ", " + weight);
            }
        }

        /**
         * Tells how close a share is to the ideal.
         *
         * @param share the share the view has of the feature
         * @return 1 when it is the ideal and down to 0 when it is the ideal, or {@link BiomeProfile#MIN_TOLERANCE}
         * when that is larger, or more away
         */
        double closeness(double share) {
            return Math.max(0, 1 - Math.abs(share - ideal) / Math.max(ideal, MIN_TOLERANCE));
        }
    }
}

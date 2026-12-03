package com.feuerschvenger.perlinsedge.tools;

import com.feuerschvenger.perlinsedge.domain.world.model.MapType;
import com.feuerschvenger.perlinsedge.tools.BiomeProfile.Target;

/**
 * The {@link BiomeProfile} of every map type: what a view of the type should hold to be told apart from the others at a
 * glance.
 */
final class BiomeProfiles {

    /** The weight of the feature that defines a map type. */
    private static final double SIGNATURE = 3.0;

    /** The weight of a feature that supports the signature. */
    private static final double SUPPORT = 1.5;

    /** The weight of a feature that only adds variety. */
    private static final double TOUCH = 0.75;

    /** Not instantiable: the class only holds the table of profiles. */
    private BiomeProfiles() {
    }

    /**
     * Gives the profile of a map type.
     *
     * @param type the map type
     * @return what a view of the type should show
     */
    static BiomeProfile of(MapType type) {
        return switch (type) {
            case DENSE_FOREST -> BiomeProfile.of(
                    new Target(Feature.TREE, 0.5, SIGNATURE), new Target(Feature.GRASS, 0.4, SUPPORT),
                    new Target(Feature.WATER, 0.1, SUPPORT));
            case SWAMP -> BiomeProfile.of(
                    new Target(Feature.SWAMP, 0.45, SUPPORT), new Target(Feature.WATER, 0.25, SIGNATURE),
                    new Target(Feature.SHORE, 0.2, SUPPORT), new Target(Feature.TREE, 0.15, TOUCH));
            case ISLANDS -> BiomeProfile.of(
                    new Target(Feature.WATER, 0.5, SIGNATURE), new Target(Feature.SHORE, 0.25, SIGNATURE),
                    new Target(Feature.TREE, 0.1, TOUCH), new Target(Feature.SAND, 0.1, TOUCH));
            case DESERT -> BiomeProfile.of(
                    new Target(Feature.SAND, 0.7, SIGNATURE), new Target(Feature.TREE, 0.04, SUPPORT),
                    new Target(Feature.ROCKY_GROUND, 0.1, TOUCH), new Target(Feature.WATER, 0.05, TOUCH));
            case TUNDRA -> BiomeProfile.of(
                    new Target(Feature.SNOW, 0.65, SIGNATURE), new Target(Feature.TREE, 0.12, SUPPORT),
                    new Target(Feature.WATER, 0.1, TOUCH));
            case RIVERS -> BiomeProfile.of(
                    new Target(Feature.RIVER, 0.15, SIGNATURE), new Target(Feature.SHORE, 0.15, SUPPORT),
                    new Target(Feature.GRASS, 0.4, SUPPORT), new Target(Feature.TREE, 0.15, TOUCH));
            case MEDITERRANEAN -> BiomeProfile.of(
                    new Target(Feature.WATER, 0.25, SIGNATURE), new Target(Feature.SAVANNA, 0.25, SUPPORT),
                    new Target(Feature.GRASS, 0.25, SUPPORT), new Target(Feature.SAND, 0.1, TOUCH),
                    new Target(Feature.TREE, 0.12, TOUCH));
            case MOUNTAINOUS -> BiomeProfile.of(
                    new Target(Feature.MOUNTAIN, 0.35, SIGNATURE), new Target(Feature.ROCKY_GROUND, 0.2, SUPPORT),
                    new Target(Feature.ORE, 0.05, SUPPORT), new Target(Feature.TREE, 0.08, TOUCH));
        };
    }
}

package com.feuerschvenger.perlinsedge.tools;

import com.feuerschvenger.perlinsedge.domain.world.model.MapType;

import java.util.List;

/** The scenes of the showcase, in the order they are listed in. */
final class ShowcaseScenes {

    /** The width of every showcase image, in pixels. */
    static final int WIDTH = 1280;

    /** The height of every showcase image, in pixels. */
    static final int HEIGHT = 720;

    /** Not instantiable: the class only holds the list of scenes. */
    private ShowcaseScenes() {
    }

    /**
     * Lists the scenes.
     *
     * @return every scene of the showcase
     */
    static List<ShowcaseScene> all() {
        return List.of(new OverviewScene(), new CombatScene(), new NightScene(), new BaseScene(),
                new CraftingScene(), new WildlifeScene());
    }

    /**
     * Describes the world of a showcase scene at the size of the images.
     *
     * @param type  the map type
     * @param seed  the seed of the map
     * @param zoom  the zoom of the camera
     * @param clock the time of day on the 24 hour clock
     * @return the world
     */
    static CaptureSpec world(MapType type, long seed, double zoom, double clock) {
        return new CaptureSpec(type, seed, WIDTH, HEIGHT, zoom, clock, CaptureSpec.DEFAULT_DOWNSCALE);
    }
}

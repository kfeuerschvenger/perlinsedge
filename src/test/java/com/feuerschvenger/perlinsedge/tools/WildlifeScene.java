package com.feuerschvenger.perlinsedge.tools;

import com.feuerschvenger.perlinsedge.domain.entities.creatures.Species;
import com.feuerschvenger.perlinsedge.domain.entities.items.ItemType;
import com.feuerschvenger.perlinsedge.domain.world.model.MapType;

/** The wetland: ducks and frogs by the water, a rabbit and a boar on the land, and a slime that does not belong. */
final class WildlifeScene implements ShowcaseScene {

    /** The seed of the swamp. */
    private static final long SEED = 5;

    /** The zoom of the camera. */
    private static final double ZOOM = 2.0;

    /** The morning. */
    private static final double CLOCK = 9.0;

    /** The ground the player stands on. */
    private static final int RADIUS = 1;

    /** How many torches the player carries. */
    private static final int TORCHES = 3;

    /** {@inheritDoc} */
    @Override
    public String file() {
        return "06-wildlife.png";
    }

    /** {@inheritDoc} */
    @Override
    public CaptureSpec world() {
        return ShowcaseScenes.world(MapType.SWAMP, SEED, ZOOM, CLOCK);
    }

    /** {@inheritDoc} */
    @Override
    public int siteRadius() {
        return RADIUS;
    }

    /** {@inheritDoc} */
    @Override
    public void stage(ShowcaseStage stage) {
        stage.give(ItemType.SWORD, 1).give(ItemType.TORCH, TORCHES).hold(ItemType.SWORD)
                .spawn(Species.DUCK, 4, 0).spawn(Species.DUCK, 5, 2).spawn(Species.FROG, 3, -3)
                .spawn(Species.FROG, 2, 4).spawn(Species.RABBIT, -3, 1).spawn(Species.BOAR, -4, -3)
                .spawn(Species.SLIME, 1, 5)
                .focusOn(0, 0);
    }
}

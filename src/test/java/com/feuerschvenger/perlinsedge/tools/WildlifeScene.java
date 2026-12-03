package com.feuerschvenger.perlinsedge.tools;

import com.feuerschvenger.perlinsedge.domain.entities.creatures.Species;
import com.feuerschvenger.perlinsedge.domain.entities.items.ItemType;
import com.feuerschvenger.perlinsedge.domain.utils.Rgba;
import com.feuerschvenger.perlinsedge.domain.world.model.MapType;

import static com.feuerschvenger.perlinsedge.tools.ShowcaseScenes.ANCHOR;
import static com.feuerschvenger.perlinsedge.tools.ShowcaseScenes.TOOL;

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

    /** How much the green of the slime is darkened, as the game darkens the colours it picks from. */
    private static final double SLIME_BRIGHTNESS = 0.8;

    /** The colour of the slime, named here because the game picks one at random. */
    private static final Rgba SLIME_COLOUR = Rgba.LIGHT_GREEN.scaleBrightness(SLIME_BRIGHTNESS);

    /** The column from the anchor the first duck is put at. */
    private static final int DUCK_NEAR_X = 4;

    /** The column from the anchor the second duck is put at. */
    private static final int DUCK_FAR_X = 5;

    /** The row from the anchor the second duck is put at. */
    private static final int DUCK_FAR_Y = 2;

    /** The column from the anchor the first frog is put at. */
    private static final int FROG_NORTH_X = 3;

    /** The row from the anchor the first frog is put at. */
    private static final int FROG_NORTH_Y = -3;

    /** The column from the anchor the second frog is put at. */
    private static final int FROG_SOUTH_X = 2;

    /** The row from the anchor the second frog is put at. */
    private static final int FROG_SOUTH_Y = 4;

    /** The column from the anchor the rabbit is put at. */
    private static final int RABBIT_X = -3;

    /** The row from the anchor the rabbit is put at. */
    private static final int RABBIT_Y = 1;

    /** The column from the anchor the boar is put at. */
    private static final int BOAR_X = -4;

    /** The row from the anchor the boar is put at. */
    private static final int BOAR_Y = -3;

    /** The column from the anchor the slime is put at. */
    private static final int SLIME_X = 1;

    /** The row from the anchor the slime is put at. */
    private static final int SLIME_Y = 5;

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
        stage.give(ItemType.SWORD, TOOL).give(ItemType.TORCH, TORCHES).hold(ItemType.SWORD)
                .spawn(Species.DUCK, DUCK_NEAR_X, ANCHOR).spawn(Species.DUCK, DUCK_FAR_X, DUCK_FAR_Y)
                .spawn(Species.FROG, FROG_NORTH_X, FROG_NORTH_Y).spawn(Species.FROG, FROG_SOUTH_X, FROG_SOUTH_Y)
                .spawn(Species.RABBIT, RABBIT_X, RABBIT_Y).spawn(Species.BOAR, BOAR_X, BOAR_Y)
                .spawn(Species.SLIME, SLIME_X, SLIME_Y, SLIME_COLOUR)
                .focusOn(ANCHOR, ANCHOR);
    }
}

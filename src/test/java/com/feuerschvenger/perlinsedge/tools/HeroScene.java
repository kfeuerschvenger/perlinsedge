package com.feuerschvenger.perlinsedge.tools;

import com.feuerschvenger.perlinsedge.domain.entities.buildings.BuildingType;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Species;
import com.feuerschvenger.perlinsedge.domain.entities.items.ItemType;
import com.feuerschvenger.perlinsedge.domain.utils.Rgba;
import com.feuerschvenger.perlinsedge.domain.world.model.MapType;
import com.feuerschvenger.perlinsedge.domain.world.model.ResourceType;

import java.util.List;

import static com.feuerschvenger.perlinsedge.tools.ShowcaseScenes.ANCHOR;
import static com.feuerschvenger.perlinsedge.tools.ShowcaseScenes.TOOL;

/**
 * The animated hero of the documentation: the player chops a tree, picks the logs up and pitches a campfire,
 * night falls and a slime hops toward the camp, and the player turns to fight it. The tree stands on the anchor of
 * the scene, and every other place is an offset from it.
 */
final class HeroScene implements HeroStory {

    /** The name the animation is written under, without its extension. */
    static final String NAME = "hero";

    /** The seed of the world. */
    private static final long SEED = 3;

    /** The zoom of the camera. */
    private static final double ZOOM = 2.0;

    /** The width of the animation in pixels, which fits the palette of the structures that opens over the world. */
    static final int WIDTH = ShowcaseScenes.WIDTH;

    /** The height of the animation in pixels. */
    static final int HEIGHT = ShowcaseScenes.HEIGHT;

    /** The width of the GIF in pixels, which is smaller than the MP4 to keep the file light. */
    static final int GIF_WIDTH = 960;

    /** The evening the story starts in, when the sun is low and the dusk is about to begin. */
    private static final double CLOCK = 18.3;

    /** The open ground the story needs around the tree. */
    private static final int RADIUS = 8;

    /** The column from the tree the player starts at. */
    private static final int START_X = 4;

    /** The row from the tree the player starts at. */
    private static final int START_Y = -3;

    /** The column from the tree the campfire is pitched at. */
    private static final int FIRE_X = 1;

    /** The row from the tree the campfire is pitched at. */
    private static final int FIRE_Y = 1;

    /** The column from the tree the slime turns up at. */
    private static final int SLIME_X = 7;

    /** The row from the tree the slime turns up at. */
    private static final int SLIME_Y = -3;

    /** How much the green of the slime is darkened, as the game darkens the colours it picks from. */
    private static final double SLIME_BRIGHTNESS = 0.8;

    /** The colour of the slime, named here because the game picks one at random. */
    private static final Rgba SLIME_COLOUR = Rgba.LIGHT_GREEN.scaleBrightness(SLIME_BRIGHTNESS);

    /** The seconds the preview of the campfire is held before it is placed. */
    private static final double PREVIEW_SECONDS = 0.7;

    /** The logs of a tree the campfire is paid with. */
    private static final int CAMPFIRE_LOGS = 3;

    /** The logs the campfire burns. */
    private static final int FUEL_LOGS = 4;

    /** How many hours of the clock the night takes to fall. */
    private static final double NIGHT_HOURS = 2.3;

    /** The seconds the night takes to fall. */
    private static final double NIGHT_SECONDS = 4.0;

    /** How close the slime comes before the player turns on it, in tiles. */
    private static final double SLIME_REACH = 4.0;

    /** The seconds the fire burns on its own before anything stirs. */
    private static final double BEAT_SECONDS = 0.4;

    /** The seconds the scene stays on after the fight. */
    private static final double CLOSING_SECONDS = 1.0;

    /** The width of the view, in pixels. */
    private final int width;

    /** The height of the view, in pixels. */
    private final int height;

    /** Creates the scene at the size of the animation. */
    HeroScene() {
        this(WIDTH, HEIGHT);
    }

    /**
     * Creates the scene at another size, which is how the tests keep it small.
     *
     * @param width  the width of the view, in pixels
     * @param height the height of the view, in pixels
     */
    HeroScene(int width, int height) {
        this.width = width;
        this.height = height;
    }

    /** {@inheritDoc} */
    @Override
    public String file() {
        return NAME;
    }

    /** {@inheritDoc} */
    @Override
    public CaptureSpec world() {
        return new CaptureSpec(MapType.DENSE_FOREST, SEED, width, height, ZOOM, CLOCK,
                CaptureSpec.DEFAULT_DOWNSCALE);
    }

    /** {@inheritDoc} */
    @Override
    public int siteRadius() {
        return RADIUS;
    }

    /** {@inheritDoc} */
    @Override
    public void stage(ShowcaseStage stage) {
        stage.clearGround(RADIUS)
                .plant(ResourceType.TREE, ANCHOR, ANCHOR)
                .give(ItemType.AXE, TOOL).give(ItemType.HAMMER, TOOL).give(ItemType.SWORD, TOOL)
                .give(ItemType.FLINT, 1)
                .hold(ItemType.AXE)
                .placePlayer(START_X, START_Y)
                .focusOn(START_X, START_Y);
    }

    /**
     * Writes the story of the scene as the steps the player and the world go through.
     *
     * @return the script, which plays in about nine seconds
     */
    @Override
    public HeroScript script() {
        return new HeroScript(List.of(
                new HeroChop(ANCHOR, ANCHOR),
                new HeroCollect(ANCHOR, ANCHOR, ItemType.WOOD_LOG, CAMPFIRE_LOGS),
                new HeroPitch(BuildingType.CAMPFIRE, FIRE_X, FIRE_Y, PREVIEW_SECONDS),
                new HeroFuel(FIRE_X, FIRE_Y, ItemType.WOOD_LOG, FUEL_LOGS),
                new HeroPause(BEAT_SECONDS),
                new HeroHold(ItemType.SWORD),
                new HeroSpawn(Species.SLIME, SLIME_X, SLIME_Y, SLIME_COLOUR),
                new HeroTogether(List.of(new HeroNightfall(NIGHT_HOURS, NIGHT_SECONDS), new HeroAwait(SLIME_REACH))),
                new HeroDuel(),
                new HeroPause(CLOSING_SECONDS)));
    }
}

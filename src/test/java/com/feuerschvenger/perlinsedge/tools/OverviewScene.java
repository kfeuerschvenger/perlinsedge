package com.feuerschvenger.perlinsedge.tools;

import com.feuerschvenger.perlinsedge.domain.entities.creatures.Species;
import com.feuerschvenger.perlinsedge.domain.entities.items.ItemType;
import com.feuerschvenger.perlinsedge.domain.world.model.MapType;

import static com.feuerschvenger.perlinsedge.tools.ShowcaseScenes.TOOL;

/** A morning in the forest: the player with a pack of tools among trees, water and stone, and the hearts and hotbar. */
final class OverviewScene implements ShowcaseScene {

    /** The seed of the forest. */
    private static final long SEED = 4;

    /** The zoom of the camera, close enough to read the art. */
    private static final double ZOOM = 1.5;

    /** The morning, when the shadows are long and soft. */
    private static final double CLOCK = 10.0;

    /** The ground the player stands on and walks across. */
    private static final int RADIUS = 2;

    /** How many logs the player carries. */
    private static final int LOGS = 24;

    /** How many stones the player carries. */
    private static final int STONES = 12;

    /** How many torches the player carries. */
    private static final int TORCHES = 4;

    /** The column from the anchor the player walks to. */
    private static final int WALK_X = 1;

    /** The row from the anchor the player walks to. */
    private static final int WALK_Y = 1;

    /** The column from the anchor the rabbit is put at. */
    private static final int RABBIT_X = 4;

    /** The row from the anchor the rabbit is put at. */
    private static final int RABBIT_Y = -3;

    /** The column from the anchor the camera looks at. */
    private static final int FOCUS_X = 0;

    /** The row from the anchor the camera looks at. */
    private static final int FOCUS_Y = 2;

    /** {@inheritDoc} */
    @Override
    public String file() {
        return "01-overview.png";
    }

    /** {@inheritDoc} */
    @Override
    public CaptureSpec world() {
        return ShowcaseScenes.world(MapType.DENSE_FOREST, SEED, ZOOM, CLOCK);
    }

    /** {@inheritDoc} */
    @Override
    public int siteRadius() {
        return RADIUS;
    }

    /** {@inheritDoc} */
    @Override
    public void stage(ShowcaseStage stage) {
        stage.give(ItemType.AXE, TOOL).give(ItemType.PICKAXE, TOOL).give(ItemType.SWORD, TOOL)
                .give(ItemType.TORCH, TORCHES).give(ItemType.WOOD_LOG, LOGS).give(ItemType.STONE, STONES)
                .hold(ItemType.AXE)
                .walkPlayerTo(WALK_X, WALK_Y)
                .spawn(Species.RABBIT, RABBIT_X, RABBIT_Y)
                .focusOn(FOCUS_X, FOCUS_Y);
    }
}

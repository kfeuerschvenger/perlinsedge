package com.feuerschvenger.perlinsedge.tools;

import com.feuerschvenger.perlinsedge.domain.entities.creatures.Species;
import com.feuerschvenger.perlinsedge.domain.entities.items.ItemType;
import com.feuerschvenger.perlinsedge.domain.world.model.MapType;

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
        stage.give(ItemType.AXE, 1).give(ItemType.PICKAXE, 1).give(ItemType.SWORD, 1)
                .give(ItemType.TORCH, TORCHES).give(ItemType.WOOD_LOG, LOGS).give(ItemType.STONE, STONES)
                .hold(ItemType.AXE)
                .walkPlayerTo(1, 1)
                .spawn(Species.RABBIT, 4, -3)
                .focusOn(0, 2);
    }
}

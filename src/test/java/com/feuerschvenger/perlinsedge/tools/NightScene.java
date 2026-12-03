package com.feuerschvenger.perlinsedge.tools;

import com.feuerschvenger.perlinsedge.domain.entities.buildings.BuildingType;
import com.feuerschvenger.perlinsedge.domain.entities.items.ItemType;
import com.feuerschvenger.perlinsedge.domain.world.model.MapType;

import static com.feuerschvenger.perlinsedge.tools.ShowcaseScenes.ANCHOR;
import static com.feuerschvenger.perlinsedge.tools.ShowcaseScenes.NO_TURN;
import static com.feuerschvenger.perlinsedge.tools.ShowcaseScenes.TOOL;

/** A night at camp: a campfire and standing torches light the ground around the player, who holds a torch. */
final class NightScene implements ShowcaseScene {

    /** The seed of the world. */
    private static final long SEED = 3;

    /** The zoom of the camera. */
    private static final double ZOOM = 2.0;

    /** Late evening, when the sky is dark and the lights are all there is. */
    private static final double CLOCK = 23.5;

    /** The ground the camp stands on. */
    private static final int RADIUS = 4;

    /** The distance of the standing torches from the campfire. */
    private static final int TORCH_DISTANCE = 3;

    /** How many torches the player carries. */
    private static final int TORCHES = 6;

    /** How many logs the campfire burns. */
    private static final int FUEL_LOGS = 4;

    /** How many logs the player carries. */
    private static final int LOGS = 12;

    /** The column from the anchor the sleeping bag lies at. */
    private static final int BAG_X = -2;

    /** The row from the anchor the sleeping bag lies at. */
    private static final int BAG_Y = -1;

    /** The column and the row from the anchor the chest stands at. */
    private static final int CHEST_AT = 2;

    /** The way the chest faces. */
    private static final int CHEST_TURN = 3;

    /** The column from the anchor the workbench stands at. */
    private static final int WORKBENCH_X = -2;

    /** The row from the anchor the workbench stands at. */
    private static final int WORKBENCH_Y = 2;

    /** The column from the anchor the player stands at. */
    private static final int PLAYER_X = 2;

    /** The row from the anchor the player stands at. */
    private static final int PLAYER_Y = -1;

    /** {@inheritDoc} */
    @Override
    public String file() {
        return "03-night.png";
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
        stage.clearGround(RADIUS)
                .place(BuildingType.CAMPFIRE, ANCHOR, ANCHOR, NO_TURN)
                .load(ANCHOR, ANCHOR, ItemType.WOOD_LOG, FUEL_LOGS)
                .place(BuildingType.STANDING_TORCH, TORCH_DISTANCE, -TORCH_DISTANCE, NO_TURN)
                .place(BuildingType.STANDING_TORCH, -TORCH_DISTANCE, TORCH_DISTANCE, NO_TURN)
                .place(BuildingType.SLEEPING_BAG, BAG_X, BAG_Y, NO_TURN)
                .place(BuildingType.CHEST, CHEST_AT, CHEST_AT, CHEST_TURN)
                .place(BuildingType.WORKBENCH, WORKBENCH_X, WORKBENCH_Y, NO_TURN)
                .give(ItemType.TORCH, TORCHES).give(ItemType.SWORD, TOOL).give(ItemType.WOOD_LOG, LOGS)
                .hold(ItemType.TORCH)
                .placePlayer(PLAYER_X, PLAYER_Y)
                .focusOn(ANCHOR, ANCHOR);
    }
}

package com.feuerschvenger.perlinsedge.tools;

import com.feuerschvenger.perlinsedge.domain.entities.buildings.BuildingType;
import com.feuerschvenger.perlinsedge.domain.entities.items.ItemType;
import com.feuerschvenger.perlinsedge.domain.world.model.MapType;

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
                .place(BuildingType.CAMPFIRE, 0, 0, 0)
                .load(0, 0, ItemType.WOOD_LOG, FUEL_LOGS)
                .place(BuildingType.STANDING_TORCH, TORCH_DISTANCE, -TORCH_DISTANCE, 0)
                .place(BuildingType.STANDING_TORCH, -TORCH_DISTANCE, TORCH_DISTANCE, 0)
                .place(BuildingType.SLEEPING_BAG, -2, -1, 0)
                .place(BuildingType.CHEST, 2, 2, 3)
                .place(BuildingType.WORKBENCH, -2, 2, 0)
                .give(ItemType.TORCH, TORCHES).give(ItemType.SWORD, 1).give(ItemType.WOOD_LOG, LOGS)
                .hold(ItemType.TORCH)
                .placePlayer(2, -1)
                .focusOn(0, 0);
    }
}

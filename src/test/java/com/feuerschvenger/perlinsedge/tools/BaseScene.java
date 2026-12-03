package com.feuerschvenger.perlinsedge.tools;

import com.feuerschvenger.perlinsedge.domain.entities.buildings.BuildingType;
import com.feuerschvenger.perlinsedge.domain.entities.items.ItemType;
import com.feuerschvenger.perlinsedge.domain.world.model.MapType;

/**
 * A homestead: a fenced yard with a gate, a workbench, a furnace, an anvil, a chest and a campfire, and the palette of
 * building pieces with a stone oven about to be placed.
 */
final class BaseScene implements ShowcaseScene {

    /** The seed of the world. */
    private static final long SEED = 1;

    /** The zoom of the camera. */
    private static final double ZOOM = 2.0;

    /** The afternoon. */
    private static final double CLOCK = 15.0;

    /** The ground the yard stands on. */
    private static final int RADIUS = 4;

    /** How far the fence stands from the middle of the yard. */
    private static final int FENCE = 3;

    /** How many planks the player carries. */
    private static final int PLANKS = 40;

    /** How many logs and stones the player carries. */
    private static final int BULK = 30;

    /** How many bricks the player carries. */
    private static final int BRICKS = 20;

    /** How many units of coal, iron ingots and fibre the player carries, so most pieces are affordable. */
    private static final int SUPPLIES = 10;

    /** {@inheritDoc} */
    @Override
    public String file() {
        return "04-base.png";
    }

    /** {@inheritDoc} */
    @Override
    public CaptureSpec world() {
        return ShowcaseScenes.world(MapType.MEDITERRANEAN, SEED, ZOOM, CLOCK);
    }

    /** {@inheritDoc} */
    @Override
    public int siteRadius() {
        return RADIUS;
    }

    /** {@inheritDoc} */
    @Override
    public void stage(ShowcaseStage stage) {
        stage.clearGround(RADIUS);
        fence(stage);
        stage.place(BuildingType.WORKBENCH, -2, -2, 0)
                .place(BuildingType.FURNACE, 0, -2, 0)
                .load(0, -2, ItemType.IRON_ORE, 2).load(0, -2, ItemType.COAL, 2)
                .place(BuildingType.ANVIL, 2, -2, 0)
                .place(BuildingType.CHEST, -2, 1, 0)
                .place(BuildingType.CAMPFIRE, 1, 2, 0)
                .load(1, 2, ItemType.WOOD_LOG, 2)
                .give(ItemType.HAMMER, 1).give(ItemType.AXE, 1).give(ItemType.WOOD_PLANK, PLANKS)
                .give(ItemType.WOOD_LOG, BULK).give(ItemType.STONE, BULK).give(ItemType.STONE_BRICK, BRICKS)
                .give(ItemType.COAL, SUPPLIES).give(ItemType.IRON_INGOT, SUPPLIES).give(ItemType.FIBER, SUPPLIES)
                .hold(ItemType.HAMMER)
                .placePlayer(0, 0)
                .previewBuilding(BuildingType.STONE_OVEN, 2, 0, 0)
                .focusOn(2, 2);
    }

    /** Closes the yard with a fence on its four sides and a gate in the middle of the side that faces the viewer. */
    private static void fence(ShowcaseStage stage) {
        for (var step = -FENCE; step <= FENCE; step++) {
            stage.place(BuildingType.FENCE, step, -FENCE, 0);
            if (step != 0) {
                stage.place(BuildingType.FENCE, step, FENCE, 0);
            }
        }
        for (var step = 1 - FENCE; step < FENCE; step++) {
            stage.place(BuildingType.FENCE, -FENCE, step, 0);
            if (step != 0) {
                stage.place(BuildingType.FENCE, FENCE, step, 0);
            }
        }
        stage.place(BuildingType.FENCE_GATE, FENCE, 0, 1);
        stage.place(BuildingType.FENCE_GATE, 0, FENCE, 0);
    }

    /** {@inheritDoc} */
    @Override
    public void present(ShowcaseScreen screen) {
        screen.hideMinimap();
        screen.showBuildingPalette();
    }
}

package com.feuerschvenger.perlinsedge.tools;

import com.feuerschvenger.perlinsedge.domain.entities.buildings.BuildingType;
import com.feuerschvenger.perlinsedge.domain.entities.items.ItemType;
import com.feuerschvenger.perlinsedge.domain.world.model.MapType;

import static com.feuerschvenger.perlinsedge.tools.ShowcaseScenes.ANCHOR;
import static com.feuerschvenger.perlinsedge.tools.ShowcaseScenes.NO_TURN;
import static com.feuerschvenger.perlinsedge.tools.ShowcaseScenes.TOOL;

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

    /** The row from the anchor the workbench, the furnace and the anvil stand in. */
    private static final int STATION_ROW = -2;

    /** The column from the anchor the workbench stands at. */
    private static final int WORKBENCH_X = -2;

    /** The column from the anchor the furnace stands at. */
    private static final int FURNACE_X = 0;

    /** The column from the anchor the anvil stands at. */
    private static final int ANVIL_X = 2;

    /** The column from the anchor the chest stands at. */
    private static final int CHEST_X = -2;

    /** The row from the anchor the chest stands at. */
    private static final int CHEST_Y = 1;

    /** The column from the anchor the campfire burns at. */
    private static final int CAMPFIRE_X = 1;

    /** The row from the anchor the campfire burns at. */
    private static final int CAMPFIRE_Y = 2;

    /** How many units of ore, coal or logs the furnace and the campfire are loaded with. */
    private static final int LOAD_UNITS = 2;

    /** The column from the anchor the stone oven is about to be placed at. */
    private static final int OVEN_X = 2;

    /** The row from the anchor the stone oven is about to be placed at. */
    private static final int OVEN_Y = 0;

    /** The column and the row from the anchor the camera looks at. */
    private static final int FOCUS = 2;

    /** The way the gate on the side of the yard that runs along the other axis faces. */
    private static final int SIDE_GATE_TURN = 1;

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
        stage.place(BuildingType.WORKBENCH, WORKBENCH_X, STATION_ROW, NO_TURN)
                .place(BuildingType.FURNACE, FURNACE_X, STATION_ROW, NO_TURN)
                .load(FURNACE_X, STATION_ROW, ItemType.IRON_ORE, LOAD_UNITS)
                .load(FURNACE_X, STATION_ROW, ItemType.COAL, LOAD_UNITS)
                .place(BuildingType.ANVIL, ANVIL_X, STATION_ROW, NO_TURN)
                .place(BuildingType.CHEST, CHEST_X, CHEST_Y, NO_TURN)
                .place(BuildingType.CAMPFIRE, CAMPFIRE_X, CAMPFIRE_Y, NO_TURN)
                .load(CAMPFIRE_X, CAMPFIRE_Y, ItemType.WOOD_LOG, LOAD_UNITS)
                .give(ItemType.HAMMER, TOOL).give(ItemType.AXE, TOOL).give(ItemType.WOOD_PLANK, PLANKS)
                .give(ItemType.WOOD_LOG, BULK).give(ItemType.STONE, BULK).give(ItemType.STONE_BRICK, BRICKS)
                .give(ItemType.COAL, SUPPLIES).give(ItemType.IRON_INGOT, SUPPLIES).give(ItemType.FIBER, SUPPLIES)
                .hold(ItemType.HAMMER)
                .placePlayer(ANCHOR, ANCHOR)
                .previewBuilding(BuildingType.STONE_OVEN, OVEN_X, OVEN_Y, NO_TURN)
                .focusOn(FOCUS, FOCUS);
    }

    /** Closes the yard with a fence on its four sides and a gate in the middle of the side that faces the viewer. */
    private static void fence(ShowcaseStage stage) {
        for (var step = -FENCE; step <= FENCE; step++) {
            stage.place(BuildingType.FENCE, step, -FENCE, NO_TURN);
            if (step != ANCHOR) {
                stage.place(BuildingType.FENCE, step, FENCE, NO_TURN);
            }
        }
        for (var step = 1 - FENCE; step < FENCE; step++) {
            stage.place(BuildingType.FENCE, -FENCE, step, NO_TURN);
            if (step != ANCHOR) {
                stage.place(BuildingType.FENCE, FENCE, step, NO_TURN);
            }
        }
        stage.place(BuildingType.FENCE_GATE, FENCE, ANCHOR, SIDE_GATE_TURN);
        stage.place(BuildingType.FENCE_GATE, ANCHOR, FENCE, NO_TURN);
    }

    /** {@inheritDoc} */
    @Override
    public void present(ShowcaseScreen screen) {
        screen.hideMinimap();
        screen.showBuildingPalette();
    }
}

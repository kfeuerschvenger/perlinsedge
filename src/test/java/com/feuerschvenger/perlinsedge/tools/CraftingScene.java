package com.feuerschvenger.perlinsedge.tools;

import com.feuerschvenger.perlinsedge.domain.crafting.CraftingStation;
import com.feuerschvenger.perlinsedge.domain.entities.buildings.BuildingType;
import com.feuerschvenger.perlinsedge.domain.entities.items.ItemType;
import com.feuerschvenger.perlinsedge.domain.world.model.MapType;

import static com.feuerschvenger.perlinsedge.tools.ShowcaseScenes.NO_TURN;
import static com.feuerschvenger.perlinsedge.tools.ShowcaseScenes.TOOL;

/** The crafting view of a workbench, open over the yard it stands in, with a pack full of materials. */
final class CraftingScene implements ShowcaseScene {

    /** The seed of the world. */
    private static final long SEED = 4;

    /** The zoom of the camera. */
    private static final double ZOOM = 1.5;

    /** The morning. */
    private static final double CLOCK = 9.0;

    /** The ground the yard stands on. */
    private static final int RADIUS = 4;

    /** How far the camera looks past the workbench, so the workbench stands above the panel instead of behind it. */
    private static final int FOCUS_SHIFT = 5;

    /** The position in the crafting list of the recipe the player has clicked. */
    private static final int SELECTED_RECIPE = 1;

    /** The column and the row from the anchor the workbench stands at. */
    private static final int WORKBENCH_AT = -1;

    /** The column from the anchor the chest stands at. */
    private static final int CHEST_X = -3;

    /** The row from the anchor the chest stands at. */
    private static final int CHEST_Y = 0;

    /** The way the chest faces. */
    private static final int CHEST_TURN = 1;

    /** The column from the anchor the campfire burns at. */
    private static final int CAMPFIRE_X = 2;

    /** The row from the anchor the campfire burns at. */
    private static final int CAMPFIRE_Y = -2;

    /** How many logs the campfire burns. */
    private static final int FUEL_LOGS = 2;

    /** The column from the anchor the player stands at. */
    private static final int PLAYER_X = 0;

    /** The row from the anchor the player stands at. */
    private static final int PLAYER_Y = 1;

    /** How many torches the player carries. */
    private static final int TORCHES = 8;

    /** How many logs the player carries. */
    private static final int LOGS = 32;

    /** How many planks the player carries. */
    private static final int PLANKS = 24;

    /** How many sticks the player carries. */
    private static final int STICKS = 16;

    /** How many stones the player carries. */
    private static final int STONES = 28;

    /** How many stone bricks the player carries. */
    private static final int BRICKS = 12;

    /** How many iron ingots the player carries. */
    private static final int INGOTS = 9;

    /** How many lumps of iron ore the player carries. */
    private static final int ORE = 7;

    /** How many lumps of coal the player carries. */
    private static final int COAL = 6;

    /** How many bundles of fibre the player carries. */
    private static final int FIBRE = 12;

    /** How many pieces of leather the player carries. */
    private static final int LEATHER = 3;

    /** How many flints the player carries. */
    private static final int FLINT = 5;

    /** How many arrows the player carries. */
    private static final int ARROWS = 20;

    /** How many pieces of raw meat the player carries. */
    private static final int RAW_MEAT = 2;

    /** How many pieces of cooked meat the player carries. */
    private static final int COOKED_MEAT = 4;

    /** How many healing potions the player carries. */
    private static final int POTIONS = 2;

    /** How many crystals the player carries. */
    private static final int CRYSTALS = 3;

    /** How many slime balls the player carries. */
    private static final int SLIME_BALLS = 5;

    /** How many bones the player carries. */
    private static final int BONES = 6;

    /** {@inheritDoc} */
    @Override
    public String file() {
        return "05-crafting.png";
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
        stage.clearGround(RADIUS)
                .place(BuildingType.WORKBENCH, WORKBENCH_AT, WORKBENCH_AT, NO_TURN)
                .place(BuildingType.CHEST, CHEST_X, CHEST_Y, CHEST_TURN)
                .place(BuildingType.CAMPFIRE, CAMPFIRE_X, CAMPFIRE_Y, NO_TURN)
                .load(CAMPFIRE_X, CAMPFIRE_Y, ItemType.WOOD_LOG, FUEL_LOGS)
                .give(ItemType.AXE, TOOL).give(ItemType.PICKAXE, TOOL).give(ItemType.SWORD, TOOL)
                .give(ItemType.HAMMER, TOOL).give(ItemType.BOW, TOOL).give(ItemType.TORCH, TORCHES)
                .give(ItemType.WOOD_LOG, LOGS).give(ItemType.WOOD_PLANK, PLANKS).give(ItemType.STICK, STICKS)
                .give(ItemType.STONE, STONES).give(ItemType.STONE_BRICK, BRICKS)
                .give(ItemType.IRON_INGOT, INGOTS).give(ItemType.IRON_ORE, ORE).give(ItemType.COAL, COAL)
                .give(ItemType.FIBER, FIBRE).give(ItemType.LEATHER, LEATHER).give(ItemType.FLINT, FLINT)
                .give(ItemType.ARROW, ARROWS).give(ItemType.RAW_MEAT, RAW_MEAT)
                .give(ItemType.COOKED_MEAT, COOKED_MEAT).give(ItemType.POTION_HEALTH, POTIONS)
                .give(ItemType.CRYSTALS, CRYSTALS).give(ItemType.SLIME_BALL, SLIME_BALLS)
                .give(ItemType.BONE, BONES)
                .placePlayer(PLAYER_X, PLAYER_Y)
                .focusOn(FOCUS_SHIFT, FOCUS_SHIFT);
    }

    /** {@inheritDoc} */
    @Override
    public void present(ShowcaseScreen screen) {
        screen.openCrafting(CraftingStation.WORKBENCH);
        screen.clickRecipe(SELECTED_RECIPE);
    }
}

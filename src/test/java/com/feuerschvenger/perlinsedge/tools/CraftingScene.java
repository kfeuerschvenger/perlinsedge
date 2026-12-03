package com.feuerschvenger.perlinsedge.tools;

import com.feuerschvenger.perlinsedge.domain.crafting.CraftingStation;
import com.feuerschvenger.perlinsedge.domain.entities.buildings.BuildingType;
import com.feuerschvenger.perlinsedge.domain.entities.items.ItemType;
import com.feuerschvenger.perlinsedge.domain.world.model.MapType;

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
                .place(BuildingType.WORKBENCH, -1, -1, 0)
                .place(BuildingType.CHEST, -3, 0, 1)
                .place(BuildingType.CAMPFIRE, 2, -2, 0)
                .load(2, -2, ItemType.WOOD_LOG, 2)
                .give(ItemType.AXE, 1).give(ItemType.PICKAXE, 1).give(ItemType.SWORD, 1).give(ItemType.HAMMER, 1)
                .give(ItemType.BOW, 1).give(ItemType.TORCH, 8).give(ItemType.WOOD_LOG, 32)
                .give(ItemType.WOOD_PLANK, 24).give(ItemType.STICK, 16)
                .give(ItemType.STONE, 28).give(ItemType.STONE_BRICK, 12).give(ItemType.IRON_INGOT, 9)
                .give(ItemType.IRON_ORE, 7).give(ItemType.COAL, 6).give(ItemType.FIBER, 12)
                .give(ItemType.LEATHER, 3).give(ItemType.FLINT, 5).give(ItemType.ARROW, 20)
                .give(ItemType.RAW_MEAT, 2).give(ItemType.COOKED_MEAT, 4).give(ItemType.POTION_HEALTH, 2)
                .give(ItemType.CRYSTALS, 3).give(ItemType.SLIME_BALL, 5).give(ItemType.BONE, 6)
                .placePlayer(0, 1)
                .focusOn(FOCUS_SHIFT, FOCUS_SHIFT);
    }

    /** {@inheritDoc} */
    @Override
    public void present(ShowcaseScreen screen) {
        screen.openCrafting(CraftingStation.WORKBENCH);
        screen.clickRecipe(SELECTED_RECIPE);
    }
}

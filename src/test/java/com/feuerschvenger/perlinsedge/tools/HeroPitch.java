package com.feuerschvenger.perlinsedge.tools;

import com.feuerschvenger.perlinsedge.domain.entities.buildings.BuildingType;
import com.feuerschvenger.perlinsedge.domain.entities.items.ItemType;
import com.feuerschvenger.perlinsedge.domain.utils.GameMode;

/**
 * The player takes the hammer, picks a structure from the palette and holds its preview over a tile for a moment, and
 * then places it, paying from the pack as the game does. The game is in building mode while the preview is shown and
 * back in exploration once the structure stands.
 */
final class HeroPitch implements HeroStep {

    /** The structure to place. */
    private final BuildingType type;

    /** The column of the tile, in tiles from the anchor of the stage. */
    private final int dx;

    /** The row of the tile, in tiles from the anchor of the stage. */
    private final int dy;

    /** How long the preview is held before the structure is placed, in seconds of game time. */
    private final double preview;

    /**
     * Creates the step.
     *
     * @param type    the structure to place
     * @param dx      the column of the tile, in tiles from the anchor of the stage
     * @param dy      the row of the tile, in tiles from the anchor of the stage
     * @param preview how long the preview is held before the structure is placed, in seconds of game time
     */
    HeroPitch(BuildingType type, int dx, int dy, double preview) {
        this.type = type;
        this.dx = dx;
        this.dy = dy;
        this.preview = preview;
    }

    /** {@inheritDoc} */
    @Override
    public void begin(HeroGame game) {
        game.stage().hold(ItemType.HAMMER).previewBuilding(type, dx, dy, 0);
        game.state().setCurrentGameMode(GameMode.BUILDING_MODE);
    }

    /** {@inheritDoc} */
    @Override
    public boolean advance(HeroGame game, double seconds) {
        if (!HeroTime.hasElapsed(seconds, preview)) {
            return false;
        }
        game.stage().placePreviewed();
        game.state().setCurrentGameMode(GameMode.EXPLORATION);
        return true;
    }
}

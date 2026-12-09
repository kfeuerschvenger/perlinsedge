package com.feuerschvenger.perlinsedge.tools;

import com.feuerschvenger.perlinsedge.domain.entities.Entity;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Species;
import com.feuerschvenger.perlinsedge.domain.entities.items.ItemType;
import com.feuerschvenger.perlinsedge.domain.world.model.MapType;

import static com.feuerschvenger.perlinsedge.tools.ShowcaseScenes.TOOL;

/** A duel in the snow: the player draws a bow on a skeleton and an arrow is already in flight between them. */
final class CombatScene implements ShowcaseScene {

    /** The seed of the tundra. */
    private static final long SEED = 2;

    /** The zoom of the camera. */
    private static final double ZOOM = 2.0;

    /** The middle of the day, when the light is hard. */
    private static final double CLOCK = 12.0;

    /** The open ground the duel needs. */
    private static final int RADIUS = 5;

    /** How many arrows the player carries. */
    private static final int ARROWS = 18;

    /** The health the player has left, which shows a hurt heart. */
    private static final double HEALTH = 70;

    /** How many seconds the pose of the draw lasts. */
    private static final double DRAW_SECONDS = 5;

    /** How many tiles the arrow has flown. */
    private static final double FLIGHT = 2.0;

    /** How many tiles the skeleton stands from the player along the axis they face each other on. */
    private static final int GAP = 4;

    /** How many healing potions the player carries. */
    private static final int POTIONS = 2;

    /** {@inheritDoc} */
    @Override
    public String file() {
        return "02-combat.png";
    }

    /** {@inheritDoc} */
    @Override
    public CaptureSpec world() {
        return ShowcaseScenes.world(MapType.TUNDRA, SEED, ZOOM, CLOCK);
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
                .give(ItemType.BOW, TOOL).give(ItemType.SWORD, TOOL).give(ItemType.ARROW, ARROWS)
                .give(ItemType.POTION_HEALTH, POTIONS)
                .hold(ItemType.BOW)
                .hurtPlayerTo(HEALTH)
                .placePlayer(GAP / 2, 0)
                .spawn(Species.SKELETON, -GAP / 2, 0)
                .aimPlayer(Entity.DIR_LEFT, DRAW_SECONDS);
        final var player = stage.state().getPlayer();
        final var skeleton = stage.state().getCreatures().getFirst();
        stage.loose(player, skeleton, FLIGHT);
    }
}

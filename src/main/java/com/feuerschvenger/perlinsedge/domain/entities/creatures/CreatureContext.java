package com.feuerschvenger.perlinsedge.domain.entities.creatures;

import com.feuerschvenger.perlinsedge.domain.combat.ProjectileSink;
import com.feuerschvenger.perlinsedge.domain.entities.Player;
import com.feuerschvenger.perlinsedge.domain.pathfinding.CreatureOccupancy;
import com.feuerschvenger.perlinsedge.domain.world.model.TileMap;

/**
 * What a creature may look at while it updates: the map, the player, which creature holds which tile and where its
 * shots go. Strategies read the world through it, so a strategy that needs more of the world gets it here and not
 * through more parameters.
 *
 * @param map         the current game map
 * @param player      the player
 * @param occupancy   which creature holds which tile, shared by every creature of the map
 * @param projectiles where the shots a creature fires are put into flight
 */
public record CreatureContext(TileMap map, Player player, CreatureOccupancy occupancy, ProjectileSink projectiles) {

    /**
     * Creates the context of a world in which no creature can shoot.
     *
     * @param map       the current game map
     * @param player    the player
     * @param occupancy which creature holds which tile, shared by every creature of the map
     */
    public CreatureContext(TileMap map, Player player, CreatureOccupancy occupancy) {
        this(map, player, occupancy, ProjectileSink.none());
    }
}

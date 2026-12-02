package com.feuerschvenger.perlinsedge.domain.world.model;

import com.feuerschvenger.perlinsedge.domain.entities.buildings.Building;
import com.feuerschvenger.perlinsedge.domain.utils.Rgba;
import lombok.Getter;
import lombok.Setter;

import java.util.Objects;

/**
 * Represents a game world tile with position, terrain properties, and optional resource.
 */
public class Tile {
    /** The largest value of {@link #getPatch()}. */
    public static final int MAX_PATCH = 255;

    // Coordinate Properties (Immutable)
    @Getter
    private final int x;
    @Getter
    private final int y;

    // Terrain Properties
    @Getter
    @Setter
    private float height;
    @Getter
    private TileType type;

    /**
     * Which patch of ground the tile belongs to, from 0 to {@link #MAX_PATCH}. The value varies slowly across the map
     * and carries no art meaning of its own: the renderer maps it onto however many looks the ground has, so the
     * looks form large soft areas instead of scattering tile by tile.
     */
    @Getter
    private int patch;

    // Resource Association
    private Resource resource;

    // Building Association
    /** The piece that stands on the tile, on top of the floor when there is one. */
    @Getter
    private Building building;
    /** The floor layer of the tile, a bridge, which pieces can stand on. */
    @Getter
    private Building floor;

    /** The map this tile is stored in, told about every change that alters what stands on the tile, or null. */
    private TileMap owner;

    /**
     * Constructs a Tile at the specified coordinates with the given type.
     * The height is initialized to 0 and no resource is associated by default.
     * @param x    The x-coordinate of the tile.
     * @param y    The y-coordinate of the tile.
     * @param type The type of terrain for this tile.
     */
    public Tile(int x, int y, TileType type) {
        this.x = x;
        this.y = y;
        this.type = type;
        // Default state
        this.height = 0;
        this.resource = null;
        this.building = null;
    }

    /**
     * Sets the patch of ground the tile belongs to, which is cosmetic and does not count as a change of the map.
     *
     * @param patch the patch value, from 0 to {@link #MAX_PATCH}; a value outside the range is clamped into it
     */
    public void setPatch(int patch) {
        this.patch = Math.clamp(patch, 0, MAX_PATCH);
    }

    /** @return the colour of this tile's terrain type */
    public Rgba getColor() {
        return type.getColor();
    }

    // ==================================================================
    //  Resource Management
    // ==================================================================

    /** Returns the resource on this tile, which may be depleted, or null when there is none. */
    public Resource getWorldResource() {
        return resource;
    }

    /**
     * Sets, replaces or removes the resource of this tile, which counts as a change of the map it is stored in.
     *
     * @param resource the resource now standing on the tile, or null for none
     */
    public void setWorldResource(Resource resource) {
        this.resource = resource;
        markOwnerChanged();
    }

    /**
     * Sets the terrain type of this tile, which counts as a change of the map it is stored in, since what is drawn
     * on a tile and the shadow it casts depend on the ground under it.
     *
     * @param type the new terrain type
     */
    public void setType(TileType type) {
        this.type = type;
        markOwnerChanged();
    }

    /**
     * Sets, replaces or removes the building of this tile, which counts as a change of the map it is stored in.
     *
     * @param building the building now standing on the tile, or null for none
     */
    public void setBuilding(Building building) {
        this.building = building;
        markOwnerChanged();
    }

    /**
     * Sets, replaces or removes the floor of this tile, which counts as a change of the map it is stored in.
     *
     * @param floor the bridge now laid on the tile, or null for none
     */
    public void setFloor(Building floor) {
        this.floor = floor;
        markOwnerChanged();
    }

    /**
     * Tells the map this tile is stored in that the building on it changed in a way that is drawn or casts a shadow,
     * such as a gate that opened or a fence that got a new neighbour, without the building being replaced.
     */
    public void buildingChanged() {
        markOwnerChanged();
    }

    /**
     * Records the map this tile is stored in, which is called by the map when the tile is put into it. A tile belongs to
     * one map at a time, because it tells its map about every change and a second owner would never hear of them.
     *
     * @param map the map that now holds the tile
     * @throws IllegalStateException when another map still holds the tile
     */
    void attachTo(TileMap map) {
        if (owner != null && owner != map) {
            throw new IllegalStateException("The tile at (" + x + ", " + y + ") belongs to another map");
        }
        this.owner = map;
    }

    /** Forgets the map this tile was stored in, which the map calls when the tile is replaced in it. */
    void detach() {
        this.owner = null;
    }

    /**
     * Tells whether this tile is held by a given map.
     *
     * @param map the map to ask about
     * @return true when the map is the owner of the tile
     */
    boolean isOwnedBy(TileMap map) {
        return owner == map;
    }

    /** Tells the map this tile is stored in that something on it changed, when it is stored in one. */
    private void markOwnerChanged() {
        if (owner != null) {
            owner.markChanged();
        }
    }

    /** Tells whether the tile holds a resource that is not depleted. */
    public boolean hasResource() {
        return resource != null && !resource.isDepleted();
    }

    // ==================================================================
    //  Building Management
    // ==================================================================

    /** Tells whether a building stands on the tile. */
    public boolean hasBuilding() {
        return building != null;
    }

    /** @return true when a bridge is laid on the tile */
    public boolean hasFloor() {
        return floor != null;
    }

    /**
     * Checks if this tile is walkable, considering its type and any building present.
     * This method is crucial for pathfinding and player movement.
     * @return True if the tile can be walked on, false otherwise.
     */
    public boolean isWalkable() {
        // If there's a building that is solid, the tile is not walkable.
        if (hasBuilding() && building.isSolid()) {
            return false;
        }

        if (hasResource()) {
            return false; // Tiles with resources are not walkable
        }

        // A floor, a bridge, makes the tile walkable even when its terrain is not, such as water
        if (hasFloor()) {
            return true;
        }

        // Otherwise, rely on the base tile type's walkability.
        return type.isWalkable();
    }

    /**
     * Tells whether a flying projectile stops at this tile: a resource such as a tree or a rock, a building that
     * blocks movement, or terrain such as a mountain. Water does not stop a shot, and neither does a floor or an open
     * gate, so this is not the same question as {@link #isWalkable()}.
     *
     * @return true when a projectile cannot cross the tile
     */
    public boolean blocksProjectiles() {
        if (hasResource()) {
            return true;
        }
        if (hasBuilding() && building.blocksProjectiles()) {
            return true;
        }
        return type.blocksProjectiles();
    }

    /**
     * Checks if this tile can have a building placed on it, considering current state.
     * This does NOT check if the player has resources, only tile validity.
     * @return True if a building can potentially be placed, false otherwise.
     */
    public boolean isBuildable() {
        // A tile is generally buildable if it doesn't have a resource and no existing building.
        // Specific building types (like Bridges) will have additional rules in BuildingManager.
        return !hasResource() && !hasBuilding();
    }

    // ==================================================================
    //  Identity Operations
    // ==================================================================

    /** Two tiles are equal when they lie at the same coordinates. */
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        var tile = (Tile) o;
        return x == tile.x && y == tile.y;
    }

    /** Hashes the coordinates of the tile. */
    @Override
    public int hashCode() {
        return Objects.hash(x, y);
    }

}

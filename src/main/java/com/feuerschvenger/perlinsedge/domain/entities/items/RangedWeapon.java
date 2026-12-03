package com.feuerschvenger.perlinsedge.domain.entities.items;

import com.feuerschvenger.perlinsedge.domain.combat.ProjectileProfile;

/**
 * What a weapon that shoots does: the damage of each shot, how long the player takes to draw it again, how far a shot
 * reaches and which item it spends as ammunition. A weapon that is not listed as ranged in {@link ToolStats} strikes in
 * melee instead.
 *
 * @param damage          health one shot takes off what it hits
 * @param cooldownSeconds seconds between two shots
 * @param rangeTiles      tiles a shot flies, which is also how far the player can aim
 * @param ammo            the item spent, one unit per shot, and given back by a shot that can be picked up again
 */
public record RangedWeapon(double damage, double cooldownSeconds, double rangeTiles, ItemType ammo) {

    /** Units of ammunition one shot spends. */
    public static final int AMMO_PER_SHOT = 1;

    /**
     * Checks the numbers of the weapon.
     *
     * @throws IllegalArgumentException when the cooldown or the range is not positive or the damage is negative
     */
    public RangedWeapon {
        if (cooldownSeconds <= 0 || rangeTiles <= 0 || damage < 0) {
            throw new IllegalArgumentException(
                    "a ranged weapon needs a positive cooldown and range and no negative damage");
        }
    }

    /**
     * Describes the shots of this weapon, which the player can pick up again where they land.
     *
     * @return the profile of one shot
     */
    public ProjectileProfile projectile() {
        return ProjectileProfile.playerArrow(damage, rangeTiles, ammo);
    }

    /**
     * Gives the ammunition one shot spends, to look it up in or take it out of an inventory.
     *
     * @return a stack of the ammunition item holding {@link #AMMO_PER_SHOT} units
     */
    public Item ammoPerShot() {
        return new Item(ammo, AMMO_PER_SHOT);
    }
}

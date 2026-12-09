package com.feuerschvenger.perlinsedge.domain.combat;

import com.feuerschvenger.perlinsedge.domain.entities.items.ItemType;

/**
 * What a kind of shot is made of: how fast it flies, how far it reaches, how hard it hits and what its ammunition
 * becomes. The shooter supplies the damage and the range, which belong to its weapon, and the profile supplies the
 * speed of the kind of shot.
 *
 * @param speed    tiles covered in a second
 * @param range    tiles the shot flies before it drops
 * @param damage   health the shot takes off what it hits
 * @param recovery what becomes of the ammunition when the shot ends
 */
public record ProjectileProfile(double speed, double range, double damage, AmmoRecovery recovery) {

    /** Tiles per second of an arrow loosed by the player. */
    public static final double PLAYER_ARROW_SPEED = 12.0;
    /** Tiles per second of an arrow shot by a monster, slower than the player's so it can be dodged. */
    public static final double MONSTER_ARROW_SPEED = 9.0;

    /**
     * Checks the numbers of the profile.
     *
     * @throws IllegalArgumentException when the speed or the range is not positive or the damage is negative
     */
    public ProjectileProfile {
        if (speed <= 0 || range <= 0 || damage < 0) {
            throw new IllegalArgumentException("a shot needs a positive speed and range and no negative damage");
        }
    }

    /**
     * Describes an arrow loosed by the player, which can be picked up again.
     *
     * @param damage health the arrow takes off what it hits
     * @param range  tiles the arrow flies
     * @param ammo   the item the arrow gives back
     * @return the profile
     */
    public static ProjectileProfile playerArrow(double damage, double range, ItemType ammo) {
        return new ProjectileProfile(PLAYER_ARROW_SPEED, range, damage, new RecoverableAmmo(ammo));
    }

    /**
     * Describes an arrow shot by a monster, which is lost once it lands.
     *
     * @param damage health the arrow takes off what it hits
     * @param range  tiles the arrow flies
     * @return the profile
     */
    public static ProjectileProfile monsterArrow(double damage, double range) {
        return new ProjectileProfile(MONSTER_ARROW_SPEED, range, damage, NoAmmoRecovery.INSTANCE);
    }
}

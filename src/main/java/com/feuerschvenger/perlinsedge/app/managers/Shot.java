package com.feuerschvenger.perlinsedge.app.managers;

import com.feuerschvenger.perlinsedge.domain.entities.Player;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Creature;
import com.feuerschvenger.perlinsedge.domain.entities.items.RangedWeapon;
import com.feuerschvenger.perlinsedge.domain.pathfinding.PathNode;

/** A shot from a distance, which needs ammunition and a creature that is within range and in sight. */
final class Shot implements AttackMode {
    /** The message shown when the player holds a weapon that shoots but has nothing to shoot. */
    public static final String NO_AMMUNITION_HINT = "No arrows";

    /** Carries out the shot. */
    private final CombatManager combat;
    /** What the weapon in hand shoots. */
    private final RangedWeapon weapon;

    /**
     * Creates the ranged mode of a weapon.
     *
     * @param combat the combat manager that carries out the shot
     * @param weapon what the weapon in hand shoots
     */
    Shot(CombatManager combat, RangedWeapon weapon) {
        this.combat = combat;
        this.weapon = weapon;
    }

    /** {@inheritDoc} */
    @Override
    public boolean isEquipped(Player player) {
        return player.getItemCount(weapon.ammoPerShot()) >= RangedWeapon.AMMO_PER_SHOT;
    }

    /** {@inheritDoc} */
    @Override
    public String hintWhenMissing() {
        return NO_AMMUNITION_HINT;
    }

    /** {@inheritDoc} */
    @Override
    public boolean isInPosition(PathNode from, Creature target) {
        return combat.canShootFrom(from, target, weapon);
    }

    /** {@inheritDoc} */
    @Override
    public CombatManager.Strike attack(Creature target) {
        return combat.shootCreature(target, weapon);
    }
}

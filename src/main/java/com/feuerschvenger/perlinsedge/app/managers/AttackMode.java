package com.feuerschvenger.perlinsedge.app.managers;

import com.feuerschvenger.perlinsedge.domain.entities.Player;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Creature;
import com.feuerschvenger.perlinsedge.domain.entities.items.Item;
import com.feuerschvenger.perlinsedge.domain.entities.items.ItemType;
import com.feuerschvenger.perlinsedge.domain.entities.items.RangedWeapon;
import com.feuerschvenger.perlinsedge.domain.entities.items.ToolStats;
import com.feuerschvenger.perlinsedge.domain.pathfinding.InteractionPlanner;
import com.feuerschvenger.perlinsedge.domain.pathfinding.PathNode;

/**
 * How the player attacks a creature with the item in hand, which is what a click on a creature does. The click walks
 * the player until the attack can happen and then lands it, and only two things differ between a swing and a shot:
 * where the player must stand and what the attack does. Each mode answers both, so the code that follows the click
 * never asks what the item in hand is. A mode is a short lived value made for the item held at that moment.
 */
interface AttackMode {

    /**
     * Gives the mode of an item held in hand: a weapon that shoots is used from a distance, anything else, a bare hand
     * included, is swung in melee.
     *
     * @param combat the combat manager that carries out the attack
     * @param tool   the item held in hand, null for a bare hand
     * @return the mode of the item
     */
    static AttackMode of(CombatManager combat, ItemType tool) {
        return ToolStats.rangedWeapon(tool)
                .<AttackMode>map(weapon -> new Shot(combat, weapon))
                .orElseGet(() -> new Swing(combat));
    }

    /**
     * Tells whether the player has what the attack needs, apart from being in the right place.
     *
     * @param player the player
     * @return true when the attack can be tried, false when it must be refused with {@link #hintWhenMissing()}
     */
    boolean isEquipped(Player player);

    /** @return the message that tells the player what is missing, shown when {@link #isEquipped(Player)} is false */
    String hintWhenMissing();

    /**
     * Tells whether a player at a tile is in the right place to attack a creature.
     *
     * @param from   the tile the player stands on or is walking to
     * @param target the creature to attack
     * @return true when the attack can land from that tile
     */
    boolean isInPosition(PathNode from, Creature target);

    /**
     * Carries out the attack from the tile the player stands on.
     *
     * @param target the creature to attack
     * @return what came of the attack
     */
    CombatManager.Strike attack(Creature target);

    /** A swing in melee, which needs the player on a tile next to the creature and always has what it needs. */
    final class Swing implements AttackMode {
        /** Carries out the swing. */
        private final CombatManager combat;

        /**
         * Creates the melee mode.
         *
         * @param combat the combat manager that carries out the swing
         */
        Swing(CombatManager combat) {
            this.combat = combat;
        }

        /** {@inheritDoc} */
        @Override
        public boolean isEquipped(Player player) {
            return true;
        }

        /** {@inheritDoc} */
        @Override
        public String hintWhenMissing() {
            return "";
        }

        /** {@inheritDoc} */
        @Override
        public boolean isInPosition(PathNode from, Creature target) {
            return InteractionPlanner.inReach(from.x, from.y, target.getCurrentTileX(), target.getCurrentTileY());
        }

        /** {@inheritDoc} */
        @Override
        public CombatManager.Strike attack(Creature target) {
            return combat.strikeCreature(target);
        }
    }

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
            return player.getItemCount(new Item(weapon.ammo(), 1)) > 0;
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
}

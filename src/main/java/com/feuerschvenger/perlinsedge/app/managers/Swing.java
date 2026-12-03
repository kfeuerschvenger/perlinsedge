package com.feuerschvenger.perlinsedge.app.managers;

import com.feuerschvenger.perlinsedge.domain.entities.Player;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Creature;
import com.feuerschvenger.perlinsedge.domain.pathfinding.InteractionPlanner;
import com.feuerschvenger.perlinsedge.domain.pathfinding.PathNode;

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

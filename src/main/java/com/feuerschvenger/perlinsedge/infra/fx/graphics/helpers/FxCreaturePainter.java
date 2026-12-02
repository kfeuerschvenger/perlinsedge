package com.feuerschvenger.perlinsedge.infra.fx.graphics.helpers;

import com.feuerschvenger.perlinsedge.domain.entities.creatures.Species;
import com.feuerschvenger.perlinsedge.infra.fx.utils.CreatureSheet;

import java.util.EnumMap;
import java.util.Map;

/**
 * Hands out the art of every species: the slime keeps its own strip and every other species is drawn from its sheet.
 * The choice is one switch over the species with no default, so a new species does not compile until it is given a way
 * to be drawn, and the renderer never branches on the kind of creature it holds.
 */
public final class FxCreaturePainter {

    /** The art of every species, made once. */
    private static final Map<Species, CreatureArt> ARTS = arts();

    /** Not instantiable: the class only holds the table of arts. */
    private FxCreaturePainter() {}

    /**
     * Gives the art that draws a species.
     *
     * @param species the species
     * @return its art
     */
    public static CreatureArt artOf(Species species) {
        return ARTS.get(species);
    }

    /** Builds the art of every species. */
    private static Map<Species, CreatureArt> arts() {
        final Map<Species, CreatureArt> arts = new EnumMap<>(Species.class);
        for (Species species : Species.values()) {
            arts.put(species, artFor(species));
        }
        return arts;
    }

    /** Chooses how a species is drawn. */
    private static CreatureArt artFor(Species species) {
        return switch (species) {
            case SLIME -> SlimeArt.INSTANCE;
            case SKELETON, MIMIC, BOAR, RABBIT, DUCK, FROG ->
                    new SheetArt(CreatureSheet.of(species).orElseThrow());
        };
    }
}

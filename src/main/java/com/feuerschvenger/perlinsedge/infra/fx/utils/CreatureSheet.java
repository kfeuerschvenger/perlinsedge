package com.feuerschvenger.perlinsedge.infra.fx.utils;

import com.feuerschvenger.perlinsedge.domain.entities.creatures.CreatureAction;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Species;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

/**
 * The sheets of the creatures that are drawn from art, one for each species but the slime, which keeps its strip. A
 * sheet has two columns, the creature from the front and from behind, and one row for each pose; the two left facing
 * directions are the mirror of the right facing ones. Each constant knows its file, how many poses it holds, and which
 * row shows a creature in a given pose, so no drawing code asks which species it is looking at.
 */
public enum CreatureSheet {
    /** Idle, walk a, walk b, attack with the bow drawn. */
    SKELETON(Species.SKELETON, "skeleton.png") {
        @Override
        public int poses() {
            return SKELETON_POSES;
        }

        @Override
        public int row(CreaturePose pose) {
            return switch (pose.action()) {
                case STRIKE -> SKELETON_ATTACK_ROW;
                case MOVE, RUSH -> FIRST_STEP_ROW + pose.stride();
                case IDLE -> IDLE_ROW;
            };
        }
    },
    /** Closed idle, hop, open bite. */
    MIMIC(Species.MIMIC, "mimic.png") {
        @Override
        public int poses() {
            return MIMIC_POSES;
        }

        @Override
        public int row(CreaturePose pose) {
            return switch (pose.action()) {
                case STRIKE -> MIMIC_BITE_ROW;
                case MOVE, RUSH -> MIMIC_HOP_ROW;
                case IDLE -> IDLE_ROW;
            };
        }
    },
    /** Idle, walk a, walk b, charge. */
    BOAR(Species.BOAR, "boar.png") {
        @Override
        public int poses() {
            return BOAR_POSES;
        }

        @Override
        public int row(CreaturePose pose) {
            return switch (pose.action()) {
                case STRIKE, RUSH -> BOAR_CHARGE_ROW;
                case MOVE -> FIRST_STEP_ROW + pose.stride();
                case IDLE -> IDLE_ROW;
            };
        }
    },
    /** Idle, hop a, hop b. */
    RABBIT(Species.RABBIT, "rabbit.png") {
        @Override
        public int poses() {
            return RABBIT_POSES;
        }

        @Override
        public int row(CreaturePose pose) {
            return switch (pose.action()) {
                case MOVE, RUSH -> FIRST_STEP_ROW + pose.stride();
                case IDLE, STRIKE -> IDLE_ROW;
            };
        }
    },
    /** Idle on land, swim, flap. */
    DUCK(Species.DUCK, "duck.png") {
        @Override
        public int poses() {
            return DUCK_POSES;
        }

        @Override
        public int row(CreaturePose pose) {
            if (pose.action() == CreatureAction.RUSH) {
                return DUCK_FLAP_ROW;
            }
            return pose.afloat() ? DUCK_SWIM_ROW : IDLE_ROW;
        }
    },
    /** Idle, hop. */
    FROG(Species.FROG, "frog.png") {
        @Override
        public int poses() {
            return FROG_POSES;
        }

        @Override
        public int row(CreaturePose pose) {
            return switch (pose.action()) {
                case MOVE, RUSH -> FROG_HOP_ROW;
                case IDLE, STRIKE -> IDLE_ROW;
            };
        }
    };

    /** Columns of every sheet: the creature from the front and from behind. */
    public static final int COLUMNS = 2;

    private static final int IDLE_ROW = 0;
    private static final int FIRST_STEP_ROW = 1;
    private static final int SKELETON_POSES = 4;
    private static final int SKELETON_ATTACK_ROW = 3;
    private static final int MIMIC_POSES = 3;
    private static final int MIMIC_HOP_ROW = 1;
    private static final int MIMIC_BITE_ROW = 2;
    private static final int BOAR_POSES = 4;
    private static final int BOAR_CHARGE_ROW = 3;
    private static final int RABBIT_POSES = 3;
    private static final int DUCK_POSES = 3;
    private static final int DUCK_SWIM_ROW = 1;
    private static final int DUCK_FLAP_ROW = 2;
    private static final int FROG_POSES = 2;
    private static final int FROG_HOP_ROW = 1;

    private static final Map<Species, CreatureSheet> BY_SPECIES = bySpecies();

    private final Species species;
    private final String file;

    /**
     * Creates a sheet.
     *
     * @param species the species the sheet draws
     * @param file    the file name under the entities folder
     */
    CreatureSheet(Species species, String file) {
        this.species = species;
        this.file = file;
    }

    /** Builds the lookup by species. */
    private static Map<Species, CreatureSheet> bySpecies() {
        final Map<Species, CreatureSheet> sheets = new EnumMap<>(Species.class);
        for (CreatureSheet sheet : values()) {
            sheets.put(sheet.species, sheet);
        }
        return sheets;
    }

    /**
     * Finds the sheet of a species.
     *
     * @param species the species
     * @return its sheet, empty for a species drawn some other way, the slime
     */
    public static Optional<CreatureSheet> of(Species species) {
        return Optional.ofNullable(BY_SPECIES.get(species));
    }

    /** @return the species this sheet draws */
    public Species species() {
        return species;
    }

    /** @return the file name of the sheet under the entities folder */
    public String file() {
        return file;
    }

    /** @return how many rows the sheet has, one for each pose */
    public abstract int poses();

    /**
     * Gives the row that shows a creature in a pose.
     *
     * @param pose what the creature is doing
     * @return the row, 0 to {@link #poses()} minus 1
     */
    public abstract int row(CreaturePose pose);
}

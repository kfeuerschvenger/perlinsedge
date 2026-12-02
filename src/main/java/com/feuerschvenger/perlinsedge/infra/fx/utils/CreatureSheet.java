package com.feuerschvenger.perlinsedge.infra.fx.utils;

import com.feuerschvenger.perlinsedge.domain.entities.creatures.CreatureAction;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Species;
import com.feuerschvenger.perlinsedge.domain.utils.Rgba;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

/**
 * The sheets of the creatures that are drawn from art, one for each species but the slime, which keeps its strip. A
 * sheet has two columns, the creature from the front and from behind, and one row for each pose; the two left facing
 * directions are the mirror of the right facing ones. Each constant knows its file, how many poses it holds, which row
 * shows a creature in a given pose, and the colour of the circle that stands in for its sheet when the file is missing,
 * so no drawing code asks which species it is looking at.
 */
public enum CreatureSheet {
    /** Idle, walk a, walk b, attack with the bow drawn. */
    SKELETON(Species.SKELETON, "skeleton.png", Rgba.GRAY) {
        /** {@inheritDoc} */
        @Override
        public int poses() {
            return SKELETON_POSES;
        }

        /** {@inheritDoc} */
        @Override
        public int row(CreatureAction action, int stride, boolean afloat) {
            return switch (action) {
                case STRIKE -> SKELETON_ATTACK_ROW;
                case MOVE, RUSH -> FIRST_STEP_ROW + stride;
                case IDLE -> IDLE_ROW;
            };
        }
    },
    /** Closed idle, hop, open bite. */
    MIMIC(Species.MIMIC, "mimic.png", Rgba.BROWN) {
        /** {@inheritDoc} */
        @Override
        public int poses() {
            return MIMIC_POSES;
        }

        /** {@inheritDoc} */
        @Override
        public int row(CreatureAction action, int stride, boolean afloat) {
            return switch (action) {
                case STRIKE -> MIMIC_BITE_ROW;
                case MOVE, RUSH -> MIMIC_HOP_ROW;
                case IDLE -> IDLE_ROW;
            };
        }
    },
    /** Idle, walk a, walk b, charge. */
    BOAR(Species.BOAR, "boar.png", Rgba.DARK_GOLDENROD) {
        /** {@inheritDoc} */
        @Override
        public int poses() {
            return BOAR_POSES;
        }

        /** {@inheritDoc} */
        @Override
        public int row(CreatureAction action, int stride, boolean afloat) {
            return switch (action) {
                case STRIKE, RUSH -> BOAR_CHARGE_ROW;
                case MOVE -> FIRST_STEP_ROW + stride;
                case IDLE -> IDLE_ROW;
            };
        }
    },
    /** Idle, hop a, hop b. */
    RABBIT(Species.RABBIT, "rabbit.png", Rgba.PERU) {
        /** {@inheritDoc} */
        @Override
        public int poses() {
            return RABBIT_POSES;
        }

        /** {@inheritDoc} */
        @Override
        public int row(CreatureAction action, int stride, boolean afloat) {
            return switch (action) {
                case MOVE, RUSH -> FIRST_STEP_ROW + stride;
                case IDLE, STRIKE -> IDLE_ROW;
            };
        }
    },
    /** Idle on land, swim, flap. */
    DUCK(Species.DUCK, "duck.png", Rgba.YELLOW) {
        /** {@inheritDoc} */
        @Override
        public int poses() {
            return DUCK_POSES;
        }

        /** {@inheritDoc} */
        @Override
        public int row(CreatureAction action, int stride, boolean afloat) {
            if (action == CreatureAction.RUSH) {
                return DUCK_FLAP_ROW;
            }
            return afloat ? DUCK_SWIM_ROW : IDLE_ROW;
        }
    },
    /** Idle, hop. */
    FROG(Species.FROG, "frog.png", Rgba.LIME_GREEN) {
        /** {@inheritDoc} */
        @Override
        public int poses() {
            return FROG_POSES;
        }

        /** {@inheritDoc} */
        @Override
        public int row(CreatureAction action, int stride, boolean afloat) {
            return switch (action) {
                case MOVE, RUSH -> FROG_HOP_ROW;
                case IDLE, STRIKE -> IDLE_ROW;
            };
        }
    };

    /** Columns of every sheet: the creature from the front and from behind. */
    public static final int COLUMNS = 2;

    /** How many steps a creature takes for each tile it walks, which sets how fast the legs alternate. */
    private static final double STRIDES_PER_TILE = 2.0;
    /** The number of different steps in a stride. */
    private static final int STEPS = 2;

    /** The row of a creature that stands still. */
    private static final int IDLE_ROW = 0;
    /** The row of the first step of a walk or a hop, the second step is the row after it. */
    private static final int FIRST_STEP_ROW = 1;
    /** How many rows the skeleton sheet has. */
    private static final int SKELETON_POSES = 4;
    /** The row of the skeleton with the bow drawn. */
    private static final int SKELETON_ATTACK_ROW = 3;
    /** How many rows the mimic sheet has. */
    private static final int MIMIC_POSES = 3;
    /** The row of the mimic in its hop. */
    private static final int MIMIC_HOP_ROW = 1;
    /** The row of the mimic with its mouth open. */
    private static final int MIMIC_BITE_ROW = 2;
    /** How many rows the boar sheet has. */
    private static final int BOAR_POSES = 4;
    /** The row of the boar in its charge. */
    private static final int BOAR_CHARGE_ROW = 3;
    /** How many rows the rabbit sheet has. */
    private static final int RABBIT_POSES = 3;
    /** How many rows the duck sheet has. */
    private static final int DUCK_POSES = 3;
    /** The row of the duck swimming. */
    private static final int DUCK_SWIM_ROW = 1;
    /** The row of the duck flapping its wings. */
    private static final int DUCK_FLAP_ROW = 2;
    /** How many rows the frog sheet has. */
    private static final int FROG_POSES = 2;
    /** The row of the frog in its hop. */
    private static final int FROG_HOP_ROW = 1;

    /** The sheet of each species that has one. */
    private static final Map<Species, CreatureSheet> BY_SPECIES = bySpecies();

    /** The species the sheet draws. */
    private final Species species;
    /** The file name of the sheet under the entities folder. */
    private final String file;
    /** The colour of the circle drawn for the species when its sheet is missing. */
    private final Rgba fallbackColor;

    /**
     * Creates a sheet.
     *
     * @param species       the species the sheet draws
     * @param file          the file name under the entities folder
     * @param fallbackColor the colour of the circle drawn for the species when its sheet is missing
     */
    CreatureSheet(Species species, String file, Rgba fallbackColor) {
        this.species = species;
        this.file = file;
        this.fallbackColor = fallbackColor;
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

    /** @return the colour of the circle drawn for the species when its sheet is missing, one for each species */
    public Rgba fallbackColor() {
        return fallbackColor;
    }

    /** @return how many rows the sheet has, one for each pose */
    public abstract int poses();

    /**
     * Gives the row that shows a creature in a pose. The pose is passed as plain values so that picking a frame for
     * every creature of every frame allocates nothing.
     *
     * @param action what the creature is doing
     * @param stride 0 or 1, which of the two steps of a walk or a hop is shown, see {@link #strideOf(double)}
     * @param afloat whether the creature stands on a water tile
     * @return the row, 0 to {@link #poses()} minus 1
     */
    public abstract int row(CreatureAction action, int stride, boolean afloat);

    /**
     * Gives which leg of the stride a creature is on. It follows the distance walked, so the legs keep pace with the
     * ground at every speed and a creature that stands still keeps its step.
     *
     * @param distanceWalked how far the creature has walked, in tiles
     * @return 0 or 1
     */
    public static int strideOf(double distanceWalked) {
        return (int) (distanceWalked * STRIDES_PER_TILE) % STEPS;
    }
}

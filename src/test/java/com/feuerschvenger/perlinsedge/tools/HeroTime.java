package com.feuerschvenger.perlinsedge.tools;

/**
 * How the steps of the animated hero tell that a length of time has passed. The seconds a step is given are a whole
 * number of ticks times the length of a tick, which can fall a hair under a duration written in decimals, so a step
 * that compared them exactly would end a tick late for some durations. The comparison here allows for that hair.
 */
final class HeroTime {

    /** How far under a duration the seconds of a step may fall and still count as having reached it, in seconds. */
    static final double TOLERANCE = 1e-9;

    /** Not instantiable: the class only holds the comparison. */
    private HeroTime() {
    }

    /**
     * Tells whether a step has run for at least a duration.
     *
     * @param seconds  the seconds the step has run for
     * @param duration the seconds the step lasts
     * @return true once the seconds reach the duration, to within {@value #TOLERANCE} seconds
     */
    static boolean hasElapsed(double seconds, double duration) {
        return seconds + TOLERANCE >= duration;
    }
}

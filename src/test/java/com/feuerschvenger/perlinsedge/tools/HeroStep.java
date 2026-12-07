package com.feuerschvenger.perlinsedge.tools;

/**
 * One beat of the animated hero: something the player does, or the world does around the player, that takes some time.
 * A step is told when it starts, and then on every tick of the game until it says it is over, so it needs no timer of
 * its own: the seconds it has been running are given to it.
 */
interface HeroStep {

    /**
     * Starts the step, once, before its first tick.
     *
     * @param game the game the step plays in
     */
    default void begin(HeroGame game) {
    }

    /**
     * Advances the step by one tick of the game, before the game itself is ticked.
     *
     * @param game    the game the step plays in
     * @param seconds the seconds of game time since the step began, 0 on its first tick
     * @return true when the step is over, which makes the script go on to the next one without spending the tick
     */
    boolean advance(HeroGame game, double seconds);
}

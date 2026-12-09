package com.feuerschvenger.perlinsedge.tools;

/**
 * What the animated hero tells: a {@link ShowcaseScene} that is not one image but a script of things that happen on its
 * stage, over time. The stage is set up as for any scene, and the script is played in the game that runs on it.
 */
interface HeroStory extends ShowcaseScene {

    /**
     * Writes what happens in the story, as the steps the player and the world go through. Every call gives a script
     * that has not been played.
     *
     * @return the script
     */
    HeroScript script();
}

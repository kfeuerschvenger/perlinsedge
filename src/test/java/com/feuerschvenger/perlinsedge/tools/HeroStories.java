package com.feuerschvenger.perlinsedge.tools;

import java.util.List;

/** Stories for the tests of the recorder: the stage and the view of the hero, with a script of a test's own. */
final class HeroStories {

    /** The name the stories are written under. */
    static final String NAME = "brief";

    /** The seconds the brief story lasts, which is a few frames of the animation. */
    static final double BRIEF_SECONDS = 0.2;

    /** Not instantiable: the class only holds the stories. */
    private HeroStories() {
    }

    /**
     * Gives a story that is over after {@value #BRIEF_SECONDS} seconds.
     *
     * @return the story
     */
    static HeroStory brief() {
        return new Told(new HeroScript(List.of(new HeroPause(BRIEF_SECONDS))));
    }

    /**
     * Gives a story that never ends.
     *
     * @return the story
     */
    static HeroStory endless() {
        return new Told(new HeroScript(List.of((HeroGame game, double seconds) -> false)));
    }

    /** The scene of the hero with a script that is given, so the world and the view are the real ones. */
    private static final class Told implements HeroStory {

        /** The scene whose stage and view are used. */
        private final HeroScene scene = new HeroScene();

        /** The script the story plays. */
        private final HeroScript script;

        /** Creates a story that plays a script. */
        Told(HeroScript script) {
            this.script = script;
        }

        /** {@inheritDoc} */
        @Override
        public HeroScript script() {
            return script;
        }

        /** {@inheritDoc} */
        @Override
        public String file() {
            return NAME;
        }

        /** {@inheritDoc} */
        @Override
        public CaptureSpec world() {
            return scene.world();
        }

        /** {@inheritDoc} */
        @Override
        public int siteRadius() {
            return scene.siteRadius();
        }

        /** {@inheritDoc} */
        @Override
        public void stage(ShowcaseStage stage) {
            scene.stage(stage);
        }
    }
}

package com.feuerschvenger.perlinsedge.tools;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The timeline of the animated hero: steps that follow one another, driven by the seconds they are told about. */
class HeroScriptTest {

    /** The seconds of one tick of the tests, a power of two so sums of ticks are exact. */
    private static final double TICK = 0.125;

    /** What the steps of a test saw, in order. */
    private final List<String> events = new ArrayList<>();

    /** A step that notes when it begins and when it is advanced, and ends once it has run for a time. */
    private final class Noting implements HeroStep {

        /** The name the step is noted under. */
        private final String name;

        /** How long the step runs for, in seconds. */
        private final double duration;

        /** Creates a step that is noted under a name and runs for a time. */
        Noting(String name, double duration) {
            this.name = name;
            this.duration = duration;
        }

        /** {@inheritDoc} */
        @Override
        public void begin(HeroGame game) {
            events.add(name + " begins");
        }

        /** {@inheritDoc} */
        @Override
        public boolean advance(HeroGame game, double seconds) {
            events.add(name + " at " + seconds);
            return seconds >= duration;
        }
    }

    /** Ticks a script a number of times with no game, which the steps of these tests never touch. */
    private static void tick(HeroScript script, int times) {
        for (var tick = 0; tick < times; tick++) {
            script.tick(null, TICK);
        }
    }

    /** A script with no step is over before it starts. */
    @Test
    void aScriptWithNoStepIsOverAtOnce() {
        final var script = new HeroScript(List.of());

        assertTrue(script.isOver());
        assertEquals(0, script.position());
    }

    /** A step is begun once, before its first tick, and is told how long it has been running. */
    @Test
    void aStepIsBegunOnceBeforeItsFirstTickAndToldHowLongItHasRun() {
        final var script = new HeroScript(List.of(new Noting("a", 0.25)));

        tick(script, 3);

        assertEquals(List.of("a begins", "a at 0.0", "a at 0.125", "a at 0.25"), events);
        assertTrue(script.isOver());
    }

    /** The steps play one after the other. */
    @Test
    void theStepsPlayOneAfterTheOther() {
        final var script = new HeroScript(List.of(new Noting("a", 0.125), new Noting("b", 0.125)));

        tick(script, 4);

        assertEquals(List.of("a begins", "a at 0.0", "a at 0.125", "b begins", "b at 0.0", "b at 0.125"), events);
        assertEquals(2, script.position());
    }

    /** A step that ends hands the tick to the next one, which counts its seconds from that tick. */
    @Test
    void aStepThatEndsHandsTheTickToTheNextOne() {
        final var script = new HeroScript(List.of(new Noting("a", 0), new Noting("b", 0), new Noting("c", 0.125)));

        tick(script, 1);

        assertEquals(List.of("a begins", "a at 0.0", "b begins", "b at 0.0", "c begins", "c at 0.0"), events);
        assertEquals(2, script.position());
        assertFalse(script.isOver());
    }

    /** The seconds the script has played are the ticks it has been given while it was not over. */
    @Test
    void theScriptCountsTheSecondsItHasPlayed() {
        final var script = new HeroScript(List.of(new Noting("a", 0.25)));

        tick(script, 10);

        assertEquals(0.25, script.playedSeconds(), 0.0);
    }

    /** A script that is over ignores the ticks it is given. */
    @Test
    void aScriptThatIsOverIgnoresTicks() {
        final var script = new HeroScript(List.of(new Noting("a", 0)));
        tick(script, 1);
        final var seen = events.size();

        tick(script, 5);

        assertEquals(seen, events.size());
        assertTrue(script.isOver());
    }

    /** The steps a script is made of are copied, so a list that changes afterwards does not change the story. */
    @Test
    void theScriptKeepsItsOwnCopyOfTheSteps() {
        final var steps = new ArrayList<HeroStep>(List.of(new Noting("a", 0)));
        final var script = new HeroScript(steps);

        steps.add(new Noting("b", 0));
        tick(script, 2);

        assertEquals(1, script.position());
        assertEquals(List.of("a begins", "a at 0.0"), events);
    }

    /** Steps that play together begin together and are advanced until the last of them ends. */
    @Test
    void stepsThatPlayTogetherEndWhenTheLastOfThemEnds() {
        final var script = new HeroScript(List.of(
                new HeroTogether(List.of(new Noting("short", 0.125), new Noting("long", 0.25))),
                new Noting("after", 0)));

        tick(script, 4);

        assertEquals(List.of("short begins", "long begins",
                "short at 0.0", "long at 0.0",
                "short at 0.125", "long at 0.125",
                "long at 0.25",
                "after begins", "after at 0.0"), events);
        assertTrue(script.isOver());
    }

    /**
     * A pause of a whole number of ticks lasts exactly that many ticks plus the one that sees it is over, whatever
     * decimals the duration is written in: no tick is lost or gained by the error of adding the tick length up.
     */
    @Test
    void aPauseOfWholeTicksNeitherEndsEarlyNorLate() {
        final var ticksPerDecisecond = 5;
        for (var tenths = 1; tenths <= 150; tenths++) {
            final var script = new HeroScript(List.of(new HeroPause(tenths / 10.0)));
            final var wholeTicks = tenths * ticksPerDecisecond;

            for (var tick = 0; tick < wholeTicks; tick++) {
                script.tick(null, HeroSession.STEP_SECONDS);
                assertFalse(script.isOver(), tenths + " tenths over after " + (tick + 1) + " ticks");
            }
            script.tick(null, HeroSession.STEP_SECONDS);

            assertTrue(script.isOver(), tenths + " tenths not over after " + (wholeTicks + 1) + " ticks");
            assertEquals(tenths / 10.0, script.playedSeconds(), HeroTime.TOLERANCE);
        }
    }

    /** A time is reached once the seconds are the duration, or a hair under it, and not before. */
    @Test
    void aTimeIsReachedOnceTheSecondsAreTheDuration() {
        assertTrue(HeroTime.hasElapsed(0.5, 0.5));
        assertTrue(HeroTime.hasElapsed(0.5 - HeroTime.TOLERANCE / 2, 0.5));
        assertFalse(HeroTime.hasElapsed(0.5 - HeroSession.STEP_SECONDS, 0.5));
    }

    /** A pause lasts as long as it is asked to. */
    @Test
    void aPauseEndsOnceItsTimeHasPassed() {
        final var pause = new HeroPause(0.5);

        assertFalse(pause.advance(null, 0.0));
        assertFalse(pause.advance(null, 0.375));
        assertTrue(pause.advance(null, 0.5));
    }
}

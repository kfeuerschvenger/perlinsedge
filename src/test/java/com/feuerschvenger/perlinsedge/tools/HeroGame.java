package com.feuerschvenger.perlinsedge.tools;

import com.feuerschvenger.perlinsedge.app.managers.CombatManager;
import com.feuerschvenger.perlinsedge.app.managers.GameStateManager;
import com.feuerschvenger.perlinsedge.app.managers.InteractionManager;
import com.feuerschvenger.perlinsedge.app.managers.ItemDropManager;
import com.feuerschvenger.perlinsedge.app.managers.PlayerManager;
import com.feuerschvenger.perlinsedge.app.managers.ResourceManager;
import com.feuerschvenger.perlinsedge.app.managers.StationManager;
import com.feuerschvenger.perlinsedge.domain.entities.Player;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Creature;

import java.util.Comparator;
import java.util.Optional;
import java.util.Random;

/**
 * A game that runs tick by tick with a step of time the caller chooses, with the managers the game itself runs and in
 * the order it runs them, so what happens on a {@link ShowcaseStage} is what would happen to a player: a click on a
 * tree walks the player to it and chops it, a click on a creature chases it and strikes it, and the creatures move on
 * their own. Nothing here reads the clock of the machine, and the quantities of the drops of the resources come from a
 * seeded source, so the same ticks always give the same game as long as the world is built the same way, with the
 * shifts of its damage numbers drawn from a seeded source as {@link WorldCapture} builds it. The only thing the game
 * does not have is the input: the clicks come from the steps of a {@link HeroScript}.
 */
final class HeroGame {

    /** The seed of the source of the quantities of the drops, so the same ticks always drop the same things. */
    private static final long LOOT_SEED = 29;

    /** The source of the quantities of the drops of the resources, which is seeded. */
    private final Random lootRandom = new Random(LOOT_SEED);

    /** The stage the game is played on. */
    private final ShowcaseStage stage;

    /** The world of the stage. */
    private final GameStateManager state;

    /** Moves the player and keeps the panels of the player up to date. */
    private final PlayerManager players;

    /** Carries out the clicks on resources, buildings and creatures. */
    private final InteractionManager interaction;

    /** Lets the player pick up what lies on the ground. */
    private final ItemDropManager drops;

    /** Advances the stations, which burn their fuel. */
    private final StationManager stations;

    /** Moves the creatures and flies the shots. */
    private final CombatManager combat;

    /** How many game seconds of sky pass for one second of game, 1 for the pace of the game. */
    private double skyRate = 1.0;

    /**
     * Starts a game on a stage.
     *
     * @param stage   the stage, with the player and the creatures of the scene on it
     * @param players the manager of the player, built on the panels of the screen the game is shown on
     */
    HeroGame(ShowcaseStage stage, PlayerManager players) {
        this.stage = stage;
        this.state = stage.state();
        this.players = players;
        this.combat = stage.combat();
        this.drops = new ItemDropManager(state, () -> { });
        this.stations = new StationManager(state, drops);
        final var resources = new ResourceManager(state, (String _) -> { }, () -> lootRandom);
        this.interaction = new InteractionManager(state, stage.buildings(), resources, combat, stage.containers(),
                InteractionManager.OpenViews.containerOnly(() -> { }), (String _) -> { });
    }

    /** @return the stage the game is played on */
    ShowcaseStage stage() {
        return stage;
    }

    /** @return the world of the game */
    GameStateManager state() {
        return state;
    }

    /** @return the player */
    Player player() {
        return state.getPlayer();
    }

    /**
     * Gives the living creature nearest to the player.
     *
     * @return the creature, or nothing when none is left
     */
    Optional<Creature> nearestCreature() {
        return state.getCreatures().stream().filter(creature -> !creature.isDead())
                .min(Comparator.comparingDouble(this::distanceToPlayer));
    }

    /**
     * Measures how far a creature is from the player.
     *
     * @param creature the creature
     * @return the distance in tiles
     */
    double distanceToPlayer(Creature creature) {
        return Math.hypot(creature.getPosX() - player().getPosX(), creature.getPosY() - player().getPosY());
    }

    /**
     * Sets how fast the sky moves, which is how a night is made to fall in seconds while the rest of the game keeps
     * its pace, as the fast time of the game does.
     *
     * @param rate the game seconds of sky for each second of game, above 0
     * @throws IllegalArgumentException when the rate is not above 0
     */
    void setSkyRate(double rate) {
        if (Double.isNaN(rate) || rate <= 0) {
            throw new IllegalArgumentException("The sky rate must be above 0: " + rate);
        }
        this.skyRate = rate;
    }

    /** @return how many game seconds of sky pass for one second of game */
    double skyRate() {
        return skyRate;
    }

    /**
     * Clicks a tile of the world the way a player does: a tree is chopped, a structure is used and a creature is
     * attacked, after a walk to it when it is out of reach.
     *
     * @param tileX the column
     * @param tileY the row
     * @return what came of the click
     */
    InteractionManager.Outcome click(int tileX, int tileY) {
        return interaction.interact(tileX, tileY);
    }

    /**
     * Tells whether a click is still being carried out, which is while the player walks to the target or waits for it
     * to be hittable again.
     *
     * @return true while an interaction is pending
     */
    boolean isBusy() {
        return interaction.hasPending();
    }

    /**
     * Orders the player to a tile with a click on the ground, which walks and does nothing else.
     *
     * @param tileX the column
     * @param tileY the row
     * @return true when the player started walking
     */
    boolean walkTo(int tileX, int tileY) {
        interaction.cancel();
        return players.movePlayer(state.getCurrentMap(), tileX, tileY);
    }

    /**
     * Advances the game by one tick, in the order the game runs its update.
     *
     * @param deltaTime the seconds of game time of the tick
     */
    void tick(double deltaTime) {
        state.incrementGameTime(deltaTime);
        state.getDayCycle().advance(deltaTime * skyRate);
        players.updatePlayer(deltaTime);
        state.syncLights(1.0);
        interaction.update();
        drops.update();
        stations.update(deltaTime);
        combat.updateCreatures(deltaTime);
        combat.updateProjectiles(deltaTime);
    }
}

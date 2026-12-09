package com.feuerschvenger.perlinsedge.tools;

import com.feuerschvenger.perlinsedge.domain.entities.buildings.BuildingType;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Species;
import com.feuerschvenger.perlinsedge.domain.entities.items.Item;
import com.feuerschvenger.perlinsedge.domain.entities.items.ItemType;
import com.feuerschvenger.perlinsedge.domain.world.time.DayPhase;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The scripts of the showcase: each is staged on its real world and puts there what it promises. */
class ShowcaseScenesTest {

    /** How far from the anchor the structures of a scene are looked for. */
    private static final int REACH = 6;

    /** Stages a scene on its real world. */
    private static ShowcaseStage stage(ShowcaseScene scene) {
        return new ShowcaseCapture().stage(scene);
    }

    /** Lists what stands on the ground around the anchor, as the stage describes it. */
    private static List<String> describe(ShowcaseStage stage) {
        final var lines = new ArrayList<String>();
        final var player = stage.state().getPlayer();
        lines.add("player " + player.getCurrentTileX() + "," + player.getCurrentTileY() + " "
                + player.getActiveItemType() + " " + player.getHealth());
        stage.state().getCreatures().forEach(c -> lines.add(c.species() + " " + c.getCurrentTileX() + ","
                + c.getCurrentTileY() + " " + c.getColor()));
        for (var dy = -REACH; dy <= REACH; dy++) {
            for (var dx = -REACH; dx <= REACH; dx++) {
                final var tile = stage.at(dx, dy);
                final var building = stage.state().getCurrentMap().getTile(tile.x(), tile.y()).getBuilding();
                if (building != null) {
                    lines.add(building.getType() + " " + tile.x() + "," + tile.y() + " " + building.getRotation());
                }
            }
        }
        lines.add("lights " + stage.state().getLights().size());
        lines.add("shots " + stage.state().getProjectiles().size());
        lines.add("focus " + stage.focus());
        return lines;
    }

    /** Lists the kinds of structure that stand around the anchor. */
    private static Set<BuildingType> buildingsAround(ShowcaseStage stage) {
        final var types = EnumSet.noneOf(BuildingType.class);
        for (var dy = -REACH; dy <= REACH; dy++) {
            for (var dx = -REACH; dx <= REACH; dx++) {
                final var tile = stage.at(dx, dy);
                final var building = stage.state().getCurrentMap().getTile(tile.x(), tile.y()).getBuilding();
                if (building != null) {
                    types.add(building.getType());
                }
            }
        }
        return types;
    }

    /** Every scene writes its own PNG at the size of the showcase. */
    @Test
    void everySceneHasItsOwnPngFileAndTheSizeOfTheShowcase() {
        final var files = new HashSet<String>();
        for (var scene : ShowcaseScenes.all()) {
            assertTrue(scene.file().endsWith(".png"), scene.file());
            assertTrue(files.add(scene.file()), "a file of its own: " + scene.file());
            assertEquals(ShowcaseScenes.WIDTH, scene.world().width());
            assertEquals(ShowcaseScenes.HEIGHT, scene.world().height());
            assertEquals(1, scene.world().downscale());
            assertTrue(scene.siteRadius() > 0);
        }
        assertEquals(6, files.size());
    }

    /** Every scene has a living player with a pack and the camera near the anchor. */
    @Test
    void everySceneIsStagedWithTheSamePlayerInTheMiddleOfTheView() {
        for (var scene : ShowcaseScenes.all()) {
            final var stage = stage(scene);

            assertFalse(stage.state().getPlayer().isDead(), scene.file());
            assertTrue(stage.state().getPlayer().getItems().stream().anyMatch(Objects::nonNull), scene.file());
            assertTrue(Math.abs(stage.focus().x() - stage.anchor().x()) <= REACH, scene.file());
            assertTrue(Math.abs(stage.focus().y() - stage.anchor().y()) <= REACH, scene.file());
        }
    }

    /** Staging a scene twice gives the same world, down to the colour of every creature. */
    @Test
    void theSameSceneIsStagedTheSameWayEveryTime() {
        for (var scene : ShowcaseScenes.all()) {
            assertEquals(describe(stage(scene)), describe(stage(scene)), scene.file());
        }
    }

    /** The combat scene holds a bow, an arrow in flight and a skeleton in its line. */
    @Test
    void theCombatSceneHoldsABowAnArrowInFlightAndASkeletonInItsLine() {
        final var stage = stage(new CombatScene());

        assertEquals(ItemType.BOW, stage.state().getPlayer().getActiveItemType());
        assertTrue(stage.state().getPlayer().isAttacking());
        assertTrue(stage.state().getPlayer().getHealth() < stage.state().getPlayer().getMaxHealth());
        assertEquals(1, stage.state().getCreatures().size());
        assertEquals(Species.SKELETON, stage.state().getCreatures().getFirst().species());
        assertEquals(1, stage.state().getProjectiles().size());
        assertFalse(stage.state().getProjectiles().getFirst().isDone());
    }

    /** The night scene is dark and lit by a fire and torches. */
    @Test
    void theNightSceneIsDarkAndLitByFireAndTorches() {
        final var stage = stage(new NightScene());

        assertEquals(DayPhase.NIGHT, stage.state().getDayCycle().phase());
        assertTrue(stage.state().getLights().size() >= 3, "a campfire and two standing torches");
        assertEquals(ItemType.TORCH, stage.state().getPlayer().getActiveItemType());
        assertTrue(buildingsAround(stage).containsAll(Set.of(BuildingType.CAMPFIRE, BuildingType.STANDING_TORCH)));
    }

    /** The base scene is a fenced yard with workstations and a preview of the next piece. */
    @Test
    void theBaseSceneIsAFencedYardWithWorkstationsAndAPreviewOfTheNextPiece() {
        final var stage = stage(new BaseScene());

        assertTrue(buildingsAround(stage).containsAll(Set.of(BuildingType.FENCE, BuildingType.FENCE_GATE,
                BuildingType.WORKBENCH, BuildingType.FURNACE, BuildingType.ANVIL, BuildingType.CHEST,
                BuildingType.CAMPFIRE)));
        assertEquals(ItemType.HAMMER, stage.state().getPlayer().getActiveItemType());
        assertEquals(BuildingType.STONE_OVEN, stage.ghost().orElseThrow().type());
    }

    /** The crafting scene has a workbench and a pack to craft from. */
    @Test
    void theCraftingSceneHasAWorkbenchAndAPackToCraftFrom() {
        final var stage = stage(new CraftingScene());

        assertTrue(buildingsAround(stage).contains(BuildingType.WORKBENCH));
        assertTrue(stage.state().getPlayer().getItemCount(
                new Item(ItemType.STONE, 1)) >= 3);
    }

    /** The wildlife scene shows the animals of the wetland and a monster. */
    @Test
    void theWildlifeSceneShowsTheAnimalsOfTheWetlandAndAMonster() {
        final var stage = stage(new WildlifeScene());

        final var species = EnumSet.noneOf(Species.class);
        stage.state().getCreatures().forEach(c -> species.add(c.species()));
        assertTrue(species.containsAll(Set.of(Species.DUCK, Species.FROG, Species.RABBIT, Species.BOAR,
                Species.SLIME)), species.toString());
    }
}

package com.feuerschvenger.perlinsedge.config;

import com.feuerschvenger.perlinsedge.domain.entities.creatures.Species;
import com.feuerschvenger.perlinsedge.domain.entities.items.Item;
import com.feuerschvenger.perlinsedge.domain.entities.items.ItemType;
import com.feuerschvenger.perlinsedge.domain.world.model.ResourceType;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LootManagerTest {

    /** Seeded, so the draws of a run are the same on every run; the tests only assert ranges, so order is free. */
    private static final Random RANDOM = new Random(7L);
    private static final int DRAWS = 2000;

    private final LootManager loot = LootManager.getInstance();

    private List<Item> creatureLoot(Species species) {
        return loot.generateLootForCreature(species, RANDOM);
    }

    /** The smallest and the largest quantity of each item over many seeded draws of a species. */
    private Map<ItemType, int[]> extremes(Species species) {
        final Map<ItemType, int[]> found = new EnumMap<>(ItemType.class);
        for (int i = 0; i < DRAWS; i++) {
            for (Item item : creatureLoot(species)) {
                final int[] range = found.computeIfAbsent(item.getType(),
                        type -> new int[]{Integer.MAX_VALUE, Integer.MIN_VALUE});
                range[0] = Math.min(range[0], item.getQuantity());
                range[1] = Math.max(range[1], item.getQuantity());
            }
        }
        return found;
    }

    /** Asserts that an item was dropped with exactly the lowest and the highest quantity of its table range. */
    private static void assertReaches(Map<ItemType, int[]> found, ItemType type, int min, int max) {
        assertTrue(found.containsKey(type), type + " is never dropped");
        assertEquals(min, found.get(type)[0], type + " lowest quantity");
        assertEquals(max, found.get(type)[1], type + " highest quantity");
    }

    private static Map<ItemType, Integer> byType(List<Item> items) {
        return items.stream().collect(Collectors.toMap(Item::getType, Item::getQuantity));
    }

    @Test
    void isASingleton() {
        assertSame(LootManager.getInstance(), LootManager.getInstance());
    }

    @RepeatedTest(50)
    void treeDropsAlwaysContainWoodWithinTheTableRange() {
        Map<ItemType, Integer> drops = byType(loot.generateLootForResource(ResourceType.TREE));

        assertTrue(drops.containsKey(ItemType.WOOD_LOG));
        assertTrue(drops.get(ItemType.WOOD_LOG) >= 4 && drops.get(ItemType.WOOD_LOG) <= 6);
        assertTrue(drops.getOrDefault(ItemType.FIBER, 0) <= 2);
        assertTrue(drops.getOrDefault(ItemType.STICK, 0) <= 4);
    }

    /** A resource drop drawn from a generator with the same seed is the same drop. */
    @Test
    void aResourceDropFromTheSameSeedIsTheSameDrop() {
        final var first = loot.generateLootForResource(ResourceType.TREE, new Random(5L));
        final var second = loot.generateLootForResource(ResourceType.TREE, new Random(5L));

        assertEquals(byType(first), byType(second));
        assertTrue(byType(first).containsKey(ItemType.WOOD_LOG));
    }

    @RepeatedTest(50)
    void skeletonsDropBonesAndUpToThreeArrows() {
        Map<ItemType, Integer> drops = byType(creatureLoot(Species.SKELETON));

        assertTrue(Set.of(ItemType.BONE, ItemType.ARROW).containsAll(drops.keySet()), drops.keySet().toString());
        assertTrue(drops.get(ItemType.BONE) >= 2 && drops.get(ItemType.BONE) <= 4);
        assertTrue(drops.getOrDefault(ItemType.ARROW, 0) <= 3);
    }

    @Test
    void skeletonsDropAnyNumberOfArrowsFromNoneToThree() {
        Set<Integer> seen = new java.util.HashSet<>();
        for (long seed = 0; seed < 400; seed++) {
            seen.add(byType(loot.generateLootForCreature(Species.SKELETON, new java.util.Random(seed)))
                    .getOrDefault(ItemType.ARROW, 0));
        }

        assertEquals(Set.of(0, 1, 2, 3), seen);
    }

    @Test
    void theItemsOfTheCutFeaturesDoNotExist() {
        Set<String> names = java.util.Arrays.stream(ItemType.values()).map(Enum::name).collect(Collectors.toSet());

        assertTrue(names.stream().noneMatch(name -> name.equals("SHOVEL") || name.equals("FEATHER")),
                "digging and feathers are not part of the game: " + names);
    }

    @RepeatedTest(50)
    void stoneDropsAlwaysContainStone() {
        Map<ItemType, Integer> drops = byType(loot.generateLootForResource(ResourceType.STONE));

        assertTrue(drops.get(ItemType.STONE) >= 1 && drops.get(ItemType.STONE) <= 4);
        assertTrue(drops.getOrDefault(ItemType.COAL, 0) <= 1);
    }

    @RepeatedTest(50)
    void crystalDropsAlwaysContainCrystals() {
        Map<ItemType, Integer> drops = byType(loot.generateLootForResource(ResourceType.CRYSTALS));

        assertTrue(drops.get(ItemType.CRYSTALS) >= 1 && drops.get(ItemType.CRYSTALS) <= 3);
    }

    @RepeatedTest(50)
    void ironOreDropsAlwaysContainIronOre() {
        Map<ItemType, Integer> drops = byType(loot.generateLootForResource(ResourceType.IRON_ORE));

        assertTrue(drops.get(ItemType.IRON_ORE) >= 1 && drops.get(ItemType.IRON_ORE) <= 3);
        assertTrue(drops.getOrDefault(ItemType.STONE, 0) <= 2);
    }

    @RepeatedTest(50)
    void slimeAlwaysDropsSlimeBalls() {
        Map<ItemType, Integer> drops = byType(creatureLoot(Species.SLIME));

        assertEquals(Set.of(ItemType.SLIME_BALL), drops.keySet());
        assertTrue(drops.get(ItemType.SLIME_BALL) >= 1 && drops.get(ItemType.SLIME_BALL) <= 3);
    }

    @RepeatedTest(50)
    void mimicAlwaysDropsCrystalsAndPotions() {
        Map<ItemType, Integer> drops = byType(creatureLoot(Species.MIMIC));

        assertTrue(drops.get(ItemType.REFINED_CRYSTALS) >= 3 && drops.get(ItemType.REFINED_CRYSTALS) <= 10);
        assertTrue(drops.get(ItemType.POTION_HEALTH) >= 1 && drops.get(ItemType.POTION_HEALTH) <= 3);
    }

    @Test
    void generatedItemsAlwaysHavePositiveQuantity() {
        for (int i = 0; i < 200; i++) {
            loot.generateLootForResource(ResourceType.TREE).forEach(item -> assertTrue(item.getQuantity() > 0));
        }
    }

    @Test
    void everySpeciesHasADropTable() {
        for (Species species : Species.values()) {
            assertFalse(extremes(species).isEmpty(), species + " drops nothing over " + DRAWS + " draws");
        }
    }

    @Test
    void aRabbitDropsOneMeatAndZeroOrOneLeather() {
        final Map<ItemType, int[]> found = extremes(Species.RABBIT);

        assertReaches(found, ItemType.RAW_MEAT, 1, 1);
        assertReaches(found, ItemType.LEATHER, 1, 1);
        assertEquals(Set.of(ItemType.RAW_MEAT, ItemType.LEATHER), found.keySet());
    }

    @Test
    void aRabbitSometimesDropsNoLeatherAtAll() {
        final boolean sawNoLeather = Stream.generate(() -> creatureLoot(Species.RABBIT)).limit(DRAWS)
                .anyMatch(items -> byType(items).get(ItemType.LEATHER) == null);

        assertTrue(sawNoLeather);
    }

    @Test
    void aBoarDropsTwoToThreeMeatAndOneToTwoLeather() {
        final Map<ItemType, int[]> found = extremes(Species.BOAR);

        assertReaches(found, ItemType.RAW_MEAT, 2, 3);
        assertReaches(found, ItemType.LEATHER, 1, 2);
        assertEquals(Set.of(ItemType.RAW_MEAT, ItemType.LEATHER), found.keySet());
    }

    @Test
    void aDuckDropsExactlyOneMeat() {
        final Map<ItemType, int[]> found = extremes(Species.DUCK);

        assertReaches(found, ItemType.RAW_MEAT, 1, 1);
        assertEquals(Set.of(ItemType.RAW_MEAT), found.keySet());
    }

    @Test
    void aFrogDropsZeroOrOneMeatAndNothingElse() {
        final Map<ItemType, int[]> found = extremes(Species.FROG);

        assertReaches(found, ItemType.RAW_MEAT, 1, 1);
        assertEquals(Set.of(ItemType.RAW_MEAT), found.keySet());
        assertTrue(Stream.generate(() -> creatureLoot(Species.FROG)).limit(DRAWS).anyMatch(List::isEmpty),
                "a frog sometimes drops nothing");
    }

    @Test
    void theSameSeedGivesTheSameDropAndOtherSeedsGiveOtherDrops() {
        final List<Item> first = loot.generateLootForCreature(Species.BOAR, new Random(11L));
        final List<Item> again = loot.generateLootForCreature(Species.BOAR, new Random(11L));

        assertEquals(describe(first), describe(again));
        assertTrue(Stream.iterate(0L, seed -> seed + 1).limit(DRAWS)
                        .anyMatch(seed -> !describe(loot.generateLootForCreature(Species.BOAR, new Random(seed)))
                                .equals(describe(first))),
                "a boar does not always drop the same");
    }

    @ParameterizedTest
    @EnumSource(Species.class)
    void everySpeciesHasALootEntryThatDropsSomething(Species species) {
        final boolean dropsSomething = Stream.generate(() -> creatureLoot(species)).limit(DRAWS)
                .anyMatch(drops -> !drops.isEmpty());

        assertTrue(dropsSomething, species + " has no loot table entry");
    }

    private static String describe(List<Item> items) {
        return items.stream().map(item -> item.getType() + "x" + item.getQuantity()).collect(Collectors.joining(","));
    }

    @Test
    void lootEntryValidatesItsRange() {
        assertThrows(IllegalArgumentException.class, () -> new LootManager.LootEntry(ItemType.STONE, -1, 2));
        assertThrows(IllegalArgumentException.class, () -> new LootManager.LootEntry(ItemType.STONE, 3, 2));
        assertEquals(2, new LootManager.LootEntry(ItemType.STONE, 2, 2).minQuantity());
    }
}

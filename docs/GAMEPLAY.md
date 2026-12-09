<picture>
  <source media="(prefers-color-scheme: dark)" srcset="assets/brand/header-strip-dark.svg">
  <img src="assets/brand/header-strip-light.svg" alt="Perlin's Edge" width="100%">
</picture>

# Gameplay

Everything a player needs to know about Perlin's Edge: how to move, what to chop, what to smelt, where to respawn and who is waiting in the dark. The world is made of noise, so it will never be the same twice, but the rules below are always the same.

This page is the manual. The short pitch lives in the [README](../README.md), and the things that are not in the game yet (a bed, saving and loading, farming and more) are listed in [ROADMAP.md](ROADMAP.md).

![A new world, seen from above the player](images/showcase/01-overview.png)

## The loop in one picture

You start empty-handed, in a clearing, on a 300 by 300 tile map. Punching trees works, but it works slowly, so the first minutes are about getting real tools. After that the game is a ladder: stone tools, a workbench, iron, an anvil, iron tools, and a base that is still standing when the sun goes down.

```mermaid
%%{init: {"theme": "base", "themeVariables": {"fontFamily": "Segoe UI, Helvetica, Arial, sans-serif", "primaryColor": "#fcf4e4", "primaryBorderColor": "#1d1830", "primaryTextColor": "#1d1830", "lineColor": "#2a4f94", "textColor": "#1d1830", "edgeLabelBackground": "#fcf4e4"}}}%%
flowchart LR
  A[Gather: logs, sticks, stone, flint, coal] --> B[Craft the hammer and a workbench]
  B --> C[Stone axe, pickaxe, sword and bow]
  C --> D[Mine iron ore]
  D --> E[Smelt ingots in a furnace]
  E --> F[Build an anvil and forge iron tools]
  F --> G[Break crystals for potions]
  C --> H[Hunt for meat, cook it]
  F --> I[Build a base with light and a sleeping bag]
  H --> I
  G --> I
  I --> J[Survive the night]
  J --> A
  classDef gather fill:#459b4c,stroke:#1d1830,color:#fcf4e4
  classDef craft fill:#dba867,stroke:#1d1830,color:#1d1830
  classDef iron fill:#2a4f94,stroke:#1d1830,color:#fcf4e4
  classDef magic fill:#a96af0,stroke:#1d1830,color:#1d1830
  classDef fire fill:#ffa02a,stroke:#1d1830,color:#1d1830
  class A,H gather
  class B,C craft
  class D,E,F iron
  class G magic
  class I,J fire
```

## Contents

- [Controls](#controls)
- [Debug keys](#debug-keys)
- [The player](#the-player)
- [Maps](#maps)
- [Resources and tools](#resources-and-tools)
- [Items](#items)
- [Crafting](#crafting)
- [Processing stations](#processing-stations)
- [Building](#building)
- [Creatures](#creatures)
- [Combat](#combat)
- [Day, night and light](#day-night-and-light)
- [Dropping and picking up](#dropping-and-picking-up)

## Controls

The mouse does the walking and the working, the keyboard does the choosing.

### Mouse

| Input | Effect |
|---|---|
| Right click on a tile | Walk there, around obstacles, in eight directions. Cancels whatever you were walking to do |
| Left click on a resource | Walk up to it and hit it with the item in hand. Out of reach, you walk first and the hit lands on arrival |
| Left click on a creature | Attack it with the item in hand. You chase it while it moves. A creature on a tile wins over whatever else is there |
| Left click on a chest | Open it next to your own bag |
| Left click on a workbench or anvil | Open its crafting list |
| Left click on a furnace, stone oven or campfire | Load the item in hand into it, one unit per click. With nothing it accepts in hand, a hint tells what it holds and what it takes |
| Left click on a fence gate | Open or close it |
| Left click on a sleeping bag | Make it your spawn point |
| Left click on the minimap | Centre the camera there |
| Mouse wheel | Cycle the hotbar slot. Wheel up goes left |
| Ctrl and mouse wheel | Zoom, in three steps (1.0, 1.5 and 2.0) around the cursor |
| Pointer within 30 pixels of the window edge | Pan the camera |

The clicked tile flashes green when the click was accepted and red when it was refused. A click that did nothing, such as one during the cooldown of a target you just hit, does not flash: the hit waits for the cooldown and lands by itself.

### Keyboard

| Key | Effect |
|---|---|
| `1` to `9` | Select that hotbar slot |
| `I` | Open or close the inventory and its crafting list |
| `E` | Use the item in hand: drink a potion or eat meat |
| `Q` | Throw one item out of the hovered or selected slot, or out of your hand while exploring |
| `Ctrl` and `Q` | Throw the whole stack |
| `R` | Turn the selected building piece a quarter turn clockwise (hammer in hand) |
| `Space` | Centre the camera on the player |
| `Esc` | With the hammer in hand and a piece selected: put the piece away. Otherwise: pause menu |

In the inventory, drag a stack to move, stack or swap it. Drop it outside the panel to throw it into the world, right click while dragging to throw a single item, and `Ctrl` and click to send a whole stack to the other side (hotbar and bag, or bag and open chest).

## Debug keys

> [!NOTE]
> F1 to F5 do nothing unless the game was launched with the `--debug` program argument. In an IDE, add it to the program arguments of the run configuration.

| Key | Needs | Effect |
|---|---|---|
| `F1` | `--debug` | Toggle the debug overlay: frame rate, the sky (day, phase and clock), the player and the tile under the mouse |
| `F2` | `--debug` and F1 on | Grayscale view of the noise the terrain was built from |
| `F3` | `--debug`, F1 and F2 on | Print each tile's noise value on top of the grayscale view |
| `F4` | `--debug` and F1 on | Replace the world with a new one of the same type and a new random seed. The clock and the day number carry over |
| `F5` | `--debug` | Toggle fast time: a whole day passes in about 40 seconds, so you can watch the sun cross the sky |

## The player

| Stat | Value |
|---|---|
| Health | 100, with no natural regeneration. Potions and food are how you heal |
| Walking speed | 5 tiles per second |
| Slots | 9 hotbar slots plus 18 bag slots |
| Stacks | 64 for materials, food, torches and arrows, 8 for potions, 1 for tools, weapons and the hammer |

Only the item in the selected hotbar slot counts as being in hand. A pickaxe sitting in your bag is just a heavy memory, so put your tools on the hotbar.

When you die, everything you carry falls on the tiles around you and your bag is empty. After 5 seconds you respawn, in this order of preference: at your active sleeping bag (which the respawn uses up), at the spot where the world began if no enemy is near, or on a random safe tile. Your things stay on the ground for 5 minutes, so go and get them.

## Maps

Every new game picks one of eight map types and rolls a fresh seed, so you never get the same island twice. All maps are 300 by 300 tiles and have stone, iron, crystals and trees: the generator keeps each one inside the same ranges (about 200 to 600 rocks, 40 to 100 iron deposits, 10 to 30 crystal clusters and at least 400 trees). Water, deep or shallow, blocks walking until you bridge it. Hostile creatures are kept at least 24 tiles from where you start.

| Map | What makes it different |
|---|---|
| Dense Forest | Rolling forest on wet ground, a few rivers, thick groves. Trees cover roughly a third of the land, with clearings joined by trails. The friendliest start and the most rabbits and boars |
| Swamp | Wide shallows, swamp on wet lowland, many rivers, thick groves. Frogs and ducks everywhere, few rabbits |
| Islands | A deep sea with a few large islands and several small ones ringed by sand, at least five in total. You will want planks for bridges |
| Desert | Sand and rocky ground, a trimmed sea, a few rare oases. The trees are palms and cacti, and the land is quiet apart from rabbits and a handful of boars and ducks |
| Tundra | Frozen coasts and lakes, snow and forest by temperature and moisture, wide groves. Rabbits and boars only |
| Rivers | Grassland and swampy lowland cut by a few long rivers that cross the whole map. Trees grow thicker along the banks. Ducks and frogs on the water |
| Mediterranean | A long coast along one edge, a sandy shore and grassland with thick groves |
| Mountainous | Ridges of rock nobody can walk on, cut by narrow passes into valleys that each have a clearing, with lakes high between the peaks. Plenty of ore, few trees, rabbits and boars only |

## Resources and tools

Four things can be hit in the world. The tool in hand sets how hard you hit and whether you can hit at all.

| Resource | Health | Needs | Drops |
|---|---|---|---|
| Tree | 30 | Nothing, an axe is faster | Wood logs 4 to 6, sticks 0 to 4, fiber 0 to 2 |
| Stone rock | 30 | Nothing, a pickaxe is faster | Stone 1 to 4, flint 0 to 3, coal 0 to 1 |
| Iron ore | 36 | Any pickaxe | Iron ore 1 to 3, stone 0 to 2 |
| Crystals | 25 | An iron pickaxe | Crystals 1 to 3, stone 0 to 2, refined crystals 0 to 1 |

Drops land on the tile of the resource and the resource is gone for good. Walk over the drops to collect them.

| In hand | Tree | Stone | Iron ore | Crystals | Hits a creature for |
|---|---|---|---|---|---|
| Bare hand | 4 | 4 | no | no | 10 |
| Stone axe | 10 | 4 | no | no | 12 |
| Stone pickaxe | 4 | 10 | 12 | no, too hard | 10 |
| Stone sword | 4 | 4 | no | no | 20 |
| Iron axe | 20 | 4 | no | no | 24 |
| Iron pickaxe | 4 | 20 | 24 | 18 | 20 |
| Iron sword | 4 | 4 | no | no | 40 |
| Hammer or bow | 4 | 4 | no | no | 10 |

A tool that does not suit a tree or a rock hits it like a bare hand. A suitable tool swings every 0.3 seconds, and anything else every 0.6 seconds. In practice the right tool breaks a tree or a rock in three hits, an iron tool in two, and a bare hand in about eight.

```mermaid
%%{init: {"theme": "base", "themeVariables": {"fontFamily": "Segoe UI, Helvetica, Arial, sans-serif", "primaryColor": "#fcf4e4", "primaryBorderColor": "#1d1830", "primaryTextColor": "#1d1830", "lineColor": "#2a4f94", "textColor": "#1d1830", "edgeLabelBackground": "#fcf4e4"}}}%%
flowchart TD
  H[Bare hand] -->|trees and rocks, slowly| W[Logs, stone, flint, coal]
  W --> S[Stone pickaxe]
  S -->|iron ore| I[Iron ore]
  I -->|furnace| G[Iron ingots]
  G -->|anvil| P[Iron pickaxe]
  P -->|crystals| C[Crystals]
  classDef start fill:#459b4c,stroke:#1d1830,color:#fcf4e4
  classDef mid fill:#dba867,stroke:#1d1830,color:#1d1830
  classDef top fill:#a96af0,stroke:#1d1830,color:#1d1830
  class H,W start
  class S,I,G mid
  class P,C top
```

> [!TIP]
> Holding the wrong tool earns a hint instead of a hit. A stone pickaxe on crystals tells you it is too hard and that you need an iron one.

## Items

Raw materials: wood log, wood plank, stone, stone brick, iron ore, iron ingot, crystals, refined crystals, coal, charcoal, fiber, slime ball, stick, leather, bone, flint. Food: raw meat and cooked meat. Equipment: torch, hammer, bow, arrow, health potion, and the stone and iron versions of the axe, pickaxe and sword.

Three of them heal when you press `E` with the item in hand, and refuse politely at full health.

| Item | Heals |
|---|---|
| Health potion | 50 |
| Cooked meat | 20 |
| Raw meat | 5 |

<details>
<summary>Where every item comes from</summary>

| Item | Source |
|---|---|
| Wood log | Trees |
| Stick | Trees, or four from one log |
| Fiber | Trees |
| Stone | Rocks, iron ore, crystals |
| Flint | Rocks, or from two stone |
| Coal | Rocks |
| Iron ore | Iron deposits |
| Crystals | Crystal clusters |
| Refined crystals | Crystal clusters, mimics |
| Slime ball | Slimes |
| Bone | Skeletons |
| Arrow | Crafted, skeletons |
| Raw meat | Rabbits, boars, ducks, frogs |
| Leather | Rabbits, boars |
| Wood plank | Four from one log |
| Stone brick | Four from one stone at a workbench |
| Iron ingot | Smelted from iron ore in a furnace |
| Charcoal | Logs burnt down in a furnace |
| Cooked meat | Raw meat in a campfire or stone oven |
| Health potion | Crafted at a workbench, mimics |

Bone and leather have no use yet. Bones are for a future where skeletons are more than target practice, and leather waits for the bed on the [roadmap](ROADMAP.md).

</details>

## Crafting

Press `I` to open the inventory. The crafting list sits next to your bag, shows what each recipe needs and greys out what you cannot afford. Pick a recipe and press Craft. Three places have a list of their own.

| Place | How to open | What it makes |
|---|---|---|
| Inventory | `I` | The basics: planks, sticks, flint, torches and the hammer |
| Workbench | Click a workbench | Stone tools, the bow and arrows, stone bricks, health potions |
| Anvil | Click an anvil | Iron tools |

![Crafting at a workbench](images/showcase/05-crafting.png)

<details>
<summary>Every item recipe</summary>

| Place | Output | Ingredients |
|---|---|---|
| Inventory | 4 wood planks | 1 wood log |
| Inventory | 4 sticks | 1 wood log |
| Inventory | 1 flint | 2 stone |
| Inventory | 4 torches | 1 stick, 1 coal |
| Inventory | Hammer | 2 sticks, 2 stone |
| Workbench | Stone axe | 3 stone, 2 sticks |
| Workbench | Stone pickaxe | 3 stone, 2 sticks |
| Workbench | Stone sword | 2 stone, 1 stick |
| Workbench | Bow | 3 sticks, 4 fiber |
| Workbench | 4 arrows | 1 stick, 1 flint |
| Workbench | 4 stone bricks | 1 stone |
| Workbench | Health potion | 1 crystals, 2 fiber, 1 slime ball |
| Anvil | Iron axe | 3 iron ingots, 2 sticks |
| Anvil | Iron pickaxe | 3 iron ingots, 2 sticks |
| Anvil | Iron sword | 2 iron ingots, 1 stick |

</details>

## Processing stations

A furnace, a stone oven and a campfire work on their own once loaded, while you are off doing something heroic. Hold the item you want to load, click the station, and one unit goes in per click. The input and the fuel have a cap each, shared by everything of that role. The station finishes the unit it started before it looks at the next one and waits when the fuel runs out. Finished products land on the ground in front of the station and stay there until you pick them up.

| Station | Does | Time per unit | Fuel | Caps (input and fuel) | Solid |
|---|---|---|---|---|---|
| Furnace | Iron ore into iron ingot | 10 s | One coal or charcoal per ingot | 20 and 20 | Yes |
| Furnace | Wood log into charcoal | 8 s | None | 20 and 20 | Yes |
| Stone oven | Raw meat into cooked meat | 6 s | One wood log cooks two pieces | 20 and 20 | Yes |
| Campfire | Raw meat into cooked meat | 15 s | One wood log burns for 60 s | 10 and 10 | No |

A wood log is an input in the furnace, not a fuel, so a furnace fed only logs makes charcoal and then burns that charcoal to smelt iron. The campfire and the stone oven take logs as fuel. A lit furnace, oven or campfire gives off light, see [Day, night and light](#day-night-and-light).

## Building

Hold the hammer and you are in build mode: a palette of building pieces appears above the hotbar, each card showing its icon, name and whether you can afford it, and the cost of the selected piece is shown at the bottom left. Click a card to choose a piece, and it stays chosen until you choose another. Put the hammer away (select another hotbar slot) and the palette goes with it.

| In build mode | Effect |
|---|---|
| Left click on a tile | Place the selected piece |
| Right click on a piece | Demolish it |
| `R` | Rotate the selected piece a quarter turn |
| `Esc` | Put the piece away, so a click places nothing. A second press opens the pause menu |

The tile under the cursor is tinted so you know before you click: green when the piece can go there, orange when you lack the materials, red when the spot is not allowed, yellow when no piece is selected.

![A small base](images/showcase/04-base.png)

Demolishing gives back the share of the cost that matches the health left, rounded down, so a fresh piece returns everything. A chest spills its contents on its own tile and a station spills what it was holding. Nothing in the game damages a building yet, so for now every piece you place is a fresh one.

| Piece | Cost | Notes |
|---|---|---|
| Bridge | 10 planks | Goes on free water that shares an edge with land or another bridge. A floor: pieces stand on top of it. Two orientations |
| Cobblestone path | 1 stone brick | Paves walkable land. Looks only, you walk on it just the same, and other pieces can still stand on it |
| Fence | 2 wood logs | A solid post that joins the fences and gates around it |
| Fence gate | 2 planks, 4 sticks | Joins the fence on both ends. Click it, hammer away, to open it for yourself. Monsters cannot open it, and it will not close on someone standing in it. Two orientations |
| Chest | 6 planks | Nine slots. Four orientations |
| Furnace | 8 stone, 2 coal | See [Processing stations](#processing-stations) |
| Stone oven | 6 stone bricks, 2 coal | See [Processing stations](#processing-stations) |
| Campfire | 3 wood logs, 1 flint | Does not block walking. Lit only while it has fuel |
| Anvil | 5 iron ingots, 3 stone | Opens the iron crafting list |
| Workbench | 4 planks | Opens the workbench crafting list |
| Standing torch | 1 stick, 1 coal | A light on a post. Does not block walking. The one piece that can also stand on a bridge |
| Sleeping bag | 6 fiber | Click it to make it your spawn point. See below |

Pieces never go on a tree or a rock, and a solid piece cannot be placed on a tile where you or a creature stand or are heading ("Something is standing there"). Chests, furnaces, ovens, anvils, workbenches and sleeping bags can be turned in four directions.

The sleeping bag is the one gentle thing about dying. Click a bag and your spawn point is set (the hint says so). Only one bag is active at a time, and the respawn uses it up with no refund, so pack a spare. A proper bed is on the [roadmap](ROADMAP.md).

## Creatures

Two families share the world: monsters that want you gone, and wildlife that mostly wants to be left alone.

### Monsters

Monsters are scattered at the start (about 120 slimes, 24 skeletons and 12 mimics on a 300 by 300 map) and they do not come back once killed. They follow the same rules by day and by night: the dark only makes them harder to see.

| Monster | Health | Notices you | Attack | Drops |
|---|---|---|---|---|
| Slime | 30 | Within 8 tiles, gives up past 12 | 10 damage. Winds up for 0.6 s, strikes, then waits 1.5 s. Hops after you | Slime balls 1 to 3 |
| Skeleton | 30 | Within 10 tiles, gives up past 15 | 8 in melee within 1.5 tiles, or an arrow of 6 damage from 2 to 7 tiles away when it sees you. One attack every 2.5 s | Bones 2 to 4, arrows 0 to 3 |
| Mimic | 50 | Within 2.5 tiles, or when hit | 20 damage every 2 s. Sits still looking like a chest until it is woken | Refined crystals 3 to 10, health potions 1 to 3 |

Slimes are the annoying neighbours of the world: individually harmless, never alone. Skeletons stop walking when they see you within 6 tiles so that the arrows have a clear line, so break the line of sight behind a tree or a wall, or close the distance and make them swing instead. Their arrows hit only you and are lost where they land. A hit from you wakes a monster from any distance.

![The player in a fight](images/showcase/02-combat.png)

### Wildlife

Wildlife lives on its own terrain, wanders around a home tile and is a source of raw meat and leather.

| Animal | Temperament | Health | Lives in | Drops |
|---|---|---|---|---|
| Rabbit | Passive: runs when you come within 5 tiles | 8 | Open land, not on beaches or ice | Raw meat 1, leather 0 to 1 |
| Duck | Passive: flees within 5 tiles | 8 | Water edges: shallows, rivers and coasts near the shore | Raw meat 1 |
| Frog | Passive: flees within 3 tiles | 4 | Wetland: swamp, shallows and the land beside water | Raw meat 0 to 1 |
| Boar | Defensive: ignores you until you hit it, then charges | 40 | Woodland: grass, forest, savanna, snow, swamp and rocky ground | Raw meat 2 to 3, leather 1 to 2 |

A boar hits for 8 every 1.5 seconds, chases while you stay within 6 tiles and gives up when you get 12 tiles away or after 4 seconds out of range. Only a hit from you provokes it. Pick your fights: a boar is a lot of meat, and a lot of boar.

Each map has its own mix of animals at the start (numbers are for a 300 by 300 map).

| Map | Rabbits | Boars | Ducks | Frogs |
|---|---|---|---|---|
| Dense Forest | 36 | 20 | 5 | 9 |
| Swamp | 9 | 7 | 23 | 41 |
| Islands | 27 | 7 | 23 | 0 |
| Desert | 23 | 4 | 5 | 0 |
| Tundra | 27 | 11 | 0 | 0 |
| Rivers | 27 | 14 | 23 | 14 |
| Mediterranean | 32 | 14 | 9 | 7 |
| Mountainous | 23 | 9 | 0 | 0 |

Hunt a species down and it comes back. Every 30 seconds, the species that has fallen furthest below 60 percent of its starting number gets one new animal, on a tile of its own habitat at least 32 tiles from you, so it appears out of view. A species is never topped up above its starting number, and one that found no habitat at the start never returns. Monsters are not part of this.

![Wildlife](images/showcase/06-wildlife.png)

## Combat

Combat is a click. Left click a creature with something in hand and you walk up and hit it, or shoot it.

- **Melee.** Reach is the tile you stand on and the eight around it. You attack every 0.8 seconds with the damage of the item in hand (see the table in [Resources and tools](#resources-and-tools)). A swing that comes too early waits for the cooldown and lands by itself.
- **The bow.** With the bow in hand, a left click on a creature shoots an arrow when it is within 9 tiles and you have a clear line of sight, using one arrow. It hits for 14 and can shoot every 0.7 seconds. Without arrows you get a hint and nothing else, and a click on the ground never shoots, it only walks. The arrow flies at 12 tiles per second, faster than any monster arrow, so you win the range game if you keep moving.
- **Arrow recovery.** An arrow that misses lies where it landed, and an arrow that hits survives 30 percent of the time. Walk over them to pick them up.
- **Healing.** There is no regeneration, so carry potions or cooked meat and press `E` when it counts.

## Day, night and light

The sky runs on a 20 minute cycle: 2.5 minutes of dawn, 10 minutes of day, 1.5 minutes of dusk and 6 minutes of night. A new game begins in the morning, at 06:00 on the clock, as the dawn ends. The sun crosses the sky and casts shadows shaped like what it lights, the world tints warm at dawn and dusk and goes deep blue at night, dark enough that you can still just play but would rather not.

![The world at night](images/showcase/03-night.png)

Light is what the night is about, and it comes from a few places.

| Light | Radius | When it shines |
|---|---|---|
| Torch in hand | 4.5 tiles | Only while the torch is the selected item. Flickers warmly |
| Standing torch | 4.5 tiles | Always |
| Campfire | 6.5 tiles | While it has fuel |
| Furnace and stone oven | 2.5 tiles | While working |

## Dropping and picking up

Items lie in the world as piles. Step onto the tile of a pile and it goes into your bag. Resources and creatures drop where they were, stations drop in front of themselves, and anything you throw lands up to two tiles away in the direction you face and merges with piles of the same kind around it, up to a full stack, so a long row of throws does not leave a scatter of stragglers.

| Pile | Lifetime | Picked up |
|---|---|---|
| Thrown by you, or dropped when you die | 5 minutes | After 2 seconds, so you can step away from a stack you just threw |
| From resources, creatures and building refunds | 5 minutes | Immediately |
| Products of a station | Never expires | Immediately |

The timer restarts whenever a pile absorbs another drop.

---

[Back to the README](../README.md) · Next: [Architecture](ARCHITECTURE.md)

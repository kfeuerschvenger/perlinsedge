<picture>
  <source media="(prefers-color-scheme: dark)" srcset="assets/brand/header-strip-dark.svg">
  <img src="assets/brand/header-strip-light.svg" alt="Perlin's Edge" width="100%">
</picture>

# Architecture

How the world of Perlin's Edge is made, simulated and drawn: a domain that knows nothing of JavaFX, a thin application layer that steps it, and a renderer that paints what the domain says.

This page covers the layers, the game loop, the isometric renderer with its shadows and lights, the map generation pipeline, creatures, projectiles and the capture tool. Building and running is in [ENVIRONMENT.md](ENVIRONMENT.md), the tests in [TESTING.md](TESTING.md) and the pipeline in [CI.md](CI.md). The pathfinder has a page of its own: [PATHFINDING.md](PATHFINDING.md).

## System

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="assets/diagrams/architecture-dark.svg">
  <img src="assets/diagrams/architecture.svg" alt="The layers of Perlin's Edge: app and managers, ui and infra/fx, domain, config, noise and the capture tools" width="100%">
</picture>

## Layers and packages

All code lives under `com.feuerschvenger.perlinsedge`, in one Java module of the same name (`module-info.java`). The dependency rule is the point of the layout: the domain imports nothing from `app`, `ui` or `infra` (only `config` for the numbers of the game), and not a single JavaFX class, so the rules of the world run and are tested without a toolkit.

| Package | What lives there | May depend on |
|---|---|---|
| `domain` | The world and its rules: `world/model` (tiles and maps), `world/generation` (the pipeline and the recipes), `world/light` and `world/time` (lights and the day cycle), `world/fauna`, `entities` (player, creatures, items, buildings, containers), `strategies`, `combat`, `pathfinding`, `crafting` | itself, and `config` for the numbers in `AppConfig` |
| `config` | `AppConfig` (the numbers of the game), `RecipeManager` and `LootManager` (crafting and loot tables) | `domain` |
| `app` | `Launcher`, `GameApplication`, `GameOrchestrator`, `GameLoop`, input wiring and the mode transitions | everything |
| `app/managers` | One manager per concern: player, interaction, combat, projectiles, buildings, stations, containers, inventory, item drops and use, the map and the fauna director. `GameStateManager` holds the state they share | `domain`, `config`, and for a few of them the panels of `ui` |
| `infra/fx` | The renderer and its layers (`graphics`), the painters (`graphics/helpers`), keyboard and mouse (`input`) and the sprite loading (`utils`) | `domain`, `config`, the shared `GameStateManager`, JavaFX |
| `infra/noise` | `FastNoiseLiteAdapter`, the one implementation of the domain `NoiseSource` port, and the vendored `FastNoiseLite` | `domain` |
| `ui` | The menus and the panels of the game (`view`) and the key controller | `domain`, `app`, JavaFX |

The only seam between the domain and a library is the noise port. `NoiseSourceFactory` is handed to the `MapGenerator`, and only `NoiseFieldsPass` may call it, which keeps the noise library out of every other pass and lets a test fill the fields by hand.

Everything that is not code, the sprites, the fonts and the menu captures, is under `src/main/resources/assets` and is loaded by name through `AssetPaths`. A missing asset is logged once at load and drawn as a stand-in shape, never per frame.

## The game loop

`GameLoop` wraps a JavaFX `AnimationTimer` around a pure `FixedStepAccumulator`. Logic advances in steps of exactly 1/60 s, and each frame ends with one render that receives `alpha`, the share of a step left in the accumulator, so moving things can be drawn between their last two positions.

```mermaid
%%{init: {'theme': 'base', 'themeVariables': {'primaryColor': '#d6e2f7', 'primaryBorderColor': '#2a4f94', 'primaryTextColor': '#1d1830', 'lineColor': '#2a4f94', 'secondaryColor': '#ffe6c2', 'tertiaryColor': '#fcf4e4'}}}%%
flowchart LR
  T[AnimationTimer frame] --> A[FixedStepAccumulator]
  A -->|0 to N steps| U["update(1/60)"]
  U --> A
  A -->|once, with alpha| R["render(alpha, delta)"]
```

Two guards keep the loop honest. A frame longer than 0.25 s is clamped, so a stall never turns into a burst of catch-up steps, and `start()` resets the accumulator, so the time spent paused is not replayed. A paused game returns from `update` at once and keeps drawing the frame with the last `alpha`.

### Update order

`GameOrchestrator.update` runs the managers in a fixed order, and the order carries rules.

| Step | What happens | Why here |
|---|---|---|
| 1 | Respawn countdown, game time, day cycle | The sky moves with the clock; the debug fast time scales the sky only, so cooldowns keep their real pace |
| 2 | Edge panning of the camera | Reads the input flags of the last frame |
| 3 | `PlayerManager.updatePlayer`, then the build mode follows the item in hand | The hammer in hand is what puts the game in build mode |
| 4 | Lights are synced | The held torch follows the player, so it is placed after the player has moved |
| 5 | `InteractionManager`, item drops, stations | Walk orders, harvesting, pickups and furnace work |
| 6 | `CombatManager.updateCreatures` | Every creature runs its own update, see below |
| 7 | `CombatManager.updateProjectiles` | Shots fly after the creatures have moved, so they meet the creatures where they now are |
| 8 | `FaunaDirector.update` | Repopulation, once every 30 s of game time |

## Rendering

The world is isometric: a tile is 64 by 32 on screen, drawn from 32 by 16 art at an integer scale. `ZoomSteps` allows only whole steps of the art scale, so every art pixel stays a crisp square at every zoom, and image smoothing is off.

```mermaid
%%{init: {'theme': 'base', 'themeVariables': {'primaryColor': '#f8e6c8', 'primaryBorderColor': '#a9702c', 'primaryTextColor': '#1d1830', 'lineColor': '#a9702c', 'secondaryColor': '#ffe6c2', 'tertiaryColor': '#fcf4e4'}}}%%
flowchart TD
  P[prepare frame and shadows] --> W[walk visible tiles: cull, queue]
  W --> Q[queue hover, player, creatures, shots, dropped items]
  Q --> G[draw ground: tiles, water, column faces]
  G --> S[shadow pass over the ground]
  S --> D[draw the depth sorted objects]
  D --> K[sky tint with the lights worked in]
  K --> N[damage numbers, hurt glow, debug text]
```

- **Culling and queues.** `ScreenCulling` is the one visibility test every tile pass shares. The drawables of a frame live in a `RenderQueue` whose instances are recycled, so a steady frame allocates almost nothing. Tiles are queued row by row, which is already back to front for blocks of one size; everything else is sorted by depth.
- **Water and columns.** Land tops are drawn at the tile position and the water sheet half a depth step lower. `ColumnPainter` draws the sunk bed under water and the side faces a lower neighbour exposes. `TilePicker` answers which tile is under the mouse by looking at both layers and returning what the player sees on top.
- **Shadows.** Every shadow of a frame is cast into a `ShadowLayer` at the resolution of the art, one cell per art pixel, keeping the strongest alpha of any shadow in a cell, so two overlapping shadows are as dark as one. Static casters (trees, rocks, buildings) go into a window larger than the canvas that stays put while the camera pans inside it, and the dynamic ones (player, creatures) into a layer the size of the canvas. Masks are cached per shape, sun and sub-cell anchor.
- **The sun.** `DayCycle` is a pure function of the seconds elapsed: dawn, day, dusk and night, with eased transitions. `SunScreenMapping` turns the position of the sun into a shadow direction on the isometric screen, a morning shadow to the left, a noon shadow toward the viewer and an evening shadow to the right.
- **Lights.** Sources are registered in the `LightRegistry` (a placed torch, campfire, furnace or oven is a `BuildingLight`, the held torch a `HeldTorch`) with a radius, a colour, an intensity and a `Flicker`. `LightLayer` works out one cell per art pixel, measures distance on the ground so a circle of tiles becomes an ellipse twice as wide as tall, and combines overlapping lights as `1 - (1 - a)(1 - b)`. The sky tint is turned toward the colour of the light, so a lit patch is a warm wash and never a hole that shows plain ground.
- **Flat tiles and decals.** Tile types without art are drawn as baked solid-colour blocks (`FlatTiles`). Ground decals and the water shimmer are pure functions of the tile coordinates, the world seed and the game time, so nothing about them is stored.

The renderer reads the domain and never writes it, which is also why the capture tool can drive the real renderer offscreen.

## Map generation

A map is built by running the passes of a recipe, in order, over flat arrays.

```mermaid
%%{init: {'theme': 'base', 'themeVariables': {'primaryColor': '#d5eed6', 'primaryBorderColor': '#2f7a37', 'primaryTextColor': '#1d1830', 'lineColor': '#2f7a37', 'secondaryColor': '#ffe6c2', 'tertiaryColor': '#fcf4e4'}}}%%
flowchart LR
  REQ["MapRequest: type, seed, size"] --> GEN[MapGenerator]
  GEN --> REC["MapRecipes picks the MapRecipe of the type"]
  REC --> PIPE[GenerationPipeline]
  PIPE --> P1[NoiseFieldsPass]
  P1 --> P2[terrain, water, rivers]
  P2 --> P3[rock, stone, vegetation]
  P3 --> P4[SpawnPass]
  P4 --> P5[ResourceBalancePass]
  P5 --> P6[ForestFloorPass]
  P6 --> ASM[TileMapAssembler]
  ASM --> MAP[TileMap]
```

- **`MapRequest`** is everything that varies between two generations: the type, the seed and the size. The game draws a new seed for every world, at the size configured in `AppConfig` (300 by 300 tiles). The same request always gives the same map, and one `MapGenerator` serves any number of threads because it keeps no state.
- **`GenerationContext`** holds flat arrays, one per layer, indexed by `y * width + x`, so a pass walks memory in order and creates no object per tile. `TileMapAssembler` is the only place that creates `Tile` and `Resource` objects.
- **`GenerationPass`** is one step. A pass reads and writes the context and nothing else, so each one is tested on a small context. A pass that draws random numbers asks the context for a stream with a salt of its own, and the pipeline gives each occurrence of a repeated pass a different stream.
- **`MapRecipe`** is a type and a list of passes. `MapRecipes` holds one per `MapType` and refuses to build if a recipe is for the wrong type. All eight recipes share the same skeleton and differ in their passes and numbers:

| Map type | What its recipe adds to the skeleton |
|---|---|
| Dense Forest | Sea level, clearings joined by trails, vegetation by share |
| Swamp | Swamp ground rules and shallow-water rivers |
| Islands | `IslandShapePass` and a `LandmassHintPass`, so the player starts on the largest island |
| Desert | Ridged dunes, a water limit, oases and desert flora |
| Tundra | Tundra ground rules and rivers that freeze into ice |
| Rivers | A river crossing pass that carves the rivers, vegetation near water |
| Mediterranean | An edge coast, a water limit and rivers |
| Mountainous | Sea level, rock bands by height and passes through them, clearings and trails |

- **Balancing.** `ResourceBalancePass` brings the count of each resource into its range, per 100,000 tiles of map, so the range scales with the area. Above its maximum a resource is thinned by a seeded shuffle, below its minimum it is added on its host terrain: rocky resources on rocky zones, trees where the tree noise is highest. It must run after `SpawnPass`, which reserves the square around the player so balancing never fills it. When the host terrain runs out the pass adds what fits and leaves the count short instead of failing, and `shortfalls` reports by how much.
- **The spawn.** `SpawnPass` takes the largest region of free walkable tiles, or the largest one on the landmass of a hint, so the player is never shut into a pocket.
- **Walkability.** `WalkableRegions` labels the walkable tiles of the finished map by region and relabels lazily when the map revision changes. It is what lets a walk order to an unreachable tile be refused at once; see [PATHFINDING.md](PATHFINDING.md).

The invariants every recipe must keep, over fixed seeds, are the subject of the map tests in [TESTING.md](TESTING.md).

## Creatures

Every living thing that moves on its own is a `Creature`, monsters and animals alike. The base class owns the state they share and one final `update` that runs the same steps in the same order for everyone.

```mermaid
%%{init: {'theme': 'base', 'themeVariables': {'primaryColor': '#d5eed6', 'primaryBorderColor': '#2f7a37', 'primaryTextColor': '#1d1830', 'lineColor': '#2f7a37', 'secondaryColor': '#ffe6c2', 'tertiaryColor': '#fcf4e4'}}}%%
flowchart TD
  E[Entity] --> C[Creature]
  C --> EN[Enemy: MONSTER faction]
  C --> AN[Animal: WILDLIFE faction]
  EN --> SL[Slime]
  EN --> SK[Skeleton]
  EN --> MI[Mimic]
  AN --> RA[Rabbit]
  AN --> BO[Boar]
  AN --> DU[Duck]
  AN --> FR[Frog]
```

- **One lifecycle.** Each update ticks the attack cooldown, syncs the tile the creature holds in `CreatureOccupancy`, runs its movement strategy, records the motion (facing, distance walked), syncs the tile again, runs its attack strategy and ends with `afterUpdate`. What differs between species is plugged in, not overridden.
- **Strategies.** Movement is a `CreatureMovementStrategy` and attack a `CreatureAttackStrategy`, and a `CreatureContext` gives them the map, the player, the occupancy and the sink for shots, so a strategy that needs more of the world gets it there and not through more parameters. `NoAttack` is a null object for the animals that never strike.
- **Species and the factory.** `Species` is one table with health, pace, flee distance, `Temperament` (hostile, passive or defensive) and `Habitat`. `CreatureFactory` builds the class that goes with a species and wires its strategies; its switch has no default, so the compiler refuses a species nobody builds.
- **Movement shapes.** `AnimalMovementStrategy` serves rabbit, boar, duck and frog: rest, wander near home, flee, with local steps over the eight neighbours and no path search. Slimes hop along a smoothstep segment. Skeletons, mimics and a provoked boar share `WalkingChaser`, which walks the shortest path, searches again on an interval and gives up under the rules of `ChaseLeash`. `PathPlanner` caps each search and backs off after a failed one, so an enemy that cannot reach the player never expands the whole map on every step.
- **Attacks.** `MeleeAttackStrategy` is the strike the skeleton and the boar share. The skeleton has two bands: melee up close, and arrows between a minimum and a maximum range when its `Lookout` sees the player. A boar strikes only after it was hurt.
- **Factions.** `PLAYER`, `MONSTER` and `WILDLIFE`. Code that depends on who dealt a blow asks the source for its faction instead of testing its type, and a projectile carries the faction of its shooter.

### Fauna spawning and repopulation

`FaunaTable` holds, per map type, how many animals of each species the world starts with, per 100,000 tiles, so a larger map holds proportionally more. Rabbits live on every type, which guarantees leather everywhere. `FaunaSpawner` finds the habitat tiles of a species once, takes the free ones outside a `KeepOut` disc around the player, and shuffles only as many as it needs with a partial Fisher-Yates. There is no rejection loop: a habitat that is too small ends in fewer creatures, not in a long search.

Raw meat and leather come only from animals, so a hunted species has to come back. `FaunaDirector` ticks every 30 s of game time and gives one new animal to the species that has fallen furthest below 60 percent of its starting number, on a habitat tile at least 32 tiles from the player so it appears out of view. A species is never topped up above its starting number, and one that found no habitat at the start is never topped up at all.

## Projectiles

A `Projectile` is a point that flies in a straight line in tile space until it hits something, meets a tile that blocks shots or runs out of range. The flight is swept in steps of at most a fixed length and each step is tested as a whole segment, with the corner rule of `LineOfSight`, so a fast shot never jumps over a thin wall and never slips between two blocking tiles that touch diagonally.

- **Who it can hit.** The faction of the shooter decides, through `ShotTargeting`: player shots hit creatures, monster and wildlife shots hit only the player, and nobody hits their own shooter.
- **Who keeps them.** `CombatManager` is the `ProjectileSink` of the world: whoever fires puts the shot into flight through `launch`, and never learns how the world stores it. `ProjectileManager` caps the shots in flight, flies each one every update after the creatures, and settles a shot the moment it is done. A hit goes through `CombatManager.damage`, the same path as a swing, so death, loot and damage numbers have one home.
- **Ammunition.** `RecoverableAmmo` leaves a missed arrow where it stopped and a hit one only part of the time. Ammunition that would land on water is lost. The chance is drawn from the world seed and the number of hits so far, so the same world gives the same recoveries for the same sequence of hits.

## The capture tool

`CaptureTool` lives under `src/test/java/.../tools` and is not a test: it never runs in the build. It builds a world for a map type and a seed, places the camera on the best-scoring centre `CameraFraming` finds and draws it offscreen with the real renderer and the real panels, so a capture shows exactly what a player sees. The modes are flags of one `main`:

| Flag | What it writes |
|---|---|
| `--menu` | A thumbnail per map type and the backgrounds of the main menu, into `src/main/resources/assets/gui/captures` |
| `--showcase` | The scripted scenes of `ShowcaseScenes` (overview, combat, night, base, crafting, wildlife) into `docs/images/showcase` |
| `--hero` | The animated hero, played tick by tick with the real game stepped by a fixed amount of time, encoded by ffmpeg into `hero.gif` and `hero.mp4` |
| `--types`, `--seeds` | One image per combination, named `<type>-<seed>.png`, into the folder of `--out` |

Every image of a set is rendered to temporary files before any target is replaced, so a failure leaves the old set intact. How to run it is in [ENVIRONMENT.md](ENVIRONMENT.md). `MapPreviewTool` sits beside it: it writes one PNG per generated map, one pixel per tile with the spawn in red, and logs the time of each pass, so a change to the generator can be judged by eye.

---

[Back to the README](../README.md) · Previous: [Gameplay](GAMEPLAY.md) · Next: [Environment](ENVIRONMENT.md)

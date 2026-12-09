<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/assets/brand/banner-dark.svg">
    <img src="docs/assets/brand/banner-light.svg" alt="Perlin's Edge: every world starts as noise and ends up as home." width="100%">
  </picture>
</p>

<p align="center">
  <a href="https://github.com/kfeuerschvenger/perlinsedge/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/kfeuerschvenger/perlinsedge/ci.yml?branch=main&style=flat-square&label=CI&logo=githubactions&logoColor=white" alt="CI status"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/licence-MIT-2a4f94?style=flat-square" alt="MIT licence"></a>
  <img src="https://img.shields.io/badge/Java-25-ED8B00?style=flat-square&logo=openjdk&logoColor=white" alt="Java 25">
  <img src="https://img.shields.io/badge/JavaFX-27-2a4f94?style=flat-square&logo=openjdk&logoColor=white" alt="JavaFX 27">
  <img src="https://img.shields.io/badge/Maven-wrapper-C71A36?style=flat-square&logo=apachemaven&logoColor=white" alt="Maven wrapper">
</p>

<p align="center"><strong>English</strong> · <a href="README_es.md">Español</a></p>

<p align="center">
  <img src="docs/images/showcase/hero.gif" alt="The player chops a tree, lights a campfire, picks up a sword and, as night falls, fights off a slime beside the fire" width="100%">
</p>

**Perlin's Edge is an isometric survival-craft game where every world starts as noise and ends up as home.**

Pick a map type and Perlin noise sculpts the lakes, forests, deserts and mountains you wake up in. Every world is born from its own seed, and the seed is destiny.

Chop, mine, craft, build a camp and light a fire before dark, because the night belongs to the slimes, the skeletons and the occasional chest that is not what it seems.

## Take the tour

<table>
  <tr>
    <td width="50%" valign="top">
      <img src="docs/images/showcase/01-overview.png" alt="A dense forest at morning with a clearing, a lake and a rabbit">
      <p><strong>A world on a 300x300 grid.</strong> Eight map types, from dense forests to islands, and a morning that smells of fresh noise.</p>
    </td>
    <td width="50%" valign="top">
      <img src="docs/images/showcase/02-combat.png" alt="The player firing a bow at a skeleton in the tundra, with an arrow in flight">
      <p><strong>Bring a bow.</strong> Skeletons shoot back, so keep your distance, your arrows and your nerve.</p>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <img src="docs/images/showcase/03-night.png" alt="A camp lit by a campfire and torches in the dark">
      <p><strong>Night is real.</strong> The day cycle darkens the world, and fires and torches carve warm pools of light out of it.</p>
    </td>
    <td width="50%" valign="top">
      <img src="docs/images/showcase/04-base.png" alt="A fenced yard with a workbench, a lit furnace, an anvil, a chest and the building palette open">
      <p><strong>Build your corner.</strong> Fences, gates, chests, furnaces and torches, placed from a palette and rotated to taste.</p>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <img src="docs/images/showcase/05-crafting.png" alt="The workbench crafting panel open over the yard">
      <p><strong>Wood to stone to iron.</strong> The inventory, the workbench and the anvil each craft their own tier of tools.</p>
    </td>
    <td width="50%" valign="top">
      <img src="docs/images/showcase/06-wildlife.png" alt="A swamp shore with ducks, frogs, a rabbit, a boar and a slime">
      <p><strong>Neighbours, mostly friendly.</strong> Ducks, frogs, rabbits and boars live their lives. The slimes are the annoying ones.</p>
    </td>
  </tr>
</table>

### Why it feels cozy

- **Biomes are the noise's moods.** The same generator paints a swamp, a tundra or a Mediterranean coast, depending on the map type you pick.
- **Wildlife with manners.** Rabbits bolt, ducks take to the water, boars only fight back when hurt.
- **Tools that matter.** Axe, pickaxe, sword, hammer and bow all have a job, and iron beats stone.
- **Mind the chests.** Some of them bite.

Every run follows the same arc:

```mermaid
%%{init: {"theme": "base", "themeVariables": {"fontFamily": "Segoe UI, Helvetica, Arial, sans-serif", "primaryColor": "#dce6f7", "primaryBorderColor": "#2a4f94", "primaryTextColor": "#1d1830", "lineColor": "#2a4f94", "textColor": "#1d1830", "edgeLabelBackground": "#fcf4e4"}}}%%
flowchart LR
  Seed --> Noise["Perlin noise"] --> Biomes --> World
  World --> Gather --> Craft --> Build --> Night["Survive the night"]
  Night -.->|dawn| Gather
  classDef water fill:#dce6f7,stroke:#2a4f94,color:#1d1830
  classDef sand fill:#f6e3c4,stroke:#8a5a1c,color:#1d1830
  classDef fire fill:#ffe2bd,stroke:#b8640a,color:#1d1830
  class Seed,Noise,Biomes,World water
  class Gather,Craft,Build sand
  class Night fire
```

## Under the hood

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/assets/diagrams/architecture-dark.svg">
  <img src="docs/assets/diagrams/architecture.svg" alt="The game is split into app, domain, ui and infra layers: the domain holds the world, creatures, crafting and pathfinding, while infra wraps the noise generator and the JavaFX rendering" width="100%">
</picture>

The code is split into `app`, `domain`, `ui`, `infra` and `config` packages. The world, the creatures, crafting and pathfinding live in the domain, while the noise generator (a vendored FastNoiseLite behind an adapter) and the JavaFX rendering sit in the infrastructure layer. It runs on Java 25 and JavaFX 27, built with Maven.

<p align="center">
  <img src="https://skillicons.dev/icons?i=java" alt="Java" title="Java" width="48">&nbsp;
  <img src="https://skillicons.dev/icons?i=maven" alt="Maven" title="Maven" width="48">&nbsp;
  <img src="https://skillicons.dev/icons?i=githubactions" alt="GitHub Actions" title="GitHub Actions" width="48">
</p>

## Quick start

All you need is a JDK 25.

```bash
git clone https://github.com/kfeuerschvenger/perlinsedge.git
cd perlinsedge && ./mvnw -q package -DskipTests
java -jar target/perlins-edge-1.0-SNAPSHOT-win.jar
```

Swap `win` for `linux` or `mac` to match your system. Pick a map type, and step out of the noise.

> [!TIP]
> Other platforms and running from an IDE are covered in [ENVIRONMENT.md](docs/ENVIRONMENT.md), and the full player manual is in [GAMEPLAY.md](docs/GAMEPLAY.md).

## Dive deeper

The README is the postcard. The deep docs are the map.

| Document | The hook |
|---|---|
| [Gameplay](docs/GAMEPLAY.md) | The player manual: controls, recipes, map types and creatures |
| [Architecture](docs/ARCHITECTURE.md) | The layers, the game loop and how a world is generated |
| [Pathfinding](docs/PATHFINDING.md) | How creatures find their way around lakes, fences and trees |
| [Environment](docs/ENVIRONMENT.md) | Setup, running from source or an IDE, and what to check when something stalls |
| [Testing](docs/TESTING.md) | The test suite and how coverage is measured |
| [CI](docs/CI.md) | The build matrix and the release pipeline |
| [Roadmap](docs/ROADMAP.md) | What is on the horizon, including saving and a bed to sleep in |
| [Assets and licences](docs/ASSETS-LICENSES.md) | Where the art comes from and the licences behind it |

This is the JavaFX v1. A successor, Perlin's Edge II, is in the works.

---

<p align="center">
  <strong>Made in Patagonia · 50°20′S</strong><br>
  Built with care (and a few too many slimes) by <strong>Kevin Feuerschvenger</strong> · Software Engineer
</p>

<p align="center">
  <a href="https://github.com/kfeuerschvenger"><img src="https://img.shields.io/badge/GitHub-kfeuerschvenger-181717?style=flat-square&logo=github&logoColor=white" alt="GitHub"></a>
  <a href="https://www.linkedin.com/in/kevin-feuerschvenger/"><img src="https://img.shields.io/badge/LinkedIn-kevin--feuerschvenger-0A66C2?style=flat-square&logo=data%3Aimage%2Fsvg%2Bxml%3Bbase64%2CPHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHZpZXdCb3g9IjAgMCAyNCAyNCI%2BPHBhdGggZmlsbD0id2hpdGUiIGQ9Ik0yMC40NSAyMC40NWgtMy41NnYtNS41N2MwLTEuMzMtLjAyLTMuMDQtMS44NS0zLjA0LTEuODUgMC0yLjE0IDEuNDUtMi4xNCAyLjk0djUuNjdIOS4zNVY5aDMuNDF2MS41NmguMDVjLjQ4LS45IDEuNjQtMS44NSAzLjM3LTEuODUgMy42IDAgNC4yNyAyLjM3IDQuMjcgNS40NnY2LjI4ek01LjM0IDcuNDNhMi4wNiAyLjA2IDAgMSAxIDAtNC4xMyAyLjA2IDIuMDYgMCAwIDEgMCA0LjEzek03LjEyIDIwLjQ1SDMuNTZWOWgzLjU2djExLjQ1eiIvPjwvc3ZnPg%3D%3D" alt="LinkedIn"></a>
  <a href="https://feuerschvenger.com/"><img src="https://img.shields.io/badge/Portfolio-feuerschvenger.com-2a4f94?style=flat-square&logo=googlechrome&logoColor=white" alt="Portfolio"></a>
</p>

<p align="center"><sub>Released under the <a href="LICENSE">MIT licence</a>.</sub></p>

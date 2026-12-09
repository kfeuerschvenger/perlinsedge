<picture>
  <source media="(prefers-color-scheme: dark)" srcset="assets/brand/header-strip-dark.svg">
  <img src="assets/brand/header-strip-light.svg" alt="Perlin's Edge" width="100%">
</picture>

# Testing

How Perlin's Edge is checked: a large suite of fast domain tests, map invariants run over fixed seeds, pixel tests that draw with the real painters, and a local quality gate that accepts no open issue.

This page covers how to run the tests, how the suite is laid out, the map invariant harness, coverage, SonarQube and the platform quirks. The pipeline that runs all of it on every pull request is in [CI.md](CI.md), the build setup is in [ENVIRONMENT.md](ENVIRONMENT.md).

## Running the tests

```bash
./mvnw -B test
./mvnw -B verify
```

`test` runs the suite. `verify` runs it and also writes the coverage report and builds the jar, which is exactly what CI runs. On Linux without a desktop, put the command behind `xvfb-run -a`.

| Goal | Command |
|---|---|
| One class | `./mvnw -B test -Dtest=FixedStepAccumulatorTest` |
| The whole build with coverage | `./mvnw -B verify` |

The framework is JUnit 6 (Jupiter), run by the Maven Surefire plugin. The test tree mirrors the main tree one to one, so the test of `domain/pathfinding/Pathfinder` is in the same package under `src/test/java`.

## What the suite is made of

```mermaid
%%{init: {'theme': 'base', 'themeVariables': {'primaryColor': '#d5eed6', 'primaryBorderColor': '#2f7a37', 'primaryTextColor': '#1d1830', 'lineColor': '#2a4f94', 'secondaryColor': '#ffe6c2', 'tertiaryColor': '#fcf4e4'}}}%%
flowchart LR
  U[Domain unit tests] --> I[Map invariants over fixed seeds]
  I --> P[Pixel tests on a canvas]
  P --> G[JaCoCo and SonarQube]
  U -.-> N[No toolkit needed]
  P -.-> D[A display, real or virtual]
```

| Kind | Where | What it checks | Needs a toolkit |
|---|---|---|---|
| Domain unit tests | `domain`, `config`, `app` | Rules of the world: pathfinding, combat, creatures and their strategies, crafting, lights, the day cycle, the fixed-step accumulator | No |
| Generation passes | `domain/world/generation/pass`, `.../recipe` | Each pass on a small hand-made context, and each recipe as a whole | No |
| Map invariants | `domain/world/generation/support` and a few siblings | Properties every generated map must hold, per map type, over fixed seeds | No |
| Fauna invariants | `domain/world/fauna` | Animals stand on their habitat, never in the safe radius, never share a tile, follow the table | No |
| Renderer and layer tests | `infra/fx/graphics` | Culling, render queue, shadow and light layers, tile picking, zoom steps, static shadow caching | Mostly no |
| Pixel tests | `infra/fx/graphics/helpers`, `ui/view` | What a painter or panel actually draws on a canvas | Yes |
| Tool tests | `tools` | The capture tool: flags, scenes, framing, encoder commands | Mostly no |

Pure logic is kept apart from drawing on purpose. `FixedStepAccumulator`, `LightLayer` and `ShadowLayer` hold plain arrays and no JavaFX type, so their rules are tested without a window.

### Map invariants

Generated maps are checked as properties and never against a stored map. The harness lives in `domain/world/generation/support`:

- `FixedSeeds` gives every map test the same five seeds, and `FixedSeeds.sweep` gives reproducible lists of random-looking seeds.
- `MapInvariants` is a common list every type must satisfy, plus a list per type for what only one identity guarantees. Water counts are stated for 300 by 300 tiles and scaled to the area under test.
- `InvariantRunner` generates a map and checks the invariants. On the first failure it paints the map to a PNG under `target/map-invariant-failures` and the error says where the file is, so the failure can be looked at.
- `CommonInvariantsTest` runs the common list for every type over the fixed seeds. `ContentInvariantsTest` adds the dense forest (clearings and trails keep the free land joined, a glade surrounds the player) and the mountains (rock bands cover a share of the map, the passes keep the valleys joined).
- `MapSmokeTest` generates every type on the small and odd sizes the game may ask for, and `SizeAgnosticismTest` checks that the numbers scale with the area.
- `WideSeedSweepTest` is a slow test per type: rivers, islands and the Mediterranean decide their shape by water, so five seeds are too few and each gets a wide fixed sweep at 300 by 300.
- `ResourceDensityTest` and `ResourceScarcityTest` check the balance pass.

To look at a change to the generator rather than assert on it, run `MapPreviewTool` from the IDE with the repository root as the working directory. It writes one PNG per map, one pixel per tile with the spawn in red, and logs the time of each pass and the lowest and highest count of each resource per type. How to run it is in [ENVIRONMENT.md](ENVIRONMENT.md).

### Pixel tests

A pixel test draws with the real painter onto a transparent canvas and asks about the pixels. `FxToolkitSupport` starts the toolkit once and runs code on its thread; `CanvasProbe` answers questions such as how many pixels within a tolerance of a colour lie in a region. The questions are about presence in a region, never about exact antialiased edges, and colours are matched with a per-channel tolerance (typically 8 out of 255), so they hold on every JavaFX pipeline.

Where the toolkit cannot start, a pixel test is skipped on a developer machine and fails when the `CI` environment variable is set. A broken virtual display on a build server is noticed this way instead of silently hiding every JavaFX test.

## Coverage

JaCoCo is wired into the build: the agent hooks the Surefire run and `verify` writes the report to `target/site/jacoco`, with `jacoco.csv` and an HTML index. The vendored noise library, `FastNoiseLite`, is excluded from coverage and from analysis, since it is kept identical to upstream.

## SonarQube

Quality is gated by a SonarQube server that runs on your own machine at `http://localhost:9000`, project key `perlinsedge`. Docker is the simplest way to run one; start the server before an analysis.

```bash
./mvnw -B verify sonar:sonar -Dsonar.token=<your token>
```

The policy is zero open issues: a change is not done while the analysis reports one, whatever its severity. Fix the cause instead of silencing the rule. The scan reads the JaCoCo report, so run it through `verify` in the same command.

## Platform quirks

The suite runs on Linux, Windows and macOS in CI, and the differences that matter come from how JavaFX draws.

| Platform | Quirk | What the suite does about it |
|---|---|---|
| Linux, CI | There is no display, so the job runs under `xvfb-run`, and Prism falls back to its software pipeline. The software pipeline samples a scaled source a hair short and blends a one-pixel stroke on an integer coordinate into its neighbours | Pixel tests draw at a zoom whose strokes cover whole pixels, and compare with a tolerance instead of an exact colour |
| Windows | Prism uses Direct3D, which antialiases edges differently from the software pipeline | The same tolerance-based probes, which ask about presence and not about edges |
| macOS | Runs the same suite without a virtual display | Nothing special |

When you write a new pixel test, ask whether it would still pass if every edge pixel were blended with its neighbour, and keep the assertion to the solid interior of the shape.

---

[Back to the README](../README.md) · Previous: [Environment](ENVIRONMENT.md) · Next: [CI](CI.md)

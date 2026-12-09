<picture>
  <source media="(prefers-color-scheme: dark)" srcset="assets/brand/header-strip-dark.svg">
  <img src="assets/brand/header-strip-light.svg" alt="Perlin's Edge" width="100%">
</picture>

# CI and releases

How a change travels from a branch to a release jar: every pull request is built and tested on three operating systems, `develop` collects the work, `main` carries what has been promoted, and a version tag turns `main` into a GitHub Release.

This page covers the workflows in `.github/workflows`, the branch flow and its protection, dependency updates and the release. What the build does is in [ENVIRONMENT.md](ENVIRONMENT.md), what the tests check is in [TESTING.md](TESTING.md).

## Branch flow

```mermaid
%%{init: {'theme': 'base', 'themeVariables': {'primaryColor': '#d6e2f7', 'primaryBorderColor': '#2a4f94', 'primaryTextColor': '#1d1830', 'lineColor': '#2a4f94', 'secondaryColor': '#d5eed6', 'tertiaryColor': '#fcf4e4'}}}%%
flowchart LR
  F["feature, fix, chore, docs branches"] -->|"pull request, squash merge"| D[develop]
  D -->|"promotion pull request, merge commit"| M[main]
  M -->|"tag vMAJOR.MINOR.PATCH"| R[GitHub Release with one jar per platform]
  F -.->|CI on every pull request| CI["build on Linux, Windows, macOS"]
  D -.-> CI
  M -.-> CI
```

- Work happens on a short-lived branch named for what it does, such as `feature/animal-domain` or `docs/readme-showcase`, and goes into `develop` through a pull request that is squash-merged, so `develop` reads as one commit per change. Commit messages follow Conventional Commits.
- `develop` is promoted to `main` with a pull request that is merged with a merge commit, which keeps each squashed change visible in the history of `main`.
- A release is cut from `main` only.

## The CI workflow

`.github/workflows/ci.yml` is named `CI`. It runs on every push to `main` or `develop` and on every pull request that targets either of them. It has read-only permissions, and a newer run of the same pull request or branch cancels the older one.

One job, `build`, runs as a matrix over `ubuntu-latest`, `windows-latest` and `macos-latest`. `fail-fast` is off, so one failing platform does not hide the result of the other two.

| Step | What it does |
|---|---|
| Checkout | `actions/checkout` fetches the commit |
| Set up Java | `actions/setup-java` installs Temurin 25 and caches the Maven repository |
| Build and test | `mvn -B verify` on Windows and macOS: compile, run every test, write the JaCoCo report, build the shaded jar |
| Build and test under a virtual display | The same command behind `xvfb-run -a` on Linux, because the tests open JavaFX windows and a runner has no display |

The JavaFX classifier is chosen by the OS profile of the `pom.xml`, so the same command builds the right natives on each runner. The three jobs show up as `build (ubuntu-latest)`, `build (windows-latest)` and `build (macos-latest)`, and those names are what branch protection refers to, so renaming the job or the matrix breaks the protection.

Because the `CI` environment variable is set on a runner, a test that cannot start the JavaFX toolkit fails there instead of being skipped. See [TESTING.md](TESTING.md).

## Branch protection

Both long-lived branches are protected, and the rules apply to administrators too.

| Rule | `main` | `develop` |
|---|---|---|
| Pull request required | Yes, with no approving review count | Yes, with no approving review count |
| Required checks | `build (ubuntu-latest)`, `build (windows-latest)` and `build (macos-latest)` | `build (ubuntu-latest)` and `build (windows-latest)` |
| Branch must be up to date before merging | Yes | Yes |
| Conversations must be resolved | Yes | Yes |
| Force pushes and deletion | Blocked | Blocked |

macOS is a required check for promotion to `main` and not for a pull request into `develop`, so the slowest runner gates the release path without slowing every change. The macOS job still runs on every pull request.

## Dependency updates

Dependabot, configured in `.github/dependabot.yml`, opens pull requests against `develop` once a week, for Maven dependencies and for GitHub Actions. Minor and patch updates are grouped into one pull request per ecosystem, at most five open at a time. They go through the same CI as any other change.

## Releases

`.github/workflows/release.yml` runs when a tag matching `v*` is pushed.

```mermaid
%%{init: {'theme': 'base', 'themeVariables': {'primaryColor': '#ffe6c2', 'primaryBorderColor': '#b86a00', 'primaryTextColor': '#1d1830', 'lineColor': '#a9702c', 'secondaryColor': '#d5eed6', 'tertiaryColor': '#fcf4e4'}}}%%
flowchart LR
  TAG[tag v1.2.3] --> V[verify tag]
  V --> B1[build on Linux]
  V --> B2[build on Windows]
  V --> B3[build on macOS]
  B1 --> PUB[publish]
  B2 --> PUB
  B3 --> PUB
  PUB --> REL[GitHub Release]
```

| Job | What it does |
|---|---|
| `verify-tag` | Accepts only a strict `vMAJOR.MINOR.PATCH` tag, with no suffix, and only a commit that is an ancestor of `origin/main` |
| `build` | On each of the three systems: sets the version of the project from the tag with `versions:set`, runs `mvn -B verify`, and uploads the `perlins-edge-*.jar` it produced as an artifact. `fail-fast` is on, so one failure stops the release |
| `publish` | Downloads the three jars and creates the GitHub Release with them attached and generated release notes. It is the only job with write permission |

To cut a release, promote `develop` to `main`, check that CI is green on `main`, then tag that commit:

```bash
git tag v1.0.0
git push origin v1.0.0
```

Each jar is a fat jar for one platform, because the JavaFX natives differ per operating system, so a release holds one jar per runner, built for the platform of that runner (the platform is in the file name). Pick the one that matches your machine and start it with `java -jar`, see [ENVIRONMENT.md](ENVIRONMENT.md).

---

[Back to the README](../README.md) · Previous: [Testing](TESTING.md) · Next: [Roadmap](ROADMAP.md)

# SS13 Framework

Shared SS13 parts for Minecraft (NeoForge 1.21.1) mods: crafting components and stock parts, TGUI windows, a device base, tools, power, areas, gravity and the Normal/Hardcore switch. Used by [ZAS³](https://github.com/west3436/zas-cubed), [Expedition](https://github.com/west3436/expedition) and [NT Engineering](https://github.com/west3436/nt-engineering).

> **Status: Phase B, and part of Phase C.** 0.3.0 holds Phase A and the Phase B contracts, and 0.3.4 adds the parts of Phase C that ZAS³ needed. Phase A: the SS13 crafting components and stock parts, the TGUI window kit, the device base and labels, one adapter loader, shared helpers (`DatapackErrors`, `ClaimCheck`, `TickBudget`) and gravity at a position ([`Gravity`](ss13-framework-api/src/main/java/io/github/west3436/ss13/api/gravity/Gravity.java)). Phase B: areas ([`Areas`](ss13-framework-api/src/main/java/io/github/west3436/ss13/api/area/Areas.java)), power providers and APC channels ([`api.power`](ss13-framework-api/src/main/java/io/github/west3436/ss13/api/power)), machine construction ([`api.construction`](ss13-framework-api/src/main/java/io/github/west3436/ss13/api/construction)), 2 x 2 computer consoles ([`api.console`](ss13-framework-api/src/main/java/io/github/west3436/ss13/api/console)), tools ([`api.tool`](ss13-framework-api/src/main/java/io/github/west3436/ss13/api/tool)), wall tags ([`api.structure`](ss13-framework-api/src/main/java/io/github/west3436/ss13/api/structure)) and the Normal/Hardcore switch ([`Presets`](ss13-framework-api/src/main/java/io/github/west3436/ss13/api/preset/Presets.java)). The shared build plugins, test kit and workflows ship with it too. Phase C so far: vision modes, mesons and T-ray ([`api.vision`](ss13-framework-api/src/main/java/io/github/west3436/ss13/api/vision)), and helpers for add-ons to other mods ([docs/compat-helpers.md](docs/compat-helpers.md)). Its last part, radiation, comes with NT Engineering. The plan lives in [docs/design-proposal.md](docs/design-proposal.md).

## Jars

| Jar | Coordinates | What it is |
| --- | --- | --- |
| `ss13_framework` mod | `io.github.west3436:ss13-framework` | The shared items, windows and devices. Nests the API. |
| API | `io.github.west3436:ss13-framework-api` | The contracts, in `io.github.west3436.ss13.api`. A `GAMELIBRARY` that depends only on Minecraft and NeoForge. |
| Test kit | `io.github.west3436:ss13-framework-testkit` | Helpers for a mod's tests, in `io.github.west3436.ss13.testkit`. Released with the mod, at its version. Never nested. |
| `ss13_ponder` mod | `io.github.west3436:ss13-ponder` | SS13 Ponder, a client addon for players: Ponder and Flywheel, so the mods' Ponder scenes show without Create. Holds no code. Never nested. |

All four are on Maven Central, with `-SNAPSHOT` builds from `main` in the [Central snapshots repository](https://central.sonatype.com/repository/maven-snapshots/).

## Nesting the framework

A mod nests both jars by jar-in-jar, with [ModDevGradle](https://github.com/neoforged/ModDevGradle), so players never install the framework on their own:

```groovy
dependencies {
    // Compile against the mod, which brings the API with it.
    implementation 'io.github.west3436:ss13-framework:0.3.6'

    // Nest both. Start each range at the version you build against, and end it before the next
    // version that may break it: the next minor while the framework is 0.x, the next major from 1.0.
    jarJar('io.github.west3436:ss13-framework') {
        transitive = false
        version {
            strictly '[0.3.6,0.4.0)'
            prefer '0.3.6'
        }
    }
    jarJar('io.github.west3436:ss13-framework-api') {
        version {
            strictly '[0.3.6,0.4.0)'
            prefer '0.3.6'
        }
    }
}
```

When several mods nest the framework, NeoForge loads one copy of each jar. It takes the ranges every mod gives, keeps only the versions all of them allow, and loads the first copy it finds among those. It doesn't look for the newest. The newest copy wins only because each range starts at the version that mod nests, which leaves the older copies out. So:

- **Never start a range below the version you nest.** A lower floor lets NeoForge load an older copy than the one you built against, and your mod fails at runtime on whatever is missing.
- **While the framework is 0.x, mods released together must nest the same minor version.** One mod on `[0.1.0,0.2.0)` and another on `[0.2.0,0.3.0)` have no version in common, and the game doesn't start.

The [example consumer](example-consumer/build.gradle) nests the framework this way. CI runs it on a server beside a second consumer that nests a newer copy, and checks that one copy loads and that it's the newest.

## Testing with the test kit

The test kit holds what the mods' tests share:

- `TestPlayers`: a fake player that damage reaches, and a payload context from a player.
- `ListeningPlayer`: a player that keeps every packet the server sends it.
- `SoundLog`: the sounds the server played, by position.
- `FaultLog`: the errors logged while it's open.
- `PlayerTextScan`: the strings in compiled classes that can reach a player as text, and the translation keys the code spells out, for a unit test that no player text is written in the code.

Add it to the GameTest and unit-test source sets only. It loads as a `GAMELIBRARY`, so a GameTest server finds it on the classpath, and it never goes in a mod jar:

```groovy
dependencies {
    gametestImplementation 'io.github.west3436:ss13-framework-testkit:0.1.0'
    // For PlayerTextScan, which needs Minecraft on the test classpath:
    // neoForge { addModdingDependenciesTo(sourceSets.test) }
    testImplementation 'io.github.west3436:ss13-framework-testkit:0.1.0'
}
```

Give it to the dev client and server too. In a dev environment NeoForge registers GameTests on any server, a dev client's included, so those runs load the GameTests' classes as a world starts. Without the kit, a test with one of its types in a field or a signature crashes them with a `NoClassDefFoundError`. The `io.github.west3436.ss13.conventions` plugin ([below](#building-a-mod-with-the-frameworks-tooling)) does it from 0.3.4, after the `neoForge` block:

```groovy
ss13.giveTestKitTo(neoForge.runs.client)
ss13.giveTestKitTo(neoForge.runs.server)
```

It adds the kit at `framework_version` from `gradle.properties`, the framework version the mod builds with; `ss13.testKit = '<any dependency>'` names another. It works for any run of the main source set, and keeps the kit out of every jar and POM.

## Building

`./gradlew build` builds and checks the jars; `./gradlew :ss13-framework:runGameTestServer` runs the GameTests, and `./gradlew :example-consumer:runOneCopyGameTestServer` the one-copy check. [CONTRIBUTING.md](CONTRIBUTING.md) has the rest, including the clean-room rule every contribution follows.

## Building a mod with the framework's tooling

The mods share their build and CI through the framework rather than copying them. Both are released with the framework, at its version, from 0.3.0.

**Gradle plugins**, from Maven Central (`io.github.west3436:ss13-gradle-plugin`). The root `build.gradle`:

```groovy
plugins {
    id 'net.neoforged.moddev' version '2.0.148' apply false
    // They bring Spotless and com.vanniktech.maven.publish with them: don't name those here.
    id 'io.github.west3436.ss13.conventions' version '0.3.6' apply false
    id 'io.github.west3436.ss13.api' version '0.3.6' apply false
    id 'io.github.west3436.ss13.credits' version '0.3.6' // checkCredits, run by check
}

subprojects {
    // Java 21, Spotless, NeoForge and Parchment from gradle.properties, Central publishing.
    apply plugin: 'io.github.west3436.ss13.conventions'
    ss13 { githubRepo = 'west3436/expedition' }
    ext.api_range = ss13.versionRange(api_version) // [0.1.0,0.2.0) while 0.x
}
```

A project with GameTests that use the test kit also calls `ss13.giveTestKitTo` for its dev client and server ([Testing with the test kit](#testing-with-the-test-kit)).

The API project applies `io.github.west3436.ss13.api` after `net.neoforged.moddev` and sets `ss13 { apiPackage = '...' }`: that brings the `GAMELIBRARY` manifest, `checkApiPackages`, `checkApiDependencies`, strict javadoc, `apiCompat` against the GitHub release that `api_baseline_version`, `api_baseline_tag` and `api_baseline_sha256` name, and publishing with sources and javadoc. Each plugin's file in [`ss13-gradle-plugin/src/main/groovy`](ss13-gradle-plugin/src/main/groovy) says what it does.

**Reusable workflows**, called with `uses: west3436/ss13-framework/.github/workflows/<file>@v<version>`:

| Workflow | For |
| --- | --- |
| [`shared-build.yml`](.github/workflows/shared-build.yml) | CI: `./gradlew build`, the GameTest runs, snapshots after a green build on `main`, docs links |
| [`shared-gametests.yml`](.github/workflows/shared-gametests.yml) | One GameTest run: the nightly runs, the compatibility matrix, and each row of an adapter matrix |
| [`shared-release.yml`](.github/workflows/shared-release.yml) | A draft GitHub release of the jars from a tag `v<mod_version>` |
| [`shared-publish.yml`](.github/workflows/shared-publish.yml) | A release to Maven Central, started by hand |

Each file's header shows how a mod calls it. The framework's own [`ci.yml`](.github/workflows/ci.yml), [`release.yml`](.github/workflows/release.yml) and [`publish.yml`](.github/workflows/publish.yml) call them the same way.

## Helpers for other mods' add-ons

What a mod's Ponder scenes, Jade tooltips, JEI and EMI pages and CC: Tweaked peripherals share is in `io.github.west3436.ss13.compat`: see [docs/compat-helpers.md](docs/compat-helpers.md).

## Window skins

A datapack can give the TGUI windows of all three mods its own textures and text colours: see [docs/window-skins.md](docs/window-skins.md).

## Vision modes

Mesons show a station's structure through walls, and the T-ray shows pipes and cables under floors. A mod gives them to its own goggles and scanners and says which of its blocks show: see [docs/vision-modes.md](docs/vision-modes.md).

## Goals

- **One owner for shared items.** Machine frames, circuit boards, stock parts and tools are registered once, not by each mod.
- **One window kit.** Every device window in all three mods uses the TGUI look.
- **Shared contracts.** Power providers, areas, gravity, machine construction and presets, so the mods work together without depending on each other.
- **Nothing to install.** Each mod nests the framework; players never add it themselves.

## License

- **Code:** MIT (see [LICENSE](LICENSE)). The project is clean-room: vgstation13 (GPLv3/AGPLv3) is a design reference only, and contributions must follow the same rule.
- **Art assets:** CC BY-SA 4.0. Some assets derive from vgstation13 sprites under CC BY-SA 3.0; sources and attribution go in CREDITS. Nothing from vgstation13's `goon/` folder (CC BY-NC-SA) is used.

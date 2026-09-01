# JaCoCo Coverage Watch

An IntelliJ Platform plugin that watches your project's JaCoCo execution data files and reloads code coverage
automatically whenever one of them changes.

## Why

IntelliJ already knows how to read a `.exec` file, but only when you ask it to: *Run with Coverage*, or
*Analyze | Show Code Coverage Data* followed by picking the file out of a dialog. If your tests run somewhere
else, in a terminal, a Gradle or Maven task, a file watcher or a CI-shaped script, the gutters keep showing the
coverage from whenever you last opened that dialog.

This plugin closes that loop. Run your tests however you like; when `build/jacoco/*.exec` is rewritten, the
editor gutters, the Project view percentages and the Coverage tool window update on their own.

## Disclosure

**This plugin was almost entirely AI generated.** The implementation, the tests and this README were written
by Claude (Anthropic) in an interactive session; my role was direction, review and testing.

Some context so you can weigh that appropriately:

- The IntelliJ Platform APIs it uses were verified against the `intellij-community` sources for the 2025.3
  branch rather than recalled, because a plausible looking guess in this area is genuinely dangerous. One
  example: `CoverageDataManager.removeCoverageSuite` deletes the `.exec` file from disk, so reaching for the
  obviously named method would have quietly destroyed coverage reports on every reload. The plugin uses
  `unregisterCoverageSuite` instead.
- There are 47 tests. Most are plain unit tests over pattern handling, file scanning, snapshot comparison,
  the header check and the notification policy, which is why they run in seconds. A headless IDE test covers
  the integration assumptions that unit tests cannot reach: that the `jacoco` runner id still resolves, that
  the notification group matches the descriptor, that the services instantiate, and that the settings panel
  builds.
- What remains lightly tested is the last step, an actual reload of a real report into a real IDE. If
  something misbehaves, look there first.

Bug reports are welcome. Read the code before trusting it with anything you care about.

## How it works

```
                    ┌──────────────────┐
  VFS event ───────▶│                  │
                    │ ReloadCoordinator│──▶ debounce ──▶ settle ──▶ dedupe
  poll tick ───────▶│                  │                                │
                    └──────────────────┘                                ▼
                                                              ExecFileValidator
                                                                        │
                                                                        ▼
                                                             EdtReloadExecutor
                                                                        │
                                                                        ▼
                                                        JacocoCoverageReloader
                                                                        │
                                                                        ▼
                                        CoverageDataManager.chooseSuitesBundle
```

Changes are detected two ways, because either one alone has a blind spot:

- **Virtual file system events** (`VfsChangeSource`). Immediate, but the IDE only reports what it actually
  watches. The plugin registers an explicit watch request (`LocalFileSystem.addRootsToWatch`) for the
  directories its patterns point at, so `build` does not have to be part of the project content.
- **A periodic re-scan** (`PollingChangeSource`). The safety net. `build` is frequently *excluded*, mounted
  over a network share, or living inside a container mount, and in those cases native file watchers deliver
  nothing at all. The re-scan is a single directory listing, so it is cheap enough to run every few seconds.

Both feed the same `ReloadCoordinator`, and a reload is skipped when the file sizes and modification times have
not moved, so it does not matter when both fire for the same change.

Two details matter for correctness:

- **Debouncing.** A build touches the report several times per run. Reloading on the first touch would mean
  reloading three or four times per test run.
- **Partial writes.** JaCoCo writes the report as the test JVM exits, so a reload can easily race with a
  half-written file. The coordinator waits for the size and modification time to settle, then
  `JacocoExecFileValidator` checks that the file starts with JaCoCo's `BLOCK_HEADER` and `0xC0C0` magic
  number. A file that fails the check is left alone; the write that completes it triggers another reload.

Each reload registers a fresh external coverage suite per matched file. That matters: a fresh suite carries the
new timestamp and no cached `ProjectData`, which is what makes the platform re-read the file from disk instead
of reusing the previous run's data. The superseded suites are then dropped with
`CoverageDataManager.unregisterCoverageSuite`, deliberately *not* `removeCoverageSuite`, which would delete the
`.exec` file from disk.

When several files match, they are loaded into a single `CoverageSuitesBundle`, which merges their data. That
is what makes a multi-module build show up as one coverage view.

## Usage

Coverage reloads on its own once the plugin is installed and a matching file exists. Beyond that:

| Where | What |
|---|---|
| **Tools \| JaCoCo Coverage \| Watch Execution Data Files** | Turn watching on or off for this project |
| **Tools \| JaCoCo Coverage \| Reload Coverage Now** | Reload immediately; works even while watching is off |
| **Settings \| Tools \| JaCoCo Coverage Watch** | Everything below |

### Settings

| Setting | Default | Notes |
|---|---|---|
| Watch execution data files | on | Per project |
| Patterns | `build/jacoco/*.exec` | One glob per line, relative to the project root |
| Debounce | `400` ms | Time to wait after the last observed change |
| Re-scan interval | `3` s | `0` disables polling and relies on file system events alone |
| Bring the Coverage tool window to the front | off | Off so an automatic reload does not steal focus mid-edit |
| Show a notification after each reload | on | Also mutable in *Settings \| Appearance & Behavior \| Notifications* |

Patterns are globs matched against project-relative paths, always with `/` as the separator, so the same
pattern works on every OS. Useful variants:

| Pattern | For |
|---|---|
| `build/jacoco/*.exec` | Single module Gradle build (the default) |
| `**/build/jacoco/*.exec` | Multi module Gradle build |
| `target/jacoco.exec` | Maven, which writes a single file by default |
| `**/build/outputs/code_coverage/**/*.ec` | Android instrumented tests, which use `.ec` |

Note that `**` requires at least one leading directory, so a multi-module build whose root module also produces
coverage needs both `build/jacoco/*.exec` and `**/build/jacoco/*.exec`. Patterns that are absolute or that
climb out of the project directory are ignored rather than repaired.

## Requirements

The plugin declares two hard dependencies in `plugin.xml`:

| Dependency | Why |
|---|---|
| `Coverage` | The bundled Code Coverage for Java plugin, which registers `JaCoCoCoverageRunner` |
| `com.intellij.java` | Required in turn by the `Coverage` plugin |

That makes **IntelliJ IDEA**, Community or Ultimate, the supported product. The plugin will not install in
IDEs that do not bundle both, which rules out PyCharm, WebStorm, GoLand, PhpStorm, RubyMine, CLion, Rider and
DataGrip. Android Studio ships the same two plugins and so should work, but that is untested and not claimed.

JetBrains Marketplace derives the compatible-products list on a plugin's page from exactly these `<depends>`
entries plus `<idea-version>`, so there is nothing further to declare. `verifyPlugin` is configured to match,
checking IntelliJ IDEA release builds from 253 onward and nothing else.

## Design

The pipeline is split so that the parts worth testing do not need a running IDE, and the parts that touch the
platform are small enough to read in one sitting.

| Class | Responsibility |
|---|---|
| `GlobPattern` | One validated, compiled glob. Knows its own wildcard-free prefix |
| `WatchScope` | Project root, patterns and the roots derived from them. Free of IntelliJ types |
| `ExecFileLocator` / `GlobExecFileLocator` | Finds the files a scope currently matches |
| `ExecFileSnapshot` | Sizes and timestamps at a moment, so two scans can be compared |
| `ExecFileValidator` / `JacocoExecFileValidator` | Header check that rejects a partially written report |
| `ChangeSource` | `VfsChangeSource` and `PollingChangeSource` report possible changes |
| `ReloadCoordinator` | Debounce, settle, deduplicate. The only place those three interact |
| `ReloadPolicy` | Timing and behaviour, snapshotted from settings once per session |
| `WatchSession` | One run of the watcher: a scope, its sources and its coordinator |
| `JacocoExecWatcher` | Project service. Decides whether a session should exist and assembles it |
| `ReloadExecutor` / `EdtReloadExecutor` | Hops to the EDT, so nothing upstream has to know about threading |
| `JacocoCoverageReloader` | The only class that touches `CoverageDataManager` |
| `CoverageSuiteFactory` | Suite creation and disposal, kept apart because that is where the sharp edges are |
| `CoverageReloadResult` | Closed set of outcomes, so the notifier decides what deserves a balloon |
| `JacocoCoverageNotifier` | Maps outcomes to notifications |

Settings changes travel over a message bus topic (`JacocoWatchSettingsListener`) rather than a direct call, so
the toggle action and the settings page take the same path, and the settings package does not need to know a
watcher exists.

## Project structure

```
.
├── .run/                                Predefined Run/Debug Configurations
├── gradle
│   ├── wrapper/                         Gradle Wrapper
│   └── libs.versions.toml               Version catalog
├── src
│   ├── main
│   │   ├── kotlin/…/jacococoverage
│   │   │   ├── JacocoCoverageBundle.kt  Message bundle accessor
│   │   │   ├── actions/                 Tools menu actions
│   │   │   ├── coverage/                Reload requests, results and the platform bridge
│   │   │   ├── notification/            Outcome to balloon mapping
│   │   │   ├── settings/                Persisted settings, settings UI, change topic
│   │   │   └── watch/                   Patterns, scanning, change sources, coordination
│   │   └── resources
│   │       ├── META-INF/plugin.xml      Plugin descriptor
│   │       └── messages/                Message bundle
│   └── test/kotlin/                     Tests
├── build.gradle.kts                     Gradle build configuration
├── gradle.properties                    Gradle configuration properties
└── settings.gradle.kts                  Gradle project settings
```

## Building

| Command | Does |
|---|---|
| `./gradlew build` | Compile and test |
| `./gradlew test` | Run the tests |
| `./gradlew runIde` | Launch a sandbox IDE with the plugin |
| `./gradlew verifyPlugin` | Run the JetBrains plugin verifier |
| `./gradlew buildPlugin` | Produce the installable ZIP in `build/distributions` |

The `.run` directory contains equivalent Run/Debug configurations.

Note that `verifyPlugin` does not reuse the IDE you compile against. It downloads and extracts a separate IDE
per verification target, so budget roughly 6 GB of free disk beyond the usual build.

Version 1.0.0 verifies as **Compatible** against IntelliJ IDEA 2025.3, 2026.1 and 2026.2, and the verifier
reports it as eligible for dynamic loading, meaning it can be enabled and disabled without restarting the IDE.

One deprecation warning is expected on 2026.2 and is deliberate. That release added
`CoverageDataManager.addExternalCoverageSuite(Path, CoverageRunner)` and deprecated the `File` overload, but
the `Path` overload does not exist in 2025.3, this plugin's `sinceBuild`. Calling it would be a
`NoSuchMethodError` on every older IDE, so the `File` call stays until `sinceBuild` moves past 262.

### Signing and publishing

Signing inputs come from environment variables, so nothing secret lives in the repository. Point them at
files:

```bash
export CERTIFICATE_CHAIN_FILE=/path/to/chain.crt
export PRIVATE_KEY_FILE=/path/to/private.pem
export PRIVATE_KEY_PASSWORD='...'          # only if the key is encrypted

./gradlew signPlugin verifyPluginSignature
```

`CERTIFICATE_CHAIN` and `PRIVATE_KEY`, holding the PEM text itself, work as a fallback for CI systems whose
secrets are strings. Prefer the file form where you can: `verifyPluginSignature` is broken with the content
form in IntelliJ Platform Gradle Plugin 2.18.1, which appends the certificate text as a stray argument that
the Marketplace ZIP Signer rejects. Signing and publishing are unaffected either way.

`signPlugin` is skipped when neither form is configured, so an unsigned local build needs no setup at all.

### A trap worth knowing about

Kotlin block comments nest. A KDoc line containing a glob such as the default pattern opens a nested comment
that never closes, and the compiler reports it as a pile of unresolved references several files away. Keep
`/` immediately followed by `*` out of comments.

## Useful links

- [IntelliJ Platform SDK](https://plugins.jetbrains.com/docs/intellij)
- [IntelliJ Platform Gradle Plugin](https://plugins.jetbrains.com/docs/intellij/tools-intellij-platform-gradle-plugin.html)
- [Plugin Configuration File](https://plugins.jetbrains.com/docs/intellij/plugin-configuration-file.html)
- [Publishing a Plugin](https://plugins.jetbrains.com/docs/intellij/publishing-plugin.html)

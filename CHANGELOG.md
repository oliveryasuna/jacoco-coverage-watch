<!-- Keep a Changelog guide -> https://keepachangelog.com -->

# JaCoCo Coverage Watch Changelog

## Unreleased

## 1.0.0 - 2026-08-30

### Added

- Watch JaCoCo execution data files and reload code coverage automatically when one of them changes. Detection
  combines virtual file system events with a periodic re-scan, so it also works for build directories that are
  excluded from the project and therefore not covered by native file watchers.
- Configurable glob patterns, defaulting to `build/jacoco/*.exec`. Several matched reports are merged into a
  single coverage view, so a multi module build shows up as one result.
- Debouncing and a JaCoCo header check, so a report that is still being written is never read.
- *Tools | JaCoCo Coverage* actions to toggle watching and to reload on demand.
- Settings page at *Settings | Tools | JaCoCo Coverage Watch*, with changes delivered over a message bus topic
  so the toggle action and the settings page take the same path.

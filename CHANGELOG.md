# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

---

## 19.1.0 - 2026-09-01

### Added
  - Support for Minecraft 1.19.3 and 1.19.4 from a single jar (Forge & Fabric)

### Changed
  - Rebuilt window, taskbar, and tab rendering against the 1.19 GUI and registry APIs
  - Item and entity tab icons now resolve the correct renderer for the running game version
  - Updated JEI, TrashSlot, Sophisticated Core/Storage, FTB Library, and Dark Mode Everywhere compatibility for 1.19.3-1.19.4

### Fixed
  - Screen background suppression now targets an entry point that exists on both 1.19.3 and 1.19.4

---

## 18.1.0 - 2026-07-03

### Added
  - Initial release for Minecraft 1.18.2 (Forge & Fabric via Architectury)
  - Draggable, OS-style windows for container GUIs
  - Multiple GUIs open at the same time
  - Taskbar with per-window tabs, minimize, pin, and close controls
  - Merge windows into tabbed groups and detach tabs back out
  - Per-window scaling and colored tabs
  - Persistent window positions, scales, and tab colors across restarts
  - In-game config screen and per-screen blacklist
  - Compatibility with JEI, TrashSlot, Sophisticated Core/Storage, FTB Library, and Dark Mode Everywhere

---

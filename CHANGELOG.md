# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

---

## Unreleased

### Fixed
  - The text of JEI tooltips appearing far away from the tooltip, or not at all

## 21.1.0 - 2026-09-10

### Added
  - Support for Minecraft 1.21 and 1.21.1 from a single jar (NeoForge & Fabric)

### Changed
  - Replaced Forge support with NeoForge; the mod now targets NeoForge 21.0 and newer
  - Moved window and taskbar transforms onto the JOML matrix stack the 1.21 render system exposes
  - Rebuilt item transfer over the registry-aware packet buffers introduced in 1.20.5
  - Retargeted the Sophisticated Core hooks onto the payload records that replaced its old message classes
  - Chest lid animation now merges tracked viewers into the player list 1.21 reports, instead of a count

### Fixed
  - Clipped regions inside a window are now mapped through that window's own transform, so the inventory player model, scroll panes and item lists are no longer cut away
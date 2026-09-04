# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

---

## 20.1.0 - 2026-09-03

### Added
  - Support for Minecraft 1.20.1 (Forge & Fabric)

### Changed
  - Rebuilt all window, taskbar, and tab rendering on the GuiGraphics pipeline introduced in 1.20
  - Tab icons now render items and entities directly, without the version-probing indirection
  - Reworked the server menu open hook so it no longer competes with other mods for the same instruction

### Fixed
  - The enchantment shimmer on the creative-inventory player head no longer draws as a magenta placeholder; it was pointing at a glint texture Mojang renamed in 1.19.4
  - The shimmer now scrolls a whole tile per cycle in both axes, removing the visible jump it made every three seconds
  - Tooltip text is no longer left in the shared draw batch when a window's transform is popped, which is what displaced it from its frame on 1.20
  - A widget or slot parked far outside a screen's own rectangle no longer inflates that window's hover and click area
  - Sidebar overlays only highlight under the cursor when they can actually receive the click
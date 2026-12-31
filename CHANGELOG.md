# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

---

## Unreleased

### Added
  - Support for Minecraft 26.1.2 (NeoForge & Fabric), on Java 25
  - The recipe book works inside windows, one open book per crafting type
  - JEI integration on Fabric
  - REI and EMI move out of the way of the taskbar and follow its height, like JEI already did
  - Inventory Profiles Next buttons in every window, each acting on its own container
  - A tray at the right end of the taskbar for buttons that other mods attach to every container, such as the Mindful Darkness theme switch and the Inventory Profiles Next settings
  - Every text of the mod can be translated
  - The taskbar can sit on any side of the screen, and can hide itself until the mouse gets near
  - A search box that highlights matching items in every open window and dims the rest
  - A window can be marked as the target of shift-clicks from all other windows
  - Windows can be named with a double click, and get any item as their icon
  - Taskbar icons show furnace and brewing progress, finished results and full containers
  - Windows snap to each other and to the screen edges while dragging; Alt or an option turns it off
  - Keys to search, tidy up windows and peek behind them
  - A button in the settings that copies debug information for bug reports
  - A small API for other mods
  - The trash slot of TrashSlot can be dragged along the edges of a window and onto any other window, which remembers its spot
  - The window buttons can be dragged along the window by the menu button
  - Each chest and machine remembers its own window position, size, color and locks, also after closing the game
  - Buttons and keys to deposit matching items into open windows and to refill the hotbar from them
  - A held stack can be dropped on a taskbar icon, also when the window is minimized
  - A window can be locked against shift-clicks
  - A short flash on the slot where a shift-clicked item lands
  - A message that tells which side to update when the server and the player have different versions of the mod

### Changed
  - The taskbar, the window menu and every other part of the interface have a new look that follows the vanilla one
  - Everything the mod draws is a texture that resource packs can replace, and text colors are in `colors.json`
  - New windows open next to the ones already on screen instead of on top of them, and keep off open recipe books and the item list of JEI, REI and EMI when there is room
  - The window menu has a size slider with steps, labeled switches with explanations and a reset button, and no longer has arrows for nudging buttons and the trash slot
  - Window colors also show on the window buttons and the taskbar
  - A window near the left edge moves aside while its recipe book is open, and returns when the book closes
  - All open containers now share one server-side session with a single cursor and a single sync state, replacing the previous per-window tracking
  - Mods are supported through the regular container pipeline; the dedicated Sophisticated Core, FTB Library and Dark Mode Everywhere code is gone
  - Containers opened from an item in hand stay tied to that exact item while they are open
  - "Hide Player Inv In Containers" closes each window with its own bottom border, whatever its texture looks like, and keeps the tabs and buttons at its sides within reach
  - The settings button moved to the left end of the taskbar
  - Players without the mod get regular container behaviour on servers that have it
  - The server and the client need the same version of the mod

### Removed
  - The "Auto-close Distance" option; each container's own range check decides when it closes

### Fixed
  - An item taken from the hotbar in the creative inventory could stay behind on the server when other windows had changed that slot
  - Items disappearing, duplicating or turning into ghost items when moved between windows
  - Items on the cursor and in crafting grids being lost when the server stops while players are online
  - The previous world staying in memory after leaving it with windows open
  - Windows opening for the wrong block, or twice for the same one, when opening containers quickly on a laggy server
  - TrashSlot deleting or restoring items when clicking in a window that does not show the trash slot, or while the slot is turned off
  - Crafting results going out of sync with several crafting windows open
  - Results of crafting upgrades, such as the ones for Sophisticated Backpacks, disappearing after taking one
  - Containers that keep extra slots apart from their main ones, such as upgrade slots, failing halfway through an update
  - Side buttons, tabs and other widgets drawn outside a container's frame not receiving clicks
  - The merge highlight growing past the window it belongs to, or off the screen
  - Tanks, scroll lists and other clipped areas being cut off in moved or scaled windows
  - Closing a window while holding an item throwing that item on the ground
  - Windows and the merge highlight misbehaving when a container closes, or Esc is pressed, in the middle of a drag
  - Inventory Profiles Next buttons covering slots, floating on the desktop or running off the screen
  - TrashSlot showing a stray slot on the desktop and repeating its hints for every window
  - FTB Library sidebar buttons repeating inside every window opened after the first
  - Some modded blocks, such as placed Sophisticated Backpacks, showing a paper icon in the taskbar
  - Inventories replaced by other mods showing a paper icon and a "Crafting" label in the taskbar
  - Decorations that mods draw on slots, such as the Inventory Profiles Next lock and hotbar marks, floating next to windows instead of sitting on their slots
  - Item lists overlapping when several recipe viewers are installed; REI now steps aside for EMI or JEI
  - JEI drawing a second item list next to a window
  - A stray JEI button showing next to windows
  - The empty Inventory Profiles Next profile bar covering the hotbar when there are no profiles
  - A container opened from the world right after clicking inside a window replacing that window
  - The Dark Mode Everywhere button covering the JEI buttons in the corner of the screen
  - Tooltips running off the screen in windows that are moved or scaled
  - Taskbar previews showing the player inventory while it is hidden in containers
  - The options button of a window reopening its menu instead of closing it
  - Leaving the settings screen hiding every window instead of returning to them
  - The screen blacklist drawing its rows over the button below the list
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
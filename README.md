# Windowed GUIs 🪟

Windowed GUIs turns Minecraft's full-screen container menus into draggable, OS-style windows. Open a chest, a furnace, and your crafting table at the same time, drag them around the screen, resize them, and manage everything from a Windows-style taskbar at the bottom of the screen.

No more closing one GUI just to open another. Pin the windows you use most, minimize the ones you don't, merge related menus into tabbed groups, and keep your whole workflow on screen at once.

<p align="center">
  <img
    src="branding/banner.png"
    alt="Windowed GUIs"
    width="640"
  />
</p>

## Features 🖥️

<div align="center">
<table>
<tr>
<td valign="top" width="50%">

**Window management:**

* Drag any container GUI freely around the screen
* Keep multiple GUIs open at the same time
* Minimize, pin, and close windows individually
* Taskbar with a tab for every open window
* Merge windows into tabbed groups
* Detach tabs back into their own windows
* Per-window scaling
* Colored tabs to keep things organized
* Window positions persist across game restarts

</td>

<td valign="top" width="50%">

**Customization (configurable):**

* Max visible tabs on the taskbar
* Auto-close windows past a set distance (server-side)
* Hide the taskbar entirely
* Toggle the Options / Minimize / Close chrome buttons
* Place chrome buttons on the tab row
* Transparent chrome background
* Hide the player inventory inside containers
* Reposition chrome buttons and the trash slot
* Per-screen blacklist for GUIs you want left full-screen

</td>
</tr>
</table>
</div>

## Configuration ⚙️

All settings live in ``config/windowed-guis/`` and can be edited in-game from the gear icon on the taskbar. The folder holds:

* ``client.json`` - client-side appearance and behavior options
* ``server.json`` - server-side options such as the auto-close distance
* ``windows.json`` - saved window positions, scales, and tab colors
* ``blacklist.json`` - screens that should stay full-screen
* ``previews/`` - cached window previews

You're free to include this mod in your modpacks.

## Compatibility 🧩

Windowed GUIs ships with dedicated compatibility for several popular mods:

* JEI (Just Enough Items)
* TrashSlot
* Sophisticated Core / Sophisticated Storage & Backpacks
* FTB Library
* Dark Mode Everywhere

It aims to work with as many container-based mods as possible. If you find a GUI that misbehaves, please open an issue.

## Requirements:
Minecraft 1.19.3 - 1.19.4 (single jar covers both)

Forge:
* Architectury API

Fabric:
* Architectury API
* Fabric API
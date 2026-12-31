# 🪟 Windowed GUIs 

Windowed GUIs turns Minecraft's full-screen container menus into draggable, OS-style windows. Open a chest, a furnace, and your crafting table at the same time, drag them around the screen, resize them, and manage everything from a Windows-style taskbar at the top of the screen.

No more closing one GUI just to open another. Pin the windows you use most, minimize the ones you don't, merge related menus into tabbed groups, and keep your whole workflow on screen at once.

<p align="center">
  <img
    src="common/src/main/resources/assets/branding/banner.png"
    alt="Windowed GUIs"
    width="640"
  />
</p>

## ✨ Features
* Draggable GUIs - Drag any container GUI freely around the screen!
* Window Management - Minimize, pin, color, scale and close windows individually!
* Taskbar - You can manage windows through a taskbar too, on any side of the screen, always visible or hidden until you need it!
* Live Icons - The taskbar shows how far a furnace is, when something is done, and when a chest is full!
* Grouped Windows - Merge windows into tabbed groups & detach tabs back into their own windows!
* Search - One search box highlights matching items in every open window. `@mod` searches by mod!
* Shift-Click Target - Mark a window, and shift-clicked items from every other window go there!
* Item Shortcuts - Deposit what your open windows already hold, refill your hotbar from them, or drop a held stack on a taskbar icon!
* Item Lock - Lock a window, and nothing goes in or out with a shift-click!
* Names And Icons - Double click an empty part of a window to name it. Click the icon while holding an item to change it!
* Snapping - Windows line up with each other when they get close. Hold Alt to move freely, or turn it off!
* Remembered Places - Every chest opens where you left it, and new windows keep off the item list of JEI, REI and EMI!
* Flexibility - Tweak the mod to your liking!

## ⌨️ Keys
These work while windows are open, and can be changed in the controls menu.

| Key | Action |
| --- | --- |
| H | Search open windows |
| Y | Tidy up windows |
| Z (hold) | Peek behind windows |
| G | Deposit items that open windows already hold |
| J | Refill the hotbar from open windows |

## 🧩 Compatibility 

Windowed GUIs runs every container through the game's own menu system, so most modded containers work without anything written for them.

JEI, REI, EMI, TrashSlot and Inventory Profiles Next get a little extra care, to keep their overlays clear of the taskbar and inside the right window. None of them is required.

With TrashSlot, one trash slot is shared by all windows. Drag it by its border along the edges of a window or onto another one, and hold Shift to place it freely. Each window remembers its spot. The window menu shows, hides and locks it.

It aims to work with as many container-based mods as possible. If you find a GUI that misbehaves, please open an issue.

## 🎨 Resource packs
Everything the mod draws is a texture in `assets/windowedguis/textures/gui`, and the text colors are in `assets/windowedguis/colors.json`. Textures keep their layout at higher resolutions, as long as the proportions stay the same.

| Texture | Used for | Layout |
| --- | --- | --- |
| `panel` | Menus, search box, window list | Stretched, 4 px border |
| `taskbar` | Taskbar background | Stretched, 4 px border |
| `taskbar_entry` | Taskbar icons, tinted with the window color | Rows: normal, hovered, active, minimized |
| `button` | Buttons | Rows: disabled, normal, hovered |
| `window_chrome` | Behind the window buttons, tinted with the window color | Rows: floating, attached |
| `window_buttons` | Window buttons | Columns: options, close, minimize. Rows: normal, hovered |
| `tab` | Window tabs, tinted with the window color | Rows: normal, hovered, active |
| `badges` | Taskbar badges | Columns: tabs, done, full, items locked |
| `menu_icons` | Window menu icons | Columns: lock position, lock items, shift-click target, trash slot. Rows: off, on |
| `switch` | Window menu switches | Columns: normal, hovered. Rows: off, on |
| `landed` | Flash on a slot that received items | 16x16 |
| `progress` | Taskbar progress bar | Rows: background, bar |
| `arrows` | Arrows | Columns: left, right, up, down. Rows: normal, disabled |
| `icon/*` | Settings, search, tidy, deposit and restock icons | 16x16 |

## 🔧 For mod developers
`me.guivnf.mods.windowedguis.api.WindowedGuisApi` lets a mod report the progress of its machines to the taskbar, keep a screen out of windows by default, keep the player inventory visible in a screen, and check if a screen is inside a window. All of it is client side.

## Requirements:
Minecraft 1.20.1

Forge:
* Architectury API

Fabric:
* Architectury API
* Fabric API
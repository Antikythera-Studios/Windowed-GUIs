<p align="center">
  <img src="common/src/main/resources/assets/branding/banner.png" alt="Windowed GUIs" width="640">
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Minecraft-1.18.2%20%7C%201.19.3--1.19.4%20%7C%201.20.1%20%7C%201.21.1%20%7C%2026.1.2-27877a?style=for-the-badge&labelColor=0d2b33" alt="Minecraft 1.18.2, 1.19.3-1.19.4, 1.20.1, 1.21.1 and 26.1.2">
  <img src="https://img.shields.io/badge/Loaders-Forge%20%7C%20NeoForge%20%7C%20Fabric-27877a?style=for-the-badge&labelColor=0d2b33" alt="Forge, NeoForge and Fabric">
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-All%20Rights%20Reserved-e5483f?style=for-the-badge&labelColor=0d2b33" alt="License: All Rights Reserved"></a>
</p>

**Windowed GUIs** turns Minecraft's full-screen container menus into draggable, OS-style windows. Open a chest, a furnace, and your crafting table at the same time, drag them around the screen, resize them, and manage everything from a Windows-style taskbar.

No more closing one GUI just to open another. Pin the windows you use most, minimize the ones you don't, merge related menus into tabbed groups, and keep your whole workflow on screen at once.

<p align="center">
  <a title="Modrinth" href="https://modrinth.com/mod/windowed-guis"><img src="https://raw.githubusercontent.com/Epic-Fight/EpicFight-Files/Wiki-Images/Icons/SVG/modrinth.svg" alt="Modrinth" width="80" height="80"></a>
  <a title="CurseForge" href="https://www.curseforge.com/minecraft/mc-mods/windowed-guis"><img src="https://raw.githubusercontent.com/Epic-Fight/EpicFight-Files/Wiki-Images/Icons/SVG/curseforge.svg" alt="CurseForge" width="80" height="80"></a>
  <a title="Discord" href="https://discord.com/invite/NbAJwj8RHg"><img src="https://raw.githubusercontent.com/Epic-Fight/EpicFight-Files/Wiki-Images/Icons/SVG/discord.svg" alt="Discord" width="80" height="80"></a>
  <a title="Patreon" href="https://www.patreon.com/bePatron?u=53051224"><img src="https://raw.githubusercontent.com/Epic-Fight/EpicFight-Files/Wiki-Images/Icons/SVG/patreon.svg" alt="Patreon" width="80" height="80"></a>
</p>

## ✨ Features

- **Draggable GUIs** - Drag any container GUI freely around the screen!
- **Window Management** - Minimize, pin, color, scale and close windows individually!
- **Taskbar** - You can manage windows through a taskbar too, on any side of the screen, always visible or hidden until you need it!
- **Live Icons** - The taskbar shows how far a furnace is, when something is done, and when a chest is full!
- **Grouped Windows** - Merge windows into tabbed groups & detach tabs back into their own windows!
- **Search** - One search box highlights matching items in every open window. `@mod` searches by mod!
- **Shift-Click Target** - Mark a window, and shift-clicked items from every other window go there!
- **Item Shortcuts** - Deposit what your open windows already hold, refill your hotbar from them, or drop a held stack on a taskbar icon!
- **Item Lock** - Lock a window, and nothing goes in or out with a shift-click!
- **Names And Icons** - Double click an empty part of a window to name it. Click the icon while holding an item to change it!
- **Snapping** - Windows line up with each other when they get close. Hold Alt to move freely, or turn it off!
- **Remembered Places** - Every chest opens where you left it, and new windows keep off the item list of JEI, REI and EMI!
- **Flexibility** - Tweak the mod to your liking!

## 📦 Requirements

| Minecraft | Mod loader | Needs | Branch |
| --- | --- | --- | --- |
| 26.1.2 | NeoForge, Fabric | Architectury API, and Fabric API on Fabric | [`26.1.2`](https://github.com/Antikythera-Studios/Windowed-GUIs/tree/26.1.2) |
| 1.21 - 1.21.1 | NeoForge, Fabric | Architectury API, and Fabric API on Fabric | [`1.21.1`](https://github.com/Antikythera-Studios/Windowed-GUIs/tree/1.21.1) |
| 1.20.1 | Forge, Fabric | Architectury API, and Fabric API on Fabric | [`1.20.1`](https://github.com/Antikythera-Studios/Windowed-GUIs/tree/1.20.1) |
| 1.19.3 - 1.19.4 | Forge, Fabric | Architectury API, and Fabric API on Fabric | [`1.19.3-1.19.4`](https://github.com/Antikythera-Studios/Windowed-GUIs/tree/1.19.3-1.19.4) |
| 1.18.2 | Forge, Fabric | Architectury API, and Fabric API on Fabric | [`1.18.2`](https://github.com/Antikythera-Studios/Windowed-GUIs/tree/1.18.2) |

In multiplayer, the server and the players need the same version of the mod. Players without it can still join, and get regular menus.

## 🧩 Compatibility

Windowed GUIs runs every container through the game's own menu system, so most modded containers work without anything written for them.

JEI, REI, EMI, TrashSlot and Inventory Profiles Next get a little extra care, to keep their overlays clear of the taskbar and inside the right window. None of them is required.

With TrashSlot, one trash slot is shared by all windows. Drag it by its border along the edges of a window or onto another one, and hold Shift to place it freely. Each window remembers its spot. The window menu shows, hides and locks it.

It aims to work with as many container-based mods as possible. If you find a GUI that misbehaves, please [open an issue](https://github.com/Antikythera-Studios/Windowed-GUIs/issues/new/choose).

## 🔧 For Mod Developers

`me.guivnf.mods.windowedguis.api.WindowedGuisApi` lets a mod report the progress of its machines to the taskbar, keep a screen out of windows by default, keep the player inventory visible in a screen, and check if a screen is inside a window. All of it is client side.

## 🐞 Bug Reports

If you run into a crash or a bug:

1. **Reproduce it** with as few mods as possible.
2. **Upload your log** to [mclo.gs](https://mclo.gs).
3. **[Open an issue](https://github.com/Antikythera-Studios/Windowed-GUIs/issues/new/choose)** with the link and the steps to make it happen.

> [!IMPORTANT]
> Reports from large modpacks (100+ mods) are very hard to debug. Please find out which mod is involved first.

## 🌱 Contributing

Pull requests are welcome. The [Contributing Guide](.github/CONTRIBUTING.md) explains how to set up the project and what to look out for. Everyone taking part is expected to follow the [Code of Conduct](.github/CODE_OF_CONDUCT.md).

## 📜 License

Windowed GUIs is **not open source**. The code is public so that you can read it and contribute to it, but [all rights are reserved](LICENSE).

### You CAN

- Use the mod in your modpack, public or private, as long as it is unmodified, credited, and not sold.
- Make add-ons, compatibility mods, resource packs and data packs for it, under your own license.
- Fork this repository to prepare changes, and submit them as pull requests.
- Build your fork to develop and test those changes.

### You CANNOT

- Reupload the mod to other websites or platforms.
- Publish modified versions, ports or builds of a fork.
- Copy its code, textures or other assets into another project.
- Sell the mod, or anything that contains parts of it.

This is a summary, the [license](LICENSE) is what applies. For anything it doesn't cover, ask on [Discord](https://discord.com/invite/NbAJwj8RHg).

> **NOT AN OFFICIAL MINECRAFT PRODUCT. NOT APPROVED BY OR ASSOCIATED WITH MOJANG OR MICROSOFT.**

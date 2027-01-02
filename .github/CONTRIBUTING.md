# 🌱 Contributing

This guide is for developers interested in contributing to Windowed GUIs.

> [!NOTE]
> Contributions are welcome, but please [open an issue](https://github.com/Antikythera-Studios/Windowed-GUIs/issues/new/choose)
> before working on medium to large changes, so we can agree on the approach first.

## 📜 Code of Conduct

Please read our [Code of Conduct](https://github.com/Antikythera-Studios/Windowed-GUIs/blob/HEAD/.github/CODE_OF_CONDUCT.md)
to understand the expected standards of behavior when participating in this project.

## ⚖️ License

Windowed GUIs is **not open source**. The code is public so you can read it and contribute to it, and
[all rights are reserved](https://github.com/Antikythera-Studios/Windowed-GUIs/blob/HEAD/LICENSE).

| You can | You cannot |
|---------|------------|
| Fork and clone the repository to prepare a pull request | Publish or share builds of your fork |
| Build and run your changes to test them | Publish a port, continuation or modified version of the mod |
| Make add-ons that depend on the mod, under your own license | Copy code or textures of the mod into another project |
| Put the original, unmodified mod in your modpack | Reupload the mod anywhere else |

By opening a pull request, you confirm that the work is yours to give, and allow it to be used, changed and distributed
as part of Windowed GUIs. You keep the copyright to what you wrote.

If you want to do something that isn't covered here, ask first on [Discord](https://discord.com/invite/NbAJwj8RHg).

## 📋 Prerequisites

- Linux, macOS, or Windows.
- A [Java JDK](https://adoptium.net/temurin/releases). The version depends on the branch:
    - **26.1.2**: [25](https://adoptium.net/temurin/releases?version=25)
    - **1.21.1**: [21](https://adoptium.net/temurin/releases?version=21)
    - **1.20.1 and older**: [17](https://adoptium.net/temurin/releases?version=17)
- [git](https://git-scm.com/) for version control.
- [IntelliJ IDEA](https://www.jetbrains.com/idea/download/)
  with the [Minecraft Development plugin](https://plugins.jetbrains.com/plugin/8327-minecraft-development) (**optional
  but recommended**).

## 🌿 Branches & project layout

Each supported Minecraft version has its own branch: `26.1.2`, `1.21.1`, `1.20.1`, `1.19.3-1.19.4` and `1.18.2`.
Open your pull request against the branch of the version you're working on. Fixes may be ported to the other branches
by the maintainers.

The mod is multiloader, built with [Architectury](https://docs.architectury.dev/):

| Module               | Contents                                                     |
|----------------------|--------------------------------------------------------------|
| `common`             | Shared code and resources, most changes go here              |
| `forge` / `neoforge` | Forge (1.20.1 and older) or NeoForge (1.21.1 and 26.1.2) specific code |
| `fabric`             | Fabric specific code                                         |

## 🍴 Forking & cloning the repository

> [!TIP]
> If you're new to pull requests, [this video](https://youtu.be/8lGpZkjnkt4?si=X_OV0U6Jk3ox-DHY) is a good
> beginner-friendly guide.

- Fork the [GitHub repo](https://github.com/Antikythera-Studios/Windowed-GUIs) to your account. If you already
  have a fork, make sure it's up to date.

- Clone your fork and switch to the branch of the version you're working on:

    ```bash
    git clone git@github.com:YOUR_GITHUB_USERNAME_HERE/Windowed-GUIs.git
    cd Windowed-GUIs
    git checkout 1.21.1
    ```

- Add the upstream repo, so you can fetch updates from the main repository:

    ```bash
    git remote add upstream git@github.com:Antikythera-Studios/Windowed-GUIs.git
    ```

- Create a branch for your changes:

    ```bash
    git checkout -b YOUR_BRANCH_NAME_HERE
    ```

- Commit and push your changes:

    ```bash
    git add .
    git commit -m "YOUR_COMMIT_MESSAGE_HERE"
    git push origin YOUR_BRANCH_NAME_HERE
    ```

- GitHub will prompt you to open a pull request. If it doesn't, open
  [this link](https://github.com/Antikythera-Studios/Windowed-GUIs/pull/new).

## 🧪 Testing

Build both loaders:

```shell
./gradlew build
```

Run the game or a dedicated server on a specific loader (use `neoforge` instead of `forge` on 1.21.1 and 26.1.2):

```shell
./gradlew :fabric:runClient
./gradlew :forge:runClient
./gradlew :fabric:runServer
./gradlew :forge:runServer
```

Windows keep several containers open at once, so most bugs only show up when items move between them. Before opening a
pull request that touches containers, try at least:

- Moving, splitting and shift-clicking items between two open windows
- Closing a window while holding an item
- The same on a dedicated server

## ⚙️ Development Notes

- Update [`CHANGELOG.md`](https://github.com/Antikythera-Studios/Windowed-GUIs/blob/HEAD/CHANGELOG.md) whenever you make
  changes, following [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).
- Keep all player-facing text in the lang file (`common/src/main/resources/assets/windowedguis/lang/en_us.json`), never
  hardcoded in code.
- Draw the interface with textures from `assets/windowedguis/textures/gui`, so resource packs can change it.
- If a change affects the public `api` package that add-ons rely on, mention it in the changelog.

## 🧩 Code Style & Recommendations

### 1. Keep shared code loader independent

Put shared logic in `common`, and only loader specific code in the `forge`, `neoforge` and `fabric` modules.

### 2. Keep the public API stable

Add-ons build against `me.guivnf.mods.windowedguis.api`. Avoid breaking changes there, and if one can't be avoided, call
it out in the changelog.

### 3. Prefer fixes that work for every mod

Containers run through the game's own menu system, which is why most modded ones work without any special code. When a
modded container misbehaves, look for the general cause before writing code for that one mod.

If a mod really needs its own code, keep it optional, keep it inside `compat`, and prefer the mod's public API over
mixins.

### 4. Never trust the client with items

The server decides where items are. Anything that moves them must go through the regular container clicks, so that items
can't be lost or duplicated.

### 5. Keep code modular

Avoid large methods that do everything. Small ones with clear names are easier to reuse, fix and port.

### 6. Test in a production environment

Something that works in the dev environment may not work in a real instance. When changing mixins or networking, build
the JAR and test it in a fresh instance on both loaders, and on a dedicated server.

### 7. Don't hide programming bugs

Don't catch errors like `NullPointerException` to hide them, fix the cause instead. A crash is easier to debug than a
feature that silently stops working.

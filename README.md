# OpenWorld!

<a href="https://gitscore.live/repo-analyzer/agastya279/OpenWorld">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="https://gitscore.live/api/badge/repo/agastya279/OpenWorld?style=card&theme=dark" />
    <img src="https://gitscore.live/api/badge/repo/agastya279/OpenWorld?style=card" alt="GitScore Repo Score for agastya279/OpenWorld" />
  </picture>
</a>

A Minecraft-inspired **2-D open-world sandbox RPG** written in pure Java (Java 17+, no external dependencies). Explore an infinite top-down world of biomes, caves, ores, trees and ruins; gather resources, craft tools and armor, build shelters, fight mobs, complete quests, and level up.

[![CodeQL](https://github.com/agastya279/OpenWorld/actions/workflows/codeql.yml/badge.svg)](https://github.com/agastya279/OpenWorld/actions/workflows/codeql.yml)


A Minecraft-inspired **2-D open-world sandbox RPG** written in pure Java (JDK 25, no external dependencies). Explore an infinite top-down world of biomes, caves, ores, trees and ruins; gather resources, craft tools and armor, build shelters, fight mobs, complete quests, and level up.
>>>>>>> ad47914102fc234c6672d6c46c755b15eb367f77

## World Modes

| Mode | Rules |
| --- | --- |
| **Survival** | Hostile mobs at night and in dark caves, hunger, fall/lava damage, respawn on death. |
| **Creative** | Unlimited items, instant mining, flight (`F` or double-tap `Space`), invulnerable, no hunger. Full item catalog. |
| **Peaceful** | No hostile mobs, no starvation, steady health regeneration. |
| **Hardcore** | Survival rules with **permadeath**: dying deletes the world permanently. |

## Features

- **Procedural infinite world**: deterministic seeded generation with 7 biomes (Plains, Forest, Desert, Snowy Tundra, Highlands, Swamp, Ocean), caves, lava pockets, coal/iron/gold/diamond ores, trees, flowers, cactus and abandoned ruins. Chunks stream in and out as you travel.
- **Day/night cycle & lighting**: animated sky, sun/moon, stars, clouds, sky-light attenuation in caves and warm torch/lava glow.
- **Survival & RPG progression**: hearts, armor defense, hunger, XP & levels (each level raises max health), tool tiers and durability, 8 quests with rewards, food and cooking.
- **Crafting**: 2x2 inventory grid, 3x3 crafting table / furnace grid, plus a searchable recipe book for one-click crafting. Tools, weapons, bows/arrows, armor sets, torches, blocks and furnace smelting.
- **Mobs**: passive Pig, Cow, Sheep, Chicken; hostile Zombie, Skeleton (ranged arrows), Slime and Boomer (explodes blocks). Daylight burns undead.
- **Building & combat**: mouse-aimed mining with progression cracks and block placement, melee weapons, bow & arrows, dropped-item pickup, particles and synthesized sound effects.
- **World saves**: compressed world slots in `~/.openworld/worlds/` with player state, inventory, quests, time and all block edits.
- **Weather & waypoints**: rain, tundra snow and thunderstorms; set up to 5 waypoints with `[B]`, cycle with `[N]`, follow the HUD compass, minimap marker and golden beacon.
- **Treasure chests**: craftable (`8 planks`) and generated in ruins or hidden in the wild; opening one yields treasure and XP.
- **Security**: SHA-256 save integrity, strict deserialization allowlist, size limits, safe paths, and a `.bat` launcher that verifies `OpenWorld.jar` before starting (no unsigned self-extracting `.exe`). Legacy v1.3 saves remain readable.
- **Commands**: press `T` in-game for `/help`, `/time set day|noon|dusk|night|midnight`, `/weather clear|rain|storm`, `/wp set|next|clear`, `/give <item> [count]`, `/heal`, `/tp <x> <y>`, `/spawn <mob> [count]`, `/seed`, `/fly`.

## Controls

| Key | Action |
| --- | --- |
| `WASD` / Arrow keys | Move / swim / fly |
| `Space` | Jump, swim up, ascend (Creative) |
| `Shift` | Sprint / descend while flying |
| Left Click (hold) | Mine block / attack mob |
| Right Click | Place block, eat food, equip armor, shoot bow |
| `1`–`9` / Mouse Wheel | Select hotbar slot |
| `E` | Inventory, crafting, recipe book, creative catalog |
| `C` | Adventurer's Journal (quests & rewards) |
| `Q` | Drop held item |
| `F` / double-tap `Space` | Toggle flight (Creative) |
| `B` / `N` | Set waypoint / cycle tracked waypoint |
| `F5` / `F3` | Quick save / toggle FPS display |
| `T` | Command line |
| `Esc` | Pause / settings / save & quit |

## Downloads

All release downloads live in `downloads/` (one current version, no duplicates):

- `downloads/OpenWorld-Windows-v1.4.0-alpha.zip` — extract all, then double-click `Play OpenWorld.bat`.
  No Java install and no unsigned `.exe` launcher; includes the signed Temurin 17 JRE and the game artwork (`assets/`).
- `downloads/SHA256SUMS.txt` — verify with `certutil -hashfile <zip> SHA256`.

Rebuild the package with `./package-downloads.sh`.

## Build & Run

Requires a JDK 17+ (developed on JDK 25) with Swing — no Maven/Gradle or third-party libraries needed.

```bash
./build.sh     # compile sources into build/
./run.sh       # build and launch OpenWorld!
./test.sh      # build and run the headless logic test suite
```

Or manually:

```bash
javac -d build $(find src -name '*.java')
java -cp build openworld.Main
```

## Project Structure

```
src/openworld/
  Main.java                 Entry point
  core/                     Tiles, Items, ItemStack, Inventory, Recipes, Quests,
                            World, Chunk, GameMode, SaveManager, Settings, Waypoint
  world/                    Noise, Biome, WorldGenerator
  entity/                   Entity physics, Player, Mob/MobType, Projectile,
                            DroppedItem, Particle
  render/                   TextureAtlas (procedural pixel art), Renderer, Hud, RenderState
  ui/                       GameWindow, MainMenu, GamePanel, InventoryScreen,
                            QuestScreen, PausePanel, DeathPanel, UITheme, Assets
  audio/                    SoundEngine (synthesized SFX)
  util/                     MathUtil
assets/                     Banner, window icon and Windows .ico artwork
downloads/                  Windows release ZIP + checksums
packaging/                  Asset generator and optional Windows NSIS installer
tests/                      Headless logic test suite
```
`This app was developed by Agastya Naik, REA of minecraft or any other tool was not done. The only tool used in abundance was "OpenCode`

## Tech Stack
- **Java** (JDK 17+, compiled with `--release 17`) – core game engine, UI (Swing/AWT), audio (`javax.sound.sampled`), serialization.  
- **Python** (standard library only) – asset generation script (`packaging/make_assets.py`).  
- No third‑party libraries or external dependencies.

## Architecture
- **Entry Point** – `openworld.Main` loads settings and launches the Swing `GameWindow`.  
- **Core Model** – Packages under `openworld.core` define world data (`Chunk`), game rules (`GameMode`), inventory, items, quests, etc.  
- **Audio** – `openworld.audio.SoundEngine` synthesizes PCM buffers and plays them on a bounded thread pool, ensuring non‑blocking audio playback.  
- **World Generation** – Deterministic seeded generation (referenced in tests via `WorldGenerator`).  
- **Testing** – Headless unit tests (`OpenWorldTest`, `OpenWorldCoreExtrasTest`) validate logic, generation, physics, crafting, saving/loading, and audio.  
- **Asset Pipeline** – `packaging/make_assets.py` generates the artwork in `assets/` (title banner, window emblem, `.ico`, installer bitmaps) without external dependencies; `openworld.ui.Assets` loads the banner and icon from the JAR classpath.

## Important Files
- `README.md` – High‑level project description.  
- `src/openworld/Main.java` – Application entry point.  
- `src/openworld/core/Chunk.java` – Serializable chunk representation.  
- `src/openworld/core/GameMode.java` – Enum of world modes and their rule flags.  
- `src/openworld/audio/SoundEngine.java` – Sound synthesis and playback engine.  
- `tests/OpenWorldTest.java` – Comprehensive headless test suite.  
- `tests/OpenWorldCoreExtrasTest.java` – Regression tests for core extras.  
- `assets/` – Branded artwork used by the Main Menu banner, window icon and Windows package.
- `packaging/make_assets.py` – Asset generation script.
- `package-downloads.sh` – Reproducible Windows ZIP + `SHA256SUMS.txt` builder.

## API Overview
- **`openworld.Main`**
  - `public static void main(String[] args)`: Loads settings, checks for a graphical environment, and launches `GameWindow`.
- **`openworld.core.GameMode` (enum)**
  - Constants: `SURVIVAL`, `CREATIVE`, `PEACEFUL`, `HARDCORE`.
  - Fields expose mode label, description, rule flags (e.g., `hostileMobs`, `hungerDrain`, `permadeath`), and UI color.
- **`openworld.core.Chunk`**
  - `public Chunk(int cx, int cy)`: Creates a chunk at chunk coordinates.
  - `public int get(int lx, int ly)`: Retrieves tile ID with bounds checking.
  - `public void set(int lx, int ly, int tile)`: Sets tile ID and marks chunk dirty.
- **`openworld.audio.SoundEngine`**
  - Synthesizes and caches PCM buffers for sound effects.
  - Uses a bounded thread pool (`MAX_VOICES = 8`) to play sounds asynchronously.
- **Test Classes (`openworld.test.*`)**
  - Provide headless validation of world generation, physics, crafting, mining, modes, quests,

---

## 📚 Documentation

Want to learn more about OpenWorld? Explore the documentation below.

Explore the official OpenWorld Wiki:

- [Wiki Home](https://github.com/agastya279/OpenWorld/wiki)
- [Overview](https://github.com/agastya279/OpenWorld/wiki/Overview)
- [Features](https://github.com/agastya279/OpenWorld/wiki/Features)
- [Game Modes](https://github.com/agastya279/OpenWorld/wiki/Game-Modes)
- [Controls](https://github.com/agastya279/OpenWorld/wiki/Controls)
- [Building & Running](https://github.com/agastya279/OpenWorld/wiki/Building-and-Running)
- [Project Structure](https://github.com/agastya279/OpenWorld/wiki/Project-Structure)

## 🤝 Community & Contributions

Interested in contributing or joining the community?

- [Contributing Guidelines](CONTRIBUTING.md)
- [Code of Conduct](CODE_OF_CONDUCT.md)
- [Support](SUPPORT.md)
- [Security Policy](SECURITY.md)

## 🗺️ Development

Follow OpenWorld's development:

- [Roadmap](ROADMAP.md)
- [Changelog](CHANGELOG.md)
- [GitHub Discussions](https://github.com/agastya279/OpenWorld/discussions)
- [Report a Bug](https://github.com/agastya279/OpenWorld/issues/new)

## ⚙️ Project Automation

OpenWorld uses GitHub Actions to automatically build and test the Java project.

You can check the latest workflow results in [GitHub Actions](https://github.com/agastya279/OpenWorld/actions).

---

**Thank you for checking out OpenWorld!** 🌍

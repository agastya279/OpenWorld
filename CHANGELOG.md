# Changelog

All notable changes to OpenWorld are documented in this file.

## [Unreleased]

### Planned
- Further gameplay improvements.
- Bug fixes and stability improvements.
- Additional documentation.
- Continued development of world generation and RPG systems.

## [v1.4.0-alpha]

### Added
- Dynamic weather: rain, snow in tundra and thunderstorms with lightning flashes and thunder SFX (`/weather`).
- Waypoints and compass: `[B]` set, `[N]` cycle, HUD direction/distance readout, minimap marker, glowing beacon (`/wp`).
- Treasure chests: craftable and generated in ruins and the wild, with guaranteed loot and XP.
- Quick save `[F5]`, FPS toggle `[F3]`, thunder and loot sound effects.
- Branded artwork now used in-game: 1200x300 title banner on the Main Menu, 256x256 emblem as the window icon, and `OpenWorld.ico` included for Windows shortcuts.

### Changed
- Faster rendering: chunk-array tile iteration, pre-rendered light glow sprites, cached colors/strokes/composites and faster minimap regeneration.
- Assets moved to top-level `assets/` and packaged inside the JAR and Windows ZIP; repository organized with a single `downloads/` folder (one v1.4.0-alpha ZIP, no duplicate versions or obsolete `.exe` launcher).
- Windows package remains Defender-friendly: `.bat` launcher + bundled signed Temurin 17 JRE.

### Security
- SHA-256 integrity header and length checks for `.ow` world saves.
- Strict `ObjectInputFilter` deserialization allowlist plus depth/reference/array/size limits.
- `Play OpenWorld.bat` verifies `OpenWorld.jar` SHA-256 before launch; `SHA256SUMS.txt` provided for the ZIP.
- Command input/coordinate bounds and save-directory containment for file deletion.
- Legacy v1.3 save compatibility through the same hardened loader.

## [v1.3-alpha]

### Added
- Full top-down overhead RPG conversion (no side view): 32x32 square chunks, 2-D biome/ore/tree/ruin generation, 4-directional overhead movement and physics, centered camera, mouse reach from the player, and direct overhead minimap.
- Four world modes: Survival, Creative, Peaceful and Hardcore (permadeath).
- Redesigned Main Menu landing page with a live generated world backdrop, mode cards and world manager.
- Procedural pixel-art tile/item textures, synthesized sound effects, day/night cycle, lighting and torch glow.
- Quests, crafting, furnace smelting, armor, bows, mobs, commands and GZIP compressed saves.

### Build and Distribution
- Pure Java 17+ / Swing build with zero third-party runtime dependencies.
- Windows ZIP distribution with bundled Eclipse Temurin 17 JRE and a `.bat` launcher (Defender-friendly, no unsigned self-extracting `.exe`).

## [v1.2-alpha]

### Added
- 2D sandbox RPG gameplay built using Java Swing.
- Procedural world generation.
- Survival and Creative modes.
- Crafting and inventory systems.
- Quest system.
- Combat mechanics.
- Player movement and flight controls.
- Hotbar item selection.
- In-game command/chat prompt.
- Pause menu.

### Build and Distribution
- Java 17 or newer support.
- Executable JAR distribution.
- Instructions for compiling from source using `javac`.

### Full Changelog
[View all commits for v1.2-alpha](https://github.com/agastya279/OpenWorld/commits/v1.2-alpha)

---

## Change Categories

- **Added:** New features.
- **Changed:** Modifications to existing features.
- **Fixed:** Bug fixes.
- **Removed:** Removed functionality.
- **Security:** Security improvements.

---

**Project:** OpenWorld

**Developer:** Agastya Naik

**Repository:** https://github.com/agastya279/OpenWorld

*Explore. Build. Survive. Create.*

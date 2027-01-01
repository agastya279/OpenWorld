# Changelog

All notable changes to OpenWorld are documented in this file.

## [Unreleased]

### Planned
- Further gameplay improvements.
- Bug fixes and stability improvements.
- Additional documentation.
- Continued development of world generation and RPG systems.

## [v1.4.0]

### Added
- Dynamic weather: rain, snow in tundra and thunderstorms with lightning flashes and thunder SFX (`/weather`).
- Waypoints and compass: `[B]` set, `[N]` cycle, HUD direction/distance readout, minimap marker, glowing beacon (`/wp`).
- Treasure chests: craftable and generated in ruins and the wild, with guaranteed loot and XP.
- Quick save `[F5]`, FPS toggle `[F3]`, thunder and loot sound effects.

### Changed
- Faster rendering: chunk-array tile iteration, pre-rendered light glow sprites, cached colors/strokes/composites and faster minimap regeneration.
- Downloads consolidated into `downloads/` with a single v1.4.0 Windows ZIP (no duplicate versions or obsolete `.exe` launcher).
- Windows package remains Defender-friendly: `.bat` launcher + bundled signed Temurin 17 JRE.

### Security
- SHA-256 integrity header and length checks for `.ow` world saves.
- Strict `ObjectInputFilter` deserialization allowlist plus depth/reference/array/size limits.
- `Play OpenWorld.bat` verifies `OpenWorld.jar` SHA-256 before launch; `SHA256SUMS.txt` provided for the ZIP.
- Command input/coordinate bounds and save-directory containment for file deletion.
- Legacy v1.3 save compatibility through the same hardened loader.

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

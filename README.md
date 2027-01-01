# OpenWorld!

A Minecraft-inspired **2-D open-world sandbox RPG** written in pure Java (JDK 25, no external dependencies). Explore an infinite top-down world of biomes, caves, ores, trees and ruins; gather resources, craft tools and armor, build shelters, fight mobs, complete quests, and level up.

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
- **Commands**: press `T` in-game for `/help`, `/time set day|noon|dusk|night|midnight`, `/give <item> [count]`, `/heal`, `/tp <x> <y>`, `/spawn <mob> [count]`, `/seed`, `/fly`.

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
| `T` | Command line |
| `Esc` | Pause / settings / save & quit |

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
                            World, Chunk, GameMode, SaveManager, Settings
  world/                    Noise, Biome, WorldGenerator
  entity/                   Entity physics, Player, Mob/MobType, Projectile,
                            DroppedItem, Particle
  render/                   TextureAtlas (procedural pixel art), Renderer, Hud, RenderState
  ui/                       GameWindow, MainMenu, GamePanel, InventoryScreen,
                            QuestScreen, PausePanel, DeathPanel, UITheme
  audio/                    SoundEngine (synthesized SFX)
  util/                     MathUtil
tests/                      Headless logic test suite
```
`This app was developed by Agastya Naik, REA of minecraft or any other tool was not done. The only tool used in abundance was "OpenCode`

# ALL RIGHTS GO TO AGASTYA NAIK (Copyright)

`Check MIT licence for more`

OpenWorld! v2.0.0 (Windows)
===========================

How to play (no installation, no Java needed):
  1. Extract the ENTIRE ZIP to a folder (right-click -> Extract All).
  2. Double-click "Play OpenWorld.bat".

Why a .bat instead of an .exe?
  Windows Defender blocks unsigned self-extracting .exe files because they
  unpack and launch another program. This folder has no .exe launcher — it uses
  a plain batch script plus the official signed Eclipse Temurin Java 17 runtime,
  so it downloads and runs cleanly without triggering virus alerts.

Controls (top-down RPG view):
  WASD / Arrow keys : Move
  Left click        : Mine / attack
  Right click       : Place block / use / eat
  1-9 / mouse wheel : Select hotbar slot
  E / I             : Inventory
  C                 : Quests
  F / double-Space  : Toggle flight (Creative mode)
  T / Enter         : Command
  Esc               : Pause / menu
  F5                : Quick save

Worlds: Survival, Creative, Peaceful, Hardcore.
Saves are stored in: %USERPROFILE%\.openworld\worlds\

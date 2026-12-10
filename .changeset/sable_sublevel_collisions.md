---
default: patch
---

# Prevent collision with Sable sub-levels

Freecam's collision options apply to block collision shapes, but some mods like Sable handle collision separately.

When "Ignore All Collision" is enabled, Freecam now disables camera physics, allowing the camera to pass through modded collisions like Sable sub-levels.

Fixes [#464](https://github.com/MinecraftFreecam/Freecam/issues/464).

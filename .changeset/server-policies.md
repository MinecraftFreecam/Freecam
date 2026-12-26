---
default: minor
---

# Freecam can now be installed server-side, enabling server-controlled usage policies

Added initial server policies to restrict freecam, ignoring collision, full brightness, and interactions from the camera.
Servers can configure these policies to temporarily restrict Freecam's features while connected to that server.

Users can configure these policies for open-to-LAN worlds in Freecam's "Multiplayer Options".
Servers can install Freecam and use the same config file to enforce policies.

**Note:** Server policies are only respected by clients using Freecam 1.7+, as older versions pre-date this feature.
This feature is still in early development, and we welcome feedback on how to improve it.

See our [README](https://github.com/MinecraftFreecam/Freecam/?tab=readme-ov-file) for more detail.

# CameraManager

Client mod that lets servers and other mods shake, move and tilt your camera, with controls that keep you comfortable.

## Features
- Smooth camera shake, from a slow sway to a rapid tremble
- Camera moves in any direction and tilts, including sideways roll, that ease in and back out
- Several effects can run at once
- You stay in control: switch everything off, lower the strength, or enable a reduced-motion mode
- Works on any server; effects appear only when the server asks for them

## Requirements
- Minecraft 1.21.11, Fabric Loader, Fabric API
- A server running the `CameraManagerPlugin` plugin (version 3.0.0 or newer) to trigger effects; without it the mod does nothing on its own

## Installation
1. Install Fabric Loader for Minecraft 1.21.11.
2. Put `CameraManager-<version>.jar` and Fabric API into the `mods` folder.

## Commands
| Command | Description |
|---|---|
| `/cameraclient off` | Disable all camera effects immediately and stop the running ones |
| `/cameraclient on` | Enable camera effects again |
| `/cameraclient stop` | Stop the running effects without disabling the mod |
| `/cameraclient status` | Show whether effects are on, the intensity and reduced motion |
| `/cameraclient intensity <percent>` | Set the strength of all effects, `0` to `100` |
| `/cameraclient reduce-motion <true\|false>` | Turn reduced-motion mode on or off |

Reduced motion removes tilting and camera movement, keeps only small, slow turns of the view, and makes shakes smooth.

## Configuration
File: `config/cameramanager.json`. The commands above change it for you; edit the file only while the game is closed.

| Key | Type | Default | Range | Description |
|---|---|---|---|---|
| `enabled` | boolean | `true` | `true`, `false` | Master switch for camera effects |
| `intensity` | number | `1.0` | `0.0..1.0` | Strength multiplier for every effect |
| `reduceMotion` | boolean | `false` | `true`, `false` | Reduced-motion mode |

Example:
```json
{
  "enabled": true,
  "intensity": 0.5,
  "reduceMotion": false
}
```

## Controls
None.

## Privacy and safety
The mod receives only camera effect instructions from the server and sends nothing back. It never downloads or saves data from servers. Your settings are stored in `config/cameramanager.json` and cannot be changed by a server. If an effect makes you uncomfortable, run `/cameraclient off`. Effects stop when you leave a server. Camera movement changes only what you see, not where you aim or what you collide with, so the camera can briefly pass through blocks.

## Troubleshooting
- **Nothing happens when the server runs an effect:** check that the server has `CameraManagerPlugin` 3.0.0 or newer and that `/cameraclient status` shows effects on with an intensity above 0.
- **Effects are weaker than expected:** lower intensity or reduced motion is active; check `/cameraclient status`.
- **The game crashes on start after a Minecraft update:** this version supports Minecraft 1.21.11 only; install the version of the mod made for your Minecraft version.
- **The tilt goes the wrong way:** report your Minecraft version so it can be fixed.

## License
All rights reserved.

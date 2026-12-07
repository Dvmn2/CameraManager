# CameraManager

Fabric client mod that plays camera effects (shake, move, tilt) sent by a server plugin or started by other mods. Companion Paper plugin: `CameraManagerPlugin`.

## Requirements
- Minecraft 1.21.11, Java 21, Fabric Loader 0.19.5 or newer, Fabric API
- Companion plugin `CameraManagerPlugin` >= 3.0.0 to receive effects from a server (optional: other mods can use the client API)

## Build and run
```bash
./gradlew build      # build/libs/CameraManager-3.0.0.jar
./gradlew runClient  # Minecraft 1.21.11 test client
```

## Architecture
```text
net.dvmn2.cameramanager.client
├── CameraManagerClient        client entrypoint: payloads, receivers, events, commands
├── CameraManagerClientApi     entry point for other mods
├── CameraManagerConfig        player settings (config/cameramanager.json)
├── CameraManagerCommand       /cameraclient commands
├── api
│   ├── CameraEffect           immutable, clamped effect description
│   ├── EffectType             SHAKE / OFFSET
│   ├── Curve                  LINEAR / SINE / QUAD / CUBIC, with the easing function
│   ├── Space                  CAMERA / WORLD
│   ├── NoiseMode              SMOOTH / RANDOM
│   └── PlayResult             STARTED / DISABLED / IGNORED
├── effect
│   ├── EffectController       owns the running effects: play, stop, tick, per-frame sampling
│   ├── EffectInstance         one running effect: player settings applied, envelope, waveform
│   └── Noise                  smooth one-dimensional gradient noise
├── state
│   ├── CameraState            per-frame offsets and the hook failure flag
│   └── CameraOffsets          sum of all effects for one frame, reused every frame
├── network
│   ├── Protocol               PROTOCOL version
│   ├── EffectPayload          S2C start packet and its codec
│   └── StopPayload            S2C stop packet and its codec
└── mixin
    └── CameraMixin            applies the offsets after Camera#update
```

| Class | Responsibility |
|---|---|
| `CameraManagerClient` | registers payload types, receivers, the tick and disconnect events and the commands |
| `EffectController` | validates the protocol, applies player settings through `EffectInstance.create`, keeps at most 16 effects (the oldest is dropped), replaces effects with the same id |
| `EffectInstance` | envelope (attack, hold, release with the easing curve) and waveform; shake axes use independent noise lines |
| `CameraOffsets` | accumulates rotation, camera-space and world-space position; `resolve` turns them into one world shift |
| `CameraMixin` | the only place that touches `Camera`; any failure disables effects until restart |

Threading: everything runs on the client main thread. Network receivers hand over with `client.execute`. The render path samples the effects without allocating.

Lifecycle:
1. `onInitializeClient`: register payload types, receivers, `END_CLIENT_TICK` (advance effects), `DISCONNECT` (stop all effects) and the client commands.
2. Every frame `CameraMixin` calls `EffectController.sample`; if effects are running it applies the sum after the vanilla camera update.

## Public API
`CameraManagerClientApi` is the entry point for other mods. Add the `cameramanager` mod id to `depends` in your `fabric.mod.json` and call it on the client main thread:
```java
CameraEffect effect = CameraEffect.shake(12f, 0.05f, 1200)
        .withId("my-mod.hit")
        .withFrequencyHz(10f);
PlayResult result = CameraManagerClientApi.play(effect);

CameraManagerClientApi.stop("my-mod.hit");
CameraManagerClientApi.stopAll();
```

| Method | Description |
|---|---|
| `boolean isEnabled()` | false if the player ran `/cameraclient off` |
| `PlayResult play(CameraEffect)` | starts the effect with the player's settings applied; replaces a running effect with the same id |
| `boolean stop(String id)` | stops running effects with the id; true if any was stopped |
| `void stopAll()` | stops every running effect, including those from servers |

`CameraEffect` has the same model and limits as in the plugin; see the Javadoc of the record. Differences: NaN axis values become 0 and a NaN frequency becomes the default instead of throwing. An id that is not `[a-z0-9_.-]{0,64}` throws `IllegalArgumentException`.

`PlayResult`: `STARTED`, `DISABLED` (the player switched effects off), `IGNORED` (the player's settings leave nothing to move, for example intensity 0 or reduce motion with a position-only effect).

The player's settings always apply to effects from the API: a mod cannot override intensity, reduce motion or the off switch.

## Protocol
| Channel | Direction | Protocol | Format |
|---|---|---|---|
| `dvmn2:cm_effect` | S2C | 2 | `EffectPayload` Javadoc |
| `dvmn2:cm_stop` | S2C | 2 | `StopPayload` Javadoc |

Compatibility: the first field of every packet is the protocol `VarInt`. A packet with another version, or one that cannot be parsed, is drained and delivered with `protocol == 0` and ignored. Unknown enum ordinals and invalid ids are dropped in `EffectPayload.toEffect`. Any format change increases `Protocol.PROTOCOL` and the MAJOR version of both projects. The mod never sends data to the server. Protocol 2 replaced `dvmn2:cm_shake` and `dvmn2:cm_shake_stop`.

## Data and files
`config/cameramanager.json` (player settings: `enabled`, `intensity`, `reduceMotion`). Written atomically; a damaged file means defaults. No cache and no migration.

## Conventions and constraints
- Time is measured in game ticks plus the frame's partial tick, so effects pause with the game and do not depend on the frame rate. An effect starts up to one tick early relative to its arrival.
- Shake uses coherent noise sampled at `time * frequency`, one independent noise line per axis; `RANDOM` noise draws a new value every frame. A shake axis value is a peak-to-peak swing: the camera moves within `±value/2`, and smooth noise rarely reaches the full range.
- Camera-space position offsets are computed from the camera's own yaw and pitch (`CameraOffsets.resolve`) instead of the camera's internal plane vectors, so the hook shadows fewer members of `Camera`.
- Roll rotates the camera quaternion read through `Camera.getRotation()`. The sign is the `ROLL_SIGN` constant in `CameraMixin`; if roll tilts the wrong way in game on a new Minecraft version, flip it. Camera plane vectors are not rotated by roll.
- Position offsets move the rendered camera only: the player's aim and collisions are unchanged, and the camera can pass through blocks.
- Reduce motion removes roll and position, limits yaw and pitch to 3 degrees, limits the frequency to 2 Hz and forces smooth noise.
- The shadowed members of `Camera` depend on the Yarn names of Minecraft 1.21.11; a mismatch fails the injection at launch (`defaultRequire = 1`). The client command root is `/cameraclient`, not `/cameramanager`, so Fabric does not swallow the plugin's server subcommands.

## License
All rights reserved.

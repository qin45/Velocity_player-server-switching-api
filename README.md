# ServerSwitch

[**README**](README.md) | [**中文文档**](README_zh.md)

A Velocity proxy plugin + Fabric server mod system that allows backend servers to switch players between servers through the proxy.

## Architecture

```
┌──────────────────┐     Plugin Message      ┌──────────────────┐
│   Fabric Server   │ ─── "serverswitch:main" ──→  Velocity Proxy  │
│   (backend mod)   │                            (proxy plugin)    │
│                   │                            │                 │
│  /switchplayer    │                            │ creates         │
│  or API call  ───→│                            │ connection      │
│                   │                            │ request ────→ Server B
└──────────────────┘                            └──────────────────┘
```

## Components

### 1. Velocity Plugin (`velocity-plugin/`)

Listens on the `serverswitch:main` plugin message channel. When a backend server sends a `SWITCH_PLAYER` message with a player UUID and target server name, the plugin connects that player to the target server.

**Plugin ID:** `serverswitch`

### 2. Fabric Mod (`fabric-mod/`)

Server-side Fabric mod that provides:
- **`ServerSwitchAPI`** — public API for other mods to request player switches
- **`/switchplayer <player> <server>`** — admin command (OP level 3)

## Building

### Prerequisites

- JDK 21 (set in `gradle.properties`)
- Git

### Build Commands

```bash
# Build both projects
./gradlew build

# Build only the Velocity plugin
./gradlew :velocity-plugin:build

# Build only the Fabric mod
./gradlew :fabric-mod:build
```

The built JARs will be in:
- `velocity-plugin/build/libs/`
- `fabric-mod/build/libs/`

## Installation

### Velocity Plugin
1. Place `velocity-plugin/build/libs/velocity-plugin-*.jar` into your Velocity `plugins/` directory
2. Restart or reload the proxy

### Fabric Mod
1. Place `fabric-mod/build/libs/fabric-mod-*.jar` into your Minecraft server's `mods/` directory
2. Ensure the server is running Fabric Loader 0.15+ and Fabric API
3. Restart the server

## Usage

### Admin Command (in-game on Fabric server)

```
/switchplayer <player> <server>
```

Example:
```
/switchplayer Notch survival
```

### API for Developers

Add the mod as a dependency in your Fabric mod, then:

```java
// Switch by player entity
ServerSwitchAPI.switchPlayer(player, "lobby");

// Switch by UUID (if you don't have the entity reference)
ServerSwitchAPI.switchPlayer(playerUuid, "survival", server);
```

## Message Protocol

| Field | Type | Description |
|-------|------|-------------|
| Action | UTF String | `SWITCH_PLAYER` |
| Player UUID | UTF String | UUID of the player to switch |
| Target Server | UTF String | Name of the target Velocity server |

Channel: `serverswitch:main`

## Version Compatibility

| Component | Version |
|-----------|---------|
| Velocity API | 3.5.0+ |
| Minecraft | 1.21+ |
| Fabric Loader | 0.15+ |
| Fabric API | 0.115.0+ |
| Java | 21 |

To target a different Minecraft version, update these properties in `gradle.properties`:
- `minecraft_version`
- `yarn_mappings`
- `fabric_version`

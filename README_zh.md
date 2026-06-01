# ServerSwitch

[**English**](README.md) | [**中文文档**](README_zh.md)

一个 Velocity 代理插件 + Fabric 服务端模组系统，允许后端服务器通过代理将玩家跨服切换到其他服务器。

## 架构

```
┌──────────────────┐     插件消息          ┌──────────────────┐
│   Fabric 服务器   │ ─── "serverswitch:main" ──→  Velocity 代理  │
│   (后端模组)      │                           (代理插件)       │
│                  │                           │                │
│  /switchplayer   │                           │ 创建连接请求    │
│  或 API 调用 ───→│                           │ ─────→ 服务器 B │
└──────────────────┘                           └──────────────────┘
```

## 组件

### 1. Velocity 插件 (`velocity-plugin/`)

监听 `serverswitch:main` 频道上的插件消息。当后端服务器发送带有玩家 UUID 和目标服务器名称的 `SWITCH_PLAYER` 消息时，插件将该玩家连接到目标服务器。

**插件 ID：** `serverswitch`

### 2. Fabric 模组 (`fabric-mod/`)

服务端 Fabric 模组，提供：
- **`ServerSwitchAPI`** — 供其他模组调用的公开 API，用于请求玩家切换服务器
- **`/switchplayer <玩家> <服务器>`** — 管理员指令（OP 等级 3）

## 构建

### 前置要求

- JDK 21（在 `gradle.properties` 中配置）
- Git

### 构建命令

```bash
# 构建全部
./gradlew build

# 仅构建 Velocity 插件
./gradlew :velocity-plugin:build

# 仅构建 Fabric 模组
./gradlew :fabric-mod:build
```

构建产物位于：
- `velocity-plugin/build/libs/`
- `fabric-mod/build/libs/`

## 安装

### Velocity 插件
1. 将 `velocity-plugin/build/libs/velocity-plugin-*.jar` 放入 Velocity 的 `plugins/` 目录
2. 重启或重载代理

### Fabric 模组
1. 将 `fabric-mod/build/libs/fabric-mod-*.jar` 放入 Minecraft 服务器的 `mods/` 目录
2. 确保服务器运行 Fabric Loader 0.15+ 和 Fabric API
3. 重启服务器

## 使用方法

### 管理员指令（在 Fabric 服务器游戏中）

```
/switchplayer <玩家> <服务器>
```

示例：
```
/switchplayer mc_cjg survival
```

### 开发者 API

在你的 Fabric 模组中添加依赖，然后：

```java
// 通过玩家对象切换
ServerSwitchAPI.switchPlayer(player, "lobby");

// 通过 UUID 切换（如果没有实体引用）
ServerSwitchAPI.switchPlayer(playerUuid, "survival", server);
```

## 消息协议

| 字段 | 类型 | 描述 |
|------|------|------|
| 动作 | UTF 字符串 | `SWITCH_PLAYER` |
| 玩家 UUID | UTF 字符串 | 要切换的玩家 UUID |
| 目标服务器 | UTF 字符串 | Velocity 中配置的目标服务器名称 |

频道：`serverswitch:main`

## 版本兼容性

| 组件 | 版本 |
|------|------|
| Velocity API | 3.5.0+ |
| Minecraft | 1.21+ |
| Fabric Loader | 0.15+ |
| Fabric API | 0.115.0+ |
| Java | 21 |

要切换到不同的 Minecraft 版本，更新 `gradle.properties` 中的以下属性：
- `minecraft_version`
- `yarn_mappings`
- `fabric_version`

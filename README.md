# 归途罗盘（Return Compass）

一个适用于 **Minecraft 1.20.1 + Forge 47.2.0+** 的小型模组：添加物品「归途罗盘」，在任意其他维度右键即可返回主世界。

## 功能

- **右键返回主世界**：在下界、末地或其他模组维度右键使用归途罗盘。
- **归途锚点**：在主世界潜行（Shift）+ 右键，把当前罗盘绑定到当前位置；之后从其他维度右键会优先返回该锚点。绑定后的罗盘带有附魔光效，并在提示中显示锚点坐标。
- **优先顺序**：归途锚点 → 主世界床重生点 → 主世界出生点。
- **床重生点回退**：如果玩家在主世界设置了有效重生点（床），会传送到床边最近的安全站立位置，并朝向重生点方向。
- **出生点回退**：没有有效主世界重生点（未设置、床被破坏且未强制、重生点在其他维度）时，传送到主世界出生点附近。
- **安全落地**：自动搜索安全站立位置，避开岩浆、火、仙人掌、甜浆果丛、营火、下界传送门与流体。
- **可重复使用**：默认不消耗，堆叠上限为 1，传送成功后 3 秒冷却（均可通过配置调整）。
- **反馈**：传送时播放末影人音效与传送门粒子，并重置摔落伤害；已在主世界右键时会在动作栏提示，不会传送。

## 合成配方

工作台中间放 **指南针**，上下左右各放 1 个 **末影珍珠**：

```text
 .  E  .
 E  B  E
 .  E  .
```

`E` = 末影珍珠，`B` = 指南针。

## 配置

首次启动后会在 `config/returncompass-common.toml` 生成配置文件：

| 配置项 | 默认值 | 说明 |
|---|---|---|
| `cooldownTicks` | `60` | 传送成功后的冷却时间（tick，20 tick = 1 秒），`0` 为无冷却 |
| `consumeOnUse` | `false` | 传送成功后是否消耗一个罗盘（创造模式不消耗） |
| `enableAnchor` | `true` | 是否启用归途锚点功能 |
| `disabledDimensions` | `[]` | 禁止使用罗盘的维度 ID 列表，如 `"minecraft:the_end"` |

## 命令

- `/returncompass clear`：清除背包中所有归途罗盘的归途锚点。

## 安装

1. 为 Minecraft 1.20.1 安装 Forge 47.2.0 或更高版本。
2. 将构建好的 `returncompass-1.0.1.jar` 放入游戏目录的 `mods/` 文件夹。
3. 单人游戏直接启动；多人服务器需要服务端与客户端同时安装本模组。

## 从源码构建

需要 JDK 17：

```bash
./gradlew build
```

构建产物位于 `build/libs/returncompass-1.0.1.jar`。

## 项目结构

```text
src/main/java/com/returncompass/
├── ReturnCompassMod.java                  # 模组入口、物品注册、配置注册、创造模式标签页
├── config/ReturnCompassConfig.java        # Forge 配置项定义
├── command/ReturnCompassCommands.java     # /returncompass clear 命令
├── item/ReturnCompassItem.java            # 物品使用逻辑、归途锚点 NBT、冷却、提示文本
└── teleport/OverworldTeleporter.java      # 跨维度传送与安全落点搜索
src/main/resources/
├── META-INF/mods.toml                     # 模组元数据
├── assets/returncompass/                  # 模型、贴图、中英文语言文件
└── data/returncompass/                    # 合成配方与配方解锁进度
```

## 已验证内容

在官方 Forge 1.20.1-47.2.0 独立服务端上使用打包后的 JAR 实测：

- 模组、配置与数据包正常加载，配方 `returncompass:return_compass` 可用；
- 主世界潜行 + 右键可记录归途锚点，锚点可随物品 NBT 保存与序列化；
- 下界右键优先返回归途锚点，并应用记录时的朝向，锚点优先于床重生点；
- 下界右键无锚点时回到主世界床重生点附近，并进入冷却；
- 末地右键且重生点位于下界时，回到主世界出生点附近；
- `cooldownTicks=0`、`consumeOnUse=true`、`disabledDimensions`、`enableAnchor=false` 均按配置生效；
- `/returncompass clear` 可清除锚点，重复执行返回 0；
- 主世界普通右键不会触发传送。

图形客户端内的贴图与界面渲染未在本环境实机检查。

## 更新日志

见 [CHANGELOG.md](CHANGELOG.md)。

## 许可证

[MIT](LICENSE)

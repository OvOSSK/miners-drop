# Miner's Drop

为 Minecraft Java 版 **26.3** 制作的 Fabric 双端模组。玩家挖掘方块时，该次破坏生成在方块附近的掉落物会直接出现在挖掘者脚下，玩家可按原版方式拾取。箱子等容器因破坏而散落的内容物也可移动。

掉落种类、数量、附魔效果和拾取延迟沿用原版规则。经验球、玩家主动丢出的物品、爆炸及命令产生的掉落仍按原版方式生成。

## 安装

使用运行在 **Java 25 或更高版本**上的 Minecraft **26.3**，以及 **Fabric Loader 0.19.5 或更高版本**。从 [GitHub Releases](https://github.com/OvOSSK/miners-drop/releases) 下载模组 JAR，替换 `mods` 目录中的旧版并重启。

- **单人游戏**：安装到客户端。有 Mod Menu 时，从模组列表选择 Miner’s Drop，再打开配置。
- **专用服务端**：安装到服务端。管理员（OP 等级 3 或更高）用 `/minersdrop` 打开原版配置菜单。两端都安装时，管理员也可以从客户端的 Mod Menu 打开服务端菜单。玩家可用原版 26.3 客户端连接。

## 设置

设置会立即保存到当前游戏实例或服务端的 `config/miners-drop.json`。三个选项默认开启。

- **总开关**控制所有挖掘掉落传送。
- **普通方块掉落**控制石头、矿石等非容器方块的掉落。
- **容器掉落与内容物**同时控制箱子、木桶等容器本体和散落的内容物。

## 构建

使用 JDK 25。Windows 运行 `./gradlew.bat build`，Linux 或 macOS 运行 `./gradlew build`。构建产物位于 `build/libs/`，其中 `-sources.jar` 为源码包。

## 许可证

本项目使用 [GNU GPL v3.0 only](LICENSE)。

# Miner's Drop

为 Minecraft Java 版 **26.3** 制作的 Fabric 专用服务器模组。玩家挖掘方块时，该次破坏生成在方块附近的掉落物会直接出现在挖掘者脚下，玩家可按原版方式拾取。箱子等容器因破坏而散落的内容物也会移动。

掉落种类、数量、附魔效果和拾取延迟沿用原版规则。经验球、玩家主动丢出的物品、爆炸及命令产生的掉落仍按原版方式生成。

## 安装

1. 准备运行 **Java 25 或更高版本**的 Minecraft **26.3** Fabric 服务端，使用 **Fabric Loader 0.19.5 或更高版本**。
2. 从 [GitHub Releases](https://github.com/OvOSSK/miners-drop/releases) 下载 `miners-drop-1.0.0.jar`，放入服务端的 `mods` 目录并重启。
3. 玩家可用原版 26.3 客户端连接。服务端只需安装 Fabric Loader 和这个模组。

## 构建

使用 JDK 25。Windows 运行 `./gradlew.bat build`，Linux 或 macOS 运行 `./gradlew build`。构建产物位于 `build/libs/`，其中 `-sources.jar` 为源码包。

## 许可证

本项目使用 [GNU GPL v3.0 only](LICENSE)。

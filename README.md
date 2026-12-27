![Aurora Combat 1.0.0](cover.png)

# Aurora Combat

适用于 **Minecraft Java 1.21.11 · Fabric** 的客户端 PvP 视觉模组。用右 Shift 打开面板，直接预览刀皮、击杀特效和拖尾。

[在 B 站观看宣传片](https://www.bilibili.com/video/BV1ujUkzGEQw/) · [下载正式版](https://github.com/chiyu521521/Aurora-Combat/releases/tag/v1.0.0) · [下载 2160p 演示视频](https://github.com/chiyu521521/Aurora-Combat/releases/download/v1.0.0/Aurora-Combat-1.0.0-2160p.mp4)

## 安装

1. 使用 Java 21，安装 Minecraft 1.21.11 和 Fabric Loader 0.18.4 或更高版本。
2. 从 Release 下载不带 `-sources` 的模组 JAR，放入当前实例的 `mods` 文件夹。已内置所需的 Fabric 资源加载模块和刀皮资源。
3. 移除同一实例中的旧版 Aurora Combat，启动游戏后按 **右 Shift**。正式版配置保存在 `config/aurora-combat-release.json`。

## 功能

| 模块 | 用法 |
| --- | --- |
| 刀皮 | 瓦、Apex、三角洲共 22 款。开启刀皮并手持剑，按 H 检视，按 K 轮换多选的刀皮 |
| 击杀特效 | 预览原版与着色器特效，选中多款后随机播放 |
| 击中反馈 | 选择抓痕、星芒等样式，调节大小和持续时间 |
| 击杀播报 | 自定义名号、播报框、位置和音量，可多选音效 |
| 挖床特效 | 破床位置播放特效，可单选、随机或按顺序轮换 |
| 投掷拖尾 | 分别配置鱼竿、雪球和鸡蛋的轨迹 |
| 自由快捷栏 | 独立设置每格的按键、位置和大小，最多 27 格 |

自由快捷栏默认关闭。开启后，调用背包物品会向服务器发送物品栏交换操作，再按绑定键或切换原快捷栏可放回。多人游戏请先确认服务器规则。

## 从源码构建

使用 JDK 21，在仓库根目录运行 Windows 命令 `gradlew.bat build`，或在 Linux 和 macOS 运行 `./gradlew build`。产物位于 `build/libs/`。构建时请保留 `blade-packs/` 中的原始文件名。

## 许可与素材

项目原创代码采用 [MIT 许可](LICENSE)。第三方刀皮、移植动作、音效及其各自的授权说明见 [第三方素材说明](THIRD_PARTY_NOTICES.md)。

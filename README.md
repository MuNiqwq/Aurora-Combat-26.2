![Aurora Combat](cover.png)

# Aurora Combat

Aurora Combat 是客户端 PvP 视觉模组，包含刀皮、击杀特效、拖尾、击中反馈、击杀播报和自由快捷栏。

本分支已将源码迁移至 **Minecraft 26.2 + Fabric**，目标环境为 Java 25。

## 运行环境

- Minecraft Java 26.2
- Fabric Loader 0.19.5 或更高版本
- Fabric API 0.158.0+26.2 或更高的 26.2 兼容版本
- Java 25

## 从源码构建

确保命令行使用的是 JDK 25，然后在仓库根目录执行：

**Windows PowerShell**
```powershell
.\gradlew.bat clean build
```

**Linux / macOS**
```bash
./gradlew clean build
```

构建产物位于 `build/libs/`，文件名为 `aurora-combat-1.0.0+mc26.2.jar`。

## 功能

| 模块 | 用法 |
| --- | --- |
| 刀皮 | 瓦、Apex、三角洲等刀皮。开启刀皮并手持剑，按 H 检视，按 K 轮换多选的刀皮 |
| 击杀特效 | 预览原版与着色器特效，选中多款后随机播放 |
| 击中反馈 | 选择抓痕、星芒等样式，调节大小和持续时间 |
| 击杀播报 | 自定义名号、播报框、位置和音量，可多选音效 |
| 挖床特效 | 破床位置播放特效，可单选、随机或按顺序轮换 |
| 投掷拖尾 | 分别配置鱼竿、雪球和鸡蛋的轨迹 |
| 自由快捷栏 | 独立设置每格的按键、位置和大小，最多 27 格 |

自由快捷栏默认关闭。开启后，调用背包物品会向服务器发送物品栏交换操作，再按绑定键或切换原快捷栏可放回。多人游戏请先确认服务器规则。

## 许可与素材

项目原创代码采用 [MIT 许可](LICENSE)。第三方刀皮、移植动作、音效及其各自的授权说明见 [第三方素材说明](THIRD_PARTY_NOTICES.md)。

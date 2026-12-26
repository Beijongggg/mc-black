# 黑雾逃生

七个人驾驶同一架直升机，离开被黑雾吞没的地面，穿过两座悬空巨门，前往末地共同屠龙。

[玩法规格与验收 #7](https://github.com/Beijongggg/mc-black/issues/7) · [项目任务](https://github.com/Beijongggg/mc-black/issues) · [术语表](GLOSSARY.md)

## 安装与开局

> **请另建一个全新的超平坦世界，别用旧存档。** 模组会永久铺设停机坪、改造地形、清空航道。每局只在本次服务器运行期间有效。退出单人世界或关服前，想留下机身和库存就先落稳、全员离机、拆回方块。重新开局请再建新世界。

1. 使用 **Minecraft Java 26.4.1、JDK 25、Fabric Loader 0.20.1**。在服务端和每位玩家的客户端都把 **Fabric API 0.170.1+26.4.1** 和 `mcblack-1.0.0.jar` 放进 `mods/`。单人或局域网房主的安装同时用于内置服务器。无需另装飞行、光影等模组。
2. 从源码构建时，在仓库根目录运行 `./gradlew build`（Windows PowerShell 用 `.\gradlew.bat build`）。取 `build/libs/mcblack-1.0.0.jar`，跳过带 `-sources` 的文件。已有成品包可跳过构建。
3. 选**生存模式、普通难度**，允许命令。等队员进了主世界，房主或管理员选一种开局方式。前七名非旁观玩家会在停机坪领到工具、木板和面包。一个人也能练习装配和起降，穿门要登记的七人全员登机。

| 开局命令（每局二选一） | 停机坪上有什么 |
| --- | --- |
| `/black start empty` | 空地、西南角建材箱和东南角补给箱。在橙色标记上放磁石，[从第一格开始搭](docs/play/flight.md#从空停机坪起建)。 |
| `/black start` | 已搭好的 143 格直升机和东南角补给箱。可以直接改装或试飞。 |

## 第一次飞

用预搭机练手时，请队友让开右舱门外的搭建位置。朝机头看，从右门靠机尾的黄色地板向外接三块木板。两种开局都可以空手右键甲板磁石或在机旁用 `/black assemble`。**第一次装配才开始追雾。** 想核对改装，可照[现场装配与拆回](docs/play/flight.md)试飞后就地还原。

| 分工 | 操作 |
| --- | --- |
| [驾驶员](docs/play/flight.md) | `/black pilot`。按住空格约 3 秒离地，启动时按 Shift 中止。转头转向，WASD 平移，空格升、Shift 降，松开悬停。 |
| [副驾驶](docs/play/lamp.md) | `/black copilot`。用 `/black lamp` 开关灯，转头照人或梯脚。灯下暂停雾伤，僵尸仍能攻击，油耗增加 30%。 |
| [其余五人](docs/play/deck.md) | 各用 `/black board` 入舱，走动配平、搭台、搬货。正副驾也用这个命令退到机舱交班。 |
| [守梯与接应](docs/play/ladder.md) | `/black ladder` 放梯。右门边按 Shift + 空格下梯，贴梯按空格爬回。等最后一人回舱再 `/black haul` 收梯。 |
| [补给与加油](docs/play/refuel.md) | 货物亲手存入机上木桶。主手拿煤或木板，用 `/black fuel` 一次投一件。断油可以[拆平台救机](docs/play/revive.md)。 |

**沿 +Z 向南飞。** 用 `/black status` 查仪表。蓝色指针指向巨门，橙色补给点可以跳过。五人在机上就能先飞接人。穿门前看清 **7/7**，挂梯或站在门框上的人都不算。驾驶员对准主世界门心 `(0, 145, 700)`，按 W 飞入。到下界后[取三颗末影珍珠、逐颗放入门框，再接人去末地屠龙](docs/play/end.md)。

## 开发查阅

| 要查什么 | 入口 |
| --- | --- |
| 本机装了什么、如何复查、哪些还没跑过 | [环境交接](docs/research/environment.md) |
| 七个位置各自能做什么决定，如何从一趟录制中分辨 | [玩家视角与合作研究](docs/research/players.md) |
| 飞行、移动方块、绳梯和整机过门 | [同版模组与跨版先例](docs/research/flight.md) |
| 黑雾、灯光、尸潮、地脉异变 | [视觉效果与玩法边界](docs/research/fog.md) |
| 机体、旋翼、贴图、音效、补给点和巨门建筑 | [美术与声音](docs/research/art.md) · [场景与资料总览](docs/research/README.md) |
| 联机回放、镜头、语音、性能 | [录制工具](docs/research/filming.md) |
| 版本、许可、下载源、文件哈希 | [候选模组及前置](docs/research/mods.tsv) · [第三方素材](docs/research/assets.tsv) |

候选库按用途分组。各项的同版发行记录、许可和实测范围见对应专题。项目需求和验收以 GitHub 规格为准。

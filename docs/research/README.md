# 黑雾逃生参考资料

2026-12-26 核对，目标为 **Minecraft Java 26.4.1 · Fabric**。依照[原讨论的五项决定](https://github.com/Beijongggg/mc-black/issues/1)整理。七人共用一机，四小时指开发预算。这里记录外部先例、素材及适用边界，未改变原定玩法。

## 按原意查资料

| 原讨论中的问题 | 最接近的参考 | 核到的边界 |
| --- | --- | --- |
| 毁灭博士的黑雾、扫开后看见尸潮 | [《复仇者联盟5》首曝片段，B 站](https://www.bilibili.com/video/BV1yQk4z6Evs/) · [TGV Cinemas 同段](https://www.youtube.com/watch?v=JTCOAFGxZ-E) · [片段解析](https://www.slashfilm.com/2336693/avengers-doomsday-first-official-clip-doctor-doom-power/) | 解析明确提到黑烟内伸出人形暗影。是与原描述相符的公开片段，具体所指镜头未经本人确认 |
| 贴地翻卷和怪群密度 | [ILM 访谈的 Alioth 一节](https://www.artofvfx.com/loki-david-seager-vfx-supervisor-george-kuruvilla-cg-supervisor-dan-mayer-environment-supervisor-david-crispino-animation-supervisor-ilm/) · [MPC《僵尸世界大战》制作说明](https://www.mpcvfx.com/en/filmography/world-war-z/) · [特效拆解视频](https://www.youtube.com/watch?v=CtgKWdn6pAE) | 前者讲烟团内部形体的隐现，后者是耶路撒冷尸群、直升机与下洗尘土。影片只列观看入口 |
| 副驾转灯、回雾、雾伤与尸潮 | [Handbeam](https://modrinth.com/mod/handbeam-realistic-flashlight) · [Void Fog](https://modrinth.com/mod/void-fog) · [Undead Nights](https://modrinth.com/mod/undead-nights) | 分别提供多人可见的手电、按观察者亮度改变的雾距、指定玩家召潮。未找到在机上和梯下同时看到同一开口、照到人只暂停雾伤的成品。[光照、雾与地脉异变](fog.md) |
| 七人同机、移动方块、公共箱和起降 | [Sails and Airships](https://modrinth.com/mod/sails-and-airships) · [PeterWolf’s Planes](https://modrinth.com/mod/peterwolfs-planes) | 前者有可走动甲板、移动箱子和随船过地狱门的逻辑，后者有直升机悬停。[飞行、机体和航向资料](flight.md)含实际包内依赖、六座和七座的区别 |
| 偏载、抓住摆动中的绳梯、整机过两种门 | [Sable](https://modrinth.com/mod/sable) · [Climbable Ropes](https://modrinth.com/mod/create-aeronautics-climbable-rope) · [AeroPortals](https://www.curseforge.com/minecraft/mc-mods/create-aeroportals) | 物理结构、人在绳上的运动和站立队员跨维度都有先例。对应组合在 1.21.1，不能当作 26.4.1 Fabric 前置。[源码位置及版本](flight.md) |
| 机身、门、旋翼、探照灯、绳梯和声音 | [Red’s Vehicles 分件](https://github.com/RedstoneTesseracted/VehicleSystem/tree/9daf53d5954a90277b147c849504bc0d0b56ab45) · [tevy 重型机](https://tevy.dev/models/tandem-rotor-helicopter) · [Kenney 光锥与光斑](https://opengameart.org/content/light-masks) | 方块模型、通用 GLB 和透明 PNG 分开列。[美术与声音原件](art.md)含源码、贴图、音效试听和许可，[文件索引](assets.tsv)只列第三方资料 |
| 七人录制与联测 | [ServerReplay](https://modrinth.com/mod/server-replay) · [Camera Utils](https://modrinth.com/mod/camera-utils) · [Carpet](https://modrinth.com/mod/carpet) | 服内回看有同版发布文件。自定义雾、光束、载具以及语音能否在回放重现待验。[录制和性能工具](filming.md) |

## 落地搜集、悬停取物和燃料

以下对应[起降、物资与补给](https://github.com/Beijongggg/mc-black/issues/6#issuecomment-8093980284)。建筑页面用作外观与尺度参考，未确认原作者许可的作品不列入可随包分发的素材。旧版投影、地图和同版世界生成包分别标记。

| 场所 | 参考资料 | 版本和用途 |
| --- | --- | --- |
| 货场、仓库 | [The Depot](https://www.planetminecraft.com/project/the-depot-minecraft-dock/) · [Container Port 仓库](https://www.planetminecraft.com/project/warehouse-01-container-port/) · [DreamWanderer 集装箱组](https://www.planetminecraft.com/project/dreamwanderer-s-bundle-of-shipping-containers/) | 码头堆场、吊车叉车、仓库入口和拖车的比例。后两页提供 schematic，集装箱作者注明 1.20 的旗帜等方块跨版可能丢失 |
| 残楼、高处接应 | [Abandoned SkyScraper](https://www.planetminecraft.com/project/abandoned-skyscraper-1-17/) · [Ruined Skyscraper](https://www.planetminecraft.com/project/ruined-skyscraper/) · [The Lost Cities](https://modrinth.com/mod/8VDCUS3b) | 前者提供 1.17+ 建筑文件，第二处有互相倾靠的两栋废楼。城市模组能生成公寓、道路和工厂，核到的发布标签截至 26.4，未见 26.4.1 |
| 分散的房屋、塔和聚落 | [Structory](https://modrinth.com/mod/structory) [Fabric 文件](https://api.modrinth.com/v2/version/K8fQA6YD) · [Grand Capitals](https://modrinth.com/project/grand-capitals) [Fabric 文件](https://api.modrinth.com/v2/version/AHKUhtTv) | 均列 26.4.1。前者提供遗迹、塔楼、小屋，后者重建村镇和前哨站，有原版战利品。世界生成位置、降落净空、补给数量均无保证 |
| 下界黑石高台与熔岩海 | [Blackstone Tower](https://www.planetminecraft.com/project/blackstone-tower/) · [Blackstone Vault](https://www.planetminecraft.com/project/blackstone-vault-the-molten-core/) · [Incendium: Reignited](https://modrinth.com/datapack/incendium) [Fabric 文件](https://api.modrinth.com/v2/version/MvrD9Pob) | 两份建筑看熔岩窗、悬浮核心和多层塔身。Incendium 有 26.4.1 文件，会改变下界地形、高度和玩法，不能据此认定已有固定航线和珍珠补给 |

**所有可燃物供油。** [Mojang 的燃料说明](https://feedback.minecraft.net/hc/en-us/articles/48913133328013-Minecraft-Java-Edition-26-3)记录了熔炉燃料的燃烧时长和容器返还。[Fabric 版本说明](https://fabricmc.net/2026/09/15/263.html)明确 26.3 起使用物品组件 `minecraft:cooking_fuel`，旧教程中的 `FuelRegistry` 已移除。可以据此区分熔炉接受的燃料与能被火烧掉的方块。开灯多耗 30% 来自原讨论，候选飞行模组里的糖、专用燃料与这条规则不同。

## 两座巨门的建筑和异象

对应[两次整机穿越](https://github.com/Beijongggg/mc-black/issues/4#issuecomment-8093983794)。下列建筑只提供外形参考，未验证动态效果和穿越功能。

- **裂谷上空的地狱门**可对照 [Grand Nether Portal 建造延时](https://www.planetminecraft.com/project/grand-nether-portal-timelapse/)中的 180 格以上崖壁巨门与村落、[Hanging Nether Portal](https://www.planetminecraft.com/project/floating-nether-portal/) 的悬空拱体。[The Gates of Hell](https://www.planetminecraft.com/project/massive-nether-portal-the-gates-of-hell-1-16-4/) 作者注明使用时须署名并保留原作链接。
- **放珠后碎岩升空的竖环**可对照 [Space / Portal](https://www.planetminecraft.com/project/space-portal-6917611/) 的圆环、紫色门心、浮岩和周边地形。[Stargate – vertical](https://www.planetminecraft.com/project/stargate---vertical/) 可看直立内圈分段。[250×250 末地门](https://www.planetminecraft.com/project/250x250-massive-end-portal-floating-end-island-amp-ender-dragon/) 可比对岛、龙与门框的相对大小。
- [ParticleGenerator](https://modrinth.com/mod/particlegenerator) 侧重固定地点粒子，[Cascade](https://modrinth.com/mod/cascademc) 是需要开发接入的效果库。[Immersive Portals Continued](https://modrinth.com/mod/ipc) 的透视效果不能证明七人和机载方块可整体通过。对应版本与 Better Clouds 的声明冲突见[黑雾资料](fog.md)。

## 本机环境与核对范围

- 本机 WSL 已装 Temurin 25.0.5.1+2，系统默认 Java 未改。[Fabric 官方示例](https://github.com/FabricMC/fabric-example-mod/tree/3801e90f105ab4b2edecf432240e5fc2c2d5a5fd) 独立放在 `~/.local/share/mc-black/fabric-26.4.1/`。Minecraft 26.4.1、Loader 0.20.1、[Fabric API 0.170.1+26.4.1](https://api.modrinth.com/v2/version/PBs6hru1)、Loom 1.20.2、Gradle 9.9.4。复查构建可用 `~/.local/share/mc-black/check --offline clean build`。
- 示例离线重编通过，软件渲染客户端到过主菜单。使用已有的 Loom 共享资源缓存，补齐了本次核对的语言、画面和普通音效文件，跳过完整资源下载。没有验证账号服务、完整音频、实机帧率或游戏内玩法。独立服务端停在 EULA 提示，未代为同意。记录在 `~/.local/share/mc-black/evidence/`。
- 原有 Windows Blockbench、WSL Blender 和 FFmpeg 可供使用。第三方素材在 `~/.local/share/mc-black/kit/`，原始压缩模型与已转换的 GLB 分目录保留。Freesound 的本地 MP3 为试听件。
- 仅 Modrinth 一轮就以目标版本和 Fabric 过滤了 37 个关键词，每词最多取前 25 项，共返回 350 个不同项目。该数字是检索范围。专题另查 CurseForge、源码、作者站和建筑库。按主题筛出的 [26 个本地 JAR](mods.tsv) 含前置，位于 `~/.local/share/mc-black/candidates-26.4.1/`。19 个对照 Modrinth SHA-512，另 7 个来自 CurseForge，统一记录本地 SHA-256。核对了压缩包、清单及内嵌依赖，各组加上 00 基础组后没有缺失的必需模组 ID。未将候选装进游戏，未验证版本组合或七人联机。

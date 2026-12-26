# 七人同机、悬停接应和整机穿越

按 [七人一机](https://github.com/Beijongggg/mc-black/issues/1) 和[术语表](../../GLOSSARY.md)，查到 2026-12-26。目标是 Minecraft Java 26.4.1 + Fabric。重点追了[五个人挤到同一侧救人](https://github.com/Beijongggg/mc-black/issues/3)和[两座悬空巨门](https://github.com/Beijongggg/mc-black/issues/4)这两个场面。

**最值得先看的是 [Sails and Airships](https://modrinth.com/mod/sails-and-airships)。** 它把行驶中开箱、移动重生点、甲板上走动和带船穿地狱门放在了同一款目标版模组里。想看直升机怎样稳稳停在梯下队员头顶，另看 [PeterWolf’s Planes](https://modrinth.com/mod/peterwolfs-planes)。想找可编辑的直升机模型，先看 [Red’s Vehicles](https://github.com/RedstoneTesseracted/VehicleSystem) 的分件文件。真正把站立队员和活动结构一起送过两类门的现成先例是 [AeroPortals](https://www.curseforge.com/minecraft/mc-mods/create-aeroportals)，但在 1.21.1 NeoForge。

**本轮未找到能直接满足全部条件的 26.4.1 成品。** 最大的缺口出现在动作接起来的时候。人在刚搭出的平台上换边，重心和梯脚随之改变。过门时，站在平台上的人也得和驾驶座上的人一起走。单独标有多座、物理、绳索或跨维度的模组都不足以证明这些效果。

## 核对范围

- 项目名链接到作者说明，版本链接到 Modrinth 原始记录或 CurseForge 对应文件。下列同版主模组核对了同一文件的游戏版本、加载器和包内 `fabric.mod.json`，Modrinth 文件另比对 SHA-512。纯资源包和数据包另注明类型。源码链接用于查具体机制，未断言每个仓库的当前代码都等于发布包。
- 同版 Fabric 模组除特别注明外按双端和 [Fabric API 0.170.1+26.4.1](https://api.modrinth.com/v2/version/PBs6hru1) 看，Java 25 和 [Loader 0.20.1](https://meta.fabricmc.net/v2/versions/loader/26.4.1) 覆盖这些文件声明的最低要求。下文 YACL 指 [3.9.12+26.4-fabric](https://api.modrinth.com/v2/version/f3Fh91cl)。ARR 表示保留所有权利。原包使用、改模与分发是不同的许可问题。
- **只做静态核对，未安装或运行，未做七人联测。** 各行是独立候选。不能据此推断可以同装。下文的观察建议不改变原议题中的玩法取舍。

## 1　目标版能飞什么

| 候选 | 对应的动作 | 边界与依赖 |
| --- | --- | --- |
| [Sails and Airships](https://modrinth.com/mod/sails-and-airships) [1.0.7+26.4](https://api.modrinth.com/v2/version/j9mu4Pnq)，记录含 26.4.1 | 从舵搜集相连方块，羊毛气囊和营火提供升力。甲板上的人可开箱、用桶、保留会跟船迁移的床重生点。有人留在飞艇上、无人掌舵时保持高度，甲板有人离座时下降限速 1.5 格/秒。作者提醒行驶中在甲板上走有风险 | 只需 Fabric API。推进器烧糖。作者明确写明飞艇能穿地狱门，要求两端都容得下，所述门内尺寸上限 21×21。末地能飞，但该版本的整船传送逻辑只连接主世界与下界。项目页 ARR，包内清单和 `LICENSE_sailsandairships` 为 MIT，复制前需澄清 |
| [PeterWolf’s Planes](https://modrinth.com/mod/peterwolfs-planes) [1.7.3+26.4.1](https://api.modrinth.com/v2/version/IjvfHHlc) | 直升机 W/S 升降，松开维持高度，视线回到地平线附近悬停，A/D 原地转向。适合观察驾驶员回摆接人和落地后操纵锁定 | 版本记录未列依赖，实包硬性要求 Fabric API 和 [Wind & Sails 1.0.8](https://www.curseforge.com/minecraft/mc-mods/peterwolfs-wind-sails/files/10427870)。前者项目页 MPL-2.0，后者 ARR，两个包内清单都写 CC0-1.0。未确认七人容量或可站立机舱，暂只列原包体验 |
| [Aviation OG](https://www.curseforge.com/minecraft/mc-mods/aviation-og-planes-jets-helicopters-airliner) [1.1.1](https://www.curseforge.com/minecraft/mc-mods/aviation-og-planes-jets-helicopters-airliner/files/10468638)，MIT | Huey 用 JP-5，有悬停和断油后自转下降。可参考低空救援时失去动力的反应 | **Huey 只有六个座位**。此包 `com.aviationog.AircraftType` 中 HUEY 初始化六组座位偏移，`walkIn()` 只对 JUMBO 成立。宣传里的可步行大客舱属于客机。另有五个前置，见下 |
| [Red’s Vehicles](https://modrinth.com/datapack/reds-vehicles) [1.1.0-alpha](https://api.modrinth.com/v2/version/tZQfMPD2)，MIT | 目标版数据包。启动引擎、鼠标配合 WASD 驾驶直升机，能看机身与旋翼的分离表现 | 世界装数据包，客户端还要配同一记录第二个文件 `RedsVehicles-1.1.0-alpha-Resource-Pack.zip`。专用 Blazing Fuel。[直升机定义](https://github.com/RedstoneTesseracted/VehicleSystem/blob/9daf53d5954a90277b147c849504bc0d0b56ab45/src/Data-Pack/RedsVehicles/data/reds_vehicles/function/vehicles/helicopter.mcfunction)未展示七人舱或机载方块 |

**Aviation OG 前置已经逐包核对。** [OG Core 1.5.0](https://www.curseforge.com/minecraft/mc-mods/og-core/files/10468019)、[OG Screens 1.1.0](https://www.curseforge.com/minecraft/mc-mods/og-screens-rustic-machine-guis-library/files/10468025)、[Metals OG 1.1.1](https://www.curseforge.com/minecraft/mc-mods/metals-og-tin-silver-lead-ores-bronze-steel/files/10468080)、[OG Vehicles 1.0.2](https://www.curseforge.com/minecraft/mc-mods/og-vehicles-library-power-aluminium/files/10468176)、[OG Fuels 1.0.2](https://www.curseforge.com/minecraft/mc-mods/og-fuels-oil-drilling-pumpjacks-refinery/files/10468179) 均有 Fabric 26.4.1 文件，包内标 MIT。只看主包会漏掉 OG Vehicles 要求的 Screens 和 Metals。加上主包和 Fabric API 共七个文件。

**同一艘船怎样把人带过门。** [Sails 1.0.7 原包](https://api.modrinth.com/v2/version/j9mu4Pnq)里，`ShipEntity.executePortalTransit` 分别记录甲板步行者、自由走动者和乘坐者的相对位置，抵达后再把自由走动者放回新船。虽然 `isInPortalBlock` 能识别末地门和折跃门，`PortalTransitGateway.destinationFor` 只在主世界和下界间选取目的地。这条路径无法把整机送到末地。

**甲板上建造和偏载仍有区别。** Sails 的组装检查要求重心在体积中心之下，它的 `ship_heeling` 配置指风吹倾侧。[1.0.6 更新说明](https://api.modrinth.com/v2/version/AreTHMPH)写的抓梯是从水里抓船壳梯。上述记录没有说明飞行中加搭、删块、五人换边能改变机身倾斜，也没有说明在摆荡中抓住悬空梯。床能跟船迁移，仍需另看全队默认回原机、失去随身物资与公共箱保留能否兼顾。

**排除两个搜索误报。** [Skyborne Gunship V5](https://www.curseforge.com/minecraft/mc-mods/skyborne-gunship/files/10593705) 页面列有 26.4.1，但文件 `Skyborne-Gunship-V5.jar` 的清单要求 `minecraft ~1.21.5`，ARR。文件 SHA-256 前缀为 `20f97187c028e02a`。[FVTM](https://modrinth.com/mod/fvtm) [4.26.4.2](https://api.modrinth.com/v2/version/2sZRCcxX) 确有同版文件，另需 [FCL 26.4.4](https://api.modrinth.com/v2/version/3xvmqrM2)，但作者列出的可驾驶类型是陆路、铁路，其余仍在做。许可为 Fexcraft Common License。

## 2　机身、旋翼和七人座位的素材

| 资源 | 实际可查看的内容 | 取用条件 |
| --- | --- | --- |
| [Red’s Vehicles](https://github.com/RedstoneTesseracted/VehicleSystem/tree/9daf53d5954a90277b147c849504bc0d0b56ab45) | [机身](https://github.com/RedstoneTesseracted/VehicleSystem/blob/9daf53d5954a90277b147c849504bc0d0b56ab45/src/Resource-Pack/RedsVehicles/assets/reds_vehicles/models/vehicle/helicopter.json) 52 个元素，[旋翼](https://github.com/RedstoneTesseracted/VehicleSystem/blob/9daf53d5954a90277b147c849504bc0d0b56ab45/src/Resource-Pack/RedsVehicles/assets/reds_vehicles/models/vehicle/helicopter_blade.json) 6 个元素，另有[机身和螺旋桨贴图及动画描述](https://github.com/RedstoneTesseracted/VehicleSystem/tree/9daf53d5954a90277b147c849504bc0d0b56ab45/src/Resource-Pack/RedsVehicles/assets/reds_vehicles/textures/vehicle/helicopter)。Blockbench 导出的 JSON，适合先看方块风格比例 | [MIT 原文](https://github.com/RedstoneTesseracted/VehicleSystem/blob/9daf53d5954a90277b147c849504bc0d0b56ab45/LICENSE.txt)要求保留版权和许可声明。[音效另有来源](https://github.com/RedstoneTesseracted/VehicleSystem/blob/9daf53d5954a90277b147c849504bc0d0b56ab45/README.md) |
| [Aviation OG 同版 JAR](https://www.curseforge.com/minecraft/mc-mods/aviation-og-planes-jets-helicopters-airliner/files/10468638) | `assets/aviationog/meshes/` 下有 `huey.mesh`、`huey_rotor.mesh`、`huey_tail_rotor.mesh`，机身、主旋翼、尾桨分件，机身文件头为 `OGM4` | 项目和 JAR 的 LICENSE 均写 MIT。包内为二进制网格，缺直接编辑的 Blockbench 工程 |
| [AshVehicle UH-60](https://github.com/AshViper/AshVehicle/blob/c2ddc86f143be5e4655b5f5ffbe3e4270914f456/src/main/resources/data/ashvehicle/sbw/vehicles/uh-60.json#L104-L196) | 这一提交的 `Seats` 数组**恰好七项，2 + 2 + 3**。可对照出舱点、摄像机和碰撞盒，再看[机门与旋翼骨骼](https://github.com/AshViper/AshVehicle/blob/c2ddc86f143be5e4655b5f5ffbe3e4270914f456/src/main/resources/assets/ashvehicle/geo/uh_60.geo.json)和[贴图](https://github.com/AshViper/AshVehicle/blob/c2ddc86f143be5e4655b5f5ffbe3e4270914f456/src/main/resources/assets/ashvehicle/textures/entity/uh_60.png) | [GPL-3.0](https://github.com/AshViper/AshVehicle/blob/c2ddc86f143be5e4655b5f5ffbe3e4270914f456/LICENSE)。旧版 Superb Warfare 附属，不能直接塞进 Fabric 26.4.1。七个固定座位也没有涵盖离座走动 |
| [MCM Aircraft](https://www.curseforge.com/minecraft/mc-mods/mcm-aircraft) 0.2.1 | 已有把 AshVehicle 模型改到 Immersive Aircraft 的例子。作者这版 UH-60 改成**十座**，另有实体旋翼和座舱玻璃处理，包内可查 `sources/` 与 `CREDITS.md` | 1.21.1 Fabric 路线需 Immersive Aircraft、Civilian Aviation 和 Fabric API。GPL-3.0，留意外部模型署名与许可，不要混用两套座位数据 |
| [MTVehicles Resourcepack](https://modrinth.com/resourcepack/mtvehicles_resourcepack) [0.2.3](https://api.modrinth.com/v2/version/6LKD4Abw) 与 [Helicopter Ghasts](https://modrinth.com/resourcepack/helicopter-ghasts) [v.1](https://api.modrinth.com/v2/version/DXEfm7Mf) | 前者有 `models/custom/vehicles/apache_gray.json`、`apache_black.json`，后者用 `happy_ghast_harness.jem` 改快乐恶魂鞍具，红色款偏救援造型 | 资源包所列版本到 26.3。前者站点标 MIT，单项美术来源仍待确认。后者 GPL-3.0，需 EMF + ETF 或 OptiFine。都不提供直升机飞行物理 |

**只适合看动作的成品。** [Simple Helicopter](https://www.curseforge.com/minecraft/mc-mods/simple-helicopter) 的中型机八座，大型机有货舱和吊运，能看多人上下机和悬吊载荷。1.21.1 NeoForge、26.3 Forge/NeoForge 等旧版。作者明确保留模型、声音和代码权利，允许录制游玩视频，不能据此拆取美术。

补充参照有 [Immersive Aircraft 1.7.0](https://api.modrinth.com/v2/version/DWFVycGK) 的[座位位置和姿态定义](https://github.com/Luke100000/ImmersiveAircraft/blob/7690eb782e8ca3d652a628c8ef74018722f64b0e/common/src/main/java/immersive_aircraft/entity/misc/PassengerPositionDescriptor.java)（26.2 Fabric，GPL-3.0），以及 [Civilian Aviation](https://modrinth.com/mod/civilian-aviation) [1.0.3](https://api.modrinth.com/v2/version/rPWhNCqQ) 的 Ranger 和 Dragonfly（同版，ARR，需前者及 SN Assets 粒子库）。[Simple Planes](https://modrinth.com/mod/simple-planes) [5.3.9](https://api.modrinth.com/v2/version/tGW6Zlf9) 有直升机和烧固体燃料的熔炉引擎（1.21.1 NeoForge，LGPL-3.0），适合比较投料体验。未见这些资源同时实现[副驾开灯时按当前状态消耗 130% 燃料](https://github.com/Beijongggg/mc-black/issues/2#issuecomment-8093883891)。

## 3　飞行中搭平台、站立和偏载

以下是**其他版本的机制参考**。同一个平台有 Fabric 包，不代表依赖它的所有附属都有 Fabric 包。

| 路线 | 可查到的机制 | 版本与限制 |
| --- | --- | --- |
| [Sable](https://modrinth.com/mod/sable) 2.0.7 | 成组方块、方块实体和实体保留交互并参加物理模拟。[MassTracker](https://github.com/ryanhcode/sable/blob/b3ce94b20b614822a255e13ee44aff9ff39cb699/common/src/main/java/dev/ryanhcode/sable/api/physics/mass/MassTracker.java#L197-L243) 逐次更新质量、重心和转动惯量。[绳索模拟](https://github.com/ryanhcode/sable/blob/b3ce94b20b614822a255e13ee44aff9ff39cb699/sable_rapier/src/main/rust/rapier/src/rope.rs)在物理引擎一侧 | 1.21.1 [Fabric](https://api.modrinth.com/v2/version/JcgnYljs) 和 [NeoForge](https://api.modrinth.com/v2/version/vmXpTRHT)，[PolyForm Shield](https://github.com/ryanhcode/sable/blob/b3ce94b20b614822a255e13ee44aff9ff39cb699/LICENSE.md)。方块重心变化有代码依据，站立队员是否同样计重仍待验 |
| [Create Aeronautics](https://modrinth.com/mod/create-aeronautics) [1.3.3](https://api.modrinth.com/v2/version/demX2roU) | 自建推进器、热气升力和活动结构。[Sable Mass View 1.0.0](https://api.modrinth.com/v2/version/Dc1FsCO5) 可看方块质量。[移动出生平台 0.2.1](https://api.modrinth.com/v2/version/wtoscIOG) 可设在飞艇上，[作者说明](https://modrinth.com/mod/create-plus-sable-server-spawnspawn-anchor-on-airshipsubspaces)仍让个人床优先 | 1.21.1 NeoForge，需 Create 和 Sable，[Simulated Project License](https://github.com/Creators-of-Aeronautics/Simulated-Project/blob/main/LICENSE.md) 把三个指定目录的美术资源列为 ARR，其余文件按 MIT。两个附属标 MIT。质量提示本身不控制倾斜，出生平台也不处理整队失守 |
| [Valkyrien Skies](https://modrinth.com/mod/valkyrien-skies) [2.4.11](https://api.modrinth.com/v2/version/qJr3y5vI) | [Eureka 1.7.0](https://api.modrinth.com/v2/version/bXKVOaJC) 看用舵把自建结构变成船。[Clockwork 0.5.7.2](https://api.modrinth.com/v2/version/P8iDPE61) 看 Create 推进部件。[Create: Interactive](https://modrinth.com/mod/interactive) [1.2.2](https://api.modrinth.com/v2/version/zI8CCVR3) 明示能在运转中的结构上放、拆方块 | 所列均为 1.20.1 Fabric。VS 为 LGPL-3.0，Eureka 和 Clockwork 为 Apache-2.0，Interactive 为 ARR。Clockwork 还依赖 Create、Kelvin。这里列出独立机制，未验证这些版本可以合装 |

判断偏载时，最有区分度的是**同样的重量换位置**。五个人从左侧站到右侧，再把同一组方块从舱内移到平台最外端。能否换边配平、梯脚是否随之侧移，比单看飞行速度随总重量下降更贴近[原讨论](https://github.com/Beijongggg/mc-black/issues/3)。本轮没有把阻止头重脚轻的组装检查、风吹倾侧或质量提示计入这项能力。

## 4　梯脚在摆时，地面的人能不能抓住

| 26.4.1 Fabric 候选 | 适合观察 | 仍缺的环节 |
| --- | --- | --- |
| [Rope](https://modrinth.com/mod/rope) [1.1.1](https://api.modrinth.com/v2/version/Roby4iqo)，ARR，另需 [Architectury API 23.3.6](https://api.modrinth.com/v2/version/QlKFQWl8) | 从上方实体方块放下整列绳索，空手收取，上下攀爬。作者允许收录进整合包 | 竖直排列的方块。不能据此推断横移时梯尾滞后、刹停后荡过头 |
| [Yori3o’s Grappling Hooks](https://modrinth.com/mod/yori3os-grappling-hooks) [5.5.0](https://api.modrinth.com/v2/version/PHoYbony)，MIT，另需 YACL | 沿绳上下、起跳、摆荡。[玩家运动代码](https://github.com/yori3o/Yori3osGrapplingHooks/blob/4794df07f2d5a9f2a389999300051fb2c5c33683/src/main/java/com/yori3o/yo_hooks/common/mixin/PlayerMixin.java#L95-L151)把速度拆成沿绳和绕绳两个方向，能看到绳子绷紧后如何改变运动 | 是个人钩索。源码把 Sable 动锚点处理包在 `<26.1` 条件里，当前版不能据此认定可挂在移动机身上 |
| [Advanced Hook Launchers](https://modrinth.com/mod/advanced-hook-launchers) [26.4.1.0](https://api.modrinth.com/v2/version/6rhUE2dy)，CC BY-ND 4.0，另需 [ForgeEndertech 26.4.1.0](https://api.modrinth.com/v2/version/3jyQHrlR) | Web 弹性摆动，Spear 远距离攀爬，Pudge 拉动实体。可比较人被拉走和人主动向上爬的差别 | 仍是各人发射的工具。许可含禁止分发演绎作品条款 |

如果只看放梯和收梯，[Rope Ladders](https://modrinth.com/mod/rope-ladders) [1.0.1](https://api.modrinth.com/v2/version/jVd94PCq)（1.20.2–1.20.6 Fabric，GPL-3.0）允许从上往下续梯，拆掉一节后下方物品自动回到梯顶。[Marston’s Rope Ladders](https://modrinth.com/mod/marstons-rope-ladders) [1.0.0](https://api.modrinth.com/v2/version/rqvbarKa)（1.21.11 NeoForge，ARR）则逐节掉落。两者都保留常规梯子的攀爬方式。

**最贴近抓梯全过程的先例在 1.21.1。** [Create Aeronautics: Climbable Ropes](https://modrinth.com/mod/create-aeronautics-climbable-rope) [2.2.3](https://api.modrinth.com/v2/version/MQNJGin9)，NeoForge、MIT，沿用 Create、Sable 与 Aeronautics。空手瞄准时高亮绳段，右键抓住，W/S 攀爬，疾跑加下行可滑降，蹲下松手，爬到顶按空格翻上方块。作者明确写出其他玩家能看见攀爬姿势，吸盘绳可连在移动船上。最值得比对三处源码。

1. [HoverRay](https://github.com/matejhozlar/Create-Aeronautics-Climbable-Ropes/blob/3ce61bd11c7ae8be796d282c2c90669cc72b6fe2/src/main/java/dev/matejhozlar/climbableropes/client/ride/HoverRay.java) 用视线命中距离限制能抓到的绳段，关系到隔着舱壁会不会误抓。
2. [ClimbPhysics](https://github.com/matejhozlar/Create-Aeronautics-Climbable-Ropes/blob/3ce61bd11c7ae8be796d282c2c90669cc72b6fe2/src/main/java/dev/matejhozlar/climbableropes/client/ride/ClimbPhysics.java#L46-L87) 把沿绳攀爬、绳段带动和身体贴近握点的速度合起来，适合看梯子斜着走时怎样继续爬。
3. [RopeMotion](https://github.com/matejhozlar/Create-Aeronautics-Climbable-Ropes/blob/3ce61bd11c7ae8be796d282c2c90669cc72b6fe2/src/main/java/dev/matejhozlar/climbableropes/client/ride/RopeMotion.java#L13-L21) 扣掉站在移动结构上已经继承的速度。人从梯口迈上平台时，尤其要观察机体速度会不会被加两次。

若只查**机体旋转后锚点在哪里**，可直接看 [GrappleMod Skybound 1.1](https://api.modrinth.com/v2/version/XahMTxfh) 的 [AnchorSpace](https://github.com/weaversworkshop/grapplemod-skybound/blob/22027a4e8349a6f21ff54068f88d56e02b03ba2e/Core/src/main/java/com/yyon/grapplinghook/physics/rope/AnchorSpace.java)。它区分静态世界、Sable 活动区域和 Create 结构的坐标系（1.21.1 Fabric，GPL-3.0）。更早的 [VS Grapples](https://modrinth.com/mod/vs-grapples) [0.1.1](https://api.modrinth.com/v2/version/sHn1zwAQ) 是 VS 和 Grappling Hook Restitched 间的适配（1.20.1 Fabric，MIT）。现有证据没有覆盖有人挂梯时收梯的提醒，也未证明梯上、门框上、已踏上平台三种状态能正确区分。

## 5　航向指针指向哪一座门

- **放在机上让大家看**可先看 [Sails 的 Binnacle](https://modrinth.com/mod/sails-and-airships)。它是固定在船上的罗盘，解决安装位置。未见能随关卡切换下一座门。
- **指向给定坐标**可看 [EasyNavigator](https://modrinth.com/mod/easynavigator) [1.8.0](https://api.modrinth.com/v2/version/HFAV6d1y)，26.4.1 Fabric 客户端，MIT，需 Fabric API 和 YACL。用 `/navigate <x> <y> <z>` 指定目标。[绘制逻辑](https://github.com/JustAlittleWolf/EasyNavigator/blob/badbeb3f33f000760d7d96a2431b1429a863fde8/src/main/java/me/wolfii/easynavigator/render/NavigationCompassHudElement.java#L14-L27)画在个人界面上，驾驶员转头时仍要区分视线和机头朝向。
- [Simple Compass](https://modrinth.com/mod/simple-compass) 有四个个人路点，客户端 GPL-3.0，需 [VanillaConfig 1.2.19](https://api.modrinth.com/v2/version/IE6IXyAW)。[发布记录](https://api.modrinth.com/v2/version/cNbdbm69) 标 1.7.11+26.4 并列 26.4.1，但实际 JAR 和内部版本都是 1.7.10+26.3，要求 `minecraft >=26.3`。暂列待验，不能仅靠文件名确认或排除。

## 6　目标版怎样搭悬空巨门

**需要看见门后世界**时，优先看 [Immersive Portals Continued](https://modrinth.com/mod/ipc) [26.4.1-beta.2](https://api.modrinth.com/v2/version/PqxaTCnv)，双端 Apache-2.0，附带 DimLib 和 Cloth Config，另需 Fabric API。[制门杖文档](https://labs.tigxr.com/wiki/immersive-portals/portal-wand-and-customization/)给出的单面尺寸上限为 64×64。[命令](https://labs.tigxr.com/wiki/immersive-portals/commands-reference/)可调大小、动画。[自定义生成](https://labs.tigxr.com/wiki/immersive-portals/custom-portal-generation/)区分右键使用物品并消耗与丢出物品触发。前者值得对照亲手放珠，仍未证明能逐个填槽。[默认末地门](https://labs.tigxr.com/wiki/immersive-portals/nether-end-and-mirrors/)的 3×3 入口与预建悬空巨门还差一层自定义。

**门能透视和七人整机过门要分别验证。** 对照[版本属性](https://github.com/TIGXR/ImmersivePortals-/blob/accf1831840200da28d274ce14dae257c67680bf/gradle.properties)，该分支[玩家换维度](https://github.com/TIGXR/ImmersivePortals-/blob/accf1831840200da28d274ce14dae257c67680bf/common/src/main/java/qouteall/imm_ptl/core/teleportation/ServerTeleportationManager.java#L461-L493)会先脱离载具、转移后重新骑乘。[普通实体路径](https://github.com/TIGXR/ImmersivePortals-/blob/accf1831840200da28d274ce14dae257c67680bf/common/src/main/java/qouteall/imm_ptl/core/teleportation/ServerTeleportationManager.java#L538-L562)跳过含玩家的乘坐关系，[递归准备替换实体](https://github.com/TIGXR/ImmersivePortals-/blob/accf1831840200da28d274ce14dae257c67680bf/common/src/main/java/qouteall/imm_ptl/core/teleportation/ServerTeleportationManager.java#L660-L686)也排除玩家。不能把递归迁移乘客直接推及七个真人，更没有由此覆盖站在临时平台上的队员。

| 另一个需求 | 目标版候选与前置 | 适用范围 |
| --- | --- | --- |
| 另一版可视门 | [Immersive Portals Updated](https://modrinth.com/mod/immersive-portals-updated) [6.4.2](https://api.modrinth.com/v2/version/hIH0Vpm9)，Apache-2.0，附 DimLib、Cloth Config | 有门动画工具。两个移植版都包含 `qouteall/imm_ptl/core/teleportation/ServerTeleportationManager.class`，应分开考察。[原项目](https://modrinth.com/mod/immersiveportals)列出的版本止于 1.21.1 |
| 一种门框、一种点火物 | [Server Sided Portals](https://modrinth.com/mod/server-sided-portals) [2.2.1](https://api.modrinth.com/v2/version/mBIPsyW3)，服务端，CNCL v1，另需 [Cobweb 2.2.0](https://api.modrinth.com/v2/version/xesbN01W) | 数据包可用标签指定框架和激活物，连向指定维度。需要配置，未见直接提供透视门或整机迁移 |
| 自由造型和成对连接 | [Custom Portals](https://modrinth.com/mod/custom-portals) [4.2.0](https://api.modrinth.com/v2/version/6Gfj8Rrw)，MIT，另需 YACL | 默认同维度 100 格，跨维度需 Gate Rune 或改配置。作者警告与 Immersive Portals 同装时跨维度可能导致客户端故障 |
| 红石控制开闭 | [Wormhole](https://modrinth.com/mod/wormhole) [1.2.0](https://api.modrinth.com/v2/version/x5Xfn8XO)，ARR，另需 SuperMartijn642 [Core 1.1.30](https://api.modrinth.com/v2/version/M6cWLL0i)、[Config 1.1.8](https://api.modrinth.com/v2/version/bCBKAUV3) | 任意形状和大小，跨维度需 Dimensional Core。可接红石、选择目的地，有独立能耗机制 |
| 骑乘后重新上座 | [TpWithMe](https://modrinth.com/mod/tpwithme) [1.3.1](https://api.modrinth.com/v2/version/bK8Pckpq)，服务端，AGPL-3.0-or-later | 原作者面向可骑生物，检查目的地安全并补救下座。要求的 `fabric-permission-api-v1` 已在上述 Fabric API 中内嵌 2.0.7。没有移动方块和站立乘员整体迁移的保证 |

**与雾景的冲突。** Continued 的包内 ID 为 `immersive_portals`，声明排斥 Iris 低于 1.12.0 或 Sodium 低于 0.9.4 的组合。[Better Clouds 1.16.0-beta.7](https://api.modrinth.com/v2/version/bkxobyaf) 的清单直接排斥这一 ID，详见[黑雾调研](fog.md)。Updated 另有限制，其清单排斥 Iris 1.12.4–1.12.6 和 Sodium 0.9.1–0.9.5 范围之外的版本。满足版本区间也不能当作已验证雾、灯和透视门同屏。

## 7　其他版本怎样带人、带平台过门

**首看 [Create: AeroPortals](https://www.curseforge.com/minecraft/mc-mods/create-aeroportals) [1.4.1](https://www.curseforge.com/minecraft/mc-mods/create-aeroportals/files/10356676)。** 1.21.1 NeoForge，MIT，围绕 Sable / Create Aeronautics 的活动结构。作者明列地狱门和末地门，站在船上的玩家、座椅、推进器和部分展示实体会同行。默认地面掉落物、普通生物会被落下。末地选黑曜石平台。下列源码把最容易混淆的动作分了开来。

| 现场问题 | 直接证据 |
| --- | --- |
| 人离开驾驶座，站在机尾平台，怎么跟过去 | [RiderBinding](https://github.com/breakinblocks/AeroPortals/blob/7a1455065e3101f2d499e7d849f92afa54cfb94b/src/main/java/com/breakinblocks/aeroportals/portal/RiderBinding.java)和[转移流程](https://github.com/breakinblocks/AeroPortals/blob/7a1455065e3101f2d499e7d849f92afa54cfb94b/src/main/java/com/breakinblocks/aeroportals/portal/PortalTeleport.java#L710-L780)单独记录玩家和其他随行实体。[落脚修正](https://github.com/breakinblocks/AeroPortals/blob/7a1455065e3101f2d499e7d849f92afa54cfb94b/src/main/java/com/breakinblocks/aeroportals/portal/PortalTeleport.java#L846-L964)先给人重新站稳的时间，再恢复动量并检查偏离 |
| 换维度后绳子仍连着原机吗 | [SimulatedRopeFixup](https://github.com/breakinblocks/AeroPortals/blob/7a1455065e3101f2d499e7d849f92afa54cfb94b/src/main/java/com/breakinblocks/aeroportals/compat/SimulatedRopeFixup.java#L19-L50)重映射附着点。绳端连接保留和梯上队员计入全员登机是两个问题 |
| 过门中断会不会多一架飞机或丢箱子 | [TeleportJournal](https://github.com/breakinblocks/AeroPortals/blob/7a1455065e3101f2d499e7d849f92afa54cfb94b/src/main/java/com/breakinblocks/aeroportals/portal/TeleportJournal.java#L58-L188)记录准备、完成和故障恢复。[末地落点](https://github.com/breakinblocks/AeroPortals/blob/7a1455065e3101f2d499e7d849f92afa54cfb94b/src/main/java/com/breakinblocks/aeroportals/portal/EndPortalLanding.java)有独立处理。可参照这些失效情况，不能当成本项目已经过测 |

另有三组有区分度的对照。

- [Dimensional Sable](https://modrinth.com/mod/dimensional-sable) [1.1.0](https://api.modrinth.com/v2/version/WHNBfjyl)，1.21.1 Fabric 服务端，MIT，需 Sable。通过命令搬走相连或相交的活动区域。作者说明方块数据、绳索、相对位置和乘坐关系保留，同时警告装模组前建好的结构有未定义行为。可单看搬运，触门判定另算。
- [Immersive Portals Revamped](https://www.curseforge.com/minecraft/mc-mods/immersive-portals-aeronautics) [2.10.8](https://www.curseforge.com/minecraft/mc-mods/immersive-portals-aeronautics/files/10502738)（PolyForm Shield）和 [Immersive Aeronautics](https://www.curseforge.com/minecraft/mc-mods/immersive-aeronautics) [1.1.4](https://www.curseforge.com/minecraft/mc-mods/immersive-aeronautics/files/8586854)（Apache-2.0）都在 1.21.1 NeoForge，侧重 Sable 结构穿可视门的连续画面。前者提醒两端气压差会使穿门后突然升降，后者提示自建门工具仍有限制。
- [Valkyrien Skies iPortal Compat](https://modrinth.com/mod/valkyrien-skies-iportal-compat) [2.0.0](https://api.modrinth.com/v2/version/lKqmrU0X)，1.21.1 NeoForge，MIT。作者仅支持特定的非官方 VS 2.3.0-beta.8、Immersive Portals 6.0.7 和 Sodium 0.6.13，且明确写出**船无法穿门**。看到兼容补丁时尤其值得核对这一条。

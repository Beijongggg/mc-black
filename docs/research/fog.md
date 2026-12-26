# 黑雾、探照灯、尸潮和地脉异变

按 [七人一机](https://github.com/Beijongggg/mc-black/issues/1) 的 **Java 26.4.1 + Fabric** 查到 2026-12-26。重点是[副驾转灯救人](https://github.com/Beijongggg/mc-black/issues/2#issuecomment-8093883891)和[两座门影响周围世界](https://github.com/Beijongggg/mc-black/issues/4)。这里只比较资源，[四小时的投入取舍](https://github.com/Beijongggg/mc-black/issues/5)留在原议题。

**最值得先看的三个成品**是 [Handbeam](https://modrinth.com/mod/handbeam-realistic-flashlight) 的多人持灯、[Undead Nights](https://modrinth.com/mod/undead-nights) 的指定玩家召潮、[ParticleGenerator](https://modrinth.com/mod/particlegenerator) 的固定地点特效。它们分别能帮忙看清光束、搭出有威胁的街道、给门框加动静。**本轮未找到能直接实现完整探照灯玩法的包**。最缺的是一人把机载灯扫到街角，机上和梯下都看见同一片雾被拨开，灯一移又合拢。另一处缺口是让带房子的地层顶起，救援队员还能踩上去。

## 怎样读这份清单

- 前四节列出有目标版本文件的候选。项目名链接到作者说明，版本链接到 Modrinth 原始记录，记录里有文件、哈希和依赖。逐项比对同一发行文件的 `game_versions` 和 `loaders`，另对本专题的 26 个目标版 JAR（含前置，和[跨专题留存清单](mods.tsv)的范围不同）做了 SHA-512 校验并只读检查 `fabric.mod.json`。光影包单列，按 Iris 标签和源码核对。**没有安装、运行或七人联测**。客户端效果要在各自视角上验证。
- 表中 FAPI 指 [Fabric API 0.170.1+26.4.1](https://api.modrinth.com/v2/version/PBs6hru1)。Java 25、Fabric Loader ≥ 0.20.1 能覆盖下列目标版主模组清单写出的最低要求。只列相关前置与冲突，未验证整包兼容。ARR 表示作者保留所有权利。选用原版文件、改源码和分发给队友要分开看许可。

## 1　雾里的人和俯看雾海的人

| 候选与前置 | 能拍到什么 | 边界 |
| --- | --- | --- |
| [Void Fog](https://modrinth.com/mod/void-fog) [2.13.3](https://api.modrinth.com/v2/version/i32fXF58) · 客户端，FAPI，内含 Kirin，MIT | 低处逐渐压缩视距，亮处退雾。最适合参考被困者的第一视角 | [默认高度](https://github.com/Sollace/Void-Fog/blob/8b66d88cae816bd62051f7e6ece42d627d6489da/src/main/java/com/tamaized/voidfog/Settings.java#L15-L34)从世界底部算 32 格。[亮度采样](https://github.com/Sollace/Void-Fog/blob/8b66d88cae816bd62051f7e6ece42d627d6489da/src/main/java/com/tamaized/voidfog/Luminance.java#L9-L21)取眼部位置，还会看天光。[渲染器](https://github.com/Sollace/Void-Fog/blob/8b66d88cae816bd62051f7e6ece42d627d6489da/src/main/java/com/tamaized/voidfog/FogRenderer.java#L21-L55)平滑改变整个视野的雾距。露天街面和高空俯视都容易失效 |
| [Fog](https://modrinth.com/mod/fog) [1.13.1](https://api.modrinth.com/v2/version/1nPdYsWG) · 客户端，FAPI、[MRU](https://api.modrinth.com/v2/version/cruacA1y)、[YACL](https://api.modrinth.com/v2/version/f3Fh91cl)，ARR | 改雾色、起止距离，按天气、时间、群系调气氛 | 作者专门做了高飞时淡雾的效果。直升机爬高后仍要看见追来的雾头，别依赖这一层 |
| [Particle Rain](https://modrinth.com/mod/particle-rain) [4.0.5](https://api.modrinth.com/v2/version/No8SC7HR) · 客户端，FAPI，MIT | 地面雾片、雨后薄雾、随风的沙尘，适合给梯脚和路面加层次 | 默认受群系和天气影响。没有可供全队共同判定暴露的边界 |
| [Better Clouds](https://modrinth.com/mod/better-clouds) [1.16.0-beta.7](https://api.modrinth.com/v2/version/bkxobyaf) · 客户端，FAPI、YACL | 方块风格多层体积云，[配置](https://github.com/Qendolin/better-clouds/blob/ca58bce9bbaa8b71bebf48ec3ff1af9239b43cfb/common/src/main/java/com/qendolin/betterclouds/config/Config.java#L45-L61)有高度偏移、纵深和疏密参数。可看云海吞没山头的轮廓 | 还缺追击和光锥开口。**该包清单明确与任意版本的 `immersive_portals`、`vulkanmod` 冲突**。作者标代码 MPL-2.0，素材除标志外 CC BY-SA，衍生品另有名称和标志限制 |

**光影包路线。** [Cinematic Fog 1.2](https://api.modrinth.com/v2/version/djVh2a9p) 是 [Iris 光影包](https://modrinth.com/shader/cinematic-fog)，LGPL-3.0-or-later。[作者源码](https://github.com/in2bubble/Cinematic-Fog/blob/d683c97a161f8161b1e9e379eb43e08c706aab14/shaders/lib/world_atmospheric_fog.glsl#L33-L78)从深度还原位置，再沿视线计算高度雾。可以参考它让谷底先隐去、屋顶仍露着的做法。雾头沿街推进、只抹去光束穿过的那段雾，都需要另做。[Iris 1.12.5](https://api.modrinth.com/v2/version/nBF8yX1c) 的发行记录指定 [Sodium 0.9.4](https://api.modrinth.com/v2/version/Q5eO2uNw)，两者均为客户端，分别为 LGPL-3.0 和 PolyForm Shield 1.0。此组合与下文手电开光影联用没有实测。

## 2　副驾瞄准和队友看见的光

| 候选与前置 | 适合比对的效果 | 不能直接推断的效果 |
| --- | --- | --- |
| [Handbeam](https://modrinth.com/mod/handbeam-realistic-flashlight) [0.2.2](https://api.modrinth.com/v2/version/klBMm0XV) · 双端，FAPI ≥ 0.170.0，ARR | 作者明确支持其他玩家看到手电、可见体积光束、主副手，开箱不要求光影包。可让副驾持灯转头，先看梯下能否认出光斑的来向 | 光源在手上，自带电池。座位是否允许独立转头、随飞机走的灯座、雾中开口和额外耗油都待解决。作者对 Iris 只写了未启用光影包的情形 |
| [Halogen Flashlights](https://modrinth.com/mod/halogen-flashlights) [1.5.1](https://api.modrinth.com/v2/version/7oxRwsHS) · 双端，FAPI，ARR | 作者强调能照到怪物、下落方块、移动结构，最值得看扫过人群时实体会不会仍是黑影。明示可录制、直播和署名收录未改包 | 同样是带电池的手持灯。没有给出本项目机体、雾层和七人视角的验证，作者禁止复制、改动或重传代码和素材 |
| [Illuminated 1.4.0](https://api.modrinth.com/v2/version/OFIorBRV) 和 [LambDynamicLights 4.14.1](https://api.modrinth.com/v2/version/i3VUuG4o) · 前者双端，后者客户端，FAPI | [手电示例](https://modrinth.com/mod/illuminated)和[光锥源码](https://github.com/LambdAurora/Illuminated/blob/1b9a131573b90cc250952d8b88d09f32a04b6c1e/src/main/java/dev/lambdaurora/illuminated/client/FlashlightLightBehavior.java#L25-L66)能看出如何按实体朝向、锥内位置和距离给地表加亮。示例深度常量仅 20 格 | 光照形状与空气里的光柱应分开判断。LambDynamicLights 清单排斥 Sodium Dynamic Lights。两者适用 Lambda License，见 [Illuminated 条文](https://github.com/LambdAurora/Illuminated/blob/1b9a131573b90cc250952d8b88d09f32a04b6c1e/LICENSE#L65-L131)和 [LambDynamicLights 条文](https://github.com/LambdAurora/LambDynamicLights/blob/c09843ce8d6711b8339e1304d214228371b28acb/LICENSE)，改版、联网使用改版和再分发有专门要求 |
| [Drop’s Flashlight](https://modrinth.com/mod/drops-flashlight) [1.0.3](https://api.modrinth.com/v2/version/lBm2yaAR) · 客户端，FAPI，GPL-3.0 | 可参考画面里光斑的形状 | 作者明确只有本人可见，第三人称示例是本地自由镜头。不能用它证明副驾正在给人指路 |

**容易误判的一组搭配。** Void Fog 的亮度读取专门兼顾 LambDynamicLights，因此值得看被照者本人会不会恢复视野。但飞机上的观察者眼睛没有移进光斑。哪怕梯下看清了，机上仍可能只看到一整片雾。若要省掉光影包依赖，[Fabric API 该版本的世界渲染事件](https://maven.fabricmc.net/docs/fabric-api-0.170.1+26.4.1/net/fabricmc/fabric/api/client/rendering/v1/level/LevelRenderEvents.html)提供了自行绘制雾面和光束的入口。可探索让各视角使用同一灯位、朝向和扫过的区域，在雾层上留出逐渐合拢的开口。只叠一个亮锥，原先被雾遮住的怪物仍可能看不见。

[已定的救援玩法](https://github.com/Beijongggg/mc-black/issues/2#issuecomment-8093883891)还要求落地和悬停时都能开灯，灯下暂停累计暴露，怪照样能打人，油耗按当前状态的 130% 算。这里尤其要辨别“照亮”和“免受雾伤”。例如同站在灯下的两人，一个刚出舱，一个已在雾里待了 6 秒，移灯后两人的余裕应有明显差别。上述灯光模组都没有证明能保留这份各人不同的暴露记录。

## 3　巨门异象和碎石

- **固定地点先看 [ParticleGenerator 1.2.2](https://api.modrinth.com/v2/version/65oiqmuu)**。双端，FAPI，LGPL-3.0。[作者说明](https://modrinth.com/mod/particlegenerator)支持一个方块发多种粒子，各自有偏移、运动、随机量、间隔和红石信号范围。可在门缘分段布置朝门心流的灰烬，放珠后才亮起。粒子运动可以表现吸力，无法凭它收走原来的雾或搬动熔岩。
- **需要多段动作再看 [Cascade](https://modrinth.com/mod/cascademc)**。双端开发库，MIT，需 FAPI。单装没有内容。[发行记录](https://api.modrinth.com/v2/version/LylWH5ZD)标题写 `+26.3`，文件是 `cascade-fabric-1.0.0+26.4.jar`，内部要求 `~26.4`，页面明确含 26.4.1。[效果说明](https://github.com/ChocoBooyy/cascade/blob/34e5774e3ac114e77fb16c0ce517cb16cc7b2ae9/wiki/Effects.md)里的 beam 是两点间电弧，light 是地表柔光。[体积着色器](https://github.com/ChocoBooyy/cascade/blob/34e5774e3ac114e77fb16c0ce517cb16cc7b2ae9/common/src/main/resources/assets/cascade/shaders/core/sdf_volume.fsh#L105-L151)找的是形体表面，适合亮环，不能当作计算雾厚的渲染器。可用吸引、旋涡和方块碎屑参考末地开门升空的瞬间。[作者给出的限制](https://github.com/ChocoBooyy/cascade/blob/34e5774e3ac114e77fb16c0ce517cb16cc7b2ae9/wiki/Capabilities-and-Limits.md)尤其重要，镜头 96 格外不画效果，Fabric 忽略震屏，方块碎屑不带原本草叶染色。远处认门还得靠门本身。
- **只需要玩家身边的提示**可看 [MagicParticles](https://modrinth.com/mod/magicparticles) [1.3.2](https://api.modrinth.com/v2/version/HJrEEy6g)，服务端，MIT。支持 JSON 图案和曲线，锚点偏向玩家脚下或眼部。适合标出带珠队员，优先级低于固定门框。

## 4　地面上真的有什么

| 候选与前置 | 用在哪一段 | 最容易拍错的地方 |
| --- | --- | --- |
| [Undead Nights](https://modrinth.com/mod/undead-nights) [3.0.0](https://api.modrinth.com/v2/version/qoYwgnCY) · 双端，FAPI、[Cloth Config ≥ 26.4.162](https://api.modrinth.com/v2/version/FFM7lJli)，ARR | 怪群会追人、互相攀爬，数量有总上限。[26.4 Fabric 分支](https://github.com/MC-Mods-Pete/UndeadNights/blob/2bbf639268daeb36fb8ba1507a02e5826f831adc/src/main/java/net/petemc/undeadnights/command/SpawnHordeCommand.java#L85-L176)的 `/undeadnights spawn_horde` 可指定目标玩家，适合围住下梯搜救的人 | 命令会排队找出生点，不保证立刻从指定街口涌出。不指定目标会为符合条件的所有玩家请求尸潮。[本版更新说明](https://modrinth.com/mod/undead-nights/version/qoYwgnCY)写明默认只在主世界，地表避开玩家搭建和其他玩家周围 24 格。七人挤在一起时要先查这些条件 |
| [Zombie Horde](https://modrinth.com/mod/zombie-horde-mod) [1.3.1](https://api.modrinth.com/v2/version/fl7K3vdH) · 双端，FAPI，MIT | 能按五分钟调数量，僵尸搭桥、挖墙、跳过缺口，适合长追逐 | 周期刷怪未必撞上一次扫灯。作者注明附近上限设到 100 会解除限制。别把这个数当成保护上限 |
| [Zombie Outbreak](https://modrinth.com/mod/zombie-outbreak) [1.6.1](https://api.modrinth.com/v2/version/ZOfelBYP) · 双端，FAPI，MIT | 白天、狭缝、墙面和水里都有追击手段 | 还会改其他维度、光源附近刷怪规则和珍珠掉落。容易干扰找珠、灯下仍危险和末地龙战这三段 |
| [Extreme Natural Disasters](https://modrinth.com/mod/extreme-natural-disasters) [1.7.2](https://api.modrinth.com/v2/version/ioKeGZii) · 作者说服务端即可，ARR | 有断层、地震、天坑、火山。[1.6 更新](https://api.modrinth.com/v2/version/Ai5t2PCI)还说明地震可触发随机滑坡。适合看地表真破坏 | **发行记录漏列依赖**。[原包](https://api.modrinth.com/v2/version/ioKeGZii)内的 `depends` 要求 FAPI 和 [Forge Config API Port 26.4.4](https://api.modrinth.com/v2/version/m3XFVcWH)。作者明确不模拟板块运动，未证实能按航线抬起整栋房子或与黑雾同步 |
| [TNT Logic](https://modrinth.com/mod/tnt-logic-realistic-explosion-physics) [2.0.3](https://api.modrinth.com/v2/version/iMxtOBtr) 和 [Debris](https://modrinth.com/mod/tnt-logic-debris-and-realistic-explosions) [2.0.2](https://api.modrinth.com/v2/version/7xti2eWK) · 双端，后者需 FAPI。两份原包的 `LICENSE` 均为 E-ML，整合包需署名并链接原页，不许镜像分发或擅自修改 | 前者让爆炸后失去支撑的房屋、桥梁下坠。后者可独立做尘浪、碎块、震屏，配前者 2.x 才有倒楼变瓦砾 | 触发点是爆炸，表现偏坍塌。整片抬升和裂谷延伸得另找办法。真实破坏建议只在录制地图副本试 |

**裂谷和隆起可以先看同一条街的前后两种地形。** [WorldEdit 7.4.7-beta-01](https://api.modrinth.com/v2/version/Fgorsc3u) 有 Fabric 文件，GPL-3.0，内含所需 Fabric 模块和 CUI 协议。[区域移动和替换](https://worldedit.enginehub.org/en/latest/usage/regions/regionops/)适合在地图副本预做塌陷带、抬高后的屋顶。分段显露这些变化的时机仍要另接。[原版方块展示实体](https://www.minecraft.net/en-us/article/minecraft-snapshot-23w06a)能插值移动、没有碰撞，适合远处飞石。若队员要从升高的屋顶抓绳梯，需验证脚下有真实落脚面，以及上升途中能否载人。预做地形只能解决前后状态。

## 其他版本里最值得看的镜头

下面的版本均不能按已核实的 Fabric 26.4.1 发布物使用。适合看作者演示和机制，不据此改项目版本。

| 参考 | 已查到的发行环境 | 可以借鉴的部分 |
| --- | --- | --- |
| [Rising Toxicity](https://modrinth.com/mod/rising-toxicity) · [作者演示](https://www.youtube.com/watch?v=AANEY7-mIT0) | [NeoForge 1.21.1](https://api.modrinth.com/v2/version/ph4mv6WT)，ARR | 很接近逃生动机。雾面上升、暴露累积、怪物免疫，迫使玩家从空中下探。防护靠面具和储气，缺副驾救援 |
| [Atmospheric Fog and Mist](https://www.curseforge.com/minecraft/mc-mods/atmospheric-fog-and-mist) 与 [Dynamic Clouds](https://modrinth.com/mod/dynamic-clouds) | 前者见 Fabric 26.4，未见 26.4.1 标注。后者见 [Fabric 26.3](https://api.modrinth.com/v2/version/nl0VIMsN)，两者 ARR | 分别看局部体积雾与光的相互作用、云层撞山后绕流和堆积。适合对照树梢和屋顶消失的先后 |
| [Lumen Rigs](https://www.curseforge.com/minecraft/mc-mods/lumen-rigs/files/9066036) | 此文件 NeoForge 1.21.1，MIT，项目页标为未公开列出 | 最像独立灯头。遥控器指向方块、跟随玩家或跟着视线转，选配 Veil 获得阴影和体积光。没有验证装到移动机体上 |
| [IRLights](https://modrinth.com/mod/irlights) 和 [Flashier Flashlights](https://modrinth.com/mod/flashier-flashlights) | 前者 [Fabric 1.21.11](https://api.modrinth.com/v2/version/o8YomQBL)，MIT，需要 FAPI、Iris 与兼容光影包。后者 [Forge 1.20.1](https://api.modrinth.com/v2/version/idDIE0HV)，ARR | 分别看聚光灯内外锥、真实阴影和光柱里的灰尘。前者是镜头布光编辑器，后者是持灯玩法 |
| [Photon Editor](https://modrinth.com/mod/photon-editor) · [作者演示](https://www.youtube.com/watch?v=a8Hw6wczS0Y&t=75s) | [26.4 文件是 NeoForge](https://api.modrinth.com/v2/version/VldkrbbG)，依赖 [KilaGraph](https://api.modrinth.com/v2/version/q0o7gabf)。[Fabric 1.20.1](https://api.modrinth.com/v2/version/Fh02Gr1l) 属于旧版 | 适合看同一场景里的独立雾体、射灯、遮挡和粒子光。作者明确区分作品与模组本身，跨出 1.21.x 的移植有书面许可等条件 |
| [Veil](https://modrinth.com/mod/veil)、[Lodestone](https://modrinth.com/mod/lodestonelib)、[Satin](https://modrinth.com/mod/satin-api) | Fabric 例为 [1.21.1](https://api.modrinth.com/v2/version/A733WOp6)、[1.21.1 beta](https://api.modrinth.com/v2/version/nvC6pFPc)、[1.21.2–4 alpha](https://api.modrinth.com/v2/version/jsW24MK2)，均标 LGPL-3.0 | 分别看自定义渲染与后处理、粒子及震屏、着色器管理。不能直接给目标版补齐图形库 |
| [Earthquake](https://modrinth.com/mod/earthquake) 和 [Fractal Earthbending](https://modrinth.com/mod/fractal-earthbending) | [Forge 1.20.1](https://api.modrinth.com/v2/version/frET7iVJ)，ARR。后者 [Fabric 26.3](https://api.modrinth.com/v2/version/tIx3uYmy)，FAPI 和 Fractal Bending Core，CC BY-NC 4.0 | 前者看裂隙撕开、边缘掉块和扬尘。后者看向前破土和升起脚下石台的动作，规模只到法术效果 |

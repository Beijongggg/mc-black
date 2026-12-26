# 黑雾逃生的机体、美术和音效原件

2026-12-26 核对。按[七人同机拍摄目标](https://github.com/Beijongggg/mc-black/issues/1)、[救援时的探照灯](https://github.com/Beijongggg/mc-black/issues/2#issuecomment-8093883891)、[飞行与偏载](https://github.com/Beijongggg/mc-black/issues/3)和[两次整机穿越](https://github.com/Beijongggg/mc-black/issues/4)选材。本文记录原件、许可和可参考之处，玩法以[术语表](../../GLOSSARY.md)和对应议题为准。

[第三方文件索引](assets.tsv)列出本机留存的来源、文件名、许可和校验值。方块机身和旋翼另见[飞行资料](flight.md)中的 Red’s Vehicles。模型文件本身没有提供七人移动、机载方块或偏载判定。

## 1　能编辑到哪一步

| 候选与取用 | 已核到的内容 | 对这架飞机的取舍 |
| --- | --- | --- |
| [tevy 重型运输机](https://tevy.dev/models/tandem-rotor-helicopter) · CC0 · [固定版本 GLB](https://tevy.dev/models/tandem-rotor-helicopter/v1/lod2.glb) | 4,632 三角形。实件有前后两套旋翼、尾坡道 `ramp` 和乘员门 `door_crew`。作者给出机身长 16 米，含旋翼约 31 米 | 长货舱和下放尾门适合拍队员成群搬运。预留门洞时要用含旋翼、外搭平台的轮廓。未确认舱内净空 |
| [tevy 双发救援机](https://tevy.dev/models/utility-helicopter) · CC0 · [固定版本 GLB](https://tevy.dev/models/utility-helicopter/v1/lod2.glb) | 4,634 三角形。实件有主尾旋翼、左右座舱门、左右侧舱门、`rescue_hoist` 和起落架。作者图为红白涂装 | 相比灰色机身，红白机身在黑雾前更易辨认，侧门适合拍悬停接应。右侧绞车只提供挂点造型，另配绳梯 |
| [@yair · Kestrel Rescue Helicopter](https://blockbenchworkshop.com/model/yair/kestrel-rescue-helicopter) · CC BY 4.0 | 页面列出通用 Blockbench `.bbmodel` 159 KB、48 个元素、16 根骨骼、256² 贴图、主尾旋翼、滑门、可转探照灯及 `idle`、`flight`、`door open` 三段动画。作者标明 AI 辅助 | 方块造型与现有任务最吻合。页面免费，下载实测要求登录。未打开工程，不能确认灯座转轴、舱内尺寸和动画导出效果 |
| [Pixor · Helicopter](https://pixor.art/library/vehicles/helicopter/) · [CC0](https://pixor.art/library/license/) · [原件 ZIP](https://pixor.art/library/files/helicopter/pixor-library-helicopter.zip) | 包内 `model/helicopter.blend`、`model/helicopter.glb` 及多方向像素图。实查 GLB 732 三角形，`Rotor` 同时控制主、尾旋翼，未声明必需扩展 | 不用登录就能拿到可编辑 Blender 工程。小型气泡座舱适合拆取旋翼与动画，若当运输机须重做机舱 |
| [Machine Meza · Chinook CH-47](https://sketchfab.com/3d-models/helicopter-low-poly-chinook-ch-47-72b5123bda964e9aa5343384734977e2) · [元数据](https://api.sketchfab.com/v3/models/72b5123bda964e9aa5343384734977e2) | CC BY 4.0，1,552 面，作者称带贴图。平台记录可下载、动画数 0 | 适合比对更简练的运输机轮廓。点击作品页的 Download 3D Model 选择可用格式，未核原工程和部件层级 |

**导入前的差别。** 两份 tevy 链接指向实查过的 v1 LOD2。旋翼和舱门各有命名节点，文件里没有动画轨道。两者都声明需要 `EXT_meshopt_compression`、`KHR_mesh_quantization`、`KHR_texture_basisu`。先确认导入工具能读网格和贴图，遇到缺面或空材质可先看 Pixor 的 GLB。可用[重型机预览](https://tevy.dev/models/tandem-rotor-helicopter/v1/preview.webp)和[救援机预览](https://tevy.dev/models/utility-helicopter/v1/preview.webp)比对轮廓，本地解压后已用 Blender 4.3.2 导入这两件和[轻型机](https://tevy.dev/models/light-helicopter)，三者各有三张 512² 贴图。

### 独立部件与驾驶提示

- **探照灯外壳**可看 [Jerd · Low-Poly Searchlight](https://sketchfab.com/3d-models/low-poly-searchlight-3872bcf198944fb48b756c861e1bbeda)。[平台记录](https://api.sketchfab.com/v3/models/3872bcf198944fb48b756c861e1bbeda)为 CC BY 4.0、3,008 面、无动画，单灯就接近整架救援机的面数。若采用 Kestrel，优先检查它已有的灯座。
- **绳梯**可取 Jordan Irwin (AntumDeluge) 的 [Rope Ladder](https://opengameart.org/content/rope-ladder)，有[像素图 PNG](https://opengameart.org/sites/default/files/rope_ladder_2.png)和[可编辑 GIMP 工程 XCF](https://opengameart.org/sites/default/files/rope_ladder-32x32.xcf)。已核两份图像均为 160 × 128，按 32 × 32 切格，以下按作者允许的 CC BY 3.0 使用。需要绳结和横档立体细节可看 [Mehdi Shahsavan · Ladder Rope](https://sketchfab.com/3d-models/ladder-rope-30f12ae8afb24eee9449a437376b731b)，[平台记录](https://api.sketchfab.com/v3/models/30f12ae8afb24eee9449a437376b731b)为 CC BY 4.0、10,992 面、无动画。两者都还需另做摆动、攀爬和抓梯判定。
- **驾驶员先看航向和油量。** 已核 [Phosphor Icons](https://github.com/phosphor-icons/core/tree/2b75f3ad12b420c9504ef05df8d2564a28f8500e/assets/regular) 同套可编辑 SVG 的[航向箭头](https://raw.githubusercontent.com/phosphor-icons/core/2b75f3ad12b420c9504ef05df8d2564a28f8500e/assets/regular/navigation-arrow.svg)、[罗盘](https://raw.githubusercontent.com/phosphor-icons/core/2b75f3ad12b420c9504ef05df8d2564a28f8500e/assets/regular/compass.svg)、[油泵](https://raw.githubusercontent.com/phosphor-icons/core/2b75f3ad12b420c9504ef05df8d2564a28f8500e/assets/regular/gas-pump.svg)、[仪表盘](https://raw.githubusercontent.com/phosphor-icons/core/2b75f3ad12b420c9504ef05df8d2564a28f8500e/assets/regular/gauge.svg)、[手电](https://raw.githubusercontent.com/phosphor-icons/core/2b75f3ad12b420c9504ef05df8d2564a28f8500e/assets/regular/flashlight.svg)与[梯子](https://raw.githubusercontent.com/phosphor-icons/core/2b75f3ad12b420c9504ef05df8d2564a28f8500e/assets/regular/ladder.svg)。箭头原图朝左上，校正零方向后再对照目的地。图标随包附[上游 MIT 许可](https://raw.githubusercontent.com/phosphor-icons/core/2b75f3ad12b420c9504ef05df8d2564a28f8500e/LICENSE)。图标本身没有油量和方向数据。

## 2　黑雾、地脉异变和悬空巨门

下表均为 CC0。包内文件已核，按镜头列出建议用途。

| 画面 | 作者及原件 | 取哪些文件 | 易踩的坑 |
| --- | --- | --- | --- |
| 雾墙和回雾 | Kenney [Smoke Particle Assets](https://opengameart.org/content/smoke-particle-assets) · [ZIP](https://opengameart.org/sites/default/files/smokeParticleAssets.zip) | `PNG/Black smoke/blackSmoke08.png`、`blackSmoke18.png`，白尘选 `PNG/White puff/whitePuff06.png` | 黑烟和白尘各 25 张，抽样有透明度，宽高各异。可交错盖住雾沿，避免按等尺寸动画帧硬拼 |
| 能看清梯脚的光 | Kenney [Light Masks](https://opengameart.org/content/light-masks) · [ZIP](https://opengameart.org/sites/default/files/kenney_light-masks-1.0.zip) | `Transparent/cone_e_noise.png` 作光束，`circle_b_noise.png` 作地面光斑，`ring_a_streaks.png` 作门沿，均为 512² | 光锥亮端在图下方。选 `Transparent/` 才有现成透明度。光斑与免受雾伤的范围要另行核对 |
| 大块翻卷与裂纹 | Screaming Brain Studios [Noise Texture Pack](https://screamingbrainstudios.itch.io/noise-texture-pack) · [128² ZIP](https://opengameart.org/sites/default/files/sbs_-_noise_texture_pack_-_128x128.zip) | 从 `128x128/` 取 `Perlin/Perlin 1 - 128x128.png` 和 `Cracks/Cracks 2 - 128x128.png`。同组第 10 张裂纹更密更黑 | Perlin 适合打散雾边。裂纹图用于边缘细节，远处的裂谷落差、地块隆起仍得实际看得见 |
| 干裂地表 | Poly Haven [Dry Ground 01](https://polyhaven.com/a/dry_ground_01) · [许可](https://polyhaven.com/license) | 可单取 1K JPG [高度](https://dl.polyhaven.org/file/ph-assets/Textures/jpg/1k/dry_ground_01/dry_ground_01_disp_1k.jpg)或[颜色](https://dl.polyhaven.org/file/ph-assets/Textures/jpg/1k/dry_ground_01/dry_ground_01_diff_1k.jpg)，已对照[作者文件清单](https://api.polyhaven.com/files/dry_ground_01)校验 | 写实表面与方块风格相差较大，优先取高度图做裂口明暗 |
| 碎块、卷入巨门的光弧 | Kenney [Particle Pack](https://opengameart.org/content/particle-pack-80-sprites) · [ZIP](https://opengameart.org/sites/default/files/kenney_particlePack.zip) | `PNG/dirt_01.png`、`PNG/twirl_01.png`、`PNG/flare_01.png` | 这三张的透明通道实测全为 255。直接叠会露黑方框，宜先把亮度转成透明度 |
| 地狱门熔岩帷幕 | ambientCG [Lava 004](https://ambientcg.com/view?id=Lava004) · [许可](https://docs.ambientcg.com/license/) · [1K JPG ZIP](https://ambientcg.com/get?file=Lava004_1K-JPG.zip) | `Lava004_1K-JPG_Color.jpg` 和同前缀的 `_Emission.jpg`、`_Displacement.jpg` 分开取 | 发光图是静态素材。包内 `Lava004.png` 是材质球预览，铺上门面会露出圆球 |
| 放珠后显露的星空 | Screaming Brain Studios [Seamless Space Backgrounds](https://screamingbrainstudios.itch.io/seamless-space-backgrounds) · [512² ZIP](https://opengameart.org/sites/default/files/sbs_-_seamless_space_backgrounds_-_small_512x512_0.zip) | `Small 512x512/Starfields/Starfield 3 - 512x512.png` 明暗分明，第 1 张更细。偏像素风可取 Kenney [Space Shooter Redux](https://opengameart.org/content/space-shooter-redux) [ZIP](https://opengameart.org/sites/default/files/SpaceShooterRedux.zip) 的 `Backgrounds/darkPurple.png` | 可用来辨认已开启的竖环。星空图本身无法呈现门另一侧的实时世界 |

## 3　音效按听见的先后选

以下作者页均标 CC0。已试听表内样本，Freesound 链接分成作者页与官方 MP3 预听版，登录作者页可取原件。除旋翼循环为 FLAC 外，表内 Freesound 原件均标 WAV。时长取自实际解码的样本，尚未在七人语音、游戏声和录制压缩叠加后复听。

| 场景 | 原始来源和试听 | 听感与使用边界 |
| --- | --- | --- |
| 机内、机外旋翼 | BigSoundBank [Helicopter #1](https://bigsoundbank.com/helicopter-1-s0263.html) · [WAV](https://bigsoundbank.com/UPLOAD/bwf-en/0263.wav) · [OGG](https://bigsoundbank.com/UPLOAD/ogg/0263.ogg)<br>qubodup [Helicopter Rotor Loop](https://freesound.org/people/qubodup/sounds/187681/) · [试听](https://cdn.freesound.org/previews/187/187681_71257-hq.mp3) | 前者 WAV 6.26 秒，闷、低、近，作者提示难循环。后者 6.32 秒，桨叶拍击清楚，作者标为可循环并建议留回链。其原视频权属依据上传者说明，未独立核明。原 FLAC 的循环接缝仍待复听 |
| 灯还没扫到尸潮 | ZackSoundLab [三人水泥地脚步](https://freesound.org/people/ZackSoundLab/sounds/789609/) · [试听](https://cdn.freesound.org/previews/789/789609_15768996-hq.mp3)<br>voiceofgup [ZombiesMoaning](https://freesound.org/people/voiceofgup/sounds/165872/) · [试听](https://cdn.freesound.org/previews/165/165872_2276901-hq.mp3) | 前者 10.24 秒，后段脚步减弱。后者 32 秒，作者用四人声音叠录，近听能分清几个人，单独放大很难听出尸潮规模 |
| 地面先闷响再裂开 | uagadugu [Cracking Earthquake](https://freesound.org/people/uagadugu/sounds/222521/) · [试听](https://cdn.freesound.org/previews/222/222521_255863-hq.mp3) | 11.94 秒。约前两秒先起低频，之后岩石炸裂。收音设备削弱低频时要查开头是否还听得见 |
| 岩块落下、舱内跟着震 | iwanPlays [碎石滚落](https://freesound.org/people/iwanPlays/sounds/567249/) · [试听](https://cdn.freesound.org/previews/567/567249_7108319-hq.mp3)<br>RutgerMuller [物件震响](https://freesound.org/people/RutgerMuller/sounds/51113/) · [试听](https://cdn.freesound.org/previews/51/51113_179538-hq.mp3) | 碎石 4.20 秒，起音重、收尾散。物件震响 7.41 秒，适合短促带到机上公共箱和舱内 |
| 末地门点亮、整机穿越 | Qvantor [Magic Portal Open](https://freesound.org/people/Qvantor/sounds/880774/) · [试听](https://cdn.freesound.org/previews/880/880774_19512113-hq.mp3)<br>BigDino1995 [Portal](https://freesound.org/people/BigDino1995/sounds/697634/) · [试听](https://cdn.freesound.org/previews/697/697634_7705347-hq.mp3) | 5.02 秒的渐起声可留给最后一颗珍珠，1.85 秒低频冲击留给全员登机后的实际穿越，听觉上分开两次动作 |
| 油量提醒 | bbrocer [Digital Alarm Loop](https://freesound.org/people/bbrocer/sounds/389511/) · [试听](https://cdn.freesound.org/previews/389/389511_4297074-hq.mp3) | 0.24 秒单音，可试短响。持续循环容易遮掉副驾报点，触发条件仍看[补给讨论](https://github.com/Beijongggg/mc-black/issues/6) |

**混音来源复核。** 地裂声注明引用的[低频 203281](https://freesound.org/people/metrostock99/sounds/203281/)与[挖掘 82722](https://freesound.org/people/prozaciswack/sounds/82722/)均仍标 CC0，前者按编号找到现用作者页。碎石声引用的[岩石 336023](https://freesound.org/people/adamgryu/sounds/336023/)、[落石 389303](https://freesound.org/people/AlanCat/sounds/389303/)和[坠石 202098](https://freesound.org/people/spookymodem/sounds/202098/)也均标 CC0。[另一段山崩](https://freesound.org/people/21100495/sounds/655368/)开头疑似混入远处人声，本轮未列为首选。

## 4　录屏、随包分发与只看参考

| 原件授权 | 录制并发布视频 | 放进模组或素材包 |
| --- | --- | --- |
| [CC0 1.0](https://creativecommons.org/publicdomain/zero/1.0/) | 可剪辑、公开和商用，署名自愿 | 可改编、附原件、再分发。建议保留作者页与下载时的许可记录 |
| [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) 和绳梯可选的 [CC BY 3.0](https://creativecommons.org/licenses/by/3.0/) | 可商用。在片尾或简介列出原名、作者、作品链接、许可链接、改动与原有声明 | 在分发文件中保留相同记录和已有版权、免责、修改说明。避免给这些素材追加限制 |
| [Phosphor 的 MIT](https://github.com/phosphor-icons/core/blob/2b75f3ad12b420c9504ef05df8d2564a28f8500e/LICENSE) | 可用于录制。保守做法是在说明页留许可入口 | 复制 SVG 或转成贴图附带时，把原版权与许可文本一同打包 |
| [Magno · Helicopter v1](https://blockbenchworkshop.com/model/magno/helicopter-v1) | 页面明示 Showcase only，只看造型。未获另行许可前不把模型或预览图剪进成片 | 不提取、不打包。页面能预览不代表能改编 |

署名示例可写成「[Kestrel Rescue Helicopter](https://blockbenchworkshop.com/model/yair/kestrel-rescue-helicopter) · @yair · [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) · 改动按实际填写」。尚未用 Blockbench 或游戏验证机体导入，未做七人实拍。

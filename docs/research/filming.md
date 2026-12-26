# 七人录制、回放和性能工具

对应[同一趟录制复核救援和过门](https://github.com/Beijongggg/mc-black/issues/5)。服务端记录、客户端自定义画面和语音是三类独立的录制来源。

## 26.4.1 能不能回放

**能找到服内回看的同版方案。** [ServerReplay](https://modrinth.com/mod/server-replay) [3.7.0 Beta](https://api.modrinth.com/v2/version/IfTlevHl)（服务端，MIT）可同时跟录多人，也能单独录门前一片区块。录完用 `/replay view` 回看、暂停或变速，观看者暂按离线处理。依赖 Fabric API 和 [Fabric Language Kotlin 1.14.4](https://api.modrinth.com/v2/version/5gm6MHc3)。[作者提醒](https://api.modrinth.com/v2/project/server-replay)，自定义网络包可能不兼容，区块录像还会漏掉自定义首领血条。雾、机载方块和仪表能否重现要逐项对片。

**独立剪辑、导出仍待试。** ServerReplay 写出回放文件，默认 ReplayMod 格式，也能选 Flashback。[ReplayMod 官网](https://www.replaymod.com/download/)只列到 26.3。[Flashback 0.50.0](https://api.modrinth.com/v2/version/x7BfcoDE) 只标 26.4，包内却写着 `>26.3 <26.5`，范围包含 26.4.1。值得拿短片试读，不能据此保证能导出。

## 现场辅助

| 资源 | 怎么用 | 要留意什么 |
| --- | --- | --- |
| [OBS 多轨录音](https://obsproject.com/kb/multiple-audio-track-recording-guide) + [OBS Recording Monitor](https://modrinth.com/mod/obs-recording-monitor) [26.12.21](https://api.modrinth.com/v2/version/jNHluGTU)（MIT） | 一轨混音，另存麦克风和游戏音轨。客户端模组可在忘了开录时提醒 | 需 Fabric API 和 OBS WebSocket。能提示录制状态，收音还得回听 |
| [Camera Utils](https://modrinth.com/mod/camera-utils) [1.1.2 Beta](https://api.modrinth.com/v2/version/pXv7oyAu)（客户端，保留所有权利） | 把镜头留在门边，人仍可操作，拍整机和临时平台一起过门 | 占用这名队员的实时视角。补拍前先留好第一人称素材 |
| [Simple Voice Chat](https://modrinth.com/mod/simple-voice-chat) [2.6.28 Beta](https://api.modrinth.com/v2/version/yAnufIxa)（两端，保留所有权利） | 近距喊话、远距组聊，支持分轨录音 | [服务器](https://dev.modrepo.de/minecraft/voicechat/wiki/server_config)默认 UDP 24454，核对 `allow_recording`。ServerReplay 的 `record_voice_chat` 默认关闭，开启后 [ReplayMod 还需语音插件](https://modrinth.com/mod/server-replay)，服内回看能否听到也待验 |
| [Carpet](https://github.com/gnembon/fabric-carpet/blob/master/src/main/java/carpet/commands/PlayerCommand.java) [26.4.1](https://api.modrinth.com/v2/version/3vL3AIxh)（服务端，MIT） | 用模拟玩家预查座位、换边和过门后是否少人 | [ServerReplay 提醒录制模拟玩家可能异常](https://modrinth.com/mod/server-replay)。七台客户端的延迟、视角和临场配合仍靠真人 |
| [spark](https://spark.lucko.me/docs/Command-Usage) [1.10.203](https://api.modrinth.com/v2/version/oFdLOql0)（GPL-3.0）和 [Lithium](https://modrinth.com/mod/lithium) [0.27.1](https://api.modrinth.com/v2/version/8yeb3Imo)（LGPL-3.0） | 同一路线开关录像作对照。全员卡顿先查服务端 `/spark` 的每刻耗时，单人掉帧看本机帧率和 `/sparkc` | spark 装在要查的一端。若耗时集中在怪物 AI 或方块更新，再对照试装 Lithium。光影与渲染见[黑雾篇](fog.md) |

若要补机体特写，[GeckoLib 5.6](https://api.modrinth.com/v2/version/bIvIVKMZ) 可做[旋翼、舱门并行动画和声音关键帧](https://modrinth.com/mod/geckolib)，[Mson 1.14.1](https://api.modrinth.com/v2/version/l7Q8Gd1A) 适合[从资源包替换实体几何模型](https://modrinth.com/mod/mson)。两者都是需要接入模型的 MIT 开发库，均依赖 Fabric API，前者包内要求至少 0.170.0+26.4.1。

核对于 2026-12-26。除单列的回放编辑器，所列模组均有 Minecraft Java 26.4.1 + Fabric 发行记录。已按版本链接校验 12 个文件的 SHA-512 并只读核对包内声明，含 Flashback 和 [Fabric API 0.170.1](https://api.modrinth.com/v2/version/PBs6hru1)。未安装、试录或七人联测。

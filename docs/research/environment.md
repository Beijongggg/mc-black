# 26.4.1 Fabric 环境交接

2026-12-26 在本机 WSL 核对。[规格 #7](https://github.com/Beijongggg/mc-black/issues/7) 的目标是七人同机。**已经跑通的是 Fabric 官方示例的离线构建和客户端主菜单。** 示例与项目仓库分开，产物 `modid-1.0.0.jar` 只包含示例。专服、七人连接和候选模组组合均未通过实机验证。

## 在同一台机器接手

当前 shell 默认 Java 17。以下命令只在当前终端选择 Java 25。最后一行会进入示例目录，不能用它来验证项目自己的代码。

```bash
export JAVA_HOME="$HOME/.local/jdks/temurin-25.0.5.1+2"
export PATH="$JAVA_HOME/bin:$PATH"
java -version
"$HOME/.local/share/mc-black/check" --offline clean build
```

有项目自己的 Gradle Wrapper 后，在项目根目录使用项目的 `./gradlew`。首次接入新依赖时，本机缓存未必包含它们。不要将示例目录里的构建输出、游戏资源缓存或运行目录复制进仓库。

| 相对 `~/.local/share/mc-black/` 的位置 | 用途和实测范围 |
| --- | --- |
| `fabric-26.4.1/`、`check` | [示例源码快照](https://github.com/FabricMC/fabric-example-mod/tree/3801e90f105ab4b2edecf432240e5fc2c2d5a5fd)。脚本固定本机 JDK、限制三个 Gradle worker。示例的 `run/mods/` 为空 |
| `evidence/offline.log` | `clean build` 成功，8 项任务执行。示例没有测试源，日志明确显示 `test NO-SOURCE` |
| `evidence/client.txt`、`evidence/menu.png` | Xvfb、Vulkan llvmpipe 软件渲染，26.4.1 客户端到主菜单后正常退出。跳过完整资源下载，开发身份未验证 Realms。不能推断硬件帧率、声音覆盖或联机表现 |
| `evidence/server.log`、`fabric-26.4.1/run/eula.txt` | 专服首次启动在 EULA 提示处停止，保留 `eula=false`。Gradle 任务结束不代表服务器已就绪 |
| `candidates-26.4.1/` | [JAR 清单](mods.tsv) 的 `path` 以此目录为根。00 为 Fabric API，其他目录按用途隔开。开发示例已经声明 Fabric API。各组只核对了文件与依赖声明，未试装 |
| `kit/` | [第三方文件清单](assets.tsv) 的 `path` 以此目录为根。原模型在 `source/`，解压转换件与 Pixor 模型在 `model/`。贴图、绳梯、图标和试听件在 `fx/`、`ladder/`、`hud/`、`sfx/` |
| `tools/gltf/`、`tools/ktx/`、`evidence/validation.log` | glTF Transform CLI 4.5.1 与 KTX 4.4.2 用于解压 tevy 模型。WSL Blender 4.3.2 实际导入三件模型。另有 FFmpeg 和 Windows Blockbench，未核验 Blockbench 导入与游戏渲染 |

本机 Loom 的 `assets/objects` 已有符号链接，指向 Windows 上的共享游戏资源缓存。开发示例补充过语言、画面与普通音效文件。清理示例时请保留这份共享缓存。

## 换机器时要找什么

GitHub 保存版本、原始发布入口、校验值和核对结论。下列是本次用过的版本，不要求把已有工程升级到它们。新机器需要另行取得 JDK、构建依赖和游戏文件。

| 项目 | 固定版本或来源 |
| --- | --- |
| Java | [Eclipse Temurin 25.0.5.1+2](https://github.com/adoptium/temurin25-binaries/releases/tag/jdk-25.0.5.1%2B2)，本机使用 Linux x64 HotSpot JDK |
| 游戏和加载器 | [Minecraft Java 26.4.1](https://www.minecraft.net/en-us/article/minecraft-java-edition-26-4-1) · [Fabric Loader 0.20.1](https://meta.fabricmc.net/v2/versions/loader/26.4.1/0.20.1) · [Fabric API 0.170.1+26.4.1](https://modrinth.com/mod/fabric-api/version/PBs6hru1) |
| 构建 | [Loom 1.20.2](https://maven.fabricmc.net/net/fabricmc/fabric-loom/1.20.2/) · [Gradle 9.9.4](https://services.gradle.org/distributions/gradle-9.9.4-bin.zip.sha256) · [Wrapper 校验](https://services.gradle.org/distributions/gradle-9.9.4-wrapper.jar.sha256) |

与上游示例对照时，本机 `gradle.properties` 使用 `minecraft_version=26.4.1`、`loader_version=0.20.1`、`loom_version=1.20.2`、`fabric_api_version=0.170.1+26.4.1`。Gradle JVM 限制为 `-Xmx2G -XX:ActiveProcessorCount=4`。Wrapper 的 `distributionSha256Sum` 为 `b2e9488498a2495d12f499d55c9a16fc48b1961ef051d384e13276e333de9f9b`。

**文件对应关系。** 模组按 `page` 回到具体版本，素材按 `source` 和 `file_or_member` 查找作者原件或压缩包成员。SHA-256 对应清单中该路径的文件。转换后的 GLB、MP3 试听件和作者原始压缩包各自有不同的校验值。分发前请看[许可与原件说明](art.md)及各模组条目。未将第三方二进制、个人路径、游戏缓存或生成稿上传到 GitHub。

# gmnh-addon（GMNH Addon 0.1.0）

GMNH 的**自研 NeoForge Java addon**（modId `gmnh_addon`），补上 KubeJS/Rhino 做不了、或需要稳定/热路径/持久化的事：

> 2027-01-02 起本模块被定为 README 原计划的 **GMNH Core** 的当前最小形态（暂不重命名 modId）：稳定机器/规则、mixin/AT、持久化/网络、渲染与地图钩子、性能敏感逻辑归这一层；KubeJS 只做内容快速迭代。精确基线、升级复验清单、Java/KJS 代码风格与验证门槛见 [../docs/plans/2027-01-02-baseline-tech-stack-and-code-style.md](../docs/plans/2027-01-02-baseline-tech-stack-and-code-style.md) 与 [../AGENTS.md](../AGENTS.md)。**2027-01-03 第一批**迁入黄铜超压熔炉/炉泪精炼塔的实例默认值与 recipe modifier；**第二批**迁入独占蒸汽仓（Java mixin）、结构检测器与高亮 tick、SafeMode bloom 刷新 payload、地图图层按钮对齐，并移除已过期的空储罐拆除保护和 Rhino JavaAdapter hack；**第三批**（`edea66d`）把两台多方块、3 个黄铜蒸汽部件的整机注册、pattern、tooltip、实例工厂、运行时模型生成与 20 个 overlay 跟踪全部迁入 Java，删除 startup 00/03/04/06。自动冒烟脚本 / packwiz 仍未实装，G0/G1 完整实机与机器长流程仍待主创验收。

1. **魔法金属专属探矿模式 `MagicOreMode`**
   - 继承 GTCEu `ProspectorMode`，只匹配 `gtceu:orichalcum / adamant / mithril` 的矿石方块。
   - `OreModeScanMixin` 替换普通 `ProspectorMode.ORE` 的 `scan` 实现（同一实例，仍保留 `mode == ProspectorMode.ORE` 的判定），过滤三种魔法金属。
   - `GTClientCacheMixin` + `FTBChunksRendererMixin` + `JourneymapRendererMixin` 把魔法矿脉挡在普通 `ore_veins` 的发现聊天/缓存/地图（FTB Chunks 与 JourneyMap）之外；普通探矿仪右键矿石、地表岩也看不到魔法矿脉。
   - `09_gmnh_arcane_prospector.js` 的 `ProspectorScannerBehavior` 使用 `MagicOreMode.INSTANCE`。

2. **探矿仪屏幕内的星髓符文**
   - 魔法矿脉占用的 3×3 区块（中心 chunk = 原点 chunk，GT 3 格网格）就是符文格。
   - 探矿屏当前为 7×7 chunk（`ProspectorScannerBehavior(3, 8, …)` → 内部 radius 4；原 5×5），完整包含该 3×3 时，`GmnhRuneOverlay` 在 `ProspectorMapTexture.draw` 末尾画模板连线；节点按已扫描 chunk 逐个点亮，模板节点齐全时显示完整符文。`GmnhRuneOverlay` 按 `chunkRadius` 动态适配，不写死 5×5。
   - 玩家用魔法探矿仪扫完该 3×3 全部 9 个 chunk 且存在魔法矿 → 服务端解锁并写入世界存档 `data/gmnh_star_runes_v2.dat`（`GmnhRuneData`）→ 客户端保留约 2.6 秒完整符文庆祝，之后屏幕内消失。
   - 解锁后经 `GmnhMapSyncPayload` 同步，FTB Chunks 大地图/小地图在该 3×3 中心显示符文图标（`GmnhRuneMapIcon`，复用 `textures/map/rune_0..7.png`）。
   - 8 模板位掩码沿用旧版：186/495/341/471/79/484/463/455；模板由中心 chunk 坐标确定性哈希分配（`RuneTemplates`）。玩家扫描进度存 `ServerPlayer.getPersistentData()` → `gmnh_magic_v2`。
   - 旧 KubeJS 9-bit 聊天进度脚本（`gmnh_star_runes.js` / `gmnh_star_runes_client.js`）已删除。

3. **普通 GT 矿脉规整显示 + 魔法矿脉独立图层（2027-01-03 更新）**
   - `GmnhOreVeinIcon extends OreVeinIcon`（`FTBChunksRendererMixin` 接管 `addMarker` 后写入 `oreElements`）：
     - 每个 `(维度, originChunk.x, originChunk.z)` cell 只保留含量最高的一条普通矿脉（`GmnhOreIconIndex`）；含量分数优先比较矿物权重最大值、再比较总权重（`score = maxWeight*1_000_000 + min(totalWeight,999_999)`）；后来发现更高分时先从 `oreElements` 移除旧 entry 再放新图标，低分/同分不会产生第二个图标；`removeMarker`/`clear` 同步清索引；per-player 的 `readDimFile` 也走同一 `addMarker` 路径。
     - `getPos` = 原点 chunk（3×3 中心）的方块中心，并按 `GmnhMapLayout` 与同格可见图标横向排开；
     - `getIconScale` = 大地图 `oreIconSize / 8`，小地图 2.0；
     - `draw` 只画含量最高的矿物（`VeinGenerator.getAllMaterials()` 已按权重降序；取第一个）；仅大地图画 border，小地图直接画 raw-ore（否则在缩放 pose 的 1×1 逻辑单位里旧 border 厚度 2 会盖住图标）；
     - `addTooltip` 标题后列出 3×3 矿脉内全部矿物种类（去重）。
   - 魔法金属矿脉由 `MagicOreMode` 扫描发现，按玩家持久化记录；FTB Chunks 单独图层显示：
     - 独立客户端配置 `gmnh_addon-client.toml` 的 `show_magic_veins`；
     - `LargeMapScreenMixin` 在 GTCEu 的 3 个地图按钮下方加一个独立按钮（不注册进 GTCEu `ButtonState`，所以不会和 `ore_veins` 互斥）；
     - `GmnhMagicVeinIcon` 在 3×3 中心画含量最高的魔法金属图标，悬浮列出各金属探测计数；`GmnhRuneMapIcon` 画已解锁符文。
   - **同格横向紧邻（`GmnhMapLayout`）**：同一 cell 的可见图标按 `普通矿脉 → 魔法矿脉 → 符文` 顺序排成一行并居中；只有一个可见时偏移 0。大地图按世界宽度 ore/magic 16 blocks、rune 20 blocks、间隙 2 blocks（与 zoom 同比例缩放，因此任意大地图缩放不重叠）；只统计 `ore_veins` 已开启且未隐藏的 winner、`show_magic_veins` 开启时的 magic/rune；关闭任一层会自动重排。位置只是显示偏移，逻辑 cell 中心、hover/tooltip、解锁判定不变。
   - 客户端 map 图标列表按同步快照缓存；`GmnhMapLayout` 的魔法 cell 集合按 `GmnhClientState.version()` 缓存，避免小地图每帧全表扫描/新建对象。

4. **JourneyMap 小地图矿脉标记修复（2027-01-03）**
   - 本实例的可见小地图是 **JourneyMap**（`ftbchunks-client.snbt` 的 `minimap.enabled=false`；JourneyMap config enabled=true），不是 FTB Chunks minimap。之前只改 FTB `GmnhOreVeinIcon.draw`，没有修到真正的小地图。
   - GTCEu `JourneymapRenderer.createMarker` 原先用 `oreVein.center()` 当标记位置 → 不在 3×3 中心；`createOreImage` 把 `TextureAtlasSprite.getPixelRGBA` 的 ABGR 当 RGBA 乘材质色 → 通道/alpha 错位，只显示红色外轮廓。`JourneymapRendererMixin` 将 `createMarker` 内的 `center()` redirect 到 `originChunk.getMiddleBlockPosition(center.y)`，把 `createOreImage(oreVein)` redirect 到 `GmnhJourneyMapIcons`（统一 ABGR 乘法 + secondary 混合，按材质缓存 `NativeImage`，输出正常彩色 raw-ore 图标）。
   - `GmnhJourneyMapIndex` + `JourneymapRendererMixin` 同样按 3×3 cell 归并（先删旧 overlay 再加新），`removeMarker`/`clear` 同步清理；魔法矿脉不进入普通 JourneyMap 图层。
   - 需要 JourneyMap 的 GTCEu 叠加层开启才能看到矿脉标记：本实例 `journeymap/config/6.0/addons/addon.gtceu.config` 的 `ore_veins.value` 已设为 `true`（原为 `false`，为了复现该问题而开启；该文件在实例配置，不在仓库内）。
   - 另外仍修好 FTB Chunks minimap 分支（若以后启用 FTB minimap）：小地图不画 border、矿脉 scale 2.0、符文 1.5；FTB 大地图保持原 border/scale。

5. **P2 第一批稳定机器规则 KJS → Java（2027-01-03）**
   - 新增 `GmnhMachineRules`：`createBrassOverpressureFurnace`（setMaxParallels(4)）、`brassOverpressureFurnaceModifier`（GTCEu 蒸汽并行修正 → EUt×0.5 → 按 `parallels` 每份独立 25% 掷骰；成功 n 份追加 `gmnh:raw_grace_ore` n 个、`chance==maxChance` 的必出 Content，0 份不追加）；`createGraceRefiningTower`（setMaxParallels(1)）、`graceRefiningTowerModifier`（读可重复层 `getActualRepeats()` 得到 2..5 层 → setMaxParallels(clamp(layers-1,1,4)) → GTCEu 蒸汽并行修正 → EUt×0.5）。
   - `03_gmnh_brass_overpressure_furnace.js` / `04_gmnh_grace_refining.js` 已删除重复的规则函数/常量，仅保留机器注册、pattern、tooltip、模型与配方内容；`instanceFactory`/`recipeModifier` 改调 `gmnh.addon.GmnhMachineRules`。行为与迁移前逐行等价。

6. **蒸汽输入仓独占改由 Java mixin 统一处理（2027-01-03 第二批）**
   - 新增 `SteamHatchSharingMixin`：注入 `MultiblockPartMachine.canShared(...)` HEAD，凡 `this instanceof SteamHatchPartMachine` 返回 `false`。覆盖原版 `gtceu:steam_input_hatch` 与 `gmnh:gmnh_brass_steam_input_hatch`（之前 KJS 的 postInit supplier 替换从未生效，原版仓仍可共享）。输入/输出总线仍为 `SteamItemBusPartMachine`，不受影响。
   - `06_gmnh_brass_steam_parts.js` 删除整套手写 Rhino `JavaAdapter.execIdCall` 匿名子类 hack，直接 `new SteamHatchPartMachine(info)`；同时清理参考已删除脚本/7.0.2 旧行为的过时注释。蒸汽仓注册与模型 builder 暂留 KJS。
   - 实测（临时 probe，用完已删）：旧区 7 个多方块部件中 4 个 `SteamHatchPartMachine` 全部 `canShared=false`，3 个 `SteamItemBusPartMachine` 全部 `canShared=true`。

7. **结构检测器 + 高亮 tick 迁到 Java（2027-01-03 第二批）**
   - 新增 `GmnhStructureDetector`（NeoForge `PlayerInteractEvent.RightClickBlock`，两端取消右键，服务端 `checkDefaultStructurePattern()`、`PatternError`/`BlockMatchingError`/`PartAbilityError` 读取与聊天提示）和 `GmnhStructureHighlights`（按 `(维度, BlockPos)` 的 HashMap；仅存在高亮时遍历；100 tick 寿命、每 2 tick 粒子边框、同位置右键刷新；无全局 JS 数组、无每帧新建列表）。
   - 删除 181 行 KJS `server_scripts/gmnh_structure_detector.js`（含 `ServerEvents.tick` 全局 `sdHighlights`）。`07_gmnh_structure_detector.js` 仍只注册道具/提示。
   - 实测：临时 probe 调用 `GmnhStructureHighlights.add(level,pos)` 后服务端持续 tick 无异常；右键 UI/粒子观感待主创实机确认。

8. **SafeMode bloom 残留刷新迁到 Java（2027-01-03 第二批）**
   - 新增 `GmnhBloomRefresh`（`BlockEvent.BreakEvent` → `PacketDistributor.sendToPlayer`）、`GmnhBloomRefreshPayload`（`gmnh_addon:bloom_refresh`）、`GmnhBloomRefreshClient`（清 `BloomRenderer.SafeMode.BLOOM_BUFFERS` 并 close，清 builders/byte buffers/sort states，`setSectionDirty`）。
   - 删除 KJS `gmnh_bloom_refresh_signal.js` / `gmnh_bloom_refresh.js`（不再使用 KubeJS data channel）。8.0 快照源码仍包含 SafeMode 缓存，workaround 保留；破坏方块后的 bloom 视觉回归待主创。

9. **地图按钮状态对齐迁到 Java + 小收尾（2027-01-03 第二批）**
   - `GmnhClientBootstrap` 注册一次性 `ClientTickEvent.Post`，等 `Layers.allKeys()` 非空后同步 `ButtonState.Button.enabled = FTBChunksOptions.showLayer(name)`；删除 `gmnh_map_layers_client.js`。
   - `GmnhJourneyMapIcons.clear()` 由 `JourneymapRendererMixin.clear` 调用（释放按材质缓存的 NativeImage）；`playerAccepts` 改用 `GTCEu.MOD_ID`。

10. **移除已过期的空储罐拆除保护（2027-01-03 第二批）**
    - 删除 `client_scripts/gmnh_tank_break_guard.js`：它针对 GTCEu 7.0.2 `QuantumTankMachine.saveCustomPersistedData → FluidStack.save` 空栈崩溃；锁定的 8.0 快照改用 `@SaveField` + `SyncDataHolder`（字段序列化异常会记日志而非崩溃），旧脚本只会继续阻止左键拆空罐并显示过期 7.0.2 提示。实机空罐拆除回归待主创。

11. **整机注册 / pattern / 模型生成迁 Java（2027-01-03 第三批 `edea66d`）**
    - 新增 `GmnhMachines`：用 `GTRegistration.REGISTRATE`（仍为 gtceu: 命名空间，ID 不变）注册 `gmnh_grace_refining` 配方类型、`gtceu:gmnh_brass_overpressure_furnace`、`gtceu:hp_gmnh_grace_refining_tower`、`gtceu:hp_gmnh_brass_steam_{input_bus,output_bus,input_hatch}`。pattern 与模型参数逐项对齐原 KJS：黄铜炉 3 层切片、Y_AXIS、H 接受 facing=UP 的四种 upwards_facing；塔 `sliceRepeatable(0,3)`、NON_Y_AXIS；部件 RotationState.ALL、tier 1、VENT_DIRECTION=BACK、IS_FORMED、无 RECIPE_LOGIC_STATUS、固定 gmnh 黄铜模型 + bottom/top/side replaceable。
    - 规则调用仍走 `GmnhMachineRules`；黄铜炉 `electric_furnace` + `addOutputLimit(ItemRecipeCapability.CAP,2)`，塔 `gmnh_grace_refining` + `alwaysTryModifyRecipe(true)`；原 KJS 文件 03/04/06 共 279 行删除。
    - 新增 `GmnhMachineModels` + `GTDynamicResourcePackMixin`：在 GT 动态资源包构造 RETURN（一参构造委托到两参构造）时，对 5 个 Java builder 复用 GTCEu 的 `GTMachineModels.createMachineModel(...)` / `RuntimeBlockstateProvider.INSTANCE` 生成 blockstate/model；同时把原 `00_gmnh_overlay_tracking.js` 的 20 个 `RuntimeExistingFileHelper.INSTANCE.trackGenerated(...)` 调进 Java 并删除该 45 行脚本。
    - `gmnh-modpack/kubejs/client_scripts/gmnh_machine_lang.js` 只负责 5 个机器显示名的 zh_cn/en_us 本地化（不承载逻辑）；新增缺失的 `gmnh_brass_overpressure_furnace` item model（parent `gtceu:block/machine/gmnh_brass_overpressure_furnace`）。原模型/贴图文件、配方 JSON、标签、任务物品 ID 均不变。
    - 当前 GMNH KJS：startup 6 个（02/05/07/08/09/10：物品/方块/材质/道具内容注册）、client 1 个 GMNH 脚本（仅 `gmnh_machine_lang.js`，另有 KJS 自带 main.js）、server 2 个（矿脉数值 `gmnh_magic_veins.js`、配方删改 `gmnh_g1_recipes.js`）。无机器注册、pattern、tick、网络、状态或渲染逻辑留在 KJS。

## 构建 / 安装

```powershell
# 编译并打包到 gmnh-addon\build\gmnh-addon-0.1.0.jar（需要 JDK 21 javac/jar）
pwsh -File gmnh-addon\build.ps1

# 同时拷贝到整合包 addon 目录和实例 mods 目录
pwsh -File gmnh-addon\build.ps1 -DeployToPack -Install
```

默认路径：实例 `D:\Game\PCL\.minecraft\versions\GMNH-1.21.1`、libraries `D:\Game\PCL\.minecraft\libraries`；
可用 `-Instance` / `-Libs` 覆盖。依赖版本：NeoForge 21.1.268、GTCEu 1.21.1-8.0.0-SNAPSHOT、FTB Chunks 2101.1.25、FTB Library 2101.1.41、JourneyMap 1.21.1-6.0.11（API 2.0.0）。
构建脚本会把 GTCEu jar 的 `META-INF/jarjar/*`（ModularUI、Registrate、Configuration）和 JourneyMap jar 的 `META-INF/jarjar/*`（API v2、common-networking、pngj）解到 `build/jarjar` 作为编译依赖。**build.ps1 必须保持纯 ASCII**（Windows PowerShell 对无 BOM 的中文注释可能吞换行，导致解析异常）。
最终 jar 提交在 [`gmnh-modpack/addon/gmnh-addon-0.1.0.jar`](../gmnh-modpack/addon/gmnh-addon-0.1.0.jar)，实例 `mods\gmnh-addon-0.1.0.jar` 由同一文件拷贝而来。它是第一方 addon，**不写入**第三方 `mods.lock.json`（锁文件仍是 21 个第三方 mod）。

## 结构 / 关键实现

| 文件 | 作用 |
|---|---|
| `src/main/java/gmnh/addon/MagicOreMode.java` | 魔法矿探矿模式（只扫三种魔法矿；`getItemIcon`/颜色/序列化/排序提示） |
| `src/main/java/gmnh/addon/GmnhOreFilter.java` | 普通 ORE 的过滤版 scan（仍返回非魔法矿 + blockstate 兜底） |
| `src/main/java/gmnh/addon/GmnhMagicTracker.java` | 服务端扫描进度、解锁、玩家 NBT、聊天提示、网络同步；含 `probeScan` 冒烟辅助 |
| `src/main/java/gmnh/addon/GmnhRuneData.java` | 世界级 `SavedData`（解锁集合） |
| `src/main/java/gmnh/addon/GmnhRuneOverlay.java` | 探矿屏符文连线绘制（部分节点/完整符文/庆祝态） |
| `src/main/java/gmnh/addon/GmnhOreVeinIcon.java` / `GmnhMagicVeinIcon.java` / `GmnhRuneMapIcon.java` | 三类自定义 FTB `MapIcon` |
| `src/main/java/gmnh/addon/GmnhOreIconIndex.java` / `GmnhJourneyMapIndex.java` | 普通 GT 矿脉按 3×3 cell 的 winner 索引（FTB `oreElements` / JourneyMap markers） |
| `src/main/java/gmnh/addon/GmnhMapLayout.java` | 同 cell 可见图标横向排开的位置计算（ore → magic → rune） |
| `src/main/java/gmnh/addon/GmnhMapDraw.java` | raw-ore 图标绘制（border 可由调用方关闭，小地图不画 border） |
| `src/main/java/gmnh/addon/GmnhJourneyMapIcons.java` | JourneyMap 正确 ABGR 的 raw-ore `NativeImage`（按材质缓存） |
| `src/main/java/gmnh/addon/GmnhMachineRules.java` | 黄铜超压熔炉/炉泪精炼塔的稳定 Java 规则（实例默认值、并行、概率副产、蒸汽 EUt 修正） |
| `src/main/java/gmnh/addon/GmnhMachines.java` | 两台多方块 + 3 个黄铜蒸汽部件的 Java 注册、pattern、配方类型、tooltip/模型 builder |
| `src/main/java/gmnh/addon/GmnhMachineModels.java` | Java 机器的运行时模型生成（GTMachineModels/RuntimeBlockstateProvider）与 20 个 overlay 纹理 track |
| `src/main/java/gmnh/addon/GmnhStructureDetector.java` / `GmnhStructureHighlights.java` | 结构检测器右键逻辑 + 高亮状态/tick/粒子（从 KJS 迁入） |
| `src/main/java/gmnh/addon/GmnhBloomRefresh.java` / `GmnhBloomRefreshPayload.java` / `GmnhBloomRefreshClient.java` | SafeMode bloom 残留刷新：服务端事件 → payload → 客户端清 section 缓存 |
| `src/main/java/gmnh/addon/GmnhOreVeinFactory.java` | KubeJS 建矿脉时绕过 Rhino 重载歧义的 Java 配置入口 |
| `src/main/java/gmnh/addon/mixin/` | `OreModeScanMixin`、`ProspectorMapHandlerMixin`、`ProspectorMapTextureMixin`、`LargeMapScreenMixin`、`FTBChunksRendererMixin`、`GTClientCacheMixin`、`JourneymapRendererMixin`、`SteamHatchSharingMixin`、`GTDynamicResourcePackMixin` |
| `src/main/java-stub/.../ProspectorMode.java` | **仅编译用 stub**，不打包。真实构造器包级私有 |
| `src/main/resources/META-INF/accesstransformer.cfg` | 运行时把 `ProspectorMode(String,int)` 构造器放宽为 public |
| `src/main/resources/gmnh_addon.mixins.json` | 9 个 mixin 配置（client 4 个 + common 5 个） |

### 为什么有 stub + AT

`ProspectorMode` 构造器是包级私有、抽象方法很多，KubeJS 无法在运行时扩展。addon 通过 `META-INF/accesstransformer.cfg` 把构造器放宽为 public；
但 `javac` 不读取运行时 AT，所以 `build.ps1` 先把 `src/main/java-stub` 里同签名、构造器 public 的 `ProspectorMode` 编到 `build/stub-classes`，
并把它放在编译 classpath 最前。**stub 不进入 jar**。依赖的 GTCEu 类方法签名按当前锁定源码核实（`gtceu_8_sources.jar`）。

## 排查记录（2027-01-02）

- **旧矿脉注册从未生效**：GTCEu 8.0 的 `ore_vein` 是 data pack registry，`GTCEuStartupEvents.registry('gtceu:ore_vein', …)` 不触发（startup 0 errors 但注册表 0 条）。正确写法是
  `server_scripts/gmnh_magic_veins.js` 里的 `ServerEvents.registry('gtceu:ore_vein', event => event.create(...))`（KubeJS 的 data pack registry 事件）。改完 `/reload` 不够，需要重启让 registry 重新加载。
- **StandardVeinGenerator.withMaterial 的 codec bug**：8.0.0-SNAPSHOT 的 `CODEC_SEPARATE` 编码会读 `ext.block.get()`，而 `withMaterial` 没填 block supplier → `NullPointerException: ext.block is null`。另外实测 cluster 40–44 的 Standard 生成器只在原点约 2×2 chunk 内成矿。
- **改为 veinedVeinGenerator**（GT 铜/铁同款，8.0 内置矿脉用的就是它）：`radius = clusterSize/2`（块），cluster 42–44 / density 1.0 / richness 同铜铁，实际生成跨满 3×3 区块（冒烟日志 24×24 chunk 区域 21 条魔法脉；多数格 9/9 chunk 有矿）。
- **Rhino 重载歧义**：`veinedVeinGenerator` 的 `oreBlock(Material,int)` / `oreBlock(BlockState,int)` 以及 `VeinBlockDefinition` 构造器在 Rhino 里都报 ambiguous（即使传 Material 或 BlockState）。改由 Java `GmnhOreVeinFactory.configureVeined(g, name)` 设置。
- **普通 ORE 过滤已验证**：冒烟 `GmnhOreFilter.countMagicViaOreMode` 对真实魔法矿 chunk 返回 0；普通探矿屏侧栏只列非魔法矿。
- **客户端验证**：获得 `gmnh:arcane_prospector` 后右键打开同款 ModularUI；在刚生成的魔法矿脉中心格打开屏幕 → 自动扫描 25 chunk → 解锁符文日志；已解锁格再次打开屏幕，符文隐藏；FTB 大地图正常打开、左侧新增独立符文按钮、无 addon 报错。
- 测试存档被冒烟写入（2027-01-02 时为 21/27；2027-01-03 最终登录读回 **23 个已解锁符文 / 29 条已发现魔法脉**，都在远区块 300–600 附近；玩家 2027-01-03 冒烟时位于 `180 120 -184` 附近，曾传送到 `7580 120 7510` 看符文相邻显示）。

### 需主创实机确认的观感项（AI 不擅长）

- 未解锁 / 刚解锁时屏幕内符文连线、节点、2.6 秒庆祝的视觉效果与大小/颜色；
- 普通矿脉新图标是否在 3×3 正中、只显示含量最高矿物、悬浮列出全部矿物；
- 魔法图层按钮的位置、图标、开/关工具条，以及魔法矿脉/符文标记在小地图与大地图上的观感；
- 长线游玩：新世界找魔法矿脉 → 开屏扫描 → 看到符文 → 解锁 → 地图标记出现的完整体验（当前冒烟用远区块 + 脚本模拟/实开屏幕，非正式新世界开局）。

## 2027-01-03 冒烟记录（显示层修复 + P2 首批规则迁移）

- **最终构建**：`gmnh-addon\build\gmnh-addon-0.1.0.jar` = 70,930 bytes，SHA-256 `C4F647156A04EAA38A30AE9304140D95EEBA8980ED4E41C8D07FC1633262E3BB`；build / `gmnh-modpack/addon` / 实例 `mods` 三处一致。`build.ps1 -DeployToPack -Install` 成功，JourneyMap API jarjar 也进入编译 classpath。
- **启动**：KubeJS startup `Loaded 10/10 ... 0 errors and 0 warnings`；client `Loaded 4/4 ... 0 errors and 0 warnings`；server `Loaded 4/4 ... 0 errors and 0 warnings`；addon `initialized`、`client map hooks registered`；日志无 `InvalidInjection`/addon error。3 条魔法矿脉注册日志（orichalcum/adamant/mithril）正常；`Found 38,023 recipes (skipped 37)`，`0 failed recipes`。
- **登录回归**：`map sync (login) ... runes=23 magicVeins=29`；旧存档 per-player 缓存读回时自动走归并，日志连续出现 FTB 与 JourneyMap 的 winner 替换：
  - `ore icon replace cell=(12,-12) old=ore_veins@[198,14,-184] new=ore_veins@[198,-20,-192] score=3000006->5000011`；`journey ore icon replace ...` 同格同样替换；
  - `cell=(15,-9) 3000008->5000010`、`cell=(9,-12) 3000006->4000006` 同样只保留一个 winner。
- **JourneyMap 小地图**：把实例 JourneyMap GT addon 的 `ore_veins` 打开后复现“红色外轮廓”；修复后同位置（玩家 `180 120 -184`，目标 cell origin `(12,-12)` 中心 `x=200.5,z=-183.5`）小地图在玩家正东 20 blocks 处显示正常的灰/橙色 raw-ore 图标（不再是红轮廓，位置回到 3×3 中心）。`ore_veins` 实例配置现保持开启。
- **FTB 大地图**：玩家 `7580 120 7510` 打开 M，旧档符文格 `(474,468)` 附近可见符文/魔法矿脉同行横向相邻，无堆叠（截图核对了行内图标）；普通 GT 矿在 `(12,-12)` 只显示 winner 一个图标。
- **待主创实机验收**：JourneyMap 放大/缩小/旋转/开关 `ore_veins`；FTB 大地图开关 `ore_veins`/魔法图层后的重排与 hover/tooltip；黄铜超压熔炉与炉泪精炼塔实际运行（4 并行/概率副产 25% 每份独立、2..5 层→1..4 并行、蒸汽耗量）——AI 本轮只完成构建/启动/日志/位置截图级冒烟，机器规则是逐行等价迁移，未跑长流程产线。

## 2027-01-03 第二批迁移 / 兼容清理（分任务提交）

- **提交**：`440b27d` 删除过期空储罐保护；`d261d52` 蒸汽仓独占 Java mixin + 移除 Rhino JavaAdapter；`e6fd2e3` 结构检测器/高亮 tick Java 化；`fdc1888` bloom 刷新 Java payload；`f39b5c3` 地图按钮对齐 Java + 图标缓存清理。
- **最终构建**：`gmnh-addon-0.1.0.jar` = **84,136 bytes**，SHA-256 `9979CF5F2A60376E8143EF825F243C7737B4D66670EF54DAC28D835BBCBB6A1C`；build / `gmnh-modpack/addon` / 实例 `mods` 三处一致。8 个 mixin（common 5 + client 3）。
- **最终干净启动**（临时 `zz_gmnh_probe.js` 已删除）：KubeJS startup `10/10` 0 errors/0 warnings；client `1/1`（仅 KubeJS 自带 `main.js`，GMNH 已无 client_scripts）；server `2/2`（`gmnh_g1_recipes.js` + `gmnh_magic_veins.js`，0 errors/0 warnings）；addon `initialized`、`client map hooks registered`、`layer buttons synced: 2`；无 InvalidInjection / addon error / warn；3 条魔法矿脉注册；`Found 38,023 recipes (skipped 37)`、`0 failed recipes`。
- **独占蒸汽仓实测**（临时 probe，已删）：旧区 `21,97,18`、`21,97,22`、`23,97,18`、`23,97,22` 四个 `SteamHatchPartMachine` 全部 `canShared=false`；同区 `21,97,20`、`22,97,20`、`23,97,20` 三个 `SteamItemBusPartMachine` 全部 `canShared=true`。确认 mixin 同时覆盖原版与黄铜蒸汽输入仓且不影响总线。
- **高亮管理器实测**：临时 probe 调 `GmnhStructureHighlights.add(level,(21,97,21))` 后持续服务端 tick 无异常（5 秒生命周期/粒子观感待主创看）。
- **待主创实机验收**：结构检测器右键未成型控制器（消息/取消机器 UI/粒子边框）；空量子或创造储罐直接拆除确认不再崩溃（旧 guard 已移除；GTCEu 8.0 存档已改 `@SaveField`）；破坏 emissive 方块后的 SafeMode bloom 残留观感（Java payload 是否等价修复）；地图按钮初始 enabled 状态与 JourneyMap/FTB 开关。
- **仍留 KJS（内容/注册/模型胶水，不是 tick/网络/渲染/状态）**：startup 的 00/02/03/04/05/06/07/08/09/10（机器注册/pattern/tooltip/模型 builder、道具/方块/材质内容），server 的 `gmnh_magic_veins.js`（矿脉内容数值）与 `gmnh_g1_recipes.js`（配方删改）。`03/04` 整机注册与 pattern 全迁 Java、`00` overlay tracking 的移除仍是后续工作；不新建 `gmnh-core` 空壳工程。

## 2027-01-03 第三批：整机注册 / pattern / 模型生成迁 Java（`edea66d`）

- **新增 Java 注册**：`GmnhMachines` 用 `GTRegistration.REGISTRATE` 注册 `gmnh_grace_refining` recipeType、`gtceu:gmnh_brass_overpressure_furnace`、`gtceu:hp_gmnh_grace_refining_tower`、三个 `gtceu:hp_gmnh_brass_steam_*` 部件；所有原 ID/命名空间/pattern（含黄铜炉 confronting=UP 四向上朝向、塔 sliceRepeatable 0..3）/rotation/tooltip/model/规则调用逐项对齐 KJS。`03`/`04`/`06` 三个 KJS 启动脚本共 279 行删除。
- **运行时模型生成**：`GmnhMachineModels` + `GTDynamicResourcePackMixin`（client）在 GT 动态资源包构造 RETURN 对 5 个 Java builder 调 `GTMachineModels.createMachineModel(...)` + `RuntimeBlockstateProvider.INSTANCE`，并在 Java 里 track 20 个 gmnh overlay 纹理（取代 `00_gmnh_overlay_tracking.js`，该 45 行脚本已删）。日志：`generated runtime models for 5 Java machines`、`tracked 20 gmnh overlay textures`。
- **本地化/资源**：`kubejs/client_scripts/gmnh_machine_lang.js` 只保留 5 个机器显示名的 `ClientEvents.lang`（zh_cn/en_us，内容层）；新增 `kubejs/assets/gtceu/models/item/gmnh_brass_overpressure_furnace.json`（parent `gtceu:block/machine/gmnh_brass_overpressure_furnace`，原缺失的 item model）。其余 item/block 贴图/模型/配方/标签/任务 ID 均未变。
- **最终构建**：`gmnh-addon-0.1.0.jar` = **95,169 bytes**，SHA-256 `2396AA43BD71060519E838AA405A1B0CCB419F1CB6C49446BC2B7FD295AF7F6A`；build / pack / 实例三处一致。9 个 mixin（common 5 + client 4）。
- **最终干净启动**：KubeJS startup `6/6`、client `2/2`（GMNH 只剩语言 `gmnh_machine_lang.js` + KJS 自带 `main.js`）、server `2/2`，全部 0 errors / 0 warnings；addon `machines registered (Java): 2 multiblocks + 3 steam parts, recipe type gmnh_grace_refining`、`initialized`、`tracked 20 ...`、`generated runtime models for 5 Java machines`、`client map hooks registered`、`layer buttons synced: 2`；无 InvalidInjection/addon error；3 条魔法矿脉注册；`Found 38,023 recipes (skipped 37)`、`0 failed recipes`；登录 `map sync (login) ... runes=48 magicVeins=58`（主创验收后存档当前计数）。
- **少量 CUA 核对**：玩家在 `26 37 105` 附近截图可见黄铜超压熔炉、炉泪精炼塔、黄铜蒸汽部件仍正常渲染（模型/overlay 未丢失）。
- **剩余 KJS（全部为内容/本地化）**：startup `02/05/07/08/09/10`（物品/方块/材质/道具注册）、client `gmnh_machine_lang.js`（名称本地化）、server `gmnh_magic_veins.js`（矿脉数值）与 `gmnh_g1_recipes.js`（配方删改）。无机器注册/pattern/tick/网络/状态/渲染钩子。**待主创实机验收**：Java 注册后机器成型/朝向/模型贴图、黄铜炉/炉泪塔真实运行与配方类型 GUI；前两批空罐/结构检测器/bloom/地图按钮等实机项；自动冒烟 CI/packwiz 仍未实装。

### 机器名汉化修复（2027-01-03）

- **根因**：`gmnh_machine_lang.js` 初版用了 `ClientEvents.lang` 的两参 `event.add(key, value)`；KubeJS 该重载把命名空间硬编码为 `minecraft`（javap：`add(String,String)` → `add("minecraft", key, value)`），而 5 个机器名键属于 `gtceu` 命名空间 → 游戏里查不到中文名。
- **修复**：改用三参 `event.add('gtceu', key, value)`（zh_cn / en_us 各 5 个键）。临时客户端 probe（`zz_gmnh_lang_probe.js`，用后已删）实测 `Component.translatable(...).getString()` 输出：`block.gtceu.gmnh_brass_overpressure_furnace => 黄铜超压熔炉`、`block.gtceu.hp_gmnh_grace_refining_tower => 炉泪精炼塔`、`block.gtceu.hp_gmnh_brass_steam_input_bus => 黄铜蒸汽输入总线`、`block.gtceu.hp_gmnh_brass_steam_output_bus => 黄铜蒸汽输出总线`、`block.gtceu.hp_gmnh_brass_steam_input_hatch => 黄铜蒸汽输入仓`。
- **最终干净重启**（probe 已删）：KubeJS startup 6/6、client 2/2、server 2/2 全部 0 errors/0 warnings；jar 不变（95,169 bytes，SHA-256 `2396AA43BD71060519E838AA405A1B0CCB419F1CB6C49446BC2B7FD295AF7F6A`）。

## 2027-01-03 修复：星髓符文异常计入（溢出矿误当相邻矿脉）

- **根因**：魔法矿 `VeinedVeinGenerator`（cluster 44 → 半径 22）圆心 `vein.center()` 可偏离 origin chunk 中心 ±12 格；边缘会越过 3×3 cell 边界。旧 `MagicOreMode.scan` 把溢出矿也写入探测结果/计数，`GmnhMagicTracker.onChunkScanned` 又把任何“有魔法矿的 chunk 所属 cell”当成魔法矿脉；全扫 9 chunk 后相邻伪格也解锁符文。普通 GT 矿脉不是原因；GT `gtceu_ore_vein_cache.dat` 证实玩家所在 `(-21,-18)` 是真实 `gmnh:orichalcum_vein`（center `-320,21,-276`），而 `(-24,-18)`、`(-21,-24)`、`(-18,-18)` 是邻脉边缘溢出（5 / 323 / 26 个矿）而非真实矿脉格。
- **修复**：新增 `GmnhMagicVeinIndex`，用 GT 服务端 `ServerCache` 的持久化矿脉元数据判断 `originChunk == cell && isMagicVein`（32 格半径覆盖圆心偏移）。`MagicOreMode.scan` 对非真实 magic-vein cell 提前返回（该 chunk 的魔法矿不显示、不计数、不登记）；`GmnhMagicTracker.onChunkScanned` 同样校验；`GmnhRuneData.retainValid` + `pruneInvalidData`（login/respawn）清理旧污染：移除无真实魔法矿脉的已解锁符文、零计数格与伪正计数格，保留真实进度。
- **实测**：临时 server probe（已删）溢出 chunk `(-20,-24)`/`(-25,-18)` 计数 `0,0,0`；真实格 `(-18,-24)` 的 `(-19,-24)` chunk 仍计 390 个 adamant。登录清理：`pruned invalid rune data player=wangzaicolor removedRunes=19 removedCells=270`（53→34 个解锁符文、305→35 个扫描格；34 个保留解锁格全部对应真实魔法矿脉）。清理前后的数据已备份到 `.tmp_ref/backup_before_rune_fix_20270102_1818`（仅本地排查用，不入库）。
- **构建/启动**：jar 97,448 bytes，SHA-256 `D40FA076B7440AEBD6B55688A04E66E31F7F6A1D24B9E6A30383A91B55F8BE0D`；build/pack/实例一致。干净重启（probe 已删）KubeJS startup 6/6、client 2/2、server 2/2 全 0 errors/0 warnings；无 InvalidInjection/addon error；机器注册/模型/overlay/recipes 日志保持正常。**待主创**：在新位置重开探矿屏确认伪符文碎线消失、真实矿脉仍正常显示/解锁；旧存档已自动清理（下次正常存盘后写入磁盘）。

## 2027-01-03 星髓符文发现限制（区域唯一 + 矿脉规模概率）

- **区域唯一**：新增 `GmnhRuneRules.hasNearbyUnlockedRune`；世界 `GmnhRuneData.unlocked` 中已有任一符文格与目标 cell 中心格坐标欧氏距离 **< 9 chunks（144 格）** 时，本格不会生成新符文；需离开至少 9 chunks 再探索另一个矿脉。同位置已解锁直接跳过。
- **矿脉规模决定成功率**：9 chunk 全部扫描且 total>0 时，`chanceFor(total)=1500 + clamp(total,0,2800)*7000/2800`（万分比：极小矿 15%，≥2800 个矿封顶 85%，total=0→0）；`rollFor(ox,oz)` 是独立于模板的坐标确定性哈希 roll(0..9999)；`evaluate = hasNearby? TOO_CLOSE : (roll<chance ? UNLOCK : TOO_WEAK)`。每个 cell 只在 9 chunk 首次齐全时评估一次；失败/过近保留矿脉探测记录但不写解锁表，提示分别“附近的星髓符文已经苏醒…至少间隔 9 区块”与“星髓过于稀薄，未能凝聚出符文”，并写日志 `[GMNH Addon] rune blocked (...)`。
- **客户端**：`GmnhRuneOverlay` 对“9 chunk 全扫但仍未解锁”的 cell 直接不画（包括部分/完整符文），避免失败后屏幕残留完整符文误导玩家；成功仍触发 2.6s 庆祝。
- **既有进度**：只约束以后新完成的扫矿，不回收已真实解锁的符文；8 种模板/贴图不变，未新增符文种类（本轮采用主创建议的区域唯一 + 矿脉规模概率组合）。
- **代码位置**：`GmnhRuneRules`（新增，常量可调 `MIN_DISTANCE_CHUNKS=9 / RICHNESS_CAP=2800 / CHANCE_BASE=1500 / RICHNESS_BONUS=7000`）、`GmnhMagicTracker.onChunkScanned` 评估与提示/日志、`GmnhRuneOverlay.draw` 隐藏未解锁完成格。
- **验证（临时 `zz_gmnh_rule_probe.js` 已删）**：`chance(0)=0, chance(63)=1657, chance(2800)=8500, chance(5000)=8500`；`evaluate(data,(-18,-18),2000)=TOO_CLOSE`（邻近真实符文 `(-21,-18)`）；`(300,300) total=0 → TOO_WEAK chance=0 roll=901`；`(300,300) total=5000 → UNLOCK chance=8500 roll=901`；roll 固定。最终干净重启：jar **101,108 bytes**，SHA-256 `11FF7CD91D9AEE1C25F75D54914DE8A943F3754D34A18F64740376CC5A917150`；build/pack/实例一致；KubeJS startup 6/6、client 2/2、server 2/2 全 0 errors/0 warnings；无 InvalidInjection/addon error。**待主创实机**：邻近已有符文的矿脉应提示“附近已苏醒”且不点亮；远离 9 chunks 的大矿脉才可能凝聚新符文，测试新矿脉失败提示与成功后庆祝。

# 2027-01-01 会话交接：FTB Chunks 矿脉图标 / 星髓符文 / 魔法金属

> 给下一轮对话。仓库 `F:\GMNH`，`main`，最后提交 **`b0c999c`**（已 push，工作树干净）。
> 详细过程见 `docs/plans/2027-01-01-star-runes-ftbchunks.md`（含 1–8 节，踩过的坑都在里面）。

## 0. 环境（固定）

- 实例：`D:\Game\PCL\.minecraft\versions\GMNH-1.21.1\`
- Python：`C:\Users\lenovo\.dsh\dsh-runtimes\dsh-next-primary-runtime\dependencies\python\python.exe`
- 启动（约 100–105s 进世界）：`Start-Process cmd.exe -ArgumentList '/c','F:\GMNH\.tmp_ref\quickplay_gmnh.bat' -WindowStyle Hidden`
- 杀游戏：`Get-Process | Where-Object {$_.ProcessName -match '^javaw?$' -and $_.Id -ne 29064} | Stop-Process -Force`（别杀 29064）
- 日志：实例 `logs\latest.log` → `Path(...).read_bytes().decode('gbk','replace').splitlines()`；正常游玩日志很稀疏。
- 同步：改仓库 `F:\GMNH\gmnh-modpack\kubejs\...` 后要 **Copy-Item 到实例 `...\kubejs\...`** 再重启才生效。
- CUA（尽量少用）：`const al=await cua.listApps(); const jj=al.find(a=>a.displayName==='java'); const ja=await cua.getApp(jj.id); const wl=await ja.getWindows(); const mw=await ja.getWindow(wl[0].windowId); await mw.pressKey('m')`。
  截图 `inspect(await mw.getScreenshot())` 看不了宽高时 `.width/.height`。`activate()` 常被拒（FOREGROUND_DENIED）但 `pressKey('m')` 仍生效。
- 当前游戏进程在 `b0c999c` 状态下启动过并进了世界（最后为了查 ProspectorMode 没重启）。

## 1. 本轮已完成（提交）

### FTB Chunks 矿脉图标（`6be9abe` → `d78042a` → `bb96ee1`）
- 装了 FTB Chunks 2101.1.25（`gmnh-modpack/mods.lock.json`、README）。
- GTCEu 自带 FTB Chunks 集成（OreVeinIcon）已启用并工作 —— **但需实例本地配置**（不仓库）：
  - `config/gtceu.yaml` → `compat.minimap.toggle.ftbChunksIntegration: true`
  - `local/gtceu/client-config.snbt` → `journeymap.options.layers: { ore_veins: true … }`（**扁平 group key**，写嵌套会被重设默认）
- 真正让图标显示的根因：`oreElements` 是 `Table<ResourceKey<Level>, String, OreVeinIcon>`；KubeJS 里 `level.dimension` 属性是 **ResourceLocation** 不是 ResourceKey → 用
  `ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse('minecraft:overworld'))` 才查得到 row。GTCEu handler 用 `event.getDimension()`。
- 已删掉「登录全量同步 server cache 矿脉」（`gmnh:ore_sync`、`gmnhSyncKnownOreVeins`）——现在只显示**玩家自己**发现过的矿脉（GTCEu per-player 缓存 `gtceu/prospection_cache/<uuid>/<world>/gtceu/DIM*.componentPatch`；登录后 log `mapicon ore=16 row=16`）。
- 图层开关 = 大地图左侧 GTCEu 按钮（**粗铁图标=ore_veins**，水桶=bedrock_fluids，望远镜=hide_depleted）。`ButtonState.Button.enabled` 初始 false 不读 config → client 脚本在 `ClientEvents.tick` 里等 `Layers.allKeys()` 非空后 `b.enabled = FTBChunksOptions.showLayer(b.name)` 对齐（log `layer buttons synced: 2`）。**不能提前调 `ButtonState.getAllButtons()`**（会缓存空 sortedButtons）。
- zh_cn/en_us 补 `ore_vein.gtceu.*` 40 个矿脉名 + `map.gtceu.new_veins.*` 聊天通知（GTCEu 自带“勘探到%s！”），发现新矿脉左下角聊天提示正常。

### 星髓符文（`6be9abe`）—— **目前是旧版逻辑，待重做成屏幕连线**
- `server_scripts/gmnh_star_runes.js`：8 模板（掩码 186/495/341/471/79/484/463/455）、按种子环形布 8 个 3×3 实例（种子 3335597088561720300 spawn chunk 0,0 的中心 chunk：(19,0)(12,9)(-2,14)(-11,13)(-14,1)(-15,-12)(0,-13)(11,-9)）、`server.persistentData.gmnh_star_runes`、`ItemEvents.rightClicked('gmnh:arcane_prospector')` 逐格 bit → 9/9 → unlocked → `player.sendData('gmnh:rune_sync')`；登录 `gmnhRuneSync`。
- `client_scripts/gmnh_star_runes_client.js`：收到 rune_sync → `MapIconEvent.LARGE_MAP/MINIMAP` → `SimpleMapIcon(Vec3(x,64,z), ImageIcon(gmnh:textures/map/rune_<id>.png))`（16×16 金色贴图 3×3 点阵）。
- 测试数据曾被写进 persistent data 强制解锁 → 已删 `kubejs_persistent_data.nbt` 重新 init（全 locked）。
- 旧逻辑要在下一轮改成：**探矿仪屏幕内 3×3 区块矿脉节点连线成符文 → 解锁后屏幕符文消失 → FTB 地图出现符文图标**（用户要求）。

### 魔法金属（`05c150f`→`2dba067`→`d486101`→`4cc4a81`→`b0c999c`）
- 设定文档：**`docs/design/magic-metals.md`**（唯一权威）。要点：
  - 一族六金属：T0 主世界 山铜 Orichalcum / 精金 Adamant / 秘银 Mithril；T1 月球（Ad Astra `ad_astra:moon`）月银 Lunargent / 月金 Selenaurum / 陨星金 Astrite。表里还有定位/分布/解锁次序。
  - **实现偏差**：T0 材质 id 用 **`gtceu:orichalcum` / `gtceu:adamant` / `gtceu:mithril`**（`gmnh:` 命名空间时 GTCEu 自动粗矿块 `gmnh:raw_*_block` 注册 NPE 崩启动）。矿脉 id 仍 `gmnh:<metal>_vein`。
  - 分布原则（主创确认）：覆盖整个 3×3 区块；**保持 GT 风格高密度生成**（不稀疏），**低产靠「粗矿/产物比例低」**（多数魔法金属以游离态存在，选矿后略提但仍紧，后期靠**坠星**大量获取）；要加**地表指示矿苗**；第一版只做矿石/粗矿/锭/粉基础链，魔法透镜等留 G4；六种都要 GT 矿物形态（粗矿/粉碎含杂矿）与锭/板/螺栓/杆零件；星髓不再作 T0 地壳矿物。
  - 待定：具体数值、指示矿苗形式、坠星机制、T1 注册时机、含杂矿等名称。
- 新 `startup_scripts/10_gmnh_magic_metals.js`：3 个 T0 材质（`.ingot().ore()`+plate/rod/long rod/bolt flags，颜色橙铜/青灰/银蓝）；3 条主世界矿脉（KJS `gtceu:ore_vein` builder）：`layer(GTWorldGenLayers.DEEPSLATE.value())`、`dimensions(['minecraft:overworld'])`、`standardVeinGenerator(g => g.withMaterial(GTMaterials.get(name)))`；高密度参数：山铜 weight30/cluster44/density1.0 Y-24~48，精金 18/42/1.0 Y-48~-8，秘银 10/40/1.0 Y-16~64。
  - **尚未验证**：新矿脉是否真的在世界生成（旧区块不会补矿）；地表指示矿苗/碎矿形态/低产配方均未做。
- **魔法探矿仪 UI**（`b0c999c`）：`startup_scripts/09_gmnh_arcane_prospector.js` 改为 KubeJS `event.createCustom('gmnh:arcane_prospector', () => ...)` → `new ComponentItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC))` + `attachComponents(ElectricStats.createElectricItem(100000, GTValues.LV), new ProspectorScannerBehavior(2, 8, ProspectorMode.ORE))`。**主创已确认右键能打开探矿仪同款屏幕**。启动 10/10 0 errors。
  - 原 `ItemEvents.rightClicked('gmnh:arcane_prospector')` 扫描聊天逻辑可能不再触发（ComponentItem use 被组件接管）；重做符文屏幕时要注意。

## 2. 下一步（按主创上一条需求）

1. **魔法矿脉专属探测**：`ProspectorMode` 是抽象类、构造器**包级私有**（`ProspectorMode(String,int)`），每模式要实现 scan/getItemIcon/getDescription/getUniqueId/serialize/deserialize/getItemClass/appendTooltips 等 → **KubeJS 做不了子类**。需写小 Java addon（或 mixin）：
   - `MagicOreMode extends ProspectorMode<...>`（scan 只匹配 orichalcum/adamant/mithril 的 ore 方块）；
   - 让普通 `ORE` 模式过滤 magic 材质（否则普通探矿仪也扫得到魔法脉）；
   - 09 脚本换成 `new ProspectorScannerBehavior(2,8, MagicOreMode)`。
2. **符文屏内 3×3 连线**：探矿仪屏幕里 3×3 完整区块 + 矿脉节点按模板连线 → 齐全显示完整符文 → 解锁后屏幕内消失 → FTB 地图出符文字标（现有 rune_sync/MapIcon 可复用）。取代旧 `gmnh_star_runes.js` 的 9-bit 聊天进度。
3. **规整普通 GT 矿脉显示**：3×3 区块中央、只画「含量最高矿物」一个图标、鼠标悬停列出该 3×3 区域全部矿物 → 需自定义 `MapIcon`（覆写 getPos/getIconScale/draw/addTooltip），不能直接用 GTCEu `OreVeinIcon`。
4. **魔法矿脉层独立开关**（如 `magic_veins` 层 + 地图按钮），与 `ore_veins` 分开。
5. 低产加工链（粗矿/粉碎含杂矿 → 锭的低比例；选矿略提）；地表指示矿苗；T1 月球三种（等太空 mod）；坠星。

## 3. 重要坑（Rhino / KubeJS 381）

- **Java String 比较**：用 `.equals(ResourceLocation.parse(...))`；`'' + level.dimension` 得到 `minecraft:overworld`（它是 ResourceLocation！`.location()` 会报错）。
- **`x === null` 对 Java 对象在 Rhino 里会误判 true** → 不要写 `if (dim === null) return`（曾导致 handler 不执行）。
- 复用常量名/`const` 重复声明会炸；函数内用 `let`。
- PowerShell here-string `@"..."@` 会插值 `$xxx`（把 `$OreTmp` 吃掉）→ 写含 `$` 的 JS/PY 请用 write 工具写文件，或 here-string 里用反引号转义或单引号 `@'...'@`。
- KubeJS 里 `level.dimension`（client）是 ResourceLocation；server 的 `server.overworld().dimension` 可直接给 GTCEu API 用。
- GTCEu 的 `ClientCacheManager.init`（收到 world id 包后）会 `GroupingMapRenderer.clear()` 清空 oreElements → 任何在登录时写 oreElements 的东西要延后（已删该逻辑，无需管）。

## 4. 实例本地状态（不在仓库，换实例要重做）

- `config/gtceu.yaml`：`compat.minimap.toggle.ftbChunksIntegration: true`（journeyMapIntegration 也是 true）。
- `local/gtceu/client-config.snbt`：`journeymap.options.layers: { ore_veins: true }`（现为 true；按钮同步后单击可关）。
- **InventoryProfilesNext 2.2.5 被禁用**：`mods\[一键背包整理Next] InventoryProfilesNext-neoforge-1.21.1-2.2.5.jar.disabled`（主创 19:06 新装，启动崩在 `ConfigScreenSettings.<clinit>` → `Features.ENABLE_PROFILES$delegate is null`；不在 mods.lock）。它 config 已从备份恢复（`F:\GMNH\.tmp_ref\ipn-config-backup` 等）。要恢复把 `.disabled` 去掉（但会崩，需换版本）。
- 偶发启动崩溃 `FMLConfig ... getBoolConfigValue(...) is null`（fml.toml 时序）→ 重试启动即可（删 `config/fml.toml` 会重建）。
- mods.lock 21 个 mods（含 ftb-chunks-neoforge 2101.1.25）。

## 5. 常用文件

- `gmnh-modpack/kubejs/client_scripts/gmnh_star_runes_client.js`（rune MapIcon + 按钮状态同步）
- `gmnh-modpack/kubejs/server_scripts/gmnh_star_runes.js`
- `gmnh-modpack/kubejs/startup_scripts/09_gmnh_arcane_prospector.js`、`10_gmnh_magic_metals.js`
- `kubejs/assets/gtceu/lang/zh_cn.json`（1473 keys，含 40 个 ore_vein 名）
- `kubejs/assets/gmnh/textures/item/arcane_prospector.png`、`models/item/arcane_prospector.json`；`textures/map/rune_0..7.png`
- 文档：`docs/plans/2027-01-01-star-runes-ftbchunks.md`、`docs/design/magic-metals.md`、`docs/plans/gregmagic-progression.md`（G4 魔法金属处有指向 magic-metals.md 的注）
- 临时：`F:\GMNH\.tmp_ref\`（decompressed sessions、会话解压脚本、截图、备份、zip 等，不入库）。

## 6. 会话存档（已解压，可再搜）

- 该工作区 3 个会话（zstd 多帧）：`C:\Users\lenovo\.dsh\sessions\--F-GMNH--\`；解压脚本 `F:\GMNH\.tmp_ref\decompress_session_frames.mjs`（Node 按 zstd magic 切帧，流式会失败）。
- 已解压：`.tmp_ref\session_72df.jsonl`（第一会话 67MB）、`session_a45a.jsonl`、`session_3d47.jsonl`（当前）。
- 解压后搜关键字可找回此前设定（例如 "Orichalcum" 在第 1 会话 turn 64 提案 → 其后用户回复确认）。


## 7. 2027-01-02 接手完成：顺序 1–3 项（最新）

> 详细记录见 `docs/plans/2027-01-01-star-runes-ftbchunks.md` §9、`docs/design/magic-metals.md` §9、`gmnh-addon/README.md`。

### 新状态

- 新增自研 Java addon `gmnh-addon/`（modId `gmnh_addon`，0.1.0，NeoForge 21.1.268 / Java 21 / Mixin 6 个）。
  - 构建：`pwsh -File F:\GMNH\gmnh-addon\build.ps1 -DeployToPack -Install`（javac 直编；会把 GTCEu jarjar 的 ModularUI/Registrate/Configuration 解到 `gmnh-addon/build/jarjar` 供编译）。
  - 产物：`gmnh-modpack/addon/gmnh-addon-0.1.0.jar`（入库）并拷到实例 `mods\gmnh-addon-0.1.0.jar`。自研 addon 不进 `mods.lock.json`（第三方仍 21 个）。
  - `ProspectorMode` 构造器包级私有：运行时用 `META-INF/accesstransformer.cfg` 放宽 + 编译用 `src/main/java-stub` 同名 public 构造器 stub（**stub 不打包**）。
- **任务 1 完成**：`gmnh.addon.MagicOreMode` 只扫三种魔法矿；普通 ORE 由 `OreModeScanMixin` 换过滤版 `GmnhOreFilter`；`GTClientCacheMixin`/`FTBChunksRendererMixin` 把魔法矿脉挡在普通 ore_veins 发现/缓存/地图外。`09` 脚本改用 `MagicOreMode.INSTANCE`。
- **任务 2 完成**：屏幕内 3×3 魔法矿脉格连线（8 模板，`GmnhRuneOverlay` 画在 `ProspectorMapTexture.draw` 末尾）；9 chunk 扫描 + 有矿 → `GmnhRuneData` SavedData 解锁 → `GmnhRuneCelebratePayload` 2.6s 庆祝 → 屏幕消失；`gmnh_addon:map_sync` 同步已解锁符文 + 玩家发现魔法脉；FTB 地图 `GmnhRuneMapIcon`。旧 `gmnh_star_runes.js` / `gmnh_star_runes_client.js` 已删；`gmnh:rune_sync` 废；图层按钮对齐挪到新 `client_scripts/gmnh_map_layers_client.js`。
- **任务 3 完成**：`GmnhOreVeinIcon extends OreVeinIcon`（`getPos` 3×3 中心 / `getIconScale` / `draw` 最高含量单图标 / `addTooltip` 全部矿物去重列表）；魔法矿脉按玩家发现存 NBT + `GmnhMagicVeinIcon`，独立 `show_magic_veins` 客户端配置与 `LargeMapScreenMixin` 按钮（不注册进 GTCEu `ButtonState`，所以不与 ore_veins 互斥）。
- **重大修正：旧矿脉注册从未生效**。GTCEu 8.0 的 `ore_vein` 是 data pack registry，旧 `GTCEuStartupEvents.registry('gtceu:ore_vein', …)` 回调不触发（但 startup 仍 0 errors）。现改为 `server_scripts/gmnh_magic_veins.js` 的 `ServerEvents.registry('gtceu:ore_vein', event => event.create(...))`。`/reload` 只生成定义到下次 registry load，当前 ServerLevel 要**重启**才看得到（最终启动日志 `gmnh vein definitions=3`）。
- **矿脉生成器换 veined**：旧 `StandardVeinGenerator.withMaterial` 在 8.0.0-SNAPSHOT codec NPE（`ext.block is null`）且 cluster 40–44 实测只占 ~2×2 chunk；现用 GT 铜/铁同款 `veinedVeinGenerator`（cluster 40/42/44、density 1.0、阈值同铜铁），Rhino 重载歧义由 Java `GmnhOreVeinFactory.configureVeined` 处理。实测新区域 21 条魔法脉、多数 3×3 格 9/9 chunk 有矿。

### 最终冒烟（2027-01-02 22:26 启动，最终 jar 已同步）

- `Loaded 10/10 startup … 0 errors`、`4/4 client … 0 errors`、`4/4 server … 0 errors`；addon `initialized` / `client map hooks registered`；server 注册 3 条 `gmnh:*_vein (veined, …)`；无 mixin invalid injection。
- 冒烟探针（临时 KubeJS，已从实例删除）：`gmnh vein definitions=3`；24×24 chunk 新区域 `magic veins=21`（另一个 24×24 取样含三种金属）；`ORE-mode magic leak = 0`；实际 `MagicOreMode.scan` 解锁覆盖 8 种符文模板；累计测试档 `runes=21 magicVeins=27`。
- CUA 少量实开客户端：普通探矿仪屏幕侧栏无魔法金属；新格 597,606 打开魔法探矿仪屏幕 → 自动扫描 → 解锁 `星髓符文·反角`；已解锁格再开 → 符文隐藏；FTB 大地图可开且左侧新增符文按钮可见；无 addon 报错。
- 测试档 `新的世界` 留有远区块解锁记录（21 符文/27 魔法脉），玩家已传回 `12.5 118 186.5`；要干净验收新世界可删 `gmnh_star_runes_v2.dat` + 玩家 `gmnh_magic_v2` 或开新档。
- 主创需实机看的观感项列在 `gmnh-addon/README.md` 末尾。

### 下一步（按主创顺序第 4 项，未做）

1. 魔法金属低产加工链（粗矿 / 粉碎含杂矿 → 锭低比例，选矿略提但仍紧；别在验证前先写配方）。
2. 地表指示矿苗（`gmnh:<metal>_ore_indicator` 等 + surfaceIndicatorGenerator，注意 veined/indicator codec）。
3. T1 月球（Ad Astra `ad_astra:moon`）：月银/月金/陨星金；坠星（后期大量来源）。

### 新增坑（Important）

- GTCEu 8.0 `ore_vein` 不是 RegisterEvent 注册表：只能用 `ServerEvents.registry('gtceu:ore_vein', …)`（或 `GTCEuServerEvents.oreVeins(event => event.modify/add…)` 但 `/reload`/启动时机未完全验证）；改定义后重启游戏才看得到。
- `StandardVeinGenerator.withMaterial(...)` 在当前 8.0.0-SNAPSHOT 的 datapack codec 编码 NPE `ext.block is null`；`withBlock(() => …)` 可绕但 deepBlock 被设为同一方块且只覆盖约 2×2 chunk。GT 原版铜/铁脉用 `veinedVeinGenerator`（KJS 配置见 `gmnh_magic_veins.js`）。
- Rhino 对 `VeinedVeinGenerator.oreBlock(Material,int)/(BlockState,int)`、`VeinBlockDefinition(Material,int)/(List,int)` 都报重载 ambiguous；放到 Java helper（`GmnhOreVeinFactory`）里调。
- KubeJS `GTMaterials.get(...)` 不存在（`GTMaterials` 绑定的是 Java 类，只有静态字段；`get` 是旧视频/1.20 记忆）；取材质用 `GTRegistries.MATERIALS.get(ResourceLocation)`。
- `/reload` 会给 `KubeJS Server` 产生大量 `duplicate loot table` ERROR（已有现象，不是本轮引入）；最终启动日志没有这些。
- `gtceu.yaml` 的 `oreVeinRandomOffset: 12` 是方块偏移，`vein.center()` 可在原点 chunk 内偏移 ±12；普通矿脉新图标已改用 `originChunk` 中心，别再用 `vein.center()` 当 3×3 正中。
- 临时 KubeJS probe 不要留在实例 `kubejs/server_scripts`：`/reload` 会重复执行旧脚本并长时间卡服务器线程（本次冒烟踩过）。

## 8. 2027-01-02 主创按外部复盘调整协定与优先级（最新，覆盖上面的下一步顺序）

> 详细版：[2027-01-02-baseline-tech-stack-and-code-style.md](2027-01-02-baseline-tech-stack-and-code-style.md)；硬约束同步进 [AGENTS.md](../../AGENTS.md)。

- **先推送之前的提交**：已完成（`c18d89f` / `ed7e914` 已在 `origin/main`，`git status -sb` 与 `origin/main` 同步；本轮协定文档提交随后推送）。
- **固定基线**：MC 1.21.1 / NeoForge 21.1.268 / Java 21；GTCEu `1.21.1-8.0.0-SNAPSHOT+20261231-071633-88f6516`（固定快照，SHA-512 锁在 `mods.lock.json`，不追 latest）；KubeJS 2101.7.2-build.381 + Rhino 2101.2.8-build.91；第三方 21 个；第一方 `gmnh-addon 0.1.0`（GMNH Core 当前最小形态）。
- **技术栈分层**：数据/JSON（静态配方/标签/任务）→ KubeJS（内容快速迭代，不写热路径/网络/持久化/渲染钩子）→ Java `gmnh-addon`（稳定机器/规则、mixin/AT、`SavedData`/payload、MapIcon/GUI、性能敏感逻辑；后续 `gmnh-core` 目标名，暂不重命名 modId）。同一规则不得两层重复。
- **代码风格**：Java 21、`gmnh.addon` 包、中文 Javadoc/注释讲理由、4 空格、显式类型、mixin 单一职责并登记；KJS 文件 `gmnh_<feature>.js`、回调内 `const $Foo = Java.loadClass`、中英语言成对；提交前缀 `feat|fix|tweak|docs|refactor|test` 并写证据；临时 `zz_gmnh_*` probe 用完删。
- **验证门槛**：启动 `0 errors and 0 warnings`、无 InvalidInjection、JSON/FTB Quests 可解析、配方 0 failed、关键 NBT/数值断言、三处 jar SHA-256 一致；视觉与长流程待主创验收。
- **优先级覆盖第 7 节**：P0 基线/协定（本轮只改 md）→ **P1 先完成 G0/G1 完整生存流程、任务奖励/美术实机验收** → P2 稳定机器/规则 KJS→Java 小步迁移 → P3 最小自动冒烟脚本 + packwiz manifest → P4 才做 G2/G3 和更多原创内容（顺序 4 的低产加工链/指示矿苗/T1 月球/坠星也后移，不再作为立即下一步）。
- **本次未实装，别写成已有**：自动冒烟脚本/CI、packwiz 分发、G0/G1 完整实机验收、黄铜超压熔炉/炉泪精炼塔迁 Java。文档已清理/标注：root README 顶部当前方向/基线速览、modpack README 顶部文档状态 + 石窑章节标「历史已删除」、modpack-foundation 顶部「历史/选型快照（superseded）」、AGENTS 参考教材的 7.0.2 字样已改为 8.0 固定快照。
- **下一步交接建议**：不要先开 G2/G3 或新内容；先按 P1 给主创 G0/G1 完整实机验收清单，收反馈；同时（P2/P3）把最小自动冒烟脚本与稳定机器迁 Java 逐项落地并各自提交/更新文档。

## 9. 2027-01-03 主创指定开发任务（显示层 hotfix，优先于 P1–P4 排期）

> 2027-01-02 晚写入；完整验收口径/现状/定位线索见 [2027-01-03-development-tasks.md](2027-01-03-development-tasks.md)。状态：**done（2027-01-03 AI 侧实现+冒烟完成，视觉与机器长流程待主创实机验收）**；实际改动/证据见该文档「执行记录」与 `gmnh-addon/README.md`。

1. **矿脉地图显示**：普通 GT 矿脉按 3×3 cell（维度+originChunk x/z）只保留一个图标；同格后来发现含量更大的新矿时先删旧图标再加新图标，保证不重叠；同格同时有 GT 矿脉图标与星髓符文时横向紧邻显示，不重叠。
2. **小地图矿脉标识**：修复 FTB Chunks 小地图中矿脉标识不在 3×3 区域中心、且只表现为红色外轮廓的问题；小地图应回到中心并显示正常最高含量矿物图标，不回归大地图。
3. **最小改动原则**：遵守 2027-01-02 基线/技术栈/代码风格协定；只改 `gmnh-addon` 地图显示相关类/mixin 的最小 diff，不重构、不迁机器逻辑、不做新内容/新工程；按门槛冒烟（启动 0 errors、无 InvalidInjection、定义=3、配方 0 failed、三处 jar SHA-256 一致），改完更新任务文档状态、README/CHANGELOG 必要部分并提交推送。

### 9.1 2027-01-03 执行结果 / 交接必读

- **显示层**：`GmnhOreIconIndex` + `FTBChunksRendererMixin` 按 3×3 cell 归并普通 GT 矿脉（主矿物权重→总权重评分，高分先删旧再加新）；`GmnhJourneyMapIndex` + `JourneymapRendererMixin` 对 JourneyMap 同口径；`GmnhMapLayout` 将同格可见的 `普通矿脉→魔法矿脉→符文` 横向居中排开（ore/magic 16 blocks、rune 20、gap 2；单图标 0），逻辑 cell 不变。日志已实测旧档缓存 `(12,-12)`、`(15,-9)`、`(9,-12)` 的 winner 替换同时出现在 FTB/JourneyMap。
- **小地图真相**：实例可见小地图是 **JourneyMap**（FTB Chunks minimap `enabled: false`；JourneyMap minimap enabled）。GTCEu JourneyMap 的 `ore_veins` addon layer 原本 false，设为 true 后可复现红色轮廓。根因是 `JourneymapRenderer.createMarker` 用了带偏移的 `vein.center()`，且 `createOreImage` 把 `TextureAtlasSprite.getPixelRGBA` 的 ABGR 当 RGBA 乘材质色。`JourneymapRendererMixin` 已改 originChunk 中心 + `GmnhJourneyMapIcons` 正确 ABGR 彩色图标（按材质缓存），并把实例 `journeymap/config/6.0/addons/addon.gtceu.config` 的 `ore_veins.value` 保持 `true`。FTB minimap 分支也顺手修好（小地图去 border、矿脉 scale 2.0/符文 1.5；大地图不改）。
- **P2 首批迁移（2027-01-03 主创追加「执行迁移并继续开发任务」）**：`GmnhMachineRules` 承接黄铜超压熔炉/炉泪精炼塔的实例并行默认值与 recipe modifier（蒸汽 EUt×0.5、4 并行、每份独立 25% 炉泪副产、层数 2..5→并行 1..4）。KJS 03/04 只留注册/pattern/tooltip/模型/配方内容，重复规则已删。未迁整机注册/pattern、未动配方数值；两台机器真实运行/产线回归待主创实机验收。
- **最终验证**：jar 70,930 bytes SHA-256 `C4F647156A04EAA38A30AE9304140D95EEBA8980ED4E41C8D07FC1633262E3BB`（build/pack/实例一致）；KubeJS startup 10/10、client 4/4、server 4/4 全 0 errors/0 warnings；addon initialized/client map hooks registered；无 InvalidInjection/addon error；3 条魔法矿脉注册；`Found 38,023 recipes (skipped 37)`、0 failed；登录 `runes=23 magicVeins=29`；CUA 少量截图核对 JourneyMap 小地图彩色矿图标回中心、FTB 大地图符文格相邻无堆叠。
- **坑**：`gmnh-addon/build.ps1` 必须纯 ASCII（无 BOM 中文字符被 Windows PowerShell 解码后可能吞换行，导致后面的 JM 提取代码变成注释）；JourneyMap API v2 在 mod jar 的 `META-INF/jarjar/journeymap-api-neoforge-2.0.0-1.21.1.jar`，构建脚本已解到 classpath。不要在游戏内 `/reload` 本包（本次踩到 GTCEu `ChemicalHelper.getMaterialEntry` 的 `ConcurrentModificationException` 崩溃，非 addon 引起；测试用重启）。临时 `zz_gmnh_*` 已删除。
- **待主创**：JourneyMap 缩放/旋转/开关 `ore_veins`；FTB 大地图开关 `ore_veins`/`show_magic_veins` 后重排、hover/tooltip；两台机器真实运行（并行、概率副产、蒸汽消耗）。自动冒烟 CI/packwiz 仍未实装。

### 9.2 2027-01-03 追加：P2 第二批迁移与问题修复（主创「分任务执行迁移和问题修复」）

- **分任务提交**：`440b27d` 删除过期空储罐保护；`d261d52` SteamHatch 独占 mixin + 06 去 JavaAdapter；`e6fd2e3` 结构检测器/高亮 tick Java 化；`fdc1888` bloom 刷新 Java payload；`f39b5c3` 地图按钮对齐 Java + icon cache clear。
- **空储罐保护已删**：GTCEu 8.0 `QuantumTankMachine` 用 `@SaveField` + SyncDataHolder（没有 7.0.2 的 `saveCustomPersistedData/stored.save` 崩溃路径）；旧 guard 只会拦左键并显示过期提示。待主创实机拆空罐确认。
- **独占蒸汽仓**：`SteamHatchSharingMixin` 对 `MultiblockPartMachine.canShared` 注入，凡 `SteamHatchPartMachine` 返回 false（覆盖原版 `gtceu:steam_input_hatch` — 旧 KJS postInit supplier 替换从未生效的遗留 — 与黄铜仓）；输入/输出总线仍 true。`06_gmnh_brass_steam_parts.js` 删掉手写 Rhino `JavaAdapter.execIdCall` hack，直接 new `SteamHatchPartMachine`；陈旧注释已清。probe 实测四个 hatch=false、三个 bus=true。
- **结构检测器**：`GmnhStructureDetector` + `GmnhStructureHighlights` 承接原 181 行 server KJS（右键检测/聊天/取消 UI/粒子高亮/全局 tick）；probe 调用高亮 add 持续 tick 无异常；右键观感待主创。
- **Bloom 刷新**：`GmnhBloomRefreshPayload` + `GmnhBloomRefresh`（BreakEvent→sendToPlayer）+ `GmnhBloomRefreshClient`（清 SafeMode 缓存+setSectionDirty）；删除 KJS data channel 两脚本。8.0 源码仍有 SafeMode 字段，workaround 保留待主创视觉回归。
- **地图按钮同步**：`GmnhClientBootstrap` 一次性 `ClientTickEvent.Post` 等 Layers 注册后同步 `ButtonState.enabled`（日志 `layer buttons synced: 2`）；删除 `gmnh_map_layers_client.js`。`GmnhJourneyMapIcons.clear()` 已挂 renderer clear；`GTCEu.MOD_ID` 替换硬编码。
- **最终 jar**：84,136 bytes，SHA-256 `9979CF5F2A60376E8143EF825F243C7737B4D66670EF54DAC28D835BBCBB6A1C`；build/pack/实例一致。干净重启（临时 probe 已删）：KubeJS startup 10/10、client 1/1（仅 KJS 自带 main.js，GMNH 无 client scripts）、server 2/2（`gmnh_g1_recipes.js`、`gmnh_magic_veins.js`），全 0 errors/0 warnings；addon initialized/client map hooks registered/layer buttons synced: 2；无 InvalidInjection/addon error；3 条魔法矿脉注册；Found 38,023 recipes (skipped 37)、0 failed。
- **剩余 KJS**：startup 00/02/03/04/05/06/07/08/09/10 与 server 2 个，都是内容/注册/pattern/模型 builder 胶水；后续大项是 03/04 整机注册与 pattern 迁 Java（顺带删 00 overlay tracking）、06 部件注册/模型；recipes/ore numbers 留内容层。无 GMNH tick/网络/状态/渲染钩子留在 KJS。
- **待主创**：空罐拆除不崩；结构检测器右键/粒子；破坏 emissive 方块后 bloom 残留；地图按钮/图层开关；上一轮 JourneyMap 缩放旋转、FTB hover/重排、机器真实运行（4 并行/每份独立25%/层数→并行/蒸汽 EUt×0.5）。自动冒烟 CI/packwiz 仍未实装；无新内容。

### 9.3 2027-01-03 验收后继续清理：第三批整机注册/pattern/模型迁 Java（`edea66d`）

- **主创验收通过后执行**：把 startup 03/04/06 与 00 overlay tracking 全部迁 Java。新增 `GmnhMachines`（`GTRegistration.REGISTRATE` 注册 `gmnh_grace_refining` 类型 + 两台多方块 + 三个 hp 黄铜部件；ID/gtceu 命名空间、pattern、rotation、tooltip、模型参数、GmnhMachineRules 调用逐项保持；废弃 Predicates.controller(MultiPredicate) 改为标准的 states.setController/controller(definition)）。新增 `GmnhMachineModels` + client `GTDynamicResourcePackMixin`：GTDynamicResourcePack 两参构造 RETURN 对 5 个 Java builder 跑 GTMachineModels.createMachineModel + RuntimeBlockstateProvider，并 Java trackGenerated 20 个 gmnh overlay（原 00 已删）。新增 `kubejs/client_scripts/gmnh_machine_lang.js` 只做 5 个显示名 zh_cn/en_us；新增缺失的 `gmnh:brass...furnace` item model（parent gtceu:block/machine/gmnh_brass_overpressure_furnace）。删除 KJS startup 00/03/04/06（325 行）。
- **最终验证**：jar 95,169 bytes，SHA-256 `2396AA43BD71060519E838AA405A1B0CCB419F1CB6C49446BC2B7FD295AF7F6A`；KJS startup 6/6、client 2/2、server 2/2 全 0 errors/0 warnings；addon 日志 `machines registered (Java): 2 multiblocks + 3 steam parts, recipe type gmnh_grace_refining`、`initialized`、`tracked 20 gmnh overlay textures`、`generated runtime models for 5 Java machines`、`client map hooks registered`、`layer buttons synced: 2`；无 InvalidInjection/addon error；3 条魔法矿脉注册；Found 38,023 recipes (skipped 37)/0 failed；登录 `runes=48 magicVeins=58`。少量 CUA 截图（玩家 `26 37 105`）确认旧测试结构黄铜炉/炉泪塔/黄铜蒸汽部件模型与 overlay 正常渲染。
- **剩余 KJS（只内容/本地化）**：startup `02/05/07/08/09/10`（物品/方块/材质/道具注册）、client `gmnh_machine_lang.js`（语言）、server `gmnh_magic_veins.js`（矿脉数值）+ `gmnh_g1_recipes.js`（配方删改）。无机器注册/pattern/tick/网络/状态/渲染逻辑；`gmnh-core` 仍就是 `gmnh-addon`。自动冒烟 CI/packwiz 仍未实装。
- **待主创实机**：Java 注册后的成型/朝向/模型贴图/配方类型 GUI、黄铜炉与炉泪塔全流程（4 并行、每份独立 25% 副产、层数 2..5→并行 1..4、蒸汽 EUt×0.5）；前两批空罐拆除不崩、结构检测器右键/粒子、bloom 残留、地图按钮/图层开关。未开新内容。

### 9.4 验收反馈修复：机器名汉化缺失（2027-01-03）

- 根因：`kubejs/client_scripts/gmnh_machine_lang.js` 初版使用 `ClientEvents.lang` 两参 `event.add(key, value)`；KubeJS 2 参重载默认命名空间 `minecraft`（javap 确认调用 `add("minecraft", key, value)`），机器名键是 `gtceu` 命名空间，查不到中文。
- 修复：5 个键 × zh_cn/en_us 全改为三参 `event.add('gtceu', key, value)`。临时客户端 probe `zz_gmnh_lang_probe.js`（已删除）在启动 80 tick 后调用 `Component.translatable(key).getString()`，日志输出正确中文：黄铜超压熔炉 / 炉泪精炼塔 / 黄铜蒸汽输入总线 / 黄铜蒸汽输出总线 / 黄铜蒸汽输入仓。
- 干净重启（probe 已删）：KubeJS startup 6/6、client 2/2、server 2/2 0 errors/0 warnings；addon machines registered (Java)、tracked 20、generated runtime models for 5 Java machines，无 InvalidInjection/addon error。jar 仍为 95,169 bytes / SHA-256 `2396AA43BD71060519E838AA405A1B0CCB419F1CB6C49446BC2B7FD295AF7F6A`。KJS 仍只剩内容/本地化。

### 9.5 验收反馈修复：星髓符文数量异常计入（2027-01-03）

- **根因确认**：不是普通 GT 矿脉顶掉魔法矿脉。GT `VeinedVeinGenerator` 圆心带 ±`oreVeinRandomOffset`(12) 偏移、半径 `clusterSize/2`（山铜 44→22）；圆心靠边时矿脉边缘越界进入相邻 3×3 cell。旧 `MagicOreMode.scan` 把越界溢出矿写入探测结果/NBT，`GmnhMagicTracker` 按“chunk 所属 cell 有魔法矿”计数，9 chunk 全扫后相邻伪格也解锁星髓符文。存档实证：玩家在 chunk `(-22,-18)`，真实魔法矿格为 `(-21,-18)`（orichalcum center `-320,21,-276`）；伪格 `(-24,-18)` 仅 5 个山铜（来自 `(-27,-18)` 真脉边缘）、`(-21,-24)` 323 个精金（来自 `(-18,-24)` 真脉边缘）、`(-18,-18)` 26 个山铜（来自 `(-21,-18)` 真脉边缘）。旧 NBT 305 扫描格/63 正计数/53 解锁符文，对照 GT 真实 magic-vein origin 只有 34 个真符文，19 个伪符文。
- **修复**：`GmnhMagicVeinIndex.hasMagicVein(ServerLevel,ox,oz)` 查询 GT 服务端持久化 `ServerCache` 的 `GeneratedVeinMetadata`，只认真实 `originChunk==cell` 且 magic 的矿脉（32 格查询半径覆盖 ±12 圆心偏移）。`MagicOreMode.scan` 对伪 cell 直接 return（不绘图/不计数/不记 NBT）；`onChunkScanned` 再校验；`GmnhRuneData.retainValid` + `GmnhMagicTracker.pruneInvalidData` 在 login/respawn 清理旧伪解锁、零计数格与伪正计数格，保留真实进度。已备份旧数据到 `.tmp_ref/backup_before_rune_fix_20270102_1818`（本地）。
- **实测**：临时 server probe（已删）`(-20,-24)`、`(-25,-18)` 溢出 chunk 返回 `0,0,0`；真实格 `(-18,-24)` 的 `(-19,-24)` chunk 返回 `0,390,0`（精金）；真实 `(-21,-18)` 校验通过。登录清理日志 `pruned invalid rune data player=wangzaicolor removedRunes=19 removedCells=270` → 34 个解锁符文 / 35 个扫描格（全为真实矿脉）。jar 97,448 bytes，SHA-256 `D40FA076B7440AEBD6B55688A04E66E31F7F6A1D24B9E6A30383A91B55F8BE0D`；干净重启 KubeJS 6/6 startup、2/2 client、2/2 server 全 0 errors/0 warnings；无 InvalidInjection/addon error。
- **待主创**：回到原位置重开探矿屏，确认 3 个伪符文碎线消失、真实矿脉格仍显示/可解锁；正常退出/自动存盘后旧存档清理落盘（若未落盘下次登录自动再清理）。

### 9.6 主创追加：星髓符文发现限制（2027-01-03）

- **需求/方案**：每次矿脉必给符文太简单；采用主创建议的组合——区域唯一 + 矿脉规模决定成功率；8 种模板/贴图不变，既有真实解锁保留（只约束以后新的扫矿）。
- **新增 `GmnhRuneRules`**：`MIN_DISTANCE_CHUNKS=9`（144 格，中心格坐标欧氏距离）；附近已有世界解锁符文→`TOO_CLOSE`。`chanceFor(total)=1500+clamp(total,0,2800)*7000/2800`（万分比：极小矿约15%，≥2800矿→85%）；`rollFor(ox,oz)` 确定性坐标哈希 0..9999；`evaluate` 先区域后 `roll<chance`。每个 cell 仅 mask==511 首次评估一次。
- **Tracker/Overlay**：`GmnhMagicTracker.onChunkScanned` 按 Decision 分支：UNLOCK 原逻辑；TOO_CLOSE 聊天“附近的星髓符文已经苏醒；同一片区域不会出现第二个符文（至少间隔 9 区块）”；TOO_WEAK 聊天“这处矿脉的星髓过于稀薄，未能凝聚出符文”，日志 `rune blocked (...)`；失败仍保留矿脉发现但不入解锁表。`GmnhRuneOverlay` 对 9 chunk 全扫仍未解锁的 cell 直接不绘，避免失败后仍显示完整符文。
- **实测（临时 `zz_gmnh_rule_probe.js` 已删）**：`chance(0)=0, chance(63)=1657, chance(2800)=8500, chance(5000)=8500`；`evaluate(data,(-18,-18),2000)=TOO_CLOSE`（邻近 `(-21,-18)` 真符文）；`(300,300) total=0→TOO_WEAK chance=0 roll=901`；`(300,300) total=5000→UNLOCK chance=8500 roll=901`；roll 固定。最终 jar **101,108 bytes**，SHA-256 `11FF7CD91D9AEE1C25F75D54914DE8A943F3754D34A18F64740376CC5A917150`；build/pack/实例一致。probe 已删干净重启：KubeJS 6/6 startup、2/2 client、2/2 server 全 0 errors/0 warnings；无 InvalidInjection/addon error。`pruned invalid rune data ... removedRunes=0 removedCells=2`（合法零计数格）。
- **待主创**：邻近已有符文的矿脉应提示“附近已苏醒”不点亮；远离 9 chunks 的大矿脉可成功；小矿脉应提示“过于稀薄”；既有真实符文保留。参数 `MIN_DISTANCE_CHUNKS/RICHNESS_CAP/CHANCE_BASE/RICHNESS_BONUS` 在 `GmnhRuneRules` 常量可调。自动冒烟 CI/packwiz 仍未实装。

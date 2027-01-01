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

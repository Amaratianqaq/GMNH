# 2027-01-01 星髓符文地图标记（FTB Chunks）

主创选型：**FTB Chunks**（替换原草稿里「FTB Chunks 或 JourneyMap」的二选一）。

## 1) 装 FTB Chunks
- 新增 `ftb-chunks-neoforge-2101.1.25.jar`（sha512 记入 `gmnh-modpack/mods.lock.json`，slugs 20→21；README mod 数改 21）。
  来源：`https://maven.ftb.dev/releases/dev/ftb/mods/ftb-chunks-neoforge/2101.1.25/...jar`。
- 依赖满足：ftblibrary 2101.1.41 ≥2101.1.41、ftbteams 2101.1.11 ≥2101.1.9、architectury 13.0.12 ≥13.0.11。
- 日志：FTB Chunks 2101.1.25 加载成功；GTCEu 的 `gtceu-ftbchunks.mixins` / NeoVitae claim 检查也接上。
- **GTNH 式矿脉图标是 GTCEu 8.0 自带的 FTB Chunks 集成**（`FTBChunksPlugin` → `MapIconEvent.LARGE_MAP/MINIMAP` → `OreVeinIcon`）；
  装上 FTB Chunks 后，用 GTCEu 探矿器扫描矿脉即会在 FTB Chunks 地图出现矿脉图标（layer `ore_veins`）。

## 2) 星髓符文（GMNH 侧）实现
- `startup_scripts/09_gmnh_arcane_prospector.js`：物品 **`gmnh:arcane_prospector` 魔法探矿仪**
  （epic；tooltip「右键：扫描当前区块的星髓符文」；lang zh/en 已加）。**暂无合成配方**（终局内容，先用 `/give` 测）。
- `server_scripts/gmnh_star_runes.js`：
  - 8 个 3×3 模板位掩码（bit=(dz+1)*3+(dx+1)）：十字 186 / 方环 495 / X 341 / 王 471 / 角 79 / 反角 484 / 弓 463 / 二 455。
  - 每世界 8 个符文实例：`new Random(worldSeed + 20270101)` 在出生点周围环形布点（半径 12..23 chunk，带抖动、互不重叠）；
    种子 3335597088561720300 的实例中心 chunk：`(19,0) (12,9) (-2,14) (-11,13) (-14,1) (-15,-12) (0,-13) (11,-9)`。
  - 数据存 `server.persistentData` 的 `gmnh_star_runes` 根：`i0..i7 {cx,cz,mask(9bit),unlocked}`；落在存档 `world/kubejs_persistent_data.nbt`。
  - `ItemEvents.rightClicked` 魔法探矿仪（仅主世界）：取当前区块与实例中心差 `dx,dz∈[-1,1]` → 置对应 bit；
    聊天反馈进度 `星髓符文共鸣：n/9`；`mask==511` → `unlocked=1` + 「✦ <名> 完整苏醒！」；
    解锁后用 `player.sendData('gmnh:rune_sync', tag)` 向全服玩家发已解锁列表（登录时也发一次）。
- `client_scripts/gmnh_star_runes_client.js`：
  - `NetworkEvents.dataReceived('gmnh:rune_sync')` → `gmnhRuneMapIcons=[{id,x,z}]`（只含已解锁）。
  - `MapIconEvent.LARGE_MAP` & `MINIMAP`：`event.add(new SimpleMapIcon(new Vec3(x,64,z), new ImageIcon(gmnh:textures/map/rune_<id>.png)))`。
    中心区块中心坐标 = `cx*16+8, cz*16+8`。
- `assets/gmnh/textures/map/rune_0..7.png`：16×16 金色（255,210,63）3×3 格符文小图（8 个模板）。
- 存储：`kubejs_persistent_data.nbt` 曾在测试中保存过强制解锁的 rune0（mask=511/unlocked=1）。**已删除该文件重 init**（该文件当时只有 gmnh_star_runes 数据），
  重启后同种子同坐标、全部 locked。

## 3) 验证（日志 / CUA）
- 9/9 startup、4/4 client、4/4 server `0 errors`；`[GMNH] star runes initialized (seed …, spawn chunk 0,0)`。
- 强制解锁探针：客户端收到 `gmnh:rune_sync count=1 id0=0`；打开 FTB Chunks 地图 → `MapIconEvent.LARGE_MAP` 触发 →
  我们的 handler `dimOk=true icons=1`、`add icon 0 @312,8`、`tex exists=true isEmpty=false`（无 ERR）。
- 在地图上放大约 (737,282) 处可见一个 ~6px 的十字形小图标（3-4 个灰白小格）——但**颜色偏灰、很淡**，没能确认是否最终视觉效果正确；
  图标尺寸由 FTB Chunks 决定 `s=max(6, tileSize/128*getIconScale)`（getIconScale 默认 1 → 6px）。

## 4) Rhino / API 坑（记录）
- **Java String 与 JS 字符串比较**：`dim.location().toString() !== 'minecraft:overworld'`、`String(x) !== '…'`、`''+x !== '…'` 都会判不等（Rhino 包装对象）；
  用 `resourceLocation.equals(ResourceLocation.parse('minecraft:overworld'))` 才可靠。
- `MapIconEvent` 用 Architectury 的 Consumer loop；KubeJS 里 `$MapIconEvent.LARGE_MAP.register(fn)` 可注册。
- 在 `console.log` 之间出现无法解释的停顿（部分日志缺失）最终通过把维度判断改成 `.equals` + 把条件计算拆成变量解决（见上）。

## 5) 未完成 / 待主创
- 魔法探矿仪暂无合成配方/任务（设定里是终局内容；G4 之后）。
- 符文作用/数值（暂定）。
- 图标在实机上的最终观感（6px 很小、颜色偏灰）；可调 `getIconScale` / 贴图 / 加大亮度。
- 「矿脉节点连成符文」暂未做（目前符文实例在出生点周围环形独立布点，不强制与真实矿脉重合）。


## 6. 2027-01-01 18:05 修复：矿脉图标不出现 / 魔法探矿仪缺贴图且不能使用

### 魔法探矿仪
- 缺贴图 → 新增 `gmnh-modpack/kubejs/assets/gmnh/textures/item/arcane_prospector.png`（16×16 金边罗盘）
  + `assets/gmnh/models/item/arcane_prospector.json`。
- 右键报错 `Cannot call property dimension in object ServerLevel[...]`：KubeJS 的 `level.dimension` 是**属性**
  （且其 toString 为 `minecraft:overworld`，没有 `location()`）→ 改成 `('' + level.dimension) !== 'minecraft:overworld'`。
- 另：client 的 `if (dim === null) return` 在 Rhino 里会误判（Java 对象 === null 居然成立），导致后续不执行 →
  删掉该判断（dim 已非 null）。这曾让 rune 图标 handler 看起来“没被调用”。

### 矿脉图标为什么之前完全没出现（三连）
1. **GTCEu 不登录补发矿脉**：server 有 `gtceu_ore_vein_cache.dat`（本档 656 条已发现矿脉、322 网格），但客户端
   `gtceu/prospection_cache/<uuid>/<world>/gtceu/` 只有 fluids，没有 ore 缓存 → `oreElements` 空。
   GTNH 的 VisualProspecting 会在登录时同步已发现矿脉；GTCEu 只在探矿时用 `SPacketProspectOre` 发。
2. **集成总开关默认关**：`config/gtceu.yaml` → `compat.minimap.toggle.ftbChunksIntegration: false`（journeyMapIntegration: true）。
   改为 true（否则 GTCEu 的 FTBChunksPlugin MapIconEvent listener 根本不注册）。
3. **图层默认关**：`local/gtceu/client-config.snbt` 的 `ore_veins: false`（`FTBChunksOptions.showLayer("ore_veins")`）。
   注意该文件 GTCEu 用**扁平 group key** `journeymap.options.layers: { ore_veins: true ... }`；
   写成嵌套 `journeymap: { options: {...}}` 不认，会被当默认值重写。改为 ore_veins: true。
   （oreIconSize 已经 32。）

### 修复实现
- server `gmnh_star_runes.js`：登录时 `server.scheduleInTicks(120, () => gmnhSyncKnownOreVeins(player))` ——
  延后 6s 是因为 GTCEu `ClientCacheManager.init`（收到 SPacketSendWorldID 后）会 `GroupingMapRenderer.clear()` → 清空 oreElements；
  早发会被清。GV 内容：`ServerCache.instance.getNearbyVeins(overworld dim, BlockPos(0,0,0), 2000)` 的 definition id + center；
  发自建通道 `gmnh:ore_sync`（不走 GTCEu SPacketProspectOre，避免 656 条“发现矿脉”聊天刷屏）。
- client `gmnh_star_runes_client.js` 收到 `gmnh:ore_sync`：用
  `level.registryAccess().registryOrThrow(GTRegistries.Keys.ORE_VEIN).getHolder(ResourceLocation)`（不要用 ResourceKey 重载：
  getHolder(ResourceLocation) 与 getHolder(ResourceKey) 在 Rhino 有歧义）拿 Holder，
  new `GeneratedVeinMetadata(ChunkPos(center>>4), BlockPos(center), holder)`；
  `FTBChunksRenderer.oreElements.put(dim, OreRenderLayer.getId(meta), new OreVeinIcon(OreRenderLayer.getName(meta), meta))`。
- 验证日志：`synced 656 known ore veins` → `ore sync received: 656/656` → 打开 FTB Chunks 地图，到处都是矿脉小图标（材料底色+图标）。
- 观感差异：GTCEu 的 OreVeinIcon 是 **小图标、无文字标签**；主创截图里 GTNH 那种「大图标+名字」是 VisualProspecting
  自己的渲染层（不是 FTB Chunks MapIcon 的默认样子）。目前用的是 GTCEu 原生 OreVeinIcon 样式。
- 插曲：一次启动崩溃 `FMLConfig$ConfigValue.getConfigValue(...) is null` = config/fml.toml 损坏（非本改动），删掉 fml.toml 让 FML 重建即恢复。


## 7. 2027-01-01 18:20 最后根因：oreElements 的 row key 类型 + 矿脉名翻译

### 真正让矿脉图标不显示的 bug（前一轮的 sync 其实都写对了，但 key 类型错）
- 客户端 `level.dimension`（KubeJS 属性）返回的是 **ResourceLocation**（toString `minecraft:overworld`，没有 `.location()`），
  不是 `ResourceKey<Level>`；而 `FTBChunksRenderer.oreElements` 是 `Table<ResourceKey<Level>, String, OreVeinIcon>`。
- 我们用 `let dimKey = level.dimension` 去 `put` → 泛型擦除照样放进去（table.size()=692），但 GTCEu 的 handler 用
  `event.getDimension()`（真正的 ResourceKey）去 `row(dim)` 查不到（`oreRow=0`）→ 图标从未被 event.add。
- 修：`let dimKey = ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse("minecraft:overworld"))`（client ore_sync handler）。
- 验证日志：`ore sync received: 692/692`、开地图 `mapicon oreRow=692 table=692`；
  去掉临时 self-add 之后（只靠 GTCEu FTBChunksPlugin 的 handler）地图仍显示矿脉图标（raw-ore 材质染色的大图标，32px）。
- （中途的 656→692：主创右键矿块确实让 GTCEu 的 `OreBlock.useWithoutItem → prospectByOreMaterial` 发现了 36 条新矿脉，
  server cache 现有 692 条。）

### GTNH 式“发现矿脉”左下角（聊天栏）提示
- GTNH 的 VisualProspecting：发现新矿脉时发聊天消息
  `visualprospecting.vein.prospected = You found a %s vein %s!` / `vein.contents = You may find: %s`
  （zh_CN：`你找到了一条 %s 矿脉 %s!` / `你会找到: %s`）。
- GTCEu 自己已有等价物：右键矿脉矿石 → `OreBlock.useWithoutItem → ServerCache.prospectByOreMaterial` →
  `SPacketProspectOre` → `GTClientCache.addVein` → `notifyNewVeins` → 聊天栏
  `map.gtceu.new_veins.name`（jar 内 zh_cn = “勘探到%s！”）/ `map.gtceu.new_veins.amount`（“勘探到%d条新矿脉！”）。
- 缺的是矿脉名：`OreRenderLayer.getName` 用 `ore_vein.<namespace>.<path>`，GTCEu 的 lang 里 **没有这些 key** →
  消息里显示成 raw key。本轮给 zh_cn 追加 40 个 `ore_vein.gtceu.<id>` 中文名（煤矿脉/铁矿脉/铜矿脉/…），
  en_us 也补了 `… Vein`。zh_cn.json 1433→1473 keys。
- 尚未做：GTNH 第二行“你会找到: <矿石列表>”（GTCEu 的 notify 不发送矿脉成分）。

### 目前实例本地必需配置（不在仓库里）
- `config/gtceu.yaml` → `compat.minimap.toggle.ftbChunksIntegration: true`
- `local/gtceu/client-config.snbt` → `journeymap.options.layers: { ore_veins: true … }`（扁平 group 键）
- 验证：开 FTB Chunks 地图 → 地图上出现矿脉图标（已截图确认 e9a1… / 1e8f…）；新发现矿脉时聊天栏中文提示（待主创实机确认）。


## 8. 2027-01-01 19:47：只显示自己勘探过的矿脉 + 矿脉层开关

### 删掉登录全量同步（之前会导致「刚进世界周围矿脉全显示」）
- 删除 server 的 `gmnhSyncKnownOreVeins` / `scheduleInTicks(120, …)`，删除 client 的 `gmnh:ore_sync` handler。
- 现在矿脉图标完全走 GTCEu 自己的 per‑player 探矿缓存：
  `gtceu/prospection_cache/<uuid>/<world>/gtceu/DIMminecraft=overworld.componentPatch`
  → 登录时 `ClientCacheManager.init → readDimFile → GroupingMapRenderer.addMarker → FTBChunksRenderer.oreElements`（key 是真正的 ResourceKey）；
  → 勘探时 `SPacketProspectOre → GTClientCache.addVein → addMarker + notifyNewVeins(聊天栏提示)`。
- 验证：登录后开地图日志 `[GMNH] mapicon ore=16 row=16`（玩家自己已发现的 16 条），不再是 692。
  656→692 的 36 条是主创右键矿块发现的。

### 矿脉层可见性开关（GTCEu 自带按钮，修好后有效）
- 大地图左侧 GTCEu 注入的按钮：**粗铁图标 = ore_veins**，水桶 = bedrock_fluids，望远镜 = hide_depleted。
  `ButtonState.toggleButton(button) → GroupingMapRenderer.setLayerActive → FTBChunksRenderer.setLayerActive
  → FTBChunksOptions.toggleLayer`（写 local/gtceu/client-config.snbt）；MapIconEvent 时 doShowLayer=false 就不 add 图标。
  之前图标根本不在 row 里，所以按钮按了看不出效果；dimKey 修好后有效。
- GTCEu 的 `ButtonState.Button.enabled` 初始恒为 false、不读 config：若 config 已是 `ore_veins: true`，第一次点击反而置 true（无视觉变化）。
  在 KubeJS client `ClientEvents.tick` 里**等 `Layers.allKeys()` 非空后**做一次
  `b.enabled = FTBChunksOptions.showLayer(b.name)` 对齐（日志 `layer buttons synced: 2`）。
  ⚠ 不能提前调用 `ButtonState.getAllButtons()`：它会把当时为空的 `sortedButtons` 永久缓存（会导致地图按钮消失）。
- 验证：调 `ButtonState.toggleButton('ore_veins')` → `showLayer` 变 false 且 local/gtceu/client-config.snbt 的 `ore_veins` 被写成 false（之后恢复 true）。

### 环境插曲（不是本仓库的问题）
- 19:21–19:32 启动崩溃：主创 19:06 新装的 `InventoryProfilesNext-neoforge-1.21.1-2.2.5`（**不在 mods.lock**）的
  `ConfigScreenSettings.<clinit>` → `Features.ENABLE_PROFILES$delegate is null` NPE。已把该 jar 改名 `.jar.disabled` 临时禁用，
  其 config 已从备份恢复。要恢复：把 `.disabled` 去掉（但会再崩，需换版本/问作者）。
- 偶发 `FMLConfig ... getBoolConfigValue(...) is null` 启动崩溃（fml.toml 时序问题）：重试启动即可（删 fml.toml 也会重建）。


## 9. 2027-01-02：Java addon `gmnh-addon 0.1.0` 完成顺序 1–3 项

> 代码/构建说明见 [`gmnh-addon/README.md`](../../gmnh-addon/README.md)；jar 为 `gmnh-modpack/addon/gmnh-addon-0.1.0.jar`（实例 `mods\` 同文件）。
> 自研 addon 不写入第三方 `mods.lock.json`（仍 21 个第三方 mod）。

### 9.1 本轮改动

1. **魔法金属只能被魔法探矿仪探到**
   - `gmnh.addon.MagicOreMode extends ProspectorMode<Either<Material, BlockState>>`，只匹配 `gtceu:orichalcum / adamant / mithril` 的矿石方块；`09_gmnh_arcane_prospector.js` 的 `ProspectorScannerBehavior(3, 8, MagicOreMode.INSTANCE)`（2027-01-02 从第一参 2 调大到 3：内部 radius=参数+1=4，屏幕 5×5 → 7×7 chunk，共 49 chunk；符文 overlay 按 `chunkRadius` 动态适配）。
   - `OreModeScanMixin` 注入 GTCEu `ProspectorMode$1.scan` 的 HEAD 并 cancel，改跑 `GmnhOreFilter.scan`（同一 ORE 实例，仍保留 `mode == ProspectorMode.ORE` 判定）。普通探矿屏不再显示魔法矿。
   - `GTClientCacheMixin` 让魔法矿脉不进入普通 per-player 矿脉缓存（无普通地图图标、无“发现矿脉”聊天）；`FTBChunksRendererMixin.addMarker` 也拒绝魔法矿脉进入 `ore_veins` 表。普通探矿仪右键魔法矿/地表岩的 `SPacketProspectOre` 路径同样被这两个过滤器挡住。
   - 为解决 `ProspectorMode` 包级私有构造器：`META-INF/accesstransformer.cfg` 放宽构造器 + `src/main/java-stub` 编译用 stub（stub 不打包）。
2. **探矿仪屏幕内 3×3 矿脉节点连成星髓符文**（取代旧 9-bit 聊天进度）
   - `GmnhMagicTracker.onChunkScanned` 在 `ProspectorMapHandlerMixin` 的 ThreadLocal 玩家上下文里记录：每个 3×3 魔法矿脉格（中心 chunk = GT 原点 chunk）的 9-bit 扫描 mask + 材质计数，存 `ServerPlayer.getPersistentData()` 的 `gmnh_magic_v2`。
   - 用魔法探矿仪扫完某魔法矿脉格 **全部 9 个 chunk 且存在魔法矿** → 解锁写入 `GmnhRuneData`（overworld `data/gmnh_star_runes_v2.dat`）→ 聊天 `✦ 星髓符文·… 完整苏醒！` → `GmnhRuneCelebratePayload` 给解锁者 + `GmnhMapSyncPayload` 广播所有在线玩家。
   - 客户端 `ProspectorMapTextureMixin` 在 `updateTexture` TAIL 标记每格 `scanned/hasMagic`，在 `draw` TAIL 用 `GmnhRuneOverlay` 画 8 模板连线：节点按已扫 chunk 逐个点亮，模板节点齐全显示完整符文；解锁后保留 `CELEBRATE_MS = 2600ms` 庆祝态，之后该格符文从屏幕消失。模板 id 由中心 chunk 坐标确定性哈希分配（`RuneTemplates.templateId`）。
   - 解锁状态经 `gmnh_addon:map_sync` 同步；FTB Chunks 大地图/小地图在 `originChunk*16+8.5` 处加 `GmnhRuneMapIcon`（沿用 `gmnh:textures/map/rune_0..7.png`，IconScale 大地图 5 / 小地图 1）。
   - 旧 `server_scripts/gmnh_star_runes.js`、`client_scripts/gmnh_star_runes_client.js` 已删除；`gmnh:rune_sync` 旧 KJS 通道不再使用。原 client 脚本里唯一还需要的是 GTCEu 图层按钮状态对齐，已挪到新 `client_scripts/gmnh_map_layers_client.js`。
3. **普通 GT 矿脉规整 + 魔法矿脉独立图层/按钮**
   - `GmnhOreVeinIcon extends OreVeinIcon`，由 `FTBChunksRendererMixin` 对 `new OreVeinIcon(...)` 的 `@Redirect` 替换：`getPos` = `originChunk`（3×3 chunk 中心）方块中心；`getIconScale` = `oreIconSize/8`（大地图）/1（小地图）；`getMaterial` 取 `getAllMaterials().get(0)`（GTCEu 已按权重降序）；`draw` 只画该最高含量矿物的 raw-ore 图标；`addTooltip` 列出 3×3 矿脉全部矿物种类（LinkedHashSet 去重，前缀沿用 `oreNamePrefix`）。
   - 魔法矿脉：`MagicOreMode.scan` → `GmnhMagicTracker` 按玩家记录发现格与 3 种金属计数；`GmnhMagicVeinIcon` 在 3×3 中心画含量最高魔法金属，悬浮列出各金属探测计数。
   - **独立开关**：`GmnhConfig`（`gmnh_addon-client.toml` 的 `show_magic_veins`，默认 true）控制魔法矿脉 + 符文图标；`LargeMapScreenMixin` 在 GTCEu 的 3 个按钮（ore_veins/bedrock_fluids/hide_depleted）下方追加 SimpleButton（`gmnh:textures/map/rune_0.png` 图标）。**未**注册到 GTCEu `ButtonState`——因为 `ButtonState.toggleButton` 会互斥关掉其他按钮；GMNH 独立切换，可与 `ore_veins` 同时开。
   - 客户端 icon 列表按 `GmnhClientState.version()` 缓存；小地图每帧事件不再重复 new 对象。

### 9.2 关键发现：旧魔法矿脉注册其实从未生效（已修）

- GTCEu 8.0 把 `ore_vein` 做成 **data pack registry**（`GTRegistries.Keys.ORE_VEIN`，`CommonProxy` 的 `dataPackRegistry`），不走 startup 的 `RegisterEvent`。
  旧 `10_gmnh_magic_metals.js` 的 `GTCEuStartupEvents.registry('gtceu:ore_vein', …)` 回调**从未触发**：startup 仍 10/10 0 errors，但运行时 registry `keySet()` 里 `gmnh:` 定义数 = **0**，当然也没生成过魔法矿脉。
- 正确入口：**server 脚本** `ServerEvents.registry('gtceu:ore_vein', event => { event.create('gmnh:...').… })`（KubeJS 的 data pack registry 事件，GTCEu `registerServerRegistries` 注册了 codec+类）。定义已挪到 `server_scripts/gmnh_magic_veins.js`，startup 10 只留材质。
  - `/reload` 能触发 KJS 注册事件写出定义，但当前 `ServerLevel.registryAccess()` 不会换 registry；**必须重启**后定义才真正进 registry（重启后冒烟 `definitions=3`）。
- **StandardVeinGenerator.withMaterial codec bug**：GTCEu 8.0.0-SNAPSHOT 的 `CODEC_SEPARATE` 编码读 `ext.block.get()`/`ext.deepBlock.get()`/`ext.netherBlock.get()`，而 `withMaterial` 只填 `blocks`，KJS data pack 序列化时 NPE `ext.block is null`。`withBlock(() => …)` 能绕过该 bug 但 `withBlock` 同时把 block/deepBlock 设为同一方块；而且实测 Standard 生成器 cluster 40–44 只在原点附近 ~2×2 chunk 成矿，不能覆盖完整 3×3。
- **最终改用 `veinedVeinGenerator`**（GT 内置铜/铁同款）：`radius = clusterSize/2` 块，cluster 40/42/44、density 1.0、`veininessThreshold 0.01 / maxRichnessThreshold 0.175 / minRichness 0.7 / maxRichness 1.0 / edgeRoundoffBegin 3 / maxEdgeRoundoff 0.1`（同铜/铁）。`heightRangeUniform` 在 veined 前调用，builder 自动写 minY/maxY。Rhino 对 `oreBlock(Material,int)`/`oreBlock(BlockState,int)` 和 `VeinBlockDefinition` 构造都报 ambiguous → 用 Java `GmnhOreVeinFactory.configureVeined(g, name)` 设置（`oreBlock(material,1)` 在 Java 中无歧义；codec 的 material 分支在 GT 内置矿脉里已验证可用）。
- 由此得到：T0 三条脉定义存在且真实生成；24×24 chunk 新区域取样得 21 条魔法脉；veined 下多数格 9/9 chunk 有矿（例：格 483,483 的 9 chunk 计数全非零，或有边缘格个别 chunk 为 0，取决于噪声边缘），覆盖明显优于 Standard。

### 9.3 冒烟验证（纯文本 + 少量 CUA 实开屏幕）

- 最终启动：`Loaded 10/10 KubeJS startup scripts … 0 errors`、`Loaded 4/4 KubeJS client scripts … 0 errors`、`Loaded 4/4 KubeJS server scripts … 0 errors`；addon 日志 `initialized` / `client map hooks registered`；无 mixin invalid injection。
- 服务端 registry：`gmnh vein definitions=3`（`gmnh:orichalcum_vein` / `adamant_vein` / `mithril_vein`，材质 `gtceu:` 命名空间）；server 脚本注册日志 3 条。
- 生成/分布冒烟（临时 KubeJS probe，实例外不留）：在全新 24×24 chunk 区域（460–483）查询 `ServerCache.getNearbyVeins` 得 `magic veins=21`（后一次重载扩到 23），三种金属都出现；逐 chunk 用 `MagicOreMode.scan` 计数，多格 9/9 chunk 有矿；同一批 chunk 用真实 `ProspectorMode.ORE.scan` 过滤版得到 `ORE-mode magic leak = 0`。
- 符文解锁：上述魔法格中有效矿的（`total>0` 且 9 个 chunk 均扫描）全部解锁，解锁日志覆盖 8 种模板（十字/方环/交叉/王/角/反角/弓/二）；最终测试档累计 `runes=21 magicVeins=27`（含后续实开屏幕的 1 个新格 597,606 · 反角）。探测均为临时 KubeJS 驱动实际 `MagicOreMode.scan` + `GmnhMagicTracker`，不是只调 UI 假数据。
- 实开客户端（CUA 少量）：普通探矿仪（非魔法物品/普通模式）右键打开的屏幕侧栏只列黄铜矿/黄铁矿/…，**没有** Orichalcum/Adamant/Mithril（ORE 过滤生效）；在解锁格打开魔法探矿仪屏幕，显示 Orichalcum 橙色矿点、侧栏仅 Orichalcum、符文已隐藏；在未解锁的新格（中心 chunk 597,606）打开魔法探矿仪屏幕，自动扫描后服务端日志解锁 `星髓符文·反角 cell=(originChunk 597, 606)` 并同步；FTB 大地图正常打开、左侧可见新增符文按钮、无 addon 报错。客户端 celebration 帧因截图时机未捕获全貌，留给主创观感验收。
- 测试档状态：世界 `新的世界` 被冒烟写入 21 个已解锁符文 / 27 条玩家已知魔法脉（远区块 300–600 附近）；玩家已传回原出生点附近 `12.5 118 186.5`。如需干净验收新世界，删 `saves/新的世界/.../gmnh_star_runes_v2.dat` 与玩家 `gmnh_magic_v2` 即可（或开新档）。

### 9.4 下一步（顺序 4，未做）

- 低产加工链：粗矿/粉碎含杂矿 → 锭低比例（粗矿/产物比例低；选矿略提但仍紧）；
- 地表指示矿苗（`gmnh:<metal>_ore_indicator` 等 + surfaceIndicatorGenerator；注意 veined 生成器与 indicator 都按 codec 序列化）；
- T1 月球（`ad_astra:moon`，月银/月金/陨星金）与坠星（后期大量来源）；
- 普通矿脉 tooltip 是否要加权重/百分比、魔法符文作用/数值（沿用原设定“暂定”）。

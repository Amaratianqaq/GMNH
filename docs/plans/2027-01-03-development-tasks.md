# 2027-01-03 开发任务（主创指定，已执行）

> 状态：**已完成（done，2027-01-03）**：显示层修复与 P2 首批机器规则迁移均已实现、构建、启动冒烟并记录；视觉细节、图层开关与机器长流程待主创实机验收。写入日期 2027-01-02 晚，执行记录见文末。
> 开工前先读：[AGENTS.md](../../AGENTS.md)（尤其 2027-01-02 最高优先级协定）、[2027-01-02 基线/技术栈/代码风格文档](2027-01-02-baseline-tech-stack-and-code-style.md)、[gmnh-addon/README.md](../../gmnh-addon/README.md)、[星髓符文 §9](2027-01-01-star-runes-ftbchunks.md)。
> 本任务原本属于**显示层 hotfix + 极小改动**：优先修这 3 项，不启动 G2/G3/低产链等新内容，不做机器逻辑迁 Java 的大迁移，不把自动冒烟/packwiz 扩成额外工程。**2027-01-03 主创追加指令「执行迁移并继续开发任务」**：P2 首批稳定机器规则（两条 modifier/实例默认值）作为独立提交迁入现有 Java `gmnh-addon`，属小步迁移；不做全机器重写、不新建 `gmnh-core` 工程。
> 当前基线：MC 1.21.1 / NeoForge 21.1.268 / GTCEu `1.21.1-8.0.0-SNAPSHOT+20261231-071633-88f6516`（固定快照）/ KubeJS 2101.7.2-build.381 / `gmnh-addon 0.1.0`。

## 任务 1：修改矿脉地图显示（同格唯一图标 + 与符文横向紧邻）

### 主创原话

> 1，修改矿脉显示：当3*3区域内后发现含量更大的新矿石时，应删去旧矿石图标后再添加新的，保证图标无重叠，当3*3区域内同时有gt矿脉图标和星髓符文，不应重叠显示，应当横向紧邻显示

### 现状（2027-01-02 的 addon 0.1.0）

- 普通 GT 矿脉：`FTBChunksRendererMixin` 用 `@Redirect NEW OreVeinIcon` 替换为 `GmnhOreVeinIcon`；它仍在 GTCEu 的 `FTBChunksRenderer.oreElements`（`Table<ResourceKey<Level>, String, OreVeinIcon>`）里，key 是 `OreRenderLayer.getId(vein)` = `ore_veins@[center.x, center.y, center.z]`（含 Y）。
- 普通矿脉图标位置：`GmnhOreVeinIcon.getPos` = `veinMetadata.originChunk().getMiddleBlockPosition(centerY).getCenter()`（3×3 的 origin chunk 中心）。
- 符文图标：`GmnhRuneMapIcon` 的 `pos` = `originChunk*16 + 8.5`（同一 3×3 中心）。
- 因此当前若同一 3×3 cell（同一 `originChunk.x/z`）存在多个已发现矿脉（不同 Y / 不同定义 / 后续新发现），会有多个普通矿脉图标叠在同一 x,z；同时有普通矿脉与星髓符文时两者也在同一位置重叠。
- 魔法矿脉图标 `GmnhMagicVeinIcon` 与普通矿脉是不同图层；也要留意其与符文在同格的相邻观感（先按任务 1 要求处理 GT 矿脉 + 符文，魔法矿脉至少不新增重叠）。

### 要实现的行为

1. **普通 GT 矿脉：每个 3×3 cell 只保留一个图标（按维度 + origin chunk x/z 归并）**
   - 不要把“同一格多个不同 Y 的 `ore_veins@[x,y,z]`”都显示；地图上同一 3×3 区域只能看到一个普通矿脉图标。
   - 当该 3×3 区域内后来发现**含量更大**的新矿/新矿脉时：**先删掉旧图标，再添加新的**（新图标替换旧图标；不能新旧同时存在、不能有旧图标残影/重叠）。
   - “含量更大”的判定在实现时明确并写日志：至少拿到同 cell 已发现矿脉的 `definition().value().veinGenerator().getAllMaterials()` / 权重与主矿物（最高含量）比较；同权重时保持稳定顺序（例如保留已有、更新为新发现但不要两个）。若主创后续有更具体数值口径，以主创为准。
   - 若先在 cell 里发现低含量矿、之后发现高含量矿 → 地图只显示高含量新矿图标；若发现的是低含量/同等，不要产生第二个图标（可保留旧的或按统一规则取更高者，但**结果只有 1 个**）。
   - 实现方向（开工时先确认最小改法）：在 addon 的 `FTBChunksRenderer` 钩子/自己的 cell 索引里按 `(dimension, originChunk.x, originChunk.z)` 维护 winners；通过 `oreElements` 替换/移除旧 entry（或让 GTCEu 的 `FTBChunksPlugin` 只看到归一后的集合），不要大规模重写 GT 地图层。注意 `GTClientCache.addVein` 与 `FTBChunksRenderer.addMarker` 两个入口都可能写表（当前 `FTBChunksRendererMixin` 已有 `addMarker` 注入与 `GTClientCacheMixin`）；还有 per-player 缓存读回（`readDimFile` 直接 `renderer.addMarker`）要同样经过归并，避免重进世界旧图标重复出现。
   - 验收：在大地图同一 3×3 cell 发现/存在两个不同 Y/不同矿定义时，只显示一个最高含量图标；替换时旧图标消失；小地图同样无重叠。日志给 `[GMNH Addon] ore cell winner ...` 方便纯文本确认。

2. **普通 GT 矿脉图标与星髓符文在同一 3×3 cell 同时出现时：横向紧邻、不重叠**
   - 两者都在该 cell 中心时，当前会叠在一起；需要把显示位置横向错开（保持同一 y/z，x 方向左右相邻），例如普通矿脉图标在中心偏左、符文在中心偏右（或反过来，统一即可），**紧邻且不重叠**；不要只靠透明度或 z 顺序遮住。
   - 偏移是**显示位置**偏移：逻辑上符文/矿脉仍属于该 3×3 中心，解锁判定、点击/hover 命中都要正常。若某层被关掉（例如 `ore_veins` 关或 `show_magic_veins` 关）只剩另一个图标时，可以不偏移/回到中心（实现时优先简单一致：根据当前同时可见情况决定是否偏移，或固定一侧偏移，但确保两图标同时出现时相邻不叠）。
   - 偏移量与图标实际渲染宽度匹配：大地图 `getIconScale` 当前 ore = `oreIconSize/8`、rune = 5.0，缩放后图标像素宽随 tileSize 变；用固定 block 偏移时需按 scale 估算足够距离（或自定义 draw 内横向布局）；验收时至少在大地图一个共同出现的 cell 截图确认。
   - 注意：`GmnhRuneMapIcon` 继承 `MapIcon.SimpleMapIcon` (`pos` 字段)，位置调整可在构造/`getPos`/事件添加时做；不要改坏 `GmnhRuneOverlay` 屏幕符文（屏幕内仍以 cell 中心绘制，本次只要求 FTB 地图图标）。
   - 验收：同一 3×3 区域同时有 GT 矿脉图标 + 已解锁星髓符文 → 地图上水平并排两个图标，互不遮挡；关闭任一图层或换到无矿脉/无符文的 cell 行为正常；小地图同样适用。

## 任务 2：修复小地图矿脉标识位置与显示

### 主创原话

> 2，修改小地图中矿脉标识不在3*3区域中心且仅表现为红色外轮廓的问题

### 现状 / 待定位

- 当前自定义普通矿脉图标 `GmnhOreVeinIcon`（`GmnhMapDraw.drawRawOre`）在大地图可见，但 FTB Chunks **小地图（MapType.MINIMAP）**里矿脉标识表现为**不在 3×3 区域中心**、且**只剩红色/暗色外轮廓**（看起来像空框），不是正常的最高含量矿物 raw-ore 图标。
- 明天先定位根因，再最小修（不要盲改）：
  - 位置链路：`GmnhOreVeinIcon.getPos` → FTB Chunks 小地图 `MapIcon` 绘制（`FTBChunksClient.renderHud` 等）；确认小地图 `getPos` 是否被其他 `MapIcon`/transform 影响，是否与 `getIconScale(MINIMAP)`、图标尺寸/裁剪/中心偏移有关；也可能是同 cell 多图标重叠导致视觉中心偏移。
  - 显示链路：小地图传给 `draw(mapType=MINIMAP, x,y,w,h, outsideVisibleArea, iconAlpha)` 的 w/h 可能很小（例如 6px）。目前 `GmnhMapDraw.drawRawOre` 的 border 粗细 `Math.max(1, iconSize/16)` 在极小 w/h 下可能覆盖整个图标，只剩 border 色块；或小地图分支的图标选择/alpha/blit 与大地图不同。检查 `GmnhMapDraw` 的 border 与 rawOre 贴图 blit、`GmnhOreVeinIcon.getIconScale`（大地图 `oreIconSize/8`、小地图当前 1.0）、`iconAlpha`、`InventoryMenu.BLOCK_ATLAS` sprite 在小地图是否可用；也可能与 `GmnhMagicVeinIcon`/`GmnhRuneMapIcon` 的样式混淆，先通过一个已知矿脉 cell 在小地图日志/截图确认是哪一个类。
  - 要求：
    1. 小地图矿脉标识回到其 3×3 区域中心（与大地图语义一致；不要因为同一 cell 多矿脉/符文相邻偏移造成“偏离中心”误判——与任务 1 的偏移规则统一）。
    2. 小地图显示正常的矿石图标（最高含量矿物的 raw-ore 图标/正常配色），不再仅红色/暗色外轮廓；必要时对 MINIMAP 用简化 draw（如小尺寸去 border / 直接 blit 图标，或按 mapType 调整 border 与缩放），但**不要破坏大地图现有图标和 tooltip**。
    3. 不大改 FTB Chunks/GTCEu 上游代码；优先在 `GmnhOreVeinIcon` / `GmnhMapDraw` / `GmnhMagicVeinIcon` / `GmnhRuneMapIcon` 与 addon mixin 内解决；改动保持最小，不引入新依赖。
- 验收（主创实机看为主）：在小地图可见范围内开一个已发现矿脉，标识位于 3×3 中心、形状/颜色是可辨认的矿物图标；放大/缩小/旋转小地图、开启/关闭图层、与符文同格时无重叠；大地图原有显示无回归。AI 侧记录定位依据与启动/无报错日志。

## 任务 3：按新协定用最小工作量完成修正

> 3，根据更新后的开发协定/技术栈等的约定，以尽可能小的工作量修正项目

- 遵守 [2027-01-02 基线/技术栈/代码风格文档](2027-01-02-baseline-tech-stack-and-code-style.md) 与 AGENTS：
  - 地图修复本身仍是**显示层小修**，只改 `gmnh-addon` Java 层 MapIcon/索引/相关 mixin；KJS 仅因追加的机器规则迁移而改 03/04；数据/JSON 未动。
  - **最小工作量 / 最小 diff**：只改与任务 1/2 直接相关的类/方法；不重构整个 addon、不新起 `gmnh-core` 工程、不新增 G2/G3/魔法金属加工链/矿苗/T1/坠星内容、不扩大到 packwiz/CI 工程。机器迁移仅两条已稳定规则，按主创追加指令执行。
  - 先纯文本/日志定位，CUA 只在必须验证小地图视觉/位置时极少量使用；视觉最终由主创验收。
  - 重用已有结构：`GmnhOreVeinIcon`/`GmnhMapDraw`/`GmnhRuneMapIcon`/`GmnhMagicVeinIcon`、`FTBChunksRendererMixin`/`GTClientCacheMixin`/客户端 state；性能遵守 AGENTS（按 cell 索引查表，不 O(n²)、不每帧新建对象，缓存按 sync 版本）。
  - 代码风格：Java 21、`gmnh.addon`、中文 Javadoc/注释讲理由、显式类型、4 空格；mixin 单一职责并登记到 `gmnh-addon/README.md`；日志 `[GMNH Addon]`；临时 `zz_gmnh_*` probe 用完删，不入库/不留实例。
  - 提交：`fix(addon): ...` / `tweak(...)` / `docs: ...`，一个提交一件事；同步更新 `gmnh-addon/README.md`、本次任务文档/交接/CHANGELOG 的必要部分；jar 三处 SHA-256 对齐。
- 最低验证门槛（AI 自己做，写进提交/文档）：
  - `gmnh-addon/build.ps1 -DeployToPack -Install` 编译通过；build / pack / 实例 `mods` 的 `gmnh-addon-0.1.0.jar` SHA-256 一致。
  - 启动日志：KubeJS startup/client/server `0 errors and 0 warnings`；addon `initialized` / `client map hooks registered`；无 `InvalidInjection`；`gmnh vein definitions=3`；`Found N recipes` 0 failed。
  - 日志断言：同 cell 替换 winner（旧图标删除/新图标加入）、同时有矿脉+符文时位置偏移、`map sync` 正常；无 addon error。
  - 若需要临时 KubeJS probe，只放实例，验证后删除，不提交；若 CUA 截图，只做最少次数，具体视觉效果交主创确认。
  - 最后更新本文件状态（从 planned → done，记录实际改动/证据/待主创验收项）并 push `origin/main`。

## 开工前检查清单（抄用）

1. `git status -sb`、`git fetch` 确认 `origin/main` 最新；读 `AGENTS.md` 与基线/技术栈文档。
2. 看 `gmnh-addon/src/main/java/gmnh/addon/GmnhOreVeinIcon.java`、`GmnhMapDraw.java`、`GmnhRuneMapIcon.java`、`GmnhMagicVeinIcon.java`、`GmnhMapIcons.java`、`FTBChunksRendererMixin.java`、`GTClientCacheMixin.java`。
3. 确认当前运行实例/测试档状态（`saves/新的世界` 有 21 条远区块解锁符文 / 27 条已知魔法脉）；需要干净对照可另开新档。
4. 先做任务 1 的同 cell 归并 + 横移，再做任务 2 小地图定位/渲染；每步小改后重启/冒烟，最后统一写文档与提交。

## 执行记录（2027-01-03 完成）

### A. 任务 1：矿脉地图显示

- **普通 GT 矿脉按 cell 归并**：新增 `GmnhOreIconIndex`，key = `(维度, originChunk.x, originChunk.z)`，每个 cell 只放一个 winner。含量分数 `dominantWeight * 1_000_000 + min(totalWeight, 999_999)`（`VeinGenerator.getAllEntries()` 的 chance 权重；先比最高含量矿物，再比总权重并封顶）。后来者分数 **更高**时先从 `FTBChunksRenderer.oreElements` 删除旧 entry、再写入新 `GmnhOreVeinIcon`；低分/同分直接返回 false（不产生第二个图标）；同 id 更新只替换。`FTBChunksRendererMixin` 现在接管 `addMarker` 的 HEAD（不再用 `NEW OreVeinIcon` redirect），并注入 `removeMarker`/`clear` 清索引；per-player 缓存 `readDimFile` 也调用 `addMarker`，同样归并。
- **JourneyMap 同步归并**：`GmnhJourneyMapIndex` + `JourneymapRendererMixin` 对 JourneyMap markers 使用同口径分数；替换时从 GT 的 `markers` 表与 JourneyMap API 移除旧 overlay 再让 GT 原方法加新；`removeMarker`/`clear` 清理。
- **横向紧邻**：新增 `GmnhMapLayout`。同一 cell 按 `普通矿脉(0) → 魔法矿脉(1) → 符文(2)` 计算可见集合，只有一个可见时偏移 0；多个时按世界宽度 ore/magic 16 blocks、rune 20 blocks、gap 2 blocks（大地图缩放不变）居中排开。可见性：ore 需 `GmnhOreIconIndex.hasEnabledOre`（含 `ore_veins` 图层与 depleted 隐藏状态）；magic/rune 需 `GmnhConfig.showMagicVeins()` 且 `GmnhClientState` 已同步。`GmnhOreVeinIcon`/`GmnhMagicVeinIcon`/`GmnhRuneMapIcon` 的 `getPos` 都走该布局；只为显示偏移，逻辑 cell 不变。魔法 cell 集合按 `GmnhClientState.version()` 缓存（O(1) 查表）。

### B. 任务 2：小地图矿脉标识（最终定位：JourneyMap，不是 FTB minimap）

- **根因**：
  1. 实例 `config/ftbchunks-client.snbt` 的 `minimap.enabled=false`，可见的小地图来自 JourneyMap（`journeymap.minimap.config` enabled=true）。任务原文写的是 FTB Chunks 小地图，但实机小地图是 JourneyMap。
  2. JourneyMap 的 GTCEu 叠加层在 `journeymap/config/6.0/addons/addon.gtceu.config` 的 `ore_veins.value` 初始为 false；置 true 复现出“红色外轮廓”。根因是 GTCEu `JourneymapRenderer.createMarker` 用 `oreVein.center()`（带 ±12 偏移，不在 originChunk/3×3 中心）；`createOreImage` 把 `TextureAtlasSprite.getPixelRGBA` 返回的 ABGR 当 RGBA 乘材质色，红色通道进入 alpha → 图标只剩红色轮廓。
- **修复**：
  - `JourneymapRendererMixin` 对 `createMarker` 内 `oreVein.center()` redirect → `originChunk.getMiddleBlockPosition(center.y)`（3×3 中心、保留原 Y）；对 `createOreImage(vein)` redirect → `GmnhJourneyMapIcons.createOreImage`（统一 ABGR 乘法、主色+secondary 混合、按材质缓存 NativeImage）；addMarker 前按 JM winner 归并并拒绝魔法矿脉。
  - FTB Chunks minimap 分支仍修好（若开启 FTB minimap）：`GmnhMapDraw.drawRawOre` 增加 border 开关；`GmnhOreVeinIcon.draw` 只在 `mapType.isLargeMap()` 时画 border（旧代码在小地图 w=h=1 的缩放 pose 里仍按 iconSize/16=2 画 border，会盖住整个图标）；小地图矿脉 `getIconScale` 2.0、符文 1.5。大地图保留原 scale 与 border。
  - 实例 JourneyMap `addon.gtceu.config` 的 `ore_veins.value` 已改为 `true`（为复现并保持小地图可见矿脉标识；此文件是实例配置不是仓库文件）。

### C. P2 首批稳定机器规则迁入 Java（主创追加）

- 新增 `GmnhMachineRules`：`createBrassOverpressureFurnace`（4 并行）、`brassOverpressureFurnaceModifier`（GTCEu 蒸汽并行修正 → EUt×0.5 → 按 `parallels` 每份独立 25% 掷骰；成功 n 份以 `chance==maxChance` 必出 Content 追加 n 个 `gmnh:raw_grace_ore`）、`createGraceRefiningTower`（1 并行）、`graceRefiningTowerModifier`（`BlockPattern.getSlices()[2].getActualRepeats()` 得 2..5 层 → `setMaxParallels(clamp(layers-1,1,4))` → 蒸汽并行修正 → EUt×0.5）。
- `03_gmnh_brass_overpressure_furnace.js` / `04_gmnh_grace_refining.js` 删除重复的 `addGraceByproduct`、`HALVE_STEAM_EUT`、`countTowerLayers`、`refineTowerModifier` 等规则代码；只保留注册/pattern/tooltip/模型与配方内容，`instanceFactory`/`recipeModifier` 调用 Java helper。与旧实现逐行等价；未迁机器注册/pattern/配方数值。

### D. 验证证据（2027-01-03 最终构建）

- 最终 jar：`gmnh-addon-0.1.0.jar`，70,930 bytes，SHA-256 `C4F647156A04EAA38A30AE9304140D95EEBA8980ED4E41C8D07FC1633262E3BB`；`gmnh-addon/build`、`gmnh-modpack/addon`、实例 `mods` 三处一致。
- 启动：KubeJS startup `Loaded 10/10 ... 0 errors and 0 warnings`、client `Loaded 4/4 ... 0 ...`、server `Loaded 4/4 ... 0 ...`；`[GMNH Addon] initialized`、`client map hooks registered`；无 `InvalidInjection`/addon error；3 条魔法矿脉注册（orichalcum/adamant/mithril）；`Found 38,023 recipes (skipped 37)`、`0 failed recipes`。
- 登录读回：`map sync (login) -> wangzaicolor: runes=23 magicVeins=29`；旧存档缓存读回触发：FTB `ore icon replace cell=(12,-12) old=ore_veins@[198,14,-184] new=ore_veins@[198,-20,-192] score=3000006->5000011`、JourneyMap `journey ore icon replace ...` 同格同分数；另有 `(15,-9) 3000008->5000010`、`(9,-12) 3000006->4000006`；后续登录未回退旧图标。
- 截图级冒烟（少量 CUA）：JourneyMap 小地图修复后，玩家 `180 120 -184` 时目标 cell `(12,-12)`（中心 `200.5,-183.5`）在玩家正东 20 blocks 处显示正常灰/橙色 raw-ore 图标，不再是红轮廓；FTB 大地图在 `7580 120 7510` 打开 M，符文格 `(474,468)` 附近可见符文/魔法矿脉同一行相邻，普通矿脉格 `(12,-12)` 只显示一个 winner。
- **待主创实机验收**：JourneyMap 小地图放大/缩小/旋转/`ore_veins` 开关；FTB 大地图 `ore_veins` 与 `show_magic_veins` 开关后的重排、hover/tooltip；黄铜超压熔炉与炉泪精炼塔真实运行（4 并行、每份独立 25% 副产期望、层数→并行、蒸汽 EUt×0.5）。机器规则本轮仅编译/启动/日志冒烟，未跑长流程产线；不把视觉或长流程写成已验收。
- 未做（保持后续）：G2/G3、低产链/矿苗/T1 月球/坠星、packwiz、稳定机器全量迁移、自动冒烟 CI。

## 追加批次：P2 第二批迁移与问题修复（2027-01-03，主创「分任务执行迁移和问题修复」）

> 按上一轮审计逐项处理；每项单独提交，最终统一构建/同步/启动冒烟。

### E. Task 1 — 删除过期空储罐拆除保护（`440b27d`）

- 删除 `kubejs/client_scripts/gmnh_tank_break_guard.js`（并同步从实例删除）。依据：锁定快照 `QuantumTankMachine` 已无 `saveCustomPersistedData`/`stored.save`，改用 `@SaveField` → `SyncDataHolder.serializeNBT`（单字段异常只记录日志）；旧脚本只会继续拦截左键拆空罐并显示 7.0.2 过期提示。**待主创实机拆空量子/创造储罐回归**。

### F. Task 2 — 蒸汽输入仓独占 Java mixin（`d261d52`）

- 新增 `SteamHatchSharingMixin`：`MultiblockPartMachine.canShared(...)` HEAD，`(Object)this instanceof SteamHatchPartMachine` → false；覆盖原版 `gtceu:steam_input_hatch` 与黄铜仓（之前 KJS 的 postInit supplier 替换从未生效，原版仓仍可共享）。`06_gmnh_brass_steam_parts.js` 删除整套手写 Rhino `JavaAdapter.execIdCall` hack，直接 `new SteamHatchPartMachine(info)`；清理引用已删除 `gmnh_part_texture_refresh.js`/旧 `IS_FORMED` 行为的过期注释；注册与模型 builder 暂留 KJS。
- **日志实测**（临时 probe，已删除）：`21,97,18 / 21,97,22 / 23,97,18 / 23,97,22` 四个 `SteamHatchPartMachine` 均 `canShared=false`；`21,97,20 / 22,97,20 / 23,97,20` 三个 `SteamItemBusPartMachine` 均 `canShared=true`。

### G. Task 3 — 结构检测器与高亮迁 Java（`e6fd2e3`）

- 新增 `GmnhStructureDetector`：NeoForge `PlayerInteractEvent.RightClickBlock`，客户端/服务端均取消右键；服务端读取 `MultiblockControllerMachine` 的 `PatternState`/`PatternError`，支持 `BlockMatchingError.getBlocks()` 与 `PartAbilityError.getPartAbilityName()`，聊天提示原文案；非全局错误登记 `GmnhStructureHighlights`。
- 新增 `GmnhStructureHighlights`：`(ResourceKey<Level>, BlockPos)` → 高亮记录 HashMap；`ticksLeft=100`、`age` 每 2 tick 发 12×9 dust 粒子，过期 iterator 删除；同位置再次登记只刷新；`ServerTickEvent.Post` 监听；空表直接 return。无全局 JS 数组/每帧新列表。
- 删除 181 行 `kubejs/server_scripts/gmnh_structure_detector.js`；`07_gmnh_structure_detector.js` 仍只注册道具/提示。
- **实测**：临时 probe 调用 `GmnhStructureHighlights.add(level,(21,97,21))` 后持续 tick 无异常；右键检测的聊天/取消 UI/粒子观感待主创实机验收。

### H. Task 4 — SafeMode bloom 刷新 workaround 迁 Java（`fdc1888`）

- 新增 `GmnhBloomRefresh`（`BlockEvent.BreakEvent`，`ServerPlayer` → `PacketDistributor.sendToPlayer`）、`GmnhBloomRefreshPayload`（`gmnh_addon:bloom_refresh`，x/y/z varint）、`GmnhBloomRefreshClient`（清 `BloomRenderer.SafeMode.BLOOM_BUFFERS`（close VertexBuffer）/BUILDERS/BYTE_BUFFERS/SORT_STATES，`setSectionDirty`）。
- 删除 `gmnh_bloom_refresh_signal.js` 与 `gmnh_bloom_refresh.js`，同步删除实例文件；不再使用 KubeJS data channel。8.0 快照源码仍含 SafeMode 缓存字段，故保留 workaround；**破坏 emissive 方块后的 bloom 视觉回归待主创**。

### I. Task 5 — 地图按钮对齐 Java + 小收尾（`f39b5c3`）

- `GmnhClientBootstrap` 注册一次性 `ClientTickEvent.Post`：`Layers.allKeys()` 非空后取 `ButtonState.getAllButtons()`，逐项 `button.enabled = FTBChunksOptions.showLayer(button.name)`，日志 `[GMNH Addon] layer buttons synced: 2`；删除 `gmnh_map_layers_client.js`。
- `GmnhJourneyMapIcons.clear()` 在 `JourneymapRendererMixin.clear` 调用（释放按材质缓存的 NativeImage）；`playerAccepts` 用 `GTCEu.MOD_ID` 替代硬编码 `"gtceu"`。

### J. 最终验证与剩余债务（第二批）

- **jar**：`gmnh-addon-0.1.0.jar` = 84,136 bytes，SHA-256 `9979CF5F2A60376E8143EF825F243C7737B4D66670EF54DAC28D835BBCBB6A1C`；build/pack/实例三处一致。
- **启动（干净实例，临时 probe 已删）**：KubeJS startup `10/10`、client `1/1`（仅 KubeJS 自带 `main.js`，GMNH 已无 client_scripts）、server `2/2`，全部 0 errors/0 warnings；`[GMNH Addon] initialized`、`client map hooks registered`、`layer buttons synced: 2`；无 InvalidInjection / addon error / warn；3 条魔法矿脉注册；`Found 38,023 recipes (skipped 37)`、`0 failed recipes`。
- **实例同步**：新增 jar 已装；删除实例中的 `gmnh_tank_break_guard.js`、`gmnh_bloom_refresh_signal.js`、`gmnh_bloom_refresh.js`、`gmnh_map_layers_client.js`、`gmnh_structure_detector.js`；`06_gmnh_brass_steam_parts.js` 已更新。
- **仍留 KJS（均为内容/注册/模型胶水）**：startup 00/02/03/04/05/06/07/08/09/10；server `gmnh_magic_veins.js`（矿脉内容）+ `gmnh_g1_recipes.js`（配方删改）；无 GMNH client_scripts。后续可做：03/04 整机注册/pattern 全迁 Java（然后删 00 overlay tracking）；06 部件注册/模型 builder 全迁；recipes/ore numbers 继续留在内容层。
- **待主创实机验收**：空量子/创造储罐拆除不崩；结构检测器右键与粒子；破坏方块后的 bloom 残留是否消失；地图按钮初始 enabled 与 JourneyMap/FTB 图层开关；第一批遗留的 JourneyMap 缩放/旋转、FTB 相邻 hover/tooltip、黄铜炉/炉泪塔真实运行（4 并行/每份独立 25%/层数→并行/蒸汽 EUt×0.5）。自动冒烟 CI/packwiz 仍未实装，未开新内容。

## 第三批：整机注册 / pattern / 模型生成迁 Java（2027-01-03 `edea66d`，主创「验收通过，继续清理」）

### K. 改动

- 新增 `GmnhMachines`：用 `GTRegistration.REGISTRATE`（仍注册为 `gtceu:` 命名空间，世界内方块 ID/存档不变）注册：
  - recipeType `gmnh_grace_refining`（maxIO 3 item in / 1 item out / 0 fluid / 0 fluid，IO.IN，group gmnh）；
  - `gtceu:gmnh_brass_overpressure_furnace`（SteamParallel + `GmnhMachineRules::createBrassOverpressureFurnace`；3 层 pattern、Y_AXIS、H 接受 facing=UP × 四种 upwards_facing、`steam` / `steam_input_bus` / `steam_output_bus` abilities、electric_furnace、brass modifier、alwaysTryModifyRecipe、output limit 2、tooltip、`workableCasingModel(gmnh:block/brass_overpressure_casing, gmnh:block/machines/brass_overpressure_furnace)`）；
  - `gtceu:hp_gmnh_grace_refining_tower`（3 层切片 + `sliceRepeatable(0,3)`、NON_Y_AXIS、NON_Y_AXIS 的四边中点 H、各仓室限制、gmnh_grace_refining、graceTower modifier、tooltip、`sidedWorkableCasingModel(gmnh:block/grace_tower_brick, gmnh:block/machines/grace_refining_tower)`）；
  - `gtceu:hp_gmnh_brass_steam_{input_bus,output_bus,input_hatch}`（等价原 KJSSteamMachineBuilder 仅 high pressure：ROTATION ALL、ability、tier 1、VENT_DIRECTION BACK、IS_FORMED false、无 RECIPE_LOGIC_STATUS、固定 gmnh 黄铜静态模型 + bottom/top/side replaceable、allowCoverOnFront true、tooltip；hatch 由 `SteamHatchSharingMixin` 保证不可共享）。
  - 迭代用的废弃 API 已改成非废弃：黄铜 H 用 `Predicates.states(upStates).setController(true)`，塔用 `Predicates.controller(definition)`。
- 新增 `GmnhMachineModels` + `GTDynamicResourcePackMixin`（client）：在 GT 动态资源包两参构造 RETURN（一参委托）为 5 个 Java builder 复用 `GTMachineModels.createMachineModel(...)` / `RuntimeBlockstateProvider.INSTANCE` 生成 blockstate/model；在 Java 中登记 20 个 `gmnh:` overlay 纹理（原 00 的 trackGenerated）。构建日志新增 `generated runtime models for 5 Java machines`。
- 删除 KJS startup：`00_gmnh_overlay_tracking.js`（45 行）、`03_gmnh_brass_overpressure_furnace.js`（104 行）、`04_gmnh_grace_refining.js`（83 行）、`06_gmnh_brass_steam_parts.js`（92 行）。
- 新增 `kubejs/client_scripts/gmnh_machine_lang.js`：仅本地化（zh_cn/en_us 五个 `block.gtceu.*` 显示名）；新增 `kubejs/assets/gtceu/models/item/gmnh_brass_overpressure_furnace.json`（parent `gtceu:block/machine/gmnh_brass_overpressure_furnace`）。

### L. 验证证据（最终构建）

- jar `gmnh-addon-0.1.0.jar` = **95,169 bytes**，SHA-256 `2396AA43BD71060519E838AA405A1B0CCB419F1CB6C49446BC2B7FD295AF7F6A`；build / pack / 实例三处一致。
- KubeJS startup `6/6`、client `2/2`（`gmnh_machine_lang.js` + KJS 自带 main.js）、server `2/2`，全部 0 errors / 0 warnings；无 `InvalidInjection` / addon error / warn。
- `[GMNH Addon] machines registered (Java): 2 multiblocks + 3 steam parts, recipe type gmnh_grace_refining`；`initialized`；`tracked 20 gmnh overlay textures via RuntimeExistingFileHelper.INSTANCE`；`generated runtime models for 5 Java machines`（资源重建两次各一次）；`client map hooks registered`；`layer buttons synced: 2`。
- 3 条魔法矿脉注册正常；`Found 38,023 recipes (skipped 37)`；`0 failed recipes`；登录 `map sync (login) ... runes=48 magicVeins=58`（主创验收期间存档已增长）。
- 少量 CUA 截图：玩家 `26 37 105` 附近旧测试结构（黄铜炉、炉泪塔、黄铜蒸汽部件）正常渲染，模型与 overlay 未丢失；结构/朝向/成型逻辑为逐项等价迁移，**待主创实机验收**。

### M. 当前剩余 KJS（全部内容/本地化，无逻辑）

- startup 6 个：`02_gmnh_grace_items.js`、`05_gmnh_brass_casing.js`、`07_gmnh_structure_detector.js`、`08_gmnh_grace_material.js`、`09_gmnh_arcane_prospector.js`、`10_gmnh_magic_metals.js`（物品/方块/材质/道具内容注册）。
- client 1 个 GMNH 脚本：`gmnh_machine_lang.js`（仅机器显示名）；server 2 个：`gmnh_magic_veins.js`（矿脉数值内容）、`gmnh_g1_recipes.js`（配方删改）。
- 无机器注册、pattern、tick、网络、状态、渲染/模型逻辑留在 KJS；`gmnh-core` 就是现有 `gmnh-addon`，无第二工程。
- **待主创实机验收**：Java 注册后的机器成型/朝向/模型/贴图/配方类型 GUI、黄铜炉与炉泪塔真实运行（4 并行/每份独立 25% 副产/层数→并行/蒸汽 EUt×0.5）、以及前两批空罐拆除/结构检测器右键粒子/bloom 残留/地图按钮与图层开关。自动冒烟 CI、packwiz 仍未实装；未开新内容。

### N. 验收反馈修复：机器名汉化缺失（2027-01-03）

- 主创验收反馈：第三批 Java 注册后机器可正常使用，但机器中文名缺失。定位：`gmnh_machine_lang.js` 用了 `ClientEvents.lang` 的**两参** `event.add(key, value)`，KubeJS 内部固定按 `"minecraft"` 命名空间写入；机器名键实际属于 `gtceu` 命名空间（`block.gtceu.*`），因此查不到翻译。
- 修复：`zh_cn`/`en_us` 各 5 个键全部改成三参 `event.add('gtceu', key, value)`。临时客户端 probe（已删除）调用 `Component.translatable(key).getString()` 日志实测：`黄铜超压熔炉`、`炉泪精炼塔`、`黄铜蒸汽输入总线`、`黄铜蒸汽输出总线`、`黄铜蒸汽输入仓` 全部正确解析。
- 最终干净重启（无 probe）：KubeJS startup `6/6`、client `2/2`、server `2/2` 全 0 errors/0 warnings；addon 日志 `machines registered (Java)`、`tracked 20`、`generated runtime models for 5 Java machines`，无 InvalidInjection/addon error。jar 未变：95,169 bytes / SHA-256 `2396AA43BD71060519E838AA405A1B0CCB419F1CB6C49446BC2B7FD295AF7F6A`。

### O. 验收反馈修复：星髓符文数量异常计入（魔法矿越界溢出）

- 主创截图/反馈：稀疏矿脉碎片激活 3 种符文，怀疑普通 GT 矿脉顶掉生成。**查明不是普通 GT 矿脉替换**：GTCEu `VeinedVeinGenerator` 圆心 `vein.center()` 可偏离 origin chunk 中心 ±`oreVeinRandomOffset`(12)，半径 `clusterSize/2`（山铜 44→22）；圆心靠边时矿脉边缘越过 3×3 chunk cell 边界。旧 `MagicOreMode.scan` 把溢出矿计入探测结果/NBT，`onChunkScanned` 以“有任何魔法矿的 chunk 所属 cell”计为矿脉；扫描 9 chunk 后，邻格伪符文也解锁。
- **存档证据**：`gtceu_ore_vein_cache.dat` 中玩家所在 `(-21,-18)` 有真实 `gmnh:orichalcum_vein` center `(-320,21,-276)`；`(-24,-18)`（5 个山铜，来自 `(-27,-18)` 山铜脉边缘）、`(-21,-24)`（323 个精金，来自 `(-18,-24)` 精金脉边缘）、`(-18,-18)`（26 个山铜，来自 `(-21,-18)` 脉边缘）都不是真实魔法矿脉格。旧玩家 NBT：305 个扫描格、63 个正计数格、53 个已解锁符文；对照 GT 真实 magic-vein origin 只有 34 个真实，19 个是伪符文。
- **修复代码**：
  - 新增 `GmnhMagicVeinIndex.hasMagicVein(ServerLevel, ox, oz)`：查询 GT `ServerCache` 的服务端持久化 `GeneratedVeinMetadata`，只认 `originChunk==cell` 且 `GmnhMaterials.isMagicVein` 的矿脉（以 origin chunk 中心 ±32 格查询，覆盖 ±12 圆心偏移）。
  - `MagicOreMode.scan`：chunk 所属 cell 无真实魔法矿脉时直接 return（溢出矿不进入 storage/探测图/计数，不触发 onChunkScanned）；`GmnhMagicTracker.onChunkScanned` 再次校验，不记录伪格。
  - 清理迁移：`GmnhRuneData.retainValid(LongPredicate)` + `GmnhMagicTracker.pruneInvalidData`（在 `sendSync` 的 login/respawn 时调用）：删除解锁表中无真实魔法矿脉的符文；删除玩家 NBT 中零计数格及无真实矿脉的正计数伪格，保留真实矿脉进度。真实矿脉的扫描进度/已解锁符文不被破坏。
- **验证**：临时 server probe `zz_gmnh_rune_probe.js`（已删除）实测：伪格溢出 chunk `(-20,-24)`、`(-25,-18)` 的 `probeScan` 为 `0,0,0`；真实格 `(-18,-24)` 的 `(-19,-24)` chunk 仍为 `0,390,0`（390 个精金）；真实玩家格 `(-21,-18)` 校验通过。登录日志 `pruned invalid rune data player=wangzaicolor removedRunes=19 removedCells=270` → 53→34 个解锁、305→35 个扫描格，保留 34 个全部对应真实 magic vein。备份（仅本地 `.tmp_ref/backup_before_rune_fix_20270102_1818`，不入库）。
- **构建/启动**：jar 97,448 bytes，SHA-256 `D40FA076B7440AEBD6B55688A04E66E31F7F6A1D24B9E6A30383A91B55F8BE0D`；build/pack/实例一致。probe 已删的干净重启：KubeJS startup 6/6、client 2/2、server 2/2 全 0 errors/0 warnings；addon machines registered/模型/overlay/recipes 正常；无 InvalidInjection/addon error。**待主创**：新位置重开探矿屏确认伪符文碎线消失、真实矿脉仍正常显示/解锁；旧存档清理结果下次正常存盘后落盘（如未落盘下次登录会自动再清理）。

### P. 主创追加：加入星髓符文发现限制（区域唯一 + 矿脉规模决定概率）

- **需求**：每次发现矿脉都给一个符文，密集生成处即可点亮一半以上，过于简单；接受主创建议的组合：区域唯一 + 矿脉规模决定成功率。未新增符文种类/美术（8 模板不变）。
- **规则实现 `GmnhRuneRules`**：
  - `MIN_DISTANCE_CHUNKS=9`（144 格）：世界已解锁符文格中若存在与本 cell 中心格坐标欧氏距离 < 9 chunks 的符文，返回 `TOO_CLOSE`，不生成第二个；玩家需离开该范围找其它矿脉。同位置已解锁由 isUnlocked 处理。
  - `chanceFor(total) = 1500 + clamp(total,0,2800)*7000/2800`（万分比）：tiny/0→0（total<=0 提前返回），63 矿→16.57%，2800+→85% 封顶；大矿脉显著更易凝聚符文。
  - `rollFor(ox,oz)`：独立于模板的坐标确定性哈希（0..9999）；`evaluate` 先查区域唯一，再比较 `roll < chance`；同一 cell 仅首次 mask==511 评估，不能重掷。
  - 实际计数来自本玩家对该真实矿脉 cell 9 个 chunk 的扫描总数（`GmnhMagicVeinIndex` 已先排除伪格溢出矿）。
- **Tracker/Overlay**：`onChunkScanned` 按 Decision 分支：UNLOCK 原逻辑（解锁+庆祝+sync+日志）；TOO_CLOSE 聊天“附近的星髓符文已经苏醒；同一片区域不会出现第二个符文（至少间隔 9 区块）”；TOO_WEAK 聊天“这处矿脉的星髓过于稀薄，未能凝聚出符文”并记 `[GMNH Addon] rune blocked (weak resonance): cell=... total=... chance=.../10000 roll=... player=...`（TOO_CLOSE 记 `rune blocked (too close)`）；失败仍保留矿脉发现记录/map sync，但不解锁符文。`GmnhRuneOverlay` 对 9 chunk 全扫仍未解锁的 cell 不绘符文，避免误导。
- **进度边界**：既有真实解锁符文保留（不回收玩家已获得进度）；只约束以后新完成的扫矿；8 种符文/贴图不变。
- **验证**：临时 server probe（已删除）：`chance(0)=0, chance(63)=1657, chance(2800)=8500, chance(5000)=8500`；`evaluate(data,(-18,-18),2000)=TOO_CLOSE`（附近已有 `(-21,-18)` 符文）；`(300,300) total=0→TOO_WEAK chance=0 roll=901`；`(300,300) total=5000→UNLOCK chance=8500 roll=901`；`rollFor(-21,-18)=2283`、`rollFor(-18,-18)=4332`。最终 jar **101,108 bytes**，SHA-256 `11FF7CD91D9AEE1C25F75D54914DE8A943F3754D34A18F64740376CC5A917150`（build/pack/实例一致）；probe 已删干净重启：KubeJS startup 6/6、client 2/2、server 2/2 全 0 errors/0 warnings；无 InvalidInjection/addon error；`pruned invalid rune data ... removedRunes=0 removedCells=2`（合法零计数格）。
- **待主创实机**：在邻近已有符文的矿脉验证“附近已苏醒”提示且不点亮；远离 9 chunks 的大矿脉验证可凝聚；小矿脉验证“过于稀薄”失败提示；既有真实符文保持已解锁。参数可在 `GmnhRuneRules` 常量按反馈调整。

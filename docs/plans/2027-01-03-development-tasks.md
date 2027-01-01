# 2027-01-03 开发任务（主创指定，待执行）

> 状态：**计划中（planned）**，本轮尚未开始改代码。写入日期 2027-01-02 晚。
> 开工前先读：[AGENTS.md](../../AGENTS.md)（尤其 2027-01-02 最高优先级协定）、[2027-01-02 基线/技术栈/代码风格文档](2027-01-02-baseline-tech-stack-and-code-style.md)、[gmnh-addon/README.md](../../gmnh-addon/README.md)、[星髓符文 §9](2027-01-01-star-runes-ftbchunks.md)。
> 本任务属于**显示层 hotfix + 极小改动**：优先修这 3 项，不启动 G2/G3/低产链等新内容，不做机器逻辑迁 Java 的大迁移，不把自动冒烟/packwiz 扩成额外工程。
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
  - 本任务是**地图显示层小修**，主要改 `gmnh-addon`（Java 层）的 MapIcon / 相关 mixin；KJS 只在必须时改，禁止把地图逻辑搬回 KJS；数据/JSON 不动除非有明确必要。
  - **最小工作量 / 最小 diff**：只改与任务 1/2 直接相关的类/方法；不重构整个 addon、不新起 `gmnh-core` 工程、不做机器逻辑迁 Java、不新增 G2/G3/魔法金属加工链/矿苗/T1/坠星内容、不扩大 CT 到 packwiz/自动冒烟工程（这些仍按 P1–P4 后续）。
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

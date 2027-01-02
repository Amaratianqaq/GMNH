# 更新日志

## 2027-01-03 · 星髓符文发现限制：区域唯一 + 矿脉规模决定共鸣概率

- **主创反馈**：每次发现矿脉都会给一个符文，稍微密集的生成处就能点亮一半以上，太简单。新增 `GmnhRuneRules`（`GmnhMagicTracker.onChunkScanned` 只在 9 chunk 全扫后评估一次）：
  - **区域唯一**：世界已解锁符文格中，若存在与目标 cell 中心格坐标欧氏距离 **< 9 chunks（144 格）** 的符文，本次不再生成新符文（同位置另由 isUnlocked 跳过）。密集生成处只能留下一个，需要离开 9 chunks 再探索其它矿脉。
  - **矿脉规模决定概率**：按完整扫描得到的魔法矿数量 total 计算确定性成功率 `chance = 1500 + min(total, 2800) * 7000 / 2800`（万分比，0 个矿→0；极小矿约 15%，2800+ 个矿封顶 85%）。每个 cell 用独立坐标哈希得到一次性确定性 roll（0..9999），`roll < chance` 才解锁；同一 cell 不能靠反复开屏重掷（玩家扫描 mask 也会忽略已计 chunk）。roll 失败/过近时本格仍保留为已发现魔法矿脉，但不产生符文、不写解锁表。
  - **反馈**：成功沿用「✦ <名> 完整苏醒！」+ 2.6s 庆祝；过近提示「附近的星髓符文已经苏醒；同一片区域不会出现第二个符文（至少间隔 9 区块）」；失败提示「这处矿脉的星髓过于稀薄，未能凝聚出符文」。`GmnhRuneOverlay` 对“9 chunk 全扫但仍未解锁”的 cell 不再显示完整符文/残留碎线，避免误以为点亮。
- **范围说明**：规则只约束以后新完成的扫矿；此前已经真实解锁的符文不回收（避免抹掉已获得进度）；此前溢出的 19 个伪符文已由上一修复清理。未增加新符文种类（需要新美术/模板），本轮采用主创给出的前两种限制组合。
- **验证**：临时 server probe（`zz_gmnh_rule_probe.js`，已删）实测 `chance(0)=0 / chance(63)=1657 / chance(2800)=8500 / chance(5000)=8500`；`evaluate(data, (-18,-18), total=2000)` → `TOO_CLOSE`（存在附近已解锁 `(-21,-18)`）；远区 `(300,300) total=0` → `TOO_WEAK chance=0 roll=901`，`total=5000` → `UNLOCK chance=8500 roll=901`；`rollFor(-21,-18)=2283`、`rollFor(-18,-18)=4332` 固定。probe 已删的干净重启：jar **101,108 bytes**，SHA-256 `11FF7CD91D9AEE1C25F75D54914DE8A943F3754D34A18F64740376CC5A917150`（build/pack/实例一致）；KubeJS startup 6/6、client 2/2、server 2/2 全 0 errors/0 warnings；无 InvalidInjection/addon error；`pruned invalid rune data ... removedRunes=0 removedCells=2`（仅清理合法零计数格）。**待主创实机**：在附近已有符文的矿脉/新矿脉测试两个提示与不再重复点亮，远离 9 chunks 的大矿脉测试解除限制；参数可在 `GmnhRuneRules` 常量调整。

## 2027-01-03 · 修复星髓符文异常计入：魔法矿越界溢出导致相邻伪符文格被解锁

- **现象/根因**：GTCEu `VeinedVeinGenerator` 以带随机偏移 `oreVeinRandomOffset=12` 的 `vein.center()` 为圆心、以 `clusterSize/2` 为半径生成（魔法矿 cluster 44 → 半径 22）；圆心偏离 origin chunk 中心时，矿脉边缘会越过 3×3 cell 边界进入相邻格。旧逻辑只看“该 chunk 有魔法矿”就把该 chunk 所属的 3×3 cell 当作新魔法矿脉，`MagicOreMode.scan` 把溢出矿写入探测结果/NBT 计数，`GmnhMagicTracker.onChunkScanned` 在 9 chunk 全扫后按任意有矿格解锁符文 → 一个真实魔矿脉可额外激活相邻 2~3 个伪符文格（截图里的稀疏橙色痕迹是邻脉边缘的溢出矿，不是独立矿脉）。
- **数据实证（存档）**：玩家 `wangzaicolor` 位于 chunk `(-22,-18)`，GT `gtceu_ore_vein_cache.dat` 确认 `(-21,-18)` 有真实 `gmnh:orichalcum_vein`（center `-320,21,-276`），附近 `(-27,-18)` 等另有真实矿脉；旧 NBT 有 305 个扫描格/63 个正计数格/53 个已解锁符文，但只有 34 个解锁格对应真实 GT 魔法矿脉，19 个是伪符文。邻格 `(-24,-18)` 5 个 orichalcum、`(-21,-24)` 323 个 adamant、`(-18,-18)` 26 个 orichalcum 都是真实矿脉边缘溢出；不是普通 GT 矿脉顶掉魔法矿脉（每层每格只选一个定义，GT cache 有实际 magic vein 记录）。
- **修复**：新增 `GmnhMagicVeinIndex.hasMagicVein(ServerLevel, ox, oz)`：用 GT 服务端 `ServerCache` 持久化矿脉元数据，只认真实 `originChunk==cell` 且 `isMagicVein` 的定义（32 格查询半径覆盖 ±12 圆心偏移）。`MagicOreMode.scan` 与 `GmnhMagicTracker.onChunkScanned` 对非真实魔法矿脉 cell 直接跳过 → 溢出矿不再显示/计数/解锁；`GmnhRuneData.retainValid` + 登录/重生 `pruneInvalidData` 清除旧的伪符文、零计数格与伪正计数格，保留真实矿脉进度/已解锁符文。
- **验证**：临时 server probe（`zz_gmnh_rune_probe.js`，已删）实测溢出 chunk `(-20,-24)`、`(-25,-18)` 的 `probeScan` 计数 `0,0,0`；真实格 `(-18,-24)` 的 `(-19,-24)` chunk 仍计 390 个 adamant；真实玩家格 `(-21,-18)` 正常通过校验。登录清理日志：`pruned invalid rune data player=wangzaicolor removedRunes=19 removedCells=270`（53→34 个解锁、305→35 个扫描格；保留的 34 个解锁格全部对应真实魔法矿脉）。最终构建 97,448 bytes，SHA-256 `D40FA076B7440AEBD6B55688A04E66E31F7F6A1D24B9E6A30383A91B55F8BE0D`（build/pack/实例一致）；干净重启 KubeJS startup 6/6、client 2/2、server 2/2 全 0 errors/0 warnings，无 InvalidInjection/addon error。待主创在新位置重开探矿屏确认无伪符文碎线、真实矿脉扫描/解锁与旧存档清理结果。

## 2027-01-03 · 修复机器名汉化缺失（KubeJS lang namespace）

- `client_scripts/gmnh_machine_lang.js` 初版调用 `event.add(key, value)` 两参重载；KubeJS 会把命名空间默认成 `minecraft`，导致 `gtceu:` 机器名键查不到（验收反馈“机器名汉化缺失”的直接原因）。
- 改为三参 `event.add('gtceu', key, value)`，zh_cn/en_us 各 5 个机器显示名。临时客户端 probe 实测 `Component.translatable(...).getString()` 5 个名称全部返回正确中文（黄铜超压熔炉/炉泪精炼塔/黄铜蒸汽输入总线/黄铜蒸汽输出总线/黄铜蒸汽输入仓）；probe 用完已删除，最终干净重启 KubeJS 6/6 startup、2/2 client、2/2 server 全 0 errors/0 warnings。jar 不变，仍为 95,169 bytes / SHA-256 `2396AA43BD71060519E838AA405A1B0CCB419F1CB6C49446BC2B7FD295AF7F6A`。

## 2027-01-03 · P2 第三批：整机注册 / pattern / 运行时模型生成迁 Java

- **整机注册 `/ pattern` 全部迁到 Java（`edea66d`）**：新增 `GmnhMachines`，通过 GTCEu `GTRegistration.REGISTRATE` 注册 `gmnh_grace_refining` 配方类型、`gtceu:gmnh_brass_overpressure_furnace`、`gtceu:hp_gmnh_grace_refining_tower`、`gtceu:hp_gmnh_brass_steam_{input_bus,output_bus,input_hatch}`；ID/命名空间/pattern/rotation/tooltip/模型/规则调用逐项保持。删除 `00_gmnh_overlay_tracking.js`、`03_gmnh_brass_overpressure_furnace.js`、`04_gmnh_grace_refining.js`、`06_gmnh_brass_steam_parts.js`（325 行 KJS startup）。
- **运行时模型生成 Java 化**：新增 `GmnhMachineModels` + `GTDynamicResourcePackMixin`（client，注入 GTDynamicResourcePack 两参构造 RETURN），为 5 个 Java builder 调 `GTMachineModels.createMachineModel(...)` / `RuntimeBlockstateProvider.INSTANCE`；原 `00` 的 20 个 `RuntimeExistingFileHelper.INSTANCE.trackGenerated(...)` 也移入 Java。日志：`generated runtime models for 5 Java machines`、`tracked 20 gmnh overlay textures`。
- **本地化/资源**：新增仅做语言的 `kubejs/client_scripts/gmnh_machine_lang.js`（5 个显示名 zh_cn/en_us）和缺失的 `kubejs/assets/gtceu/models/item/gmnh_brass_overpressure_furnace.json`；其余资源/配方/标签/任务 ID 不变。
- **最终验证**：jar 95,169 bytes，SHA-256 `2396AA43BD71060519E838AA405A1B0CCB419F1CB6C49446BC2B7FD295AF7F6A`（build/pack/实例一致）；KubeJS startup 6/6、client 2/2、server 2/2 均 0 errors/0 warnings；addon `machines registered (Java): 2 multiblocks + 3 steam parts, recipe type gmnh_grace_refining`、`initialized`、`tracked 20 ...`、`generated runtime models for 5 Java machines`、`client map hooks registered`、`layer buttons synced: 2`；无 InvalidInjection/addon error；3 条魔法矿脉注册；Found 38,023 recipes (skipped 37)/0 failed；登录 `runes=48 magicVeins=58`；少量 CUA 截图确认旧区机器模型/overlay 仍正常渲染。剩余 KJS 仅内容/本地化（startup 02/05/07/08/09/10、client lang、server 矿脉数值/配方删改）。成型/朝向/机器长流程视觉与操作待主创实机验收；自动冒烟 CI/packwiz 仍未实装。

## 2027-01-03 · P2 第二批迁移与兼容清理

- **独占蒸汽输入仓 Java 化（`d261d52`）**：新增 `SteamHatchSharingMixin`（`MultiblockPartMachine.canShared` → 凡 `SteamHatchPartMachine` 返回 false），同时覆盖原版 `gtceu:steam_input_hatch`（此前 postInit 替换未生效的遗留）与黄铜仓；`06_gmnh_brass_steam_parts.js` 删除手写 Rhino `JavaAdapter.execIdCall` hack，改用 `new SteamHatchPartMachine(info)`，并清理过时注释。实测 4 个蒸汽仓全部 `canShared=false`、3 个总线 `canShared=true`。
- **结构检测器迁 Java（`e6fd2e3`）**：新增 `GmnhStructureDetector`（NeoForge `PlayerInteractEvent.RightClickBlock`，两端取消，服务端 pattern 错误读取/聊天提示）+ `GmnhStructureHighlights`（按维度/位置的 HashMap，100 tick、每 2 tick 粒子边框、同位置刷新；仅活跃时遍历）；删除 181 行 KJS server tick/全局状态脚本。临时 probe 调用高亮管理器并持续 tick 无异常；右键观感待主创。
- **Bloom 刷新迁 Java（`fdc1888`）**：新增 `GmnhBloomRefreshPayload`（`gmnh_addon:bloom_refresh`）、`GmnhBloomRefresh`（`BlockEvent.BreakEvent` → 给破坏者发 payload）、`GmnhBloomRefreshClient`（清 `BloomRenderer.SafeMode` section 缓存并 `setSectionDirty`）；删除 KJS data channel 两个脚本。SafeMode 字段在当前快照仍存在，保留 workaround；破坏方块后的 bloom 视觉回归待主创。
- **地图按钮对齐迁 Java（`f39b5c3`）**：`GmnhClientBootstrap` 一次性 `ClientTickEvent.Post` 等 `Layers` 注册后同步 `ButtonState.enabled = FTBChunksOptions.showLayer(name)`；删除 `gmnh_map_layers_client.js`；新增 `GmnhJourneyMapIcons.clear()`（renderer clear 时释放缓存）并改用 `GTCEu.MOD_ID`。
- **移除过期空储罐保护（`440b27d`）**：删除 `gmnh_tank_break_guard.js`。它只针对 GTCEu 7.0.2 的 `QuantumTankMachine.saveCustomPersistedData → FluidStack.save` 空栈崩溃；锁定的 8.0 使用 `@SaveField` + SyncDataHolder（异常只记日志），旧脚本会继续阻止拆空罐并显示过期 7.0.2 提示。实机空罐拆除回归待主创。
- **最终验证**：jar 84,136 bytes，SHA-256 `9979CF5F2A60376E8143EF825F243C7737B4D66670EF54DAC28D835BBCBB6A1C`（build/pack/实例一致）；KubeJS startup 10/10、client 1/1、server 2/2 均 0 errors/0 warnings；addon initialized/client map hooks registered/layer buttons synced: 2；无 InvalidInjection/addon error；3 条魔法矿脉注册；`Found 38,023 recipes (skipped 37)`、`0 failed`。临时 `zz_gmnh_probe.js` 已删除，最终干净重启确认。

## 2027-01-03 · 矿脉显示修复 / JourneyMap 小地图修复 / P2 首批机器规则迁 Java

- **矿脉图标按 3×3 cell 归并**：普通 GT 矿脉新增 `GmnhOreIconIndex`（维度 + originChunk x/z），同格只保留含量最高 winner（分数 = 主矿物权重×1e6 + 总权重封顶）；后来发现更高分时先从 FTB `oreElements` 删除旧 entry 再放新图标，低分/同分忽略；`addMarker/removeMarker/clear` 全经过，per-player 缓存读回同样归并。JourneyMap 用 `GmnhJourneyMapIndex` + `JourneymapRendererMixin` 同口径处理。
- **同格横向紧邻**：新增 `GmnhMapLayout`，按可见性将 `普通矿脉 → 魔法矿脉 → 符文` 排成一行（大地图世界宽度 16/16/20 blocks + gap 2，单图标偏移 0；关层自动重排）；逻辑仍归 cell 中心，hover/tooltip 不变。
- **JourneyMap 小地图矿脉标识修复**：实机可见小地图是 JourneyMap（FTB minimap 关闭）。根因：GTCEu `JourneymapRenderer.createMarker` 用带偏移的 `vein.center()`，且 `createOreImage` 把 ABGR 像素当 RGBA 乘材质色导致只剩红色轮廓。现 redirect 到 `originChunk` 中心，并用 `GmnhJourneyMapIcons` 统一 ABGR 重做彩色 raw-ore 图标（按材质缓存）；实例 JourneyMap addon `ore_veins` 已开启复现并保持可见。FTB minimap 分支顺手修好：小地图不画 border、矿脉 scale 2.0、符文 1.5，大地图不改。
- **P2 迁移（主创追加）**：新增 `GmnhMachineRules`；黄铜超压熔炉（4 并行、每份独立 25% 炉泪副产）与炉泪精炼塔（2..5 层→1..4 并行）的 recipe modifier、实例默认并行、蒸汽 EUt×0.5 从 03/04 KubeJS 迁入 Java；KJS 只留注册/pattern/tooltip/模型与配方内容，删除重复规则实现。
- **验证**：addon 构建通过；build/pack/实例 `gmnh-addon-0.1.0.jar` SHA-256 均为 `C4F647156A04EAA38A30AE9304140D95EEBA8980ED4E41C8D07FC1633262E3BB`（70,930 bytes）；启动 `10/10 startup`、`4/4 client`、`4/4 server` 全 0 errors/0 warnings；addon initialized/client map hooks registered；无 InvalidInjection/addon error；3 条魔法矿脉注册；`Found 38,023 recipes (skipped 37)`、`0 failed`；登录 `runes=23 magicVeins=29`，日志出现 FTB/JourneyMap `ore icon replace cell=(12,-12) ... 3000006->5000011` 等 winner 替换。视觉、图层开关与机器长流程待主创实机验收；自动冒烟 CI/packwiz 仍未实装。

## 2027-01-02 · GMNH Addon 0.1.0（顺序 1–3 项）

- 新增自研 NeoForge Java addon `gmnh-addon`（`gmnh-modpack/addon/gmnh-addon-0.1.0.jar`）：`MagicOreMode` 魔法金属专属探矿 + 普通 ORE 过滤魔法矿；探矿屏 3×3 矿点按 8 模板连线 → 解锁持久化 → 2.6s 庆祝后消失 → FTB 地图符文标记；普通 GT 矿脉自定义 `GmnhOreVeinIcon`（3×3 中心、最高含量单图标、tooltip 全部矿物）；魔法矿脉独立 `show_magic_veins` 图层与独立地图按钮。
- 修复魔法矿脉注册从未生效：`ore_vein` 迁到 `server_scripts/gmnh_magic_veins.js` 的 `ServerEvents.registry('gtceu:ore_vein', …)`，生成器换 GT 铜/铁同款 `veinedVeinGenerator`（实测覆盖 3×3 区块）。旧 KubeJS 星髓符文 9-bit 逻辑已删除。
- 启动 `10/10 startup / 4/4 client / 4/4 server 0 errors`；`gmnh vein definitions=3`；新区块 24×24 取样 21 条魔法脉；普通 ORE 魔法泄漏 0；实开探矿屏解锁新格符文。详见 [`docs/plans/2027-01-01-star-runes-ftbchunks.md`](docs/plans/2027-01-01-star-runes-ftbchunks.md) §9。
- 调整：魔法探矿仪扫描范围 `ProspectorScannerBehavior(2→3, …)`，屏幕从 5×5 chunk 扩到 7×7 chunk（49 chunk）；符文 overlay 动态按 chunkRadius 适配。
- 未做：低产加工链、地表指示矿苗、T1 月球（`ad_astra:moon`）、坠星。

## 2027-01-02 · 基线、技术栈、代码风格与验证协定（复盘建议落地为文档）

- 新增 [docs/plans/2027-01-02-baseline-tech-stack-and-code-style.md](docs/plans/2027-01-02-baseline-tech-stack-and-code-style.md)：固定精确基线（GTCEu `1.21.1-8.0.0-SNAPSHOT+20261231-071633-88f6516` 快照 + SHA-512、KubeJS 2101.7.2-build.381、第三方 21 个、第一方 `gmnh-addon 0.1.0`）、升级复验清单、数据/JSON→KubeJS→Java 分层与迁移门槛、Java/KJS 代码/注释/日志/提交风格、验证门槛、文档生命周期。
- `AGENTS.md` 追加 2027-01-02 最高优先级协定，并修正参考教材段落里过期的 GTCEu 7.0.2 基线；root README / `gmnh-modpack/README.md` / `docs/plans/modpack-foundation.md` 增加 2027-01-02 基线入口与「历史/已删除（石窑）」标注，清理 7.0.2/8.0 混用与石窑悬挂。
- 路线按复盘建议调整为：P0 基线/协定 → P1 **G0/G1 完整生存流程实机验收** → P2 稳定机器/规则 KJS→Java（`gmnh-addon`/GMNH Core）小步迁移 → P3 最小自动冒烟脚本 + packwiz → P4 再扩 G2/G3 与新内容（顺序 4 的低产链/矿苗/T1 月球/坠星后置）。
- **本次只更新协定与文档**：自动冒烟脚本、packwiz manifest、G0/G1 完整实机验收、机器迁 Java 尚未实装；不再宣称已有 CI/自动测试或 packwiz。

## 未发布 · W 轨（W1.1–W1.3，2026-12-17 收工检查点）

- W1.1：[ADR 0002 世界架构](docs/adr/0002-world-map-architecture.md)（俯视32px瓦片、32×32区块、5×5有限世界、REST权威、离线冻结）。
- W1.2：core `WorldState`/`WorldTile`/`WorldGeometry`/`WorldGenerator`；确定性 seed+坐标生成、出生区块保底资源、100 seeds 可步行接近、跨区块高度/湿度连续。
- W1.3：`SaveGame.world` 兄弟字段，schema **v4**；`LegacySaveV3` 与 `fromV3`；v1/v2/v3 链式迁移补默认世界；`WorldStateValidator` 与 `GameService` 持有并持久化世界；当前 **88** 项测试（core72+server16）。
- **尚无** `GET /api/world`、移动/采集 API、世界 Canvas、真实多方块、容器或怪物；下一步 W1.4。详见 [2026-12-17 交付与交接](docs/handoff/2026-12-17.md)。

## v0.2.0 · 石器纵切（2026-12-17，S1.13）

本版把「荒野手作」从早期框架补成一条可玩的石器—青铜纵切，并完成首轮平衡调参。2D 开放世界地图（W 轨）尚未包含，随后开始。

### 新增

- **石器内容链**：燧石起手与工作台、木/燧石工具、熔炉/研钵、砖/焦炉砖、焦炉木炭+杂酚油联产、煤→焦煤、火把、6 处矿点与矿物探测器。
- **冶炼与铸造**：熔岩燃料、熔融铜/锡/青铜；矿石 1:1 熔化不翻倍；3 熔融铜 + 1 熔融锡 → 4 熔融青铜 → 4 青铜锭；黏土锭模一次性/石质锭模 `reusableInputs` 不消耗；青铜斧头/镐头部件铸件；3×3 焦炉与冶炼炉蓝图元数据（真实摆放仍在 W 轨）。
- **铁工具组**：铁锤/铁锉/铁锯/铁螺丝刀/铁扳手/铁剪（tier 3、128 耐久）及铁板/铁棒/铁齿轮/铁螺丝/铁丝/铁框架的工具条件配方。
- **任务书与引导**：11 个数据驱动任务（6 主线 + 5 可选）、一次性资源奖励、右侧“下一步 · 主线任务”卡、条件进度、领取状态、下一步与新解锁任务提示。
- **平衡模拟**：`StoneAgeBalanceSimulator` 三种策略（积极、放置、偏科），首轮报告与统一时长旋钮；结果见 [S1.12 平衡报告](docs/balance/stone-age-s1.12.md)。

### 变更

- `bronze_age` 更名为「铸出第一炉青铜」，要求 **冶炼炉×1 + 累计青铜锭×4**；旧线 `炭窑/粗炼炉/青铜工坊` 保留并标「旧线」，不再计入收束。
- 新增统一节奏系数 `gearbound.duration-scale-percent`，默认 **550（×5.5）**；基础周期、成本与产出数量不变。实际 `durationMillis` 从 `/api/catalog` 与界面读出。
- 存档升为 **schema v3**，新增 `claimedQuests`；v1/v2 自动迁移到 v3。旧线 ID、已领取旧里程碑与旧工具耐久保留。

### 修复/兼容

- 旧线设备与配方 ID 不删除；旧 v1 旧线存档、v2 带工具/背包存档有迁移回归测试。
- 制作/采矿工具条件、缺工具停手、缺料不扣投入、模具耗尽停机等规则在移动/工具/冶炼测试中固定。
- 旧 `iron_hammer` 测试夹具更名为 `test_iron_hammer`，避免与内置铁锤 ID 冲突。

### 验证

- `.\mvnw.cmd clean package`：**80 项测试通过**，构建成功。
- 无头 Chrome 1440×900 与 1024×768：五页导航、任务书/奖励、旧线标签、冶炼炉/铁工具、时代里程碑与 ×5.5 界面周期读数；无横向溢出、控制台错误 0。
- 详情与回滚：[S1.13 发布与迁移说明](docs/release/s1-13.md)。

### 已知边界

- 2D 世界地图、区块探索、真实多方块摆放/校验、世界容器与怪物生成尚未包含（下一阶段 W 轨）。
- 焦炉/冶炼炉目前是抽象设备 + 蓝图元数据；铁工具组之外的部分旧蒸汽机器仍使用旧线产出的青铜板/齿轮/管。
- 平衡是首轮统一时长调参，成本/产出仍是原型数值。

## v0.1.0 · 框架原型（历史）

Java 21 多模块骨架、原生 Web 面板、确定性放置循环、离线结算、可靠 JSON 存档与蒸汽时代基础产线（木炭/青铜/蒸汽）。旧版本界面截图保存为 v0.2.0 前的预览图。

# GMNH 整合包 · G0「原初期」+ G1「青铜蒸汽期」纵切

状态：已用 **PCL CE** 在测试实例中实跑机器、JSON 配方与 FTB 任务。G0 完成（16 个任务）。2026-12-28 按主创反馈把 G1 改成 **黄铜超压熔炉 + steel 阶段**：焦炉/原始高炉炼钢 → 高压设备用钢 → 黄铜超压熔炉的普通烧制概率副产炉泪粗矿 → 炉泪精炼塔 240 秒提纯 SC1。旧的集渣滤芯/超压炭化已删除。G1 共 **14 个任务**（G0+G1 合计 24 个）。2026-12-28 二改：副产从 ChanceLogic 汇总改成 **每份烧制独立 25% 掷骰**（每批 0~4 份）；炉体改用 **黄铜超压炉壁** 方块；塔改用独立配方类型 `gtceu:gmnh_grace_refining`。贴图已采用主创确认的 **黄铜 brass-v1**（炉壁/炉口/塔正面）；2026-12-29 新增 **GMNH 黄铜蒸汽输入/输出总线与蒸汽输入仓**，与炉壁共用同一张 casing 纹理做无缝拼接（不改任何 `gtceu:` 原版贴图/模型）。7/7 startup、世界加载、结构成型与部件 overlay 已实测。2026-12-29 晚二改：黄铜超压熔炉控制器改为 Y_AXIS 默认向上、只有朝上成形（底心为不可放仓室的纯炉壁）；炉泪精炼塔改为十字砖塔（2~4 层、输入/输出总线各至多 1、蒸汽仓恰好 1）；并修好蒸汽多方块配方 EU 必须写 `tickInputs.eu` 的问题（4 层→4 并行、4800 tick=240 秒实跑已确认）。

> **文档状态（2027-01-03）**：本 README 是长期历史记录，包含 **GTCEu 7.0.2 时代**、已删除的 **GMNH 石窑 / 集渣滤芯** 等章节（下文均按历史阅读）。**当前精确基线、技术栈分层、代码风格、升级复验与验证协定**以 [2027-01-02 基线文档](../docs/plans/2027-01-02-baseline-tech-stack-and-code-style.md)、[AGENTS.md](../AGENTS.md) 和本 README 末尾「2027-01-03」三个批次记录为准：MC 1.21.1 / NeoForge 21.1.268 / GTCEu `1.21.1-8.0.0-SNAPSHOT+20261231-071633-88f6516`（固定）/ KubeJS 2101.7.2-build.381 / 第三方 21 个 / 第一方 `gmnh-addon 0.1.0`。自动冒烟 CI、packwiz manifest、G0/G1 完整实机验收仍待完成；2027-01-03 已把两台多方块与 3 个黄铜蒸汽部件的规则、整机注册、pattern、模型生成全部迁入现有 `gmnh-addon`，KJS 只剩内容/本地化注册。

## 当前版本锁定

| 项目 | 已锁定值 |
|---|---|
| Minecraft | 1.21.1 |
| 加载器 | NeoForge **21.1.268**（Java 21 运行时） |
| 科技主线 | GregTech CEu Modern **8.0.0-SNAPSHOT**（`latest-1.21`，8.0.0-SNAPSHOT+20261231-071633-88f6516；2027-01-01 从 7.0.2 迁移） |
| KubeJS | **2101.7.2-build.381**（GTCEu 8.0.0 要求 ≥ build.381） |
| 汉化 | I18nUpdateMod **3.8.0**（自动下载 CFPA 简体中文模组汉化资源包；无额外依赖） |
| Rhino | 2101.2.8-build.91 |
| JEI | 19.76.1.484（需要 NeoForge ≥21.1.238） |
| 其它基础 mod | AE2 19.2.20、GuideME 21.1.22、JourneyMap 6.0.11、Jade 15.11.0、LDLib2 2.2.52、Configuration 3.1.1、MezzConfig 0.7.6 |
| 任务/团队/地图 | FTB Quests 2101.1.42、FTB Library 2101.1.41、FTB Teams 2101.1.11、FTB XMod Compat 21.1.15、Architectury API 13.0.12、**FTB Chunks 2101.1.25**（2027-01-01 加，矿脉图标/星髓符文地图标记用） |
| 血魔法（G3 备料，2026-12-31 装入） | NeoVitae 1.21.1-1.1.64、GeckoLib 4.9.6（neoforge 1.21.1）、Modonomicon 1.21.1-1.124.1（neoforge）；强制依赖已齐，Curios（可选）未装 |
| 自研 addon（2027-01-03 更新） | **GMNH Addon 0.1.0**（modId `gmnh_addon`，源码 `../gmnh-addon/`，jar `addon/gmnh-addon-0.1.0.jar`）：魔法金属专属探矿、星髓符文、FTB Chunks/JourneyMap 矿脉/符文地图修复、cell 归并/相邻排布；两台多方块（黄铜超压熔炉/炉泪精炼塔）+ 3 个黄铜蒸汽部件的规则、整机注册、pattern、运行时模型生成全部在 Java；结构检测器/高亮 tick、bloom 刷新、地图按钮同步均为 Java；KJS 只剩内容/本地化 |

实际文件、来源和 SHA-512 在 [mods.lock.json](mods.lock.json)。当前锁定的第三方 mod 数为 **21**；没有把第三方 jar 放进仓库。**GMNH Addon** 是本仓库自研的第一方 mod，不计入 `mods.lock.json`（jar 随仓库提交，构建方法见 [`gmnh-addon/README.md`](../gmnh-addon/README.md)）。

> 2027-01-01：已迁移到 GTCEu 8.0.0-SNAPSHOT + KubeJS 2101.7.2-build.381（过程与坑见 [迁移清单](../docs/plans/2026-12-31-gtceu8-migration.md)）。
> 下面的“兼容性踩坑记录”里 7.0.2 时代的条目保留作历史参考；8.0 的变化（`MultiblockPatternBuilder`、方向参数顺序变了、`upwards_facing` 旧存档要改字面 `up`、GT 配方 JSON 要放 type-path 子目录、`IS_FORMED` modelProperty 可以加回、`getMetaMachine()` 已合并进 `block.entity` 等）以迁移清单的检查点为准。

### 兼容性踩坑记录

- JEI 最新版要求 NeoForge `[21.1.238,)`；原模板只有 21.1.226，所以升级到 **21.1.268**。
- KubeJS 最新 2101.7.2 删除了 GTCEu 7.0.2 仍在调用的 `dev.latvian.mods.kubejs.bindings.event.ServerEvents`，创建世界会崩；本纵切固定到 **2101.7.1-build.181**。
- GTCEu 7.0.2 的 KubeJS API 与仓库 `1.21` 分支（8.0.0 开发中）文档不同：7.0.2 **没有** `GTCEuStartupEvents.registry`；KubeJS 注册事件用 `StartupEvents.registry('gtceu:recipe_type'/'gtceu:machine')`，方法名是 `inputItems` / `outputItems`，且 EU 是 `.EUt(电压, 安培)`；`.EUt(16)` 是错误用法。升级前不要照抄 8.0 文档。
- **FTB Quests 2101.1.42 的坑（已修）**：物品任务必须写**任务级 `count: 16L`**（只写 `item:{Count:16}` 时保存后数量会退成 1，导致“拿 1 个就算完成”）。G0/G1 所有计数任务都写了任务级 `count`。FTB 首次保存会把章节/任务标题与描述转到 `config/ftbquests/quests/lang/en_us.snbt`，仓库已同步为实例的 FTB 规范化版本（章节文件＋`lang/en_us.snbt`）。
- **7.0.2 多方块 pattern 的轴顺序**：`FactoryBlockPattern.aisle(...)` 的 aisle 维度接 `LEFT/UP/FRONT`，第一组 aisle 不是“Y 层”。写 `aisle('BBB','BBB','BBB') / aisle('BBB','B B','BHB') / aisle('BBB','BBB','BBB')` 时，`H` 实际落在 **3×3×3 的顶面中心**（`B B` 的中心空格在它正下方一格），不是侧面中间。空格还必须显式 `.where(' ', Predicates.air())`。
- **7.0.2 的 `TraceabilityPredicate` 只有 `or()`**，没有 8.x 示例里的 `and()`；把 casing、进口总线、出口总线、蒸汽仓用 `.or()` 串起来。
- **Rhino 把 JS 整数字面量装箱成 Double**：`new SteamParallelMultiblockMachine(info, 4)` 的 varargs 只认 `Integer`，会退回配置默认 `steamMultiParallelAmount=8`（实测显示“同时处理 8 个配方”）。改为无参构造后 `machine.setMaxParallels(4)` 才可靠；`Integer.valueOf(4)` 在 Rhino 里还会重载选到 `valueOf(String)` 而崩（NumberFormatException）。
- **7.0.2 的 ChanceLogic 是“按并行汇总的伪随机”**：`OR.roll` 把 `chance × parallels / maxChance` 的整数部分直接变成确定副本（如 25% × 4 并行 → 每批必得 1 份；三出一 → 三组必出一组），余数才掷骰。想让「每份烧制各自独立 25%」不能用 `Content.chance`：我们在 recipe modifier 的 `.andThen` 里用 `GTValues.RNG.nextInt(10000) < 2500` 按 `modifiedRecipe.parallels` 逐次掷骰，成功 n 次就追加一个 `chance == maxChance` 的必出 Content：`Item.of('gmnh:raw_grace_ore', n)`（n=0 不追加）。`RecipeRunner` 只把 `chance < maxChance` 的 Content 交给 `ChanceLogic.roll`，所以必出 Content 不会再乘并行；4 并行时每批 0~4 份、二项分布，期望仍是 1 份。
- **`GTRecipeTypes` 的 `Java.loadClass` 必须在 `gtceu:machine` 注册回调里**：脚本加载期就 `Java.loadClass('...GTRecipeTypes')` 会提前触发它的静态初始化（早于 GTCEu 材料注册），让所有内置 recipe type 变 null（日志 `Tried to set null recipe type on machine ...`）。`StartupEvents.registry('gtceu:machine', event => { ... })` 回调内再 loadClass 并 `$GTRecipeTypes.register('gmnh_grace_refining', 'gmnh')...` 正常。KubeJS 的 `gtceu:recipe_type` 事件反而晚于 machine 事件，机器解析不到类型；旧结论“不能新配方类型”是错的，根因只是初始化时机。
- **GTCEu 内置配方 id 带类型路径前缀**：PBF 内置钢配方 id 形如 `gtceu:primitive_blast_furnace/steel_from_coke_gem`，不是 `gtceu:steel_from_coke_gem`。移除要用正则 `/^gtceu:primitive_blast_furnace\/steel_from_/`。
- **`/reload` 不能重载 startup_scripts**（只重载 server scripts 与配方）；改 startup 脚本必须退出重进。KubeJS 的 `/reload` 还会复用 Rhino 作用域，server script 里重复 `const` 会报 `redeclaration of var ...`，调试代码请用 var/唯一名。`ServerEvents.recipes` 里没有 `event.server`，`commandRegistry` 也不随 `/reload` 重新注册；测试用 `PlayerEvents.tick` + `event.player.level`（属性，不是方法）取世界。
- creative tank 旧坑：对它空罐把空单元点入幽灵槽会触发 GTCEu `Cannot encode empty FluidStack` 存档报错，重启后 tank 的蒸汽会丢（读回来是 empty 1000）。本轮的测试储罐每次重启后都要用带蒸汽的 `gtceu:fluid_cell` 再点一次“流体”幽灵槽并点“已激活”。

## 多方块机器设计约定（2026-12-29 主创确认）

- **主方块必须露在外侧，正面朝外。** 控制器是玩家检查运行状态的入口：有正面的机器（如炉泪精炼塔）主方块要放在结构外露的一侧、朝向塔外（玩家站外面能看到炉口/窗口/运行状态）；不要把唯一的正面 overlay 面遮进结构或朝内。写 pattern 和验收时都要把“正面外露可见”当硬约束。
- **AI 只做代码层面的操作**（改 bug、修启动/加载问题、改 KubeJS/数据/贴图生成），并通过日志/数值/JSON 冒烟测试（startup 7/7、0 errors、配方加载等）。**多方块搭建/朝向/能否成型、贴图透明/overlay/GUI/动画等视觉多模态检查、长时间实机游玩，尽量交主创**做：AI 冒烟后只给测试步骤（坐标、命令、站哪看、预期看到什么）。除非主创要求，不自己反复用 CUA 截图。

## 历史（已删除，2027-01-01）：GMNH 石窑

> ⚠ 石窑相关的启动脚本、配方与任务已按主创要求移除，改用 GTCEu 原生路线；下面的文件路径与机器已不存在，仅保留作历史实现记录（不要作为当前开发/测试依据）。

文件：[01_gmnh_stone_kiln_machine.js](kubejs/startup_scripts/01_gmnh_stone_kiln_machine.js)

- 用 KubeJS 的 GTCEu **steam** 机器构建器生成两台机器（默认 `gtceu` 命名空间）：
  - `gtceu:lp_gmnh_stone_kiln` — 低压 GMNH 石窑
  - `gtceu:hp_gmnh_stone_kiln` — 高压 GMNH 石窑
- 机器有 GTCEu 原生的蒸汽储罐、排气口、维护信息和蒸汽进度 UI；Jade 显示中文名“GMNH 石窑”、排气口、输入输出。
- 复用 GTCEu 内置 `alloy_smelter` 配方类型。已实跑：6 铜锭 + 2 锡锭 → 8 青铜锭（约 20 秒，创造储罐供蒸汽）。

![GMNH 石窑：内置青铜配方完成后输出 8 青铜锭（低压倍率下约 20 秒）](screenshots/stone-kiln-bronze-output.png)

## G1 的黄铜超压熔炉

文件：[03_gmnh_brass_overpressure_furnace.js](kubejs/startup_scripts/03_gmnh_brass_overpressure_furnace.js)

- 注册 `gtceu:gmnh_brass_overpressure_furnace`（黄铜超压熔炉），`SteamParallelMultiblockMachine`，**4 并行**（`setMaxParallels(4)`）。
- **3×3×3 黄铜超压炉壁炉体**：整壳为自绘方块 `gmnh:brass_overpressure_casing`，中间一格空气，**控制器在顶面正中**（不是侧面；见上方 pattern 轴顺序坑）；壳上可放蒸汽总线/输入仓：推荐用 GMNH 黄铜版 `gtceu:hp_gmnh_brass_steam_input_bus` / `gtceu:hp_gmnh_brass_steam_output_bus` / `gtceu:hp_gmnh_brass_steam_input_hatch`，**原版 `steam_input_bus`、`steam_output_bus`、`steam_input_hatch` 也仍可放**（同一 PartAbility，但显示原版铜色）。至少 12 块炉壁。谓词用 block tag `gmnh:brass_furnace_casing`（`kubejs/data/gmnh/tags/block/brass_furnace_casing.json`），不依赖方块注册顺序；写 `.where(' ', Predicates.air())`。炉壁由 1 个 `gtceu:brass_block` 无序合成 1 个（与原成本一致）。
- **朝向（2026-12-29 晚，第二次改）**：`.rotationState(RotationState.Y_AXIS)` → GTCEu 的 `getStateForPlacement` 对 Y_AXIS 永远写 `facing=UP`，放置即默认朝上；炉口 overlay 在顶面正中被直接看到。不再用 `RotationState.ALL`：把 facing 调到 up 后 pattern 的字符/行/aisle 相对轴也跟着变（水平轴等效翻转 180°），旧布局里单侧放的蒸汽仓/总线会对不上 → 就不成形（主创实测）。
  - Y_AXIS 枚举还允许 DOWN，所以把 3×3×3 的**底心**设为 `C`：只能是纯 `gmnh:brass_overpressure_casing`，不能放任何仓室/总线；全炉又必须**恰好 1 个蒸汽仓**（`setExactLimit(1)`）。这个蒸汽仓不可能落在 180° 翻转的对称轴（顶心 H、底心 C、中心空气）上，因此 DOWN 的翻转 pattern 必然配不满 → 只有 UP 能成型。
  - 底心必须是炉壁；旧存法/旧布局若底心放的是别的方块会 `Pattern formed checking failed`。
- **只执行 `electric_furnace`（普通烧制）配方**，不执行 alloy_smelter 合金配方。示例：铜粉→铜锭，基础 10 秒；4 并行 + 蒸汽修正后 Jade 显示 15 秒、28 mB/t。
- **副产物（真概率）**：机器自己的 recipe modifier 先调用 `SteamParallelMultiblockMachine.recipeModifier(machine, recipe)`，再 `.andThen(...)` 给 `outputs[ItemRecipeCapability.CAP]` 按 `modifiedRecipe.parallels` 逐份 `GTValues.RNG.nextInt(10000) < 2500` 掷骰，把成功次数 n 作为必出 Content（`chance == maxChance`，`Item.of('gmnh:raw_grace_ore', n)`）追加；n=0 不追加。**不写逐配方掉落表**，所有 electric_furnace 配方每份统一 25%、每份至多 1 份粗矿；4 并行每批 0~4 份，二项分布、期望 1 份。不再使用会被 ChanceLogic 汇总的 `Content.chance=2500`。
- 机器输出上限 `addOutputLimit(ItemRecipeCapability.CAP, 2)`；实际放两条蒸汽输出总线：主产物进一条、炉泪粗矿进另一条（测试中铜锭去了东侧总线，粗矿去了 NW 角总线）。只有一格输出空间时多出来的粗矿会丢——所以 G1 任务提示“输出总线留出位置”。
- 外观（已采用主创确认的 **brass-v1**）：`workableCasingModel('gmnh:block/brass_overpressure_casing','gmnh:block/machines/brass_overpressure_furnace')`；炉壁与正面 4 态 overlay 在 `kubejs/assets/gmnh/textures/block/...`，生成脚本 [art-candidates/brass-v1/build_brass_v1.py](../art-candidates/brass-v1/build_brass_v1.py)。**不改任何 gtceu: 原版贴图/模型**（之前对 steam 总线/蒸汽仓模型与 steel 外壳的覆盖已撤回；旧占位稿生成脚本已删）。物品 tooltip 写 electric_furnace 与 25% 概率。
- **顶面看不到炉口的旧问题已解决（2026-12-29 晚）**：现在是默认 UP；`workableCasingModel` 的炉口 overlay 直接渲染在顶面正中（Jade 显示“结构已成型 无需维护”），不再需要把控制器改到外墙。
- 合成配方 [g1_brass_overpressure_furnace.json](kubejs/data/gmnh/recipe/g1_brass_overpressure_furnace.json)：`BGB / GKG / BGB`，B=黄铜锭、G=玻璃、K=高压 GMNH 石窑。炉壁配方 [g1_brass_overpressure_casing.json](kubejs/data/gmnh/recipe/g1_brass_overpressure_casing.json)：`gtceu:brass_block` → `gmnh:brass_overpressure_casing`。



**改版前实测（2026-12-28 早先版本）**：在测试世界用指令搭出 3×3×3 黄铜壳 + 顶面控制器 + 北面蒸汽仓/西面输入总线/东面与 NW 输出总线，Jade 显示“结构已成型 无需维护”。creative tank（蒸汽）供汽后：
- 放 8 铜粉：东侧总线铜锭 64→72（+8），NW 总线炉泪粗矿 +2；
- 再放 4 铜粉：铜锭 72→76（+4），NW 总线炉泪粗矿 +1（合计 3）；
- Jade 运行时显示“同时处理 4 个配方 / 配方输出 4× 铜锭 / 1× 炉泪粗矿 / 耗能 28 mB/t”。

![黄铜超压熔炉结构已成型（Jade）](screenshots/g1-brass-furnace-formed.png)

![黄铜超压熔炉 4 并行运行：输出 4× 铜锭 + 1× 炉泪粗矿](screenshots/g1-brass-furnace-running-4x.png)

![东侧输出总线：铜锭 76 与满格粗矿的测试读数](screenshots/g1-brass-furnace-output-bus.png)

![NW 输出总线：修正后两批测试共收到 3 份炉泪粗矿](screenshots/g1-brass-furnace-byproduct-bus.png)

> ⚠ 以上 4 张图和数字是**改版前**（黄铜块壳体 + `Content.chance` 汇总 + 旧贴图）的记录。改成炉壁 / 真概率后，本轮只通过了启动和世界加载冒烟（5/5 脚本 0 错误、30794 配方 0 失败、无 `Tried to set null recipe type`），尚未重新投料测试；新版的粗矿每批应为 0~4 份随机。

## 炉泪精炼塔（十字砖塔多方块）

文件：[04_gmnh_grace_refining.js](kubejs/startup_scripts/04_gmnh_grace_refining.js)、[g1_grace_ingot_sc1.json](kubejs/data/gmnh/recipe/g1_grace_ingot_sc1.json)、[g1_grace_tower_brick.json](kubejs/data/gmnh/recipe/g1_grace_tower_brick.json)、[grace_tower_brick.png](kubejs/assets/gmnh/textures/block/grace_tower_brick.png)

- 注册 `gtceu:hp_gmnh_grace_refining_tower`（炉泪精炼塔）：2026-12-29 晚从单方块改为 `SteamParallelMultiblockMachine` 多方块；id、物品模型、`…8491` 任务与合成配方不变。`.rotationState(NON_Y_AXIS)` → `facing` 是 `HORIZONTAL_FACING`，**只能东西南北**，`setblock … [facing=down]` 直接被游戏拒绝（实测）。
- **十字砖塔**（3×3 九宫格，从下往上；`aisleRepeatable(0,2)`）：
  - 第 1 层：九宫格中心 **1 格** `gmnh:grace_tower_brick`；
  - 第 2 层：四条边中点 **4 格 = 1 台主方块 + 3 块塔砖**（中心/四角是可空位；2026-12-30 起改为 `any`，允许相邻塔共用塔砖）。以 facing=south 为例，控制器位于南边中点、**正面朝南=朝塔外**；北/东/西边中点放塔砖或限定仓室。**控制器正面必须朝塔外**（facing 就是外露的正面，方便玩家看运行状态）：在南边放用 `facing=south`，在北边放用 `facing=north`，东西边同理；2026-12-29 深夜修正：H 翻到 facing 正向边后，南边控制器 `facing=south` → `is_formed=true`；
  - 第 3 层起：四条边中点 4 格都是塔砖，最多到第 **5 层**（总层数 2~5）。
  - **蒸汽输入仓恰好 1 个；蒸汽输入总线、输出总线各至多 1 个**（可缺省）。仓室/总线要计入限制只能放 T 位（空位是 `any`：可以放任意方块，包括相邻塔的塔砖/控制器，故可 wallshare；空位上的仓室不计入 T 位数量限制）。不能拿仓室全部替掉塔砖来逃避造价：蒸汽仓恰好1、输入/输出总线各至多1。允许把第 2 层 3 个 T 位全部放成这 3 种部件（此时该层没有砖，下面层数扫描必须把机器方块也计入）。
- **层数 → 并行（2026-12-30 主创定稿）**：`recipeModifier` 数层后 `setMaxParallels(max(1, min(4, layers-1)))` → **2层=1并行、3层=2、4层=3、5层=4并行**；最底层不计并行加成。层数扫描：在 controllerPos 周围 ±2 格、上下 ±5 格内，某个 y 层只要有**塔砖 tag 或带 BlockEntity 的方块**就 +1 层。
  - 不能只数塔砖（第 2 层可能被 3 个部件占满 → 5 层会算成 4 层，实测）；循环体内用 `var` 不要用 `const`（Rhino 会 `redeclaration of var …`）。
- **配方**：12 炉泪粗矿 + 1 钢锭 + 2 焦煤 → 1 神赐金属锭 SC1；JSON `duration: 3200`，SteamParallel 固定 ×1.5 → 4800 tick（240 秒）。**EU 必须写在 `tickInputs.eu`**：`{ "voltage": 8, "amperage": 1 }`。7.0.2 的 `SteamParallelMultiblockMachine.recipeModifier` 的 `eutMultiplier` 只走 `tickInputs/tickOutputs`；之前把 EU 写在普通 `inputs.eu`，原配方 `matchContents` 能过但 modifier 后报 `insufficient_out: eu`、永远 IDLE（本轮实测定位并修复）。
- **塔砖**：`gmnh:grace_tower_brick`（炉泪精炼塔砖，05 注册）。贴图 16×16 由 GTCEu `bricked_bronze/bottom` 的 7 级砖面重映射到 BRASS 前 7 阶，生成在 [build_brass_v1.py](../art-candidates/brass-v1/build_brass_v1.py)；配方 [g1_grace_tower_brick.json](kubejs/data/gmnh/recipe/g1_grace_tower_brick.json)：4 黄铜锭 + 1 钢锭 + 1 玻璃 → 4 塔砖；block tag [grace_tower_brick.json](kubejs/data/gmnh/tags/block/grace_tower_brick.json)。4 层塔共需 1+3+4+4=12 块塔砖 + 1 台控制器。
- **外观**：`workableCasingModel('gmnh:block/grace_tower_brick', 'gmnh:block/machines/grace_refining_tower')`；塔正面四态 overlay 不变（brass-v1，active 首帧静态）。
- **合成/模型**：合成配方 [g1_grace_refining_tower.json](kubejs/data/gmnh/recipe/g1_grace_refining_tower.json) `SGS / GBG / SGS`（S 钢锭、G 玻璃、B 黄铜块）；item model 仍为 [hp_gmnh_grace_refining_tower.json](kubejs/assets/gtceu/models/item/hp_gmnh_grace_refining_tower.json)。
- **验证（2026-12-29 晚）**：KubeJS startup 7/7 0 error；旧（H 朝内）版十字塔 quickplay 自动测试：2 层 `is_formed=true`；4 层 + 蒸汽仓/输入总线/输出总线 `is_formed=true`、`getParts().size()=3`；`maxParallels=4`、status=WORKING、duration=4800、progress 在涨；一次投入 48 粗矿/4 钢/8 焦被整批扣完（4 份并行量）。4 层塔留在 y=199..202（控制器 31,200,32，facing=north，creative）。**没有等满 240 秒看出锭**；旧单方块版曾跑满 240 秒得到 SC1（下面是当时的旧截图）。
- **2026-12-29 深夜按主创意见翻正 H 到 facing 正向（正面朝外）后的 fresh 实测**：破掉控制器再放 `facing=north`（朝塔内）→ 结构不完整、`is_formed=false`；改 `facing=south`（朝南=朝塔外，控制器仍在南边 31,100,32）→ 结构已成型、`is_formed=true`，且玩家这侧能直接看到主方块正面的炉口窗。层数扫描/并行逻辑未受行镜像影响（4层/4并行验证是翻正前的同一形状）。

## 2026-12-30 五项修复（含当晚主创反馈后的纠正）

> 文字/日志/数值冒烟；视觉与右键交互仍需主创在游戏里确认。

### 1. 黄铜蒸汽输入仓运作时变透明
- 根因：`workableCasingModel` 的 `recipe_logic_status` modelProperty 在 WORKING 时被写进 part 的 renderState，触发 GTCEu 7.0.2 renderState identity 查找失败。
- 修复：黄铜 3 个蒸汽部件改静态模型 + `removeModelProperty(RecipeLogic.STATUS_PROPERTY)`。实测 `hatchRenderStateHasStatus=false`（之前 true）。

### 2. 共用结构砖（wallshare）与蒸汽输入仓不可共享
- 04 的 `' '` 从 `air()` 改 `any()` 后，两座错位 2 层塔共享砖可同时 `formed=true`（T5 logs）。**之前“共用结构砖导致不工作”的实际原因（看你的存档）：**你摆的是四向 4 座塔，竖直 y97~y101 **共 5 层**。按旧规则最高4层时，y101 的 `steam_output_bus` 不在结构内 → 成型但不能工作；**2026-12-30 晚主创定稿最高5层、并行=层数-1 后，这5层正好合法（4并行），y101 的输出总线现在计入**（但崩溃丢 BE 后需重建）。
- 蒸汽输入仓不可共享：Rhino `JavaAdapter` 给 `SteamHatchPartMachine` 生成 `canShared=false` 子类。**已生效**：黄铜 hatch 实测 `canShared=false`（原版 `gtceu:steam_input_hatch` 的 supplier 替换在 postInit 时已错过，仍为 GTCEu 默认 shareable = 未完成遗留）。共用 hatch 时另一台会在 BlockPattern share 检查失败，不会“蹭”同一个仓。**2027-01-03 已修复**：`SteamHatchSharingMixin` 对 `MultiblockPartMachine.canShared` 注入，所有 `SteamHatchPartMachine`（含原版与黄铜仓）返回 false；06 已删除 JavaAdapter hack。实测 4 个 hatch=false、3 个 bus=true。
- 其余总线保持 GTCEu 默认（可共享）。

### 3. 结构检测工具（简化移植 GTLCore StructureDetection）
- 新物品 `gmnh:structure_detector`（16×16 放大镜）。右键控制器：已成型→提示；未成型→`checkPatternWithLock()` 后读 `MultiblockState.error`，聊天栏给出错误坐标/当前方块/可接受候选（前12）。
- **之前不提示的原因**：KubeJS 2101.7.1 构造 `BlockRightClickedKubeEvent` 时第一参 ItemStack 传 null（字节码 aconst_null）→ `event.item` 永远 null，我们的守卫直接 return。已改成 `event.player.getItemInHand(event.hand)` 判断。**修复后右键实测尚未做，留主创验收。**（事件没有 cancel()，会同时打开机器 UI。）

### 4. 缺蒸汽“吞料/无产物”：GTCEu 7.0.2 蒸汽耗量×2
- `SteamEnergyRecipeHandler` 用 `EnergyStack.EMPTY(0,1)` 做 reduce 初值，`sum` 同时加 amperage → totalEU×2 → 耗汽翻倍（上游 PR #3575）。
- 04 塔与 03 黄铜炉在 SteamParallel modifier 后追加 `ModifierFunction.builder().eutMultiplier(0.5).build()` 抵消。实测 2 并行 28 mB/t（之前4并行112），240 秒出 `2× gmnh:grace_ingot_sc1`。

### 5. 输入输出舱室纹理兼容（**纠正：不再注册专用部件**）
- 已删除上一版的 `hp_gmnh_grace_tower_steam_*` 3 个新方块、模型、配方（9 个文件）。
- 改用 GTCEu 原生机制：**`MachineModel.renderPartOverrides` + `replaceable_textures`**。原版蒸汽总线（colorOverlaySteamHullModel）/蒸汽仓（overlaySteamHullModel）自带 `addReplaceableTextures("bottom","top","side")`。
  - 04 控制器模型由 `workableCasingModel` 改 `sidedWorkableCasingModel('gmnh:block/grace_tower_brick', overlay)`，它给模型 `textureOverrides` 提供 bottom/top/side；新增 `textures/block/grace_tower_brick/{bottom,top,side}.png`。
  - 黄铜 3 个静态 part 模型的模型初始化器改为 `builder.model((ctx,prov,mb)=>{ mb.forAllStatesModels(...); mb.addReplaceableTextures("bottom","top","side") })`（不能写在 JSON 里——那是给 vanilla loader 的，GTCEu 的 MachineModelBuilder 才读这个集合）；底模复制 GTCEu cube_all/sided 模板改成 bottom/top/side。放黄铜炉里仍用黄铜默认贴图，放塔里应被塔砖 casing 覆盖。
- 启动 8/8 0 error、无缺失模型。**纹理实际效果留主创看。**

### 2026-12-30 晚崩溃调查（GTCEu 上游 bug，不是 KubeJS）
- 21:58 crash：`IllegalStateException: Cannot encode empty FluidStack` ← 拆空 `gtceu:creative_tank`（extends QuantumTankMachine）时 `BlockSnapshot.create` 保存旧 NBT，`QuantumTankMachine.saveCustomPersistedData` 无条件 `stored.save()`（上游 issue #3710，open）。
- 反复存盘也炸 `LevelChunk`：空 creative tank 的 BE 不会持久化；读档重建成默认空 BE 后每次保存又抛错，**该 chunk 的很多 BlockEntity 在崩溃紧急保存里丢失**（存档里 4 塔控制器等已无 BE，只剩方块状态）。没有旧备份可恢复。
- 已离线编辑 region 清掉两个幽灵罐：`(31,100,29)`、`(1,71,4)` 的 creative_tank→air（备份 `.backups/2026-12-30_before_tank_repair_r.0.0.mca`），此后日志无 Cannot encode；y100 区那片 4 塔因 BE 丢失需重建。
- **规避**：7.0.2 里不要拆空的量子储罐/创造储罐；要先装满一种流体再拆，或用 `/setblock ... air`（服务端移除）避免客户端 BlockSnapshot。

### 2026-12-30 晚二轮（主创反馈后实测）
- **黄铜炉也支持共用结构砖**：03 的 `' '` 由 `air()` 改 `any()`（与塔同理）；两个炉子重叠共享炉壁不再被空位判冲突。
- **炉泪塔并行规则改定**：最高 **5 层**（含最底层），并行=**层数-1**：2层=1并行、3层=2、4层=3、5层=4并行。`MAX_LAYERS=5`、`aisleRepeatable(0, MAX_LAYERS-2)`、`setMaxParallels(max(1,min(4,layers-1)))`，tooltip 已同步。
- **结构检测工具已实机通过**（Cua 实测右键未成型控制器，聊天出现坐标/候选）。修了3层坑：① `event.block.level.isClientSide` 在 Rhino 里被当 truthy 对象→整个 handler 提前 return（去掉客户端守卫，server script 只在 Server thread 调用）；② 回调内块级 `const` 在多次调用时 `redeclaration of var ok`→全改 `let`；③ 7.0.2 的 `MultiblockState` 没有 `getError()`，实际是 public 字段 `state.error`。同时保留「用 `player.getItemInHand(event.hand)` 判物」。
- **残留**：原版 `gtceu:steam_input_hatch` 仍可共享（我们的黄铜 hatch 已 canShared=false）。

**主创待跑的视觉/交互验收**：
1. 黄铜蒸汽输入仓运行中是否还透明。
2. 4 层塔用原版 steam_input_bus/output_bus/steam_input_hatch 时，外壳是否自动变塔砖纹理（replaceable）；黄铜部件放塔是否也变塔砖。
3. `/give @s gmnh:structure_detector` 故意缺块后右键控制器，看聊天坐标/候选是否出现。
4. 缺汽补汽后应继续并产出。

## 2026-12-30 深夜：空创造/量子储罐“拆即崩档”的客户端护栏

- 文件：`kubejs/client_scripts/gmnh_tank_break_guard.js`（本次新增 client_scripts）。
- 背景：GTCEu 7.0.2 `QuantumTankMachine.saveCustomPersistedData` 对空 `stored` 无条件 `save()` → 客户端拆方块时 `BlockSnapshot` 抛 `Cannot encode empty FluidStack`（上游 #3710）；还会连带把该 chunk 的其它 BE 保存弄坏。
- 方案：客户端 `BlockEvents.leftClicked` 里判断目标是不是储罐（机器有 `getStored()`）、是否为空；是空罐就**提示 + `event.cancel()`**，跳过会崩的客户端破坏快照路径。先 `displayClientMessage` 再 `cancel`（KubeJS 的 cancel 会抛 EventExit 立即退出 handler，放后面不会执行）。
- 实测：
  - 客户端上这个空罐的 `machine.getStored()` 返回 **null**（不是 FluidStack.EMPTY）→ null 必须当空处理；`stored.isEmpty()` 解引用之前先判 null，否则 handler 直接 return 不 cancel。
  - 加 `cancel()` 之前在 (31,130,31) 左键空 `gtceu:creative_tank`：2~3 秒后 crash（`crash-2026-12-30_23.17.30-client.txt`）。
  - 加 `cancel()` 且 null 当空后左键同一空罐：日志 `leftClicked → stored null → will cancel break`，**游戏未崩**（进程仍在，无新 crash），该罐方块随后消失。聊天提示已移到 cancel 前（未能再复验显示，因为随后用户操作桌面 USER_ACTIVE，CUA 停止）。
  - 这保护只覆盖“客户端左键手动拆”；用 `/setblock ... air` 等服务端方式移除、或其它会触发的途径不在本护栏范围。
- 相关文件：`kubejs/client_scripts/gmnh_tank_break_guard.js`；官方 issue #3710 仍 open。

## 2026-12-31：黄铜超压熔炉“仍不能共用”的真正原因 + 结构检测工具不弹 UI / 高亮

> 代码修改 + 启动/日志/数值/实机右键冒烟。粒子颜色/亮度等视觉验收留主创。

### A. 黄铜超压熔炉共用结构失败 = pattern 的竖直轴写错（不是共用判定）

- 存档 `新的世界` 里的“简单双共用结构”：控制器 **(21,97,21)** 与 **(23,97,21)**（都是 `facing=up,upwards_facing=north`），并排共用 x=22 整面炉壁和 (22,97,20) 的 `gtceu:steam_input_bus`；各自有自己的 `steam_input_hatch`（21/23,97,22）与 `steam_output_bus`（21/23,97,20）。(23,98,21) 上方另有一圈多余炉壁（不影响判定）。
- **修复前实测（2026-12-31 14:51，旧代码启动后的日志断言）**：
  - (21,97,21)：`isFormed=false`、`checkPatternWithLock()=false`、`parts=0`、`errPos=(22,96,23)`（空气）。
  - (23,97,21)：`isFormed=false`、`check=false`、`parts=0`、`errPos=(24,96,23)`（空气）。与存档 23:31:56 结构检测器日志的“第一处错误在 24, 96, 23（当前方块：空气）”一致。
  - 连旧的单台 (1,72,6) 也是 `isFormed=true`（存档里的 stale 值）但 `checkPatternWithLock()=false`、`errPos=(2,71,8)`、`parts=0` → 不是共用导致的，是 pattern 本身对不上“3×3×3、控制器在顶面正中”的摆法。
- **根因**：`rotationState(Y_AXIS)` 且 `facing=UP` 时，GTCEu 7.0.2 `BlockPattern.setActualRelativeOffset` 会把 pattern 轴**转置**：aisle 索引 → 世界 Y（`aisle[0]` 在最底层），每行的字符串索引 → 世界 Z，每行字符索引 → 世界 X（并且会尝试 X 翻转的 isFlipped 变体）。原来的三条 aisle（`BBB` / `BCB,B B,BHB` / `BBB`）是水平朝向时“每行 = 竖直一层”的写法；换成 UP 后实际要求控制器位于**中间层且在 Z 方向贴边**，任何人按说明摆的“顶面正中放控制器”都匹配不上 → 根本走不到 parts 共用 / `canShared` 判定。
- **修复**（`kubejs/startup_scripts/03_gmnh_brass_overpressure_furnace.js`）：把 pattern 转置成“竖直层写在 aisle 里、控制器在顶层”：
  ```js
  .aisle('BBB', 'BCB', 'BBB')   // 底层 y-2：整面炉壁，中心 C=纯炉壁
  .aisle('BBB', 'B B', 'BBB')   // 中层 y-1：炉壁环，中心 ' ' 为炉腔（any）
  .aisle('BBB', 'BHB', 'BBB')   // 顶层 y  ：炉壁/部件，中心 H=控制器（顶面正中）
  ```
  谓词（casing 至少 12 / STEAM exact 1 / plainCasing / any / `states(upState)`）、`HALVE_STEAM_EUT`、25% 副产逻辑均未改。
- **修复后实测（15:01 与 15:04 两次一致）**：
  - (21,97,21)：`formed=true, parts=3` = 共享 `steam_input_bus`(22,97,20) + 输入仓(21,97,22) + 输出总线(21,97,20)；`maxP=4`。
  - (23,97,21)：`formed=true, parts=3` = 共享 `steam_input_bus`(22,97,20) + 输入仓(23,97,22) + 输出总线(23,97,20)；`maxP=4`。
  - 共享输入总线 `getControllers()=[23,97,21][21,97,21]`（同时归属两台，canShared=true）；各自仓/输出总线只归属自己；旧单台 (1,72,6) 现在也 `formed=true, parts=3`（不再 stale）。
- **未做（留主创）**：两台同时供汽/投料的出产实跑。本轮只验证成型 + 共用部件归属 + maxParallels=4；蒸汽仓和输入总线当前是空的（塔区 4 个空 creative tank 见 §C）。

### B. 结构检测工具：只检测不弹 UI + 第一处错误方块粒子高亮

- 文件：`kubejs/server_scripts/gmnh_structure_detector.js`。
- 不弹 UI：检测/聊天/高亮登记全部做完后，在 handler 最后调用 `event.cancel()`。KubeJS 的 `KubeJSBlockEventHandler.rightClick` 会把 `EventResult.applyCancel(...)` 应用到 NeoForge `PlayerInteractEvent.RightClickBlock`，所以机器的 `use` 不会跑。⚠ `cancel()` 抛内部 EventExit 立即退出 handler → 只能放最后、且不能放进 try/catch；`ServerEvents.tick` 粒子循环单独注册。手持检测器右键任意方块都会吃掉这次右键（非控制器也会提示“目标不是多方块控制器”）。
- 高亮：`ServerLevel.sendParticles(new DustParticleOptions(new Vector3f(1.0,0.18,0.08),1.4), …)` 沿错误方块的 12 条边每边 8 段（每帧 108 点）；`ServerEvents.tick` 每 2 tick 重画，持续 100 tick = 5 秒；同一坐标重复右键只刷新时间。聊天会多一行“已用亮红色粒子边框标出该位置（约 5 秒）…”。
- 实测（CUA 后台键鼠）：
  - 在 (21,102,21) 空中放一个孤立控制器，TP 到 (21.5,102,24.5)、手持 `gmnh:structure_detector` 右键 → 聊天出现“[结构检测] 结构不完整：第一处错误在 22, 100, 22（当前方块：空气）／该位置可接受：蒸汽输入总线…黄铜超压炉壁／已用亮红色粒子边框标出该位置（约 5 秒）…”；屏幕底部该位置能看到亮红 dust 粒子。
  - 右键后临时脚本监控 `player.containerMenu` 始终为 `InventoryMenu`（没有弹出机器 UI）；粒子循环跑满 5 秒无 KJS 报错。
  - 测试用的孤立控制器、垫脚石已 `setblock air` 清掉；为测试临时挖掉的 (20,95,20) 已还原为 `gmnh:brass_overpressure_casing`；最终保存：两炉 `isFormed=1`，chunk(1,1) 22 个 BE 完好。
  - 粒子颜色/亮度/是否足够醒目由主创视觉验收。
- 注意：`/setblock` 改方块是 flags=2，不触发 GTCEu `markAndNotifyBlock` 的 blockUpdated 重检（上轮 README 已记过 stale `isFormed`）；所以用 setblock 挖掉一块已成型炉壁不会立刻变未成型，这是 GTCEu 行为、与检测器无关。

### C. 存档事故：4 个空 creative tank 又丢 BE（GTCEu #3710，非本轮代码回归）

- 14:49 用旧代码启动做“修复前”取证时，chunk(1,1) 里 4 个 `gtceu:creative_tank`（(27,97,19)、(29,97,19)、(27,97,21)、(29,97,21)）在保存时**再次**抛 `Cannot encode empty FluidStack`，BE 丢失；另外旧的 (31,130,31) 幽灵罐还在。
- 已先备份 `.backups/2026-12-31_after_tank_loss/r.0.0.mca`，再用 `.tmp_ref/repair_ghosts_20261231.py` 把这 5 个**没有 BE 的空罐方块**离线清为 air。之后两次启动/保存/退出 `Cannot encode empty FluidStack` 出现 0 次；chunk(1,1) 的 22 个 BE（4 塔、双炉、仓/总线等）完好。
- 那 4 个 creative tank 的 BE 已丢、方块已清（在塔区 (27~29,97,19/21)）；主创若要给塔供汽需重新放罐/装汽。**不要徒手拆空创造/量子罐**（客户端护栏仍只管手动左键）。

### 主创待测

1. 进游戏看粒子高亮（颜色/亮度/边框是否醒目）；手持 `gmnh:structure_detector` 右键未成型控制器应只聊天 + 高亮，不弹机器 UI。
2. 双炉 (21,97,21)/(23,97,21) 现在应都显示“结构已成型”；各自蒸汽仓供汽 + 往共享输入总线 (22,97,20) 投料，看两台是否都能运转并出产。
3. 塔区空创造罐已被清；如需要塔供汽请重新放置。

### 2026-12-31 二修：四联失败 → H 谓词只认了 `upwards_facing=north`

- 主创反馈：双联正常；扩到 4 联后，扩展的两台用检测器点，提示“第一处错误在主机自身坐标、只接受黄铜超压熔炉”。
- 存档实际摆法（2×2 四联，共用 x=22 与 z=20 的炉壁/仓室）：
  - 原双联 (21,97,21)、(23,97,21)：`facing=up, upwards_facing=north`
  - 扩展到 z=19 的两台 (21,97,19)、(23,97,19)：**`facing=up, upwards_facing=south`**（从另一侧放置）
  - 4 台各自蒸汽仓 (21/23,97,18) 与 (21/23,97,22)；共享 `steam_input_bus` (22,97,20)；共享 `steam_output_bus` (21,97,20)（归 (21,97,21)+(21,97,19)）和 (23,97,20)（归 (23,97,21)+(23,97,19)）。
- **根因**：GTCEu `MetaMachineBlock.getStateForPlacement` 对 Y_AXIS 且 facing=UP 的机器会写 `upwards_facing = player.getDirection()` —— 从哪一侧放就是 north/south/east/west。上一版 `upState = defaultBlockState().setValue(property, UP)` 的 `upwards_facing` 是默认 `north`，而 `Predicates.states(upState)` 做的是 BlockState 精确相等比较 → south 朝向扩展炉在 H 位（控制器自身）、被自己拒绝。pattern 的坐标映射在 south 下水平旋转 180°（X 镜像、Z 反向），与 2×2 四联的摆法本身是对得上的（模拟 & 实机均确认）。
- **修复**（`03_gmnh_brass_overpressure_furnace.js`）：新增 `$GTBlockStateProperties`、`$Direction` 两个 loadClass；H 的谓词改为 `Predicates.states(...)` 列出 **facing=UP 的全部四种 `upwards_facing`**（用 `upBase.setValue(UPWARDS_FACING, NORTH/SOUTH/EAST/WEST)` 构造）；`facing=DOWN` 仍一个都不包含（保持“只有朝上才成型”）。
- **改后实测（2026-12-31 15:24–15:29）**：
  - 启动后 1 秒内 4 台全部 `formed=true`；15:25:02 断言：4 台均 `parts=3, maxP=4`；`flipped=false`。
  - 共享 `steam_input_bus` (22,97,20) 的 controllers = `[21,97,21][21,97,19][23,97,21][23,97,19]`（4 台都认）；两输出总线各归属上下 2 台；4 个蒸汽仓各只归自己 1 台。
  - **数值冒烟（4 台同时开工）**：4 个蒸汽仓各 64000 steam；`/data modify` 往共享输入总线塞 16 铜粉 → 用临时脚本对 4 台各调一次 `recipeLogic.updateTickSubscription()` 唤醒（`/data modify` 走 NBT 不触发物品栏变更通知，正常 GUI/管道投料会触发，这不是 bug）→ 4 台同时 `WORKING`，`progress 19→299 / duration 300` 同步走完 → 回到 IDLE。
  - 产出：输出总线 (21,97,20) 有 `8 copper_ingot + 2 raw_grace_ore`；(23,97,20) 有 `8 copper_ingot + 1 raw_grace_ore`（另有之前就有的 4 iron_ingot）；合计 **16 铜锭 + 3 炉泪粗矿**；共享输入总线已空。测完已把 4 个蒸汽仓补回 64000 mB。
  - 启动/保存期间 `Cannot encode empty FluidStack` 0 次；chunk(1,1) 无新丢 BE（除下面那条）。
- **意外**：15:29:16 存档里 **(21,97,19) 的控制器方块变成 air（BE=null）**，随后 15:29:17 是我（AI）按 ESC 打开的“保存并退回到标题屏幕”。我没有对它执行过 setblock air/挖掘；期间 CUA 收到过 USER_ACTIVE 提示。最终 15:29:22 存档里该位置是 air，其余 3 台 `isFormed=1`。**主创需要把 (21,97,19) 的控制器放回去**（`gtceu:gmnh_brass_overpressure_furnace`，`facing=up, upwards_facing=south`；从该侧放置即可），放回后应自动重新成型。
- **待主创**：四联实机验收（成型/检测器显示已成型/正常投料供汽）；补回 (21,97,19) 控制器。

## G1 钢阶段

- **GTCEu 焦炉 / 原始高炉**：直接复用内置多方块与合成。G1 任务会要求一台焦炉（`gtceu:coke_oven`）、32 块焦炭（`gtceu:coke_gem`）、一台原始高炉（`gtceu:primitive_blast_furnace`）、8 块钢锭（`gtceu:steel_ingot`）。
- **PBF 炼钢配方换成 GTNH 节奏**（[server_scripts/gmnh_g1_recipes.js](kubejs/server_scripts/gmnh_g1_recipes.js)）：用正则在 recipe event 里移除全部 18 条 GTCEu 内置 `gtceu:primitive_blast_furnace/steel_from_*`（1 铁+1 焦炭 75 秒起的快配方）。替代的是 3 条 JSON：
  - [g1_steel_from_coke.json](kubejs/data/gmnh/recipe/g1_steel_from_coke.json)：1 铁锭（`c:ingots/iron`）+ 2 焦炭 → 1 钢锭，**4800 tick / 240 秒**。
  - [g1_steel_from_coal.json](kubejs/data/gmnh/recipe/g1_steel_from_coal.json)：1 铁锭 + 2 煤 → 1 钢锭，**7200 tick / 360 秒**。
  - [g1_steel_from_charcoal.json](kubejs/data/gmnh/recipe/g1_steel_from_charcoal.json)：1 铁锭 + 2 木炭 → 1 钢锭，**7200 tick / 360 秒**。
  - `/reload` 实测：`Added 0 recipes, removed 18 recipes, modified 0 recipes, with 0 failed recipes`。
- **高压设备钢材成本**：[g1_high_pressure_stone_kiln.json](kubejs/data/gmnh/recipe/g1_high_pressure_stone_kiln.json) 与 [g1_high_pressure_solid_boiler.json](kubejs/data/gmnh/recipe/g1_high_pressure_solid_boiler.json) 从 4 青铜锭 + 4 玻璃 + 低压机器改为 **4 钢锭 + 4 玻璃 + 低压机器**。
- 删除了 `g1_soot_filter.json`、`g1_overpressure_charring.json` 与 `gmnh:soot_filter` 物品/贴图/模型/lang；木炭仍由 GMNH 石窑与普通熔炉产出。

## G0 配方：datapack JSON

不再使用 KubeJS 的 GTCEu 配方 builder（7.0.2 的 `output()` 会把输出写进 `ALL_INPUTS`，见 [GTCEu issue #3635](https://github.com/GregTechCEu/GregTech-Modern/issues/3635)）。自定义配方都是纯 **datapack JSON**，放在 `kubejs/data/gmnh/recipe/`。格式要点：物品 `inputs.item[].content = {ingredient:{item:"..."},count:n}`（也支持 `ingredient:{tag:"c:ingots/iron"}`）；**耗能（每 tick）写 `tickInputs.eu[].content = {voltage:8,amperage:1}`**（7.0.2 的 SteamParallel modifier 只认 tickInputs；普通 `inputs.eu` 会让它把 EU 写到 tickOutputs → `insufficient_out: eu` 永远 IDLE）；输出放 `outputs.item[].content`；`duration` 在顶层。

| 文件 | 配方 | 用途 |
|---|---|---|
| [charcoal_from_logs.json](kubejs/data/gmnh/recipe/charcoal_from_logs.json) | `gtceu:alloy_smelter`：1 橡木原木→1 木炭，`duration:40`、8V/1A | 石窑自定义木炭配方 |
| [g0_crude_bronze.json](kubejs/data/gmnh/recipe/g0_crude_bronze.json) | 原版无序：3 铜+1 锡→4 青铜 | 没有合金设备前的粗法青铜 |
| [g0_gmnh_stone_kiln.json](kubejs/data/gmnh/recipe/g0_gmnh_stone_kiln.json) | 有序：石砖/青铜/熔炉/铜 → 低压 GMNH 石窑 | G0-09 |
| [g0_low_pressure_solid_boiler.json](kubejs/data/gmnh/recipe/g0_low_pressure_solid_boiler.json) | 有序：铜/玻璃/熔炉 → 低压蒸汽固体锅炉 | G0-10 结束门 |

## FTB Quests：G0 + G1 共 24 个任务

任务源文件在 [ftbquests/quests](ftbquests/quests)，对应实例的 `config/ftbquests/quests/`。章节组 ID `1A2B3C4D5E6F7000`，标题“第一幕：炉火与铜汽”；两个章节。实测日志：`Loaded 2 chapter groups, 2 chapters, 24 quests, 0 reward tables`。

### G0：原初期 · 炉火初燃（10 个任务，ID `1A2B3C4D5E6F7001`）

翻开第一页（checkmark）→ 橡木原木 8 → 工作台 → 熔炉 → 木炭 8 → 石砖 4 → 铜锭 4 + 锡锭 2 → 粗法青铜 4 → GMNH 石窑 → 低压蒸汽固体锅炉（G0 结业门）。依赖链与任务数量字段保持原值；本轮只重写描述为直接提示文风（不预告后续）。

### G1：青铜蒸汽期 · 炉泪（14 个任务，ID `1A2B3C4D5E6F7002`）

依赖 G0 最后一格（`…7191`），蛇形两行半：

| # | 任务 id | 要求 |
|---|---|---|
| 1 | `…8101` | 低压锅炉正式点火（checkmark） |
| 2 | `…8111` | 青铜锭 ×16 |
| 3 | `…8401` | GTCEu 焦炉 |
| 4 | `…8411` | 焦炭 ×32 |
| 5 | `…8421` | 原始高炉 |
| 6 | `…8431` | 钢锭 ×8 |
| 7 | `…8441` | 黄铜锭 ×16 |
| 8 | `…8451` | 高压 GMNH 石窑 |
| 9 | `…8461` | 高压固体锅炉 |
| 10 | `…8471` | 黄铜超压熔炉 |
| 11 | `…8481` | 炉泪粗矿 ×12 |
| 12 | `…8491` | 炉泪精炼塔 |
| 13 | `…84A1` | 神赐金属锭 · SC1 |
| 14 | `…84B1` | G1 结业：神赐初现（checkmark） |

所有 G1 任务文案按“直接说做什么 + 必要提示”的 GTL/GTNH 风格重写，不预告未来剧情。G1 旧的 8 个任务 id（`…8121/8131/81A1/81B1/81C1/81D1` 等）已废弃不在章节里。注：FTB 不在 `/reload` 重读任务，替换章节后要退出世界重进；**不要在 KubeJS 未注册物品时载入章节**，否则 FTB 保存会把物品换成 `ftbquests:missing_item`。

### 神赐物品

启动脚本 [02_gmnh_grace_items.js](kubejs/startup_scripts/02_gmnh_grace_items.js) 注册：

- `gmnh:raw_grace_ore` — **炉泪粗矿**：金黄色水滴形，来自黄铜超压熔炉普通烧制的概率副产物。
- `gmnh:grace_ingot_sc1` — **神赐金属锭 · SC1**：MC 锭形，深金；炉泪精炼塔用 12 粗矿+1 钢锭+2 焦炭、240 秒提纯。
- `gmnh:soot_filter`（集渣滤芯）已删除。
- SC2–SC6 锭的渐浅贴图已预生成（`grace_ingot_sc2..sc6.png`），本阶段仍只注册 SC1。

![SC1 锭与炉泪粗矿图标](kubejs/assets/gmnh/textures/item/grace_ingot_sc1.png)

## 测试世界指令（创造/作弊）

```mcfunction
give @s gtceu:gmnh_brass_overpressure_furnace
give @s gtceu:hp_gmnh_grace_refining_tower
give @s gtceu:brass_block
give @s gmnh:brass_overpressure_casing 64
give @s gtceu:steel_ingot
give @s gtceu:coke_gem
give @s gtceu:copper_dust 64
```

蒸汽调试：`gtceu:creative_tank` 放 (1,71,4)，输出 South 对准北面的 `gtceu:steam_input_hatch` (1,71,5)。给它一个带蒸汽的流体单元：

```mcfunction
give @s gtceu:fluid_cell[gtceu:fluid_content={id:"gtceu:steam",amount:1000}]
```

在储罐 GUI 中拿起该单元点“流体”幽灵槽，再点“未激活/已激活”按钮。重启后 tank 的蒸汽会因 `Cannot encode empty FluidStack` 旧坑丢失，重做一次即可。

搭黄铜超压熔炉（3×3×3 **黄铜超压炉壁**，中间留空气，**控制器在顶面中心**；Y_AXIS **默认 facing=up**）：

```mcfunction
fill 0 70 5 2 72 7 gmnh:brass_overpressure_casing
setblock 1 71 6 minecraft:air
setblock 1 71 5 gtceu:steam_input_hatch
setblock 0 71 6 gtceu:steam_input_bus
setblock 2 71 6 gtceu:steam_output_bus
setblock 0 70 5 gtceu:steam_output_bus
setblock 1 72 6 gtceu:gmnh_brass_overpressure_furnace
```

- 控制器的 blockstate 是 `facing=up, upwards_facing=north`（该 multiblock 的 extended facing=true）；H 谓词用 `Predicates.states(upState)` 只接受这个状态，`facing=down` 或在水平方向 `setblock` 都不会成型。**底心 (1,70,6) 必须保持纯炉壁**（C 谓词，不能放仓室）。蒸汽仓恰好 1 个。新放置的 Y_AXIS 控制器固定 UP，不需要手动转朝向。

搭 4 层十字塔（示例坐标；控制器 (31,200,32) facing=south（正面朝南=塔外）；第2层其余三边中点：西=蒸汽仓、东=输入总线、北=输出总线；第3~4层四边中点为塔砖）：

```mcfunction
fill 29 198 29 33 203 33 minecraft:air
setblock 31 199 31 gmnh:grace_tower_brick
setblock 31 200 32 gtceu:hp_gmnh_grace_refining_tower[facing=south]
setblock 30 200 31 gtceu:hp_gmnh_brass_steam_input_hatch
setblock 32 200 31 gtceu:hp_gmnh_brass_steam_input_bus
setblock 31 200 30 gtceu:hp_gmnh_brass_steam_output_bus
setblock 31 201 32 gmnh:grace_tower_brick
setblock 32 201 31 gmnh:grace_tower_brick
setblock 30 201 31 gmnh:grace_tower_brick
setblock 31 201 30 gmnh:grace_tower_brick
setblock 31 202 32 gmnh:grace_tower_brick
setblock 32 202 31 gmnh:grace_tower_brick
setblock 30 202 31 gmnh:grace_tower_brick
setblock 31 202 30 gmnh:grace_tower_brick
```

- **控制器正面要朝塔外**：上面示例控制器在南边 (31,200,32)，所以是 `[facing=south]`；如果你把控制器放在北边就改用 `facing=north`，东西边同理。正面就是朝外、面向玩家的外露面（运行时状态/炉口 overlay 都在这一面）；水平朝向但朝里的控制器会显示“结构不完整”。
- 第1层只有中心 (31,199,31)；第2层只有四个边中点，四角与中心都留空；第3/4层只填四边中点。不要建 y201/202 就是 2 层；逐层加 y201、y202 即 3、4 层。
- 上面 4 层例子里第2层 3 个 T 位全被仓室占满（没有砖）——层数扫描按“塔砖或带 BlockEntity 方块”仍会算 4 层 → 4 并行。输入/输出总线可缺省（各≤1），但蒸汽输入仓必须恰好 1 个。
- 旧的空心环塔不再匹配新十字形（会显示结构不完整）；改版后要重搭。

**2026-12-29 晚（十字塔 + 朝向二改）已验证**：

- 7/7 startup 0 error 0 warning；`[GMNH] tracked 20 ...`；世界加载 `Found 30798 recipes`。
- 黄铜超压熔炉：(21,97,21) blockstate = `facing=up, upwards_facing=north`，`isFormed=true`，且 `state==upState`（该 multiblock 的 extended facing=true）。Jade 显示“结构已成型 无需维护”，顶面正中能看到炉口。
  - 之前 `.rotationState(ALL)` 时 facing=up 不成形：BlockPattern 的字符/行/aisle 轴是相对 controller facing（和 upwardsFacing）来摆的；按水平朝向摆的布局（尤其单侧蒸汽仓/总线）转 up 后相对坐标重排 → 对不上。现在默认 UP，且 H 用 `Predicates.states(upState)` 硬限制 facing=up。
  - 用 `/setblock` 把**已成型**控制器原地改 facing=down 时，GTCEu 不会自动重检（`isFormed` 暂为 stale true）；pattern 本身已经只接受 UP（新放置/重检时 DOWN 不会成型）。
- 炉泪精炼塔：quickplay 自动测试（临时 server script，已删）在测试世界 (31,200,32) 重建十字塔：2 层 `is_formed=true`；加满 4 层+仓室后 `is_formed=true`、`getParts().size()=3`；`maxParallels=4`、status=WORKING、duration=4800、progress 在涨；一次投入 48 粗矿/4 钢/8 焦在启动时全部扣掉（4 并行量）。`facing=down`/`facing=up` 之类垂直状态根本不能设（塔只有 `HORIZONTAL_FACING`，只允许东西南北）。**本轮未等满 240 秒验证出锭**（旧单方块版曾跑满）。
- 中途发现：把已成型结构的砖改成总线后，GTCEu 不会自动重检/刷新 parts（isFormed 仍 stale true、parts仍1、searchRecipe=false）；重新放置控制器（air→原方块）才触发重检并 parts=3。玩家正常逐块搭好后放主方块/最后重放主方块即可避免。

## 已验证 / 未完成

**早先版本（2026-12-28 改版前）的实测**：

- KubeJS startup 4/4 脚本 0 错误 0 警告；`gmnh_brass_overpressure_furnace` 与 `hp_gmnh_grace_refining_tower` 的注册、中文名、物品模型/Jade 正常。
- 黄铜超压熔炉 **结构成型**（Jade“结构已成型/无需维护”）；GUI 显示“蒸汽: 64000 / 64000 mB”。
- 黄铜超压熔炉实跑 electric_furnace：4 并行、铜粉→铜锭 15 秒/批、28 mB/t；Jade 运行时输出 `4× 铜锭 + 1× 炉泪粗矿`；8 铜粉→东总线 +8 铜锭、NW 总线 +2 粗矿；4 铜粉→+4 铜锭、+1 粗矿（合计 NW 3 份）。两条输出总线分别收到主产物与副产物。（这是 ChanceLogic 汇总的旧概率，已废弃。）
- `/reload` 后 recipe event：`removed 18` 条 GTCEu 内置快钢配方，`0 failed`；gmnh 的 3 条钢 PBF JSON + 4 条 gmnh 配方仍在。
- **炉泪精炼塔**：注册、配方类型 `gtceu:mixer`、蒸汽 16B、240 秒配方实跑（Jade 17/240 s 起，配方的 12 粗矿 + 1 钢锭 + 2 焦煤按量消耗）。**240 秒结束后 Jade 显示“1× 神赐金属锭 · SC1”，打开 GUI 输出槽里是该金黄色 SC1 锭**（见截图）。
- **FTB Quests**：`Loaded 2 chapter groups, 2 chapters, 24 quests, 0 reward tables`；G1 新 14 任务 id 与新描述载入。旧 G1 任务完成后存档里的 completed 会留着旧 id（已不存在于章节，不影响新任务）。

**改版后本轮已做的冒烟（2026-12-28 晚）**：

- KubeJS startup **5/5** 脚本 0 错误 0 警告；把 `GTRecipeTypes` 的 loadClass 移进 `gtceu:machine` 回调后，日志不再出现 `Tried to set null recipe type`。
- 进入测试世界：`Found 30794 recipes`，KubeJS `removed 18 / 0 failed`；无配方或 block tag 解析错误。
- > 这一节是 2026-12-28 晚的阶段性记录；2026-12-29 晚的结论见上一节（旧塔形状、旧朝向已验证被取代）。

尚未完成（下一步）：

- G0 还没用真正的生存新档从头手玩到锅炉；目前是“配方/物品/任务逻辑”验证（G1 也还是创造/指令实测）。
- G0/G1 任务仍无奖励、无章节图。
- G1 的完整“锅炉供水加煤→管道→石窑/高炉→黄铜超压熔炉”生存流程还没有手动跑通；本轮机器测试用 creative tank 直接供汽，且把塔临时塞进炉壳位置测试。
- “高压石窑/锅炉用钢锭升级”“黄铜超压熔炉/炉泪精炼塔合成”只验证了 JSON 加载与物品 ID；没有逐个走工作台的合成预览。
- G2（电磁与空间恶魔）尚未开始；T0/T1 魔法金属材料/矿脉尚未开始。
- 独立 `gmnh_stone_kiln` 配方类型仍后置；`gmnh-core` 是规划的 Java 层目标名，当前实现就是 `gmnh-addon`（不另建空壳工程；2027-01-03 已迁入首批稳定机器规则）。G3 NeoVitae 血魔法/坠星尚未安装（等 G1/G2/后续排期）。还没有 `packwiz` manifest。

## 贴图自绘工具：像素工坊

- **ClastarStudio v1.2.0**（Pixel Workshop，MIT）：[GitHub Release](https://github.com/lyingice/ClastarStudio/releases/tag/v1.2.0)。本机已下载 Windows 便携包并解压到 `F:\GMNH\.tools\ClastarStudio-v1.2.0-portable\clastar-studio.exe`（SHA-256 校验与 Release 一致），桌面快捷方式「像素工坊」。
- 当前 `gmnh:` 贴图均为已采纳的 **brass-v1**：`brass_overpressure_casing.png`（炉壁）、`grace_tower_brick.png`（炉泪精炼塔砖，bricked_bronze 重映射）、`brass_overpressure_furnace/overlay_front*.png`（熔炉正面四态）、`grace_refining_tower/overlay_front*.png`（塔正面四态）、`brass_steam_{input_bus,output_bus,input_hatch}/overlay_front*.png`（3 组黄铜部件）。改完贴图后游戏内 `F3+T` 重载资源即可看效果（没改 startup 脚本时）。
- **不要覆盖 `gtceu:` 原版**：之前的 steam 总线/蒸汽仓模型与 steel 外壳贴图覆盖已全部撤回；新的黄铜部件是 GMNH 自己的 part machine（原版类 + PartAbility），不是改原版。旧占位稿生成脚本已删，当前生成脚本是 `art-candidates/brass-v1/build_*.py`。

### 黄铜贴图 v1（已采纳，2026-12-28 主创确认）

- 预览：[art-candidates/brass-v1/preview.png](../art-candidates/brass-v1/preview.png)；说明：[README.md](../art-candidates/brass-v1/README.md)。
- 做法：以 GTCEu 7.0.2 原版 `bronze/top`（炉壁）、`steam_oven`（熔炉正面四态）、`steam_grinder`（塔正面四态）的构图/明度为参考，把 bronze 8 阶亮度重映射为黄铜 8 阶（`#5D421B → … → #F4C75A`）；不修改原版贴图。
- **状态：主创确认“可以有”后已覆盖 `gmnh:` 的占位稿并同步实例**。塔 active 暂取原动画首帧静态。

### 纹理拼接：GMNH 黄铜 steam 部件（2026-12-29）

- **原理**：无缝拼接不需要 CTM。相邻方块只要用同一张 `gmnh:block/brass_overpressure_casing`（同 16×16、同 UV、同边界）就自然连续；炉壁与控制器顶面已经是同一张 casing，新部件也照样用同一张。
- **不改 `gtceu:` 原版**：新增 GMNH 专属 part machine（机器行为复用原版类，同 PartAbility）：
  - `gtceu:hp_gmnh_brass_steam_input_bus` — 原版 `SteamItemBusPartMachine(IO.IN)`，`PartAbility.STEAM_IMPORT_ITEMS`
  - `gtceu:hp_gmnh_brass_steam_output_bus` — 原版 `SteamItemBusPartMachine(IO.OUT)`，`PartAbility.STEAM_EXPORT_ITEMS`
  - `gtceu:hp_gmnh_brass_steam_input_hatch` — 原版 `SteamHatchPartMachine`，`PartAbility.STEAM`
  - 注册脚本 [06_gmnh_brass_steam_parts.js](kubejs/startup_scripts/06_gmnh_brass_steam_parts.js)：KubeJS steam builder 的 `.machine((info, hp) => new ...)` 返回原版 part machine，`.definition(...)` 里 `.abilities(...)` + `.workableCasingModel(CASING, 'gmnh:block/machines/<part>')`。
- **overlay**：输入总线 = 原版绿色 pipe-in 框 + 橙色 item_hatch 标记；输出总线 = 红色 pipe-out 框 + 橙标；输入仓 = 原版 pump 图案。放在 `kubejs/assets/gmnh/textures/block/machines/brass_steam_{input_bus,output_bus,input_hatch}/overlay_front*.png`，生成脚本 [art-candidates/brass-v1/build_part_overlays.py](../art-candidates/brass-v1/build_part_overlays.py)。
- **兼容/获取**：03 的 pattern 仍按 PartAbility 匹配 → 原版 `steam_input_bus` / `steam_output_bus` / `steam_input_hatch` 也仍可放（显示原版铜色，可混用）。转换配方 `g1_brass_steam_*.json`：原版对应部件 + 1 黄铜炉壁 → 1 黄铜部件。物品模型手动补在 `kubejs/assets/gtceu/models/item/hp_gmnh_brass_steam_*.json`。
- **关键坑（trackGenerated）**：`WorkableOverlays.get` 在模型生成时用 datagen 的 `ExistingFileHelper.exists` 检查 `overlay_front*.png`；它看不到 `kubejs/assets/gmnh`，导致 casing 正常但 overlay 全空（机器像透明方块）。用 [00_gmnh_overlay_tracking.js](kubejs/startup_scripts/00_gmnh_overlay_tracking.js) 在 `gtceu:machine` 事件里把 20 个 gmnh overlay 路径 `trackGenerated(RL, PackType.CLIENT_RESOURCES, '.png', 'textures')`；Rhino 里必须用 4 参数重载（2 参数 `(RL, IResourceType)` 会与 `(RL, PackType)` 报 ambiguous）。startup.log 应出现：`[GMNH] tracked 20 gmnh overlay textures; exists before=false after=true`。
- **实测（2026-12-29）**：7/7 startup、世界 `Found 30797 recipes`（+3 新转换配方）/0 failed。高空搭 (20..22,95..97,20..22) 黄铜炉壁+3 个黄铜部件+控制器：`is_formed=true`，F3 目标为 `gtceu:hp_gmnh_brass_steam_output_bus`，输入仓 pump 与输出总线红框 overlay 可见、无缝。**未重跑长时间投料/UI**。

![NW：输入仓 pump 与输入总线绿框，叠在同一黄铜炉壁 casing 上](screenshots/g1-brass-steam-parts-nw.png)

![NE：输出总线红框 + 橙色 item 标记，与炉壁 casing 无缝](screenshots/g1-brass-steam-parts-ne.png)

## 复现测试实例

本机隔离实例位于 `D:\Game\PCL\.minecraft\versions\GMNH-1.21.1`（不在仓库内）：
- `GMNH-1.21.1.json` 继承 1.21.1，NeoForge 21.1.268；
- `mods/` 为 [mods.lock.json](mods.lock.json) 中的 16 个 jar；
- 把本目录 `kubejs/` 与 `ftbquests/quests/` 复制到实例（`ftbquests` → `config/ftbquests/quests`）；
- 本轮用桌面 `PCL\LatestLaunch.bat` 直接重启游戏；注意 `/reload` 不会加载 startup_scripts，改 03/04 脚本要退出重进世界。
- NeoForge 安装：由于本机 maven.neoforged.net 超时，使用 BMCLAPI 镜像安装；mod 本身从 Modrinth API 下载并以 SHA-512 记录。

## 2027-01-02：GMNH Addon 0.1.0（魔法探矿 / 星髓符文 / 规整矿脉图标）

按主创确认顺序完成前三项（详见 [`docs/plans/2027-01-01-star-runes-ftbchunks.md`](../docs/plans/2027-01-01-star-runes-ftbchunks.md) §9、[`gmnh-addon/README.md`](../gmnh-addon/README.md)）：

- **魔法金属专属探测**：新 Java addon `gmnh-addon` 注册 `MagicOreMode`（只扫 `gtceu:orichalcum/adamant/mithril` 矿石），并让普通 `ProspectorMode.ORE` 过滤魔法矿；普通矿脉的发现聊天/缓存/`ore_veins` 地图也把魔法矿脉挡在外面。`gmnh:arcane_prospector` 已改用该模式。
- **探矿屏内星髓符文**：魔法探矿仪屏幕显示魔法金属矿点；完整 3×3 魔法矿脉格按 8 种模板连线，9 个 chunk 全扫且含矿 → 解锁（`gmnh_star_runes_v2.dat` 持久化）→ 屏幕内 2.6 秒庆祝后消失 → FTB Chunks 地图中心出现符文标记。旧 `gmnh_star_runes.js` / `gmnh_star_runes_client.js` 已删除；`gmnh:rune_sync` 废弃。
- **普通 GT 矿脉规整**：自定义 `GmnhOreVeinIcon` 在 3×3 区块正中央只画含量最高矿物一个图标，鼠标悬浮列出 3×3 区域全部矿物；魔法矿脉用自定义 `GmnhMagicVeinIcon`，与 `ore_veins` **分开**的独立图层 `show_magic_veins`（`config/gmnh_addon-client.toml`），大地图左侧新增独立按钮。
- **矿脉注册修复**：GTCEu 8.0 的 `ore_vein` 是 data pack registry，旧 `10_gmnh_magic_metals.js` 的 `GTCEuStartupEvents.registry('gtceu:ore_vein', …)` 从未触发（定义 0 条）。定义已移到 `kubejs/server_scripts/gmnh_magic_veins.js` 的 `ServerEvents.registry('gtceu:ore_vein', …)`，生成器改 GT 铜/铁同款 `veinedVeinGenerator`（真实覆盖 3×3 区块）。改后需**重启**才加载新 registry。
- **实例同步**：把 `addon/gmnh-addon-0.1.0.jar` 拷到实例 `mods/`；`kubejs/` 变更（新 `gmnh_map_layers_client.js`、`gmnh_magic_veins.js`、09/10、语言文件；删旧星髓符文两脚本）同步到实例。
- **冒烟**：最终启动 `10/10 startup 0 errors`、`4/4 client 0 errors`、`4/4 server 0 errors`；`gmnh vein definitions=3`；24×24 新区块 `magic veins=21`；普通 ORE 模式魔法泄漏 `0`；实开魔法探矿仪屏幕在新区块解锁符文；FTB 地图按钮可见、无 addon 报错。主创需实机验收的观感项见 addon README 末尾。
- **之后（未做）**：低产加工链（粗矿/粉碎含杂矿→锭低比例、选矿略提）、地表指示矿苗、T1 月球（`ad_astra:moon`）三金属、坠星。

## 2027-01-03：矿脉显示 / JourneyMap 小地图修复与 P2 首批迁移

> 状态：AI 侧构建/启动/日志/少量位置截图冒烟通过；视觉细节与机器长流程待主创实机验收。详见 [任务文档](../docs/plans/2027-01-03-development-tasks.md)、[`gmnh-addon/README.md`](../gmnh-addon/README.md) 与 [CHANGELOG](../CHANGELOG.md)。

- **矿脉显示**：`GmnhOreIconIndex` 按 `(维度,originChunk.x,z)` 归并普通 GT 矿脉；同格只显示分数最高 winner（优先主矿物权重、再总权重）；后发现的更高分矿脉先从 `oreElements` 删除旧 entry 再加新，低分/同分忽略；登录读回缓存也走同一入口。日志实测 `(12,-12) 3000006->5000011`、`(15,-9) 3000008->5000010`、`(9,-12) 3000006->4000006`。
- **同格横向紧邻**：`GmnhMapLayout` 把同 cell 可见的 `普通矿脉 → 魔法矿脉 → 符文` 排成一行且居中；只显示一个时在中心；关层自动重排；逻辑 cell、hover/解锁不变。FTB 大地图在符文格 `(474,468)`（角色 `7580 120 7510`）可见符文与矿脉图标同行相邻。
- **JourneyMap 小地图（真正的小地图）**：FTB minimap 关闭、JourneyMap enabled。修复 GTCEu `JourneymapRenderer` 用 `vein.center()` 与 ABGR 误当 RGBA 导致的“偏离 3×3 中心 + 只剩红色轮廓”：`JourneymapRendererMixin` redirect 到 originChunk 中心，`GmnhJourneyMapIcons` 重建正确彩色 raw-ore 图标并按材质缓存；`GmnhJourneyMapIndex` 归并并移除旧 overlay。实例 JourneyMap `ore_veins` addon 层已开启以显示矿脉标识。FTB minimap 分支也修好（小地图去 border、矿脉 scale 2.0/符文 1.5）。
- **P2 首批迁移（主创追加）**：`GmnhMachineRules` 承接黄铜超压熔炉（4 并行、每份独立 25% 炉泪粗矿副产）与炉泪精炼塔（2..5 层→1..4 并行、蒸汽 EUt×0.5）规则；KJS 03/04 删除重复逻辑只留注册/pattern/模型/配方内容。
- **冒烟**：构建通过；三处 `gmnh-addon-0.1.0.jar` SHA-256 = `C4F647156A04EAA38A30AE9304140D95EEBA8980ED4E41C8D07FC1633262E3BB`（70,930 bytes）；启动 `10/10 startup`、`4/4 client`、`4/4 server` 0 errors/0 warnings；addon initialized/client map hooks registered；无 InvalidInjection/addon error；3 条魔法矿脉注册；`Found 38,023 recipes (skipped 37)`、`0 failed`；登录 `runes=23 magicVeins=29`。未做/待主创：JourneyMap 缩放旋转、层开关重排、hover/tooltip、两台机器真实运行验证；自动冒烟 CI/packwiz 仍未实装。

### 2027-01-03 第二批：P2 迁移与兼容清理（分任务提交）

- **`440b27d`**：删除已过期的 `gmnh_tank_break_guard.js`（GTCEu 7.0.2 空 FluidStack 保存 workaround；8.0 已改 `@SaveField`/SyncDataHolder）。旧 guard 会继续拦拆空罐并显示过期提示；**待主创实机拆空量子/创造储罐确认不崩**。
- **`d261d52`**：新增 `SteamHatchSharingMixin`（所有 `SteamHatchPartMachine` 的 `canShared=false`，同时修复原版 `gtceu:steam_input_hatch` 可共享的遗留）；06 删除手写 Rhino `JavaAdapter.execIdCall` hack 与陈旧注释，改用普通 `new SteamHatchPartMachine(info)`。probe 实测 4 个蒸汽仓全 false、3 个总线全 true。
- **`e6fd2e3`**：结构检测器 + 高亮 tick 从 KJS 迁到 Java（`GmnhStructureDetector`、`GmnhStructureHighlights`）；删除 181 行 `gmnh_structure_detector.js`（无 global tick/state）；probe 调高亮持续 tick 无异常，右键观感待主创。
- **`fdc1888`**：SafeMode bloom 刷新迁 Java（`GmnhBloomRefreshPayload` + `GmnhBloomRefresh` + `GmnhBloomRefreshClient`）；删除 KJS 服务端/客户端 bloom 两脚本；破坏方块后的 bloom 视觉回归待主创。
- **`f39b5c3`**：地图按钮对齐迁入 `GmnhClientBootstrap` 一次性 `ClientTickEvent.Post`（日志 `layer buttons synced: 2`），删除 `gmnh_map_layers_client.js`；`GmnhJourneyMapIcons.clear()` 挂 renderer clear；`GTCEu.MOD_ID` 替换硬编码。
- **最终 jar 与冒烟**：84,136 bytes，SHA-256 `9979CF5F2A60376E8143EF825F243C7737B4D66670EF54DAC28D835BBCBB6A1C`（build/pack/实例一致）；干净重启 KubeJS `10/10 startup`、`1/1 client`（仅 KJS 自带 main.js；GMNH 无 client_scripts）、`2/2 server`，全 0 errors/0 warnings；addon initialized/client map hooks registered/layer buttons synced: 2；无 InvalidInjection/addon error；3 条魔法矿脉注册；`Found 38,023 recipes (skipped 37)`、`0 failed`。临时 `zz_gmnh_probe.js` 已删除。
- **剩余 KJS**（内容/注册/模型胶水）：startup 00/02/03/04/05/06/07/08/09/10 与 server 2 个（矿脉数值、配方删改）；无 GMNH tick/网络/状态/渲染钩子。后续大项：03/04 整机注册与 pattern 迁 Java（然后删 00 overlay tracking）、06 部件注册/模型 builder。**待主创实机**：空罐拆除、结构检测器右键/粒子、bloom 残留、地图按钮/图层、上轮机器与地图视觉项。自动冒烟 CI/packwiz 仍未实装。

### 2027-01-03 第三批：整机注册 / pattern / 模型生成迁 Java（`edea66d`）

- 新增 `GmnhMachines`：`GTRegistration.REGISTRATE` 注册 `gmnh_grace_refining` 配方类型、`gtceu:gmnh_brass_overpressure_furnace`、`gtceu:hp_gmnh_grace_refining_tower`、`gtceu:hp_gmnh_brass_steam_{input_bus,output_bus,input_hatch}`；pattern/朝向/tooltip/模型参数与 KJS 版逐项一致（黄铜炉 facing=UP 四向上朝向、塔 sliceRepeatable 0..3、部件 ROTATION ALL/IS_FORMED/固定黄铜模型+bottom/top/side replaceable）。删除 startup 00/03/04/06（325 行）。
- 新增 `GmnhMachineModels` + `GTDynamicResourcePackMixin`（client）：GTDynamicResourcePack 两参构造 RETURN 对 5 个 Java builder 调 `GTMachineModels.createMachineModel(...)` + `RuntimeBlockstateProvider.INSTANCE`；20 个 gmnh overlay 纹理的 trackGenerated 从 KJS 00 挪进 Java。日志：`generated runtime models for 5 Java machines`、`tracked 20 gmnh overlay textures`。
- 新增仅本地化的 `kubejs/client_scripts/gmnh_machine_lang.js`（5 个机器显示名 zh_cn/en_us）和缺失的 `gmnh_brass_overpressure_furnace` item model（parent `gtceu:block/machine/gmnh_brass_overpressure_furnace`）。其余资源/配方/标签/任务 ID 不变。
- **最终验证**：jar 95,169 bytes，SHA-256 `2396AA43BD71060519E838AA405A1B0CCB419F1CB6C49446BC2B7FD295AF7F6A`（build/pack/实例一致）；KubeJS startup `6/6`、client `2/2`、server `2/2` 全 0 errors/0 warnings；addon `machines registered (Java): 2 multiblocks + 3 steam parts, recipe type gmnh_grace_refining`、`initialized`、`tracked 20 ...`、`generated runtime models for 5 Java machines`、`client map hooks registered`、`layer buttons synced: 2`；无 InvalidInjection/addon error；3 条魔法矿脉注册；`Found 38,023 recipes (skipped 37)`、`0 failed`；登录 `runes=48 magicVeins=58`。少量 CUA 截图（玩家 `26 37 105`）确认旧测试结构黄铜炉/炉泪塔/黄铜蒸汽部件模型与 overlay 正常渲染。
- **当前剩余 KJS（全部内容/本地化）**：startup `02/05/07/08/09/10`、client `gmnh_machine_lang.js`（仅语言；另有 KJS 自带 main.js）、server `gmnh_magic_veins.js`（矿脉数值）+ `gmnh_g1_recipes.js`（配方删改）。无机器注册/pattern/tick/网络/状态/渲染逻辑。**待主创实机**：Java 注册后的成型/朝向/模型贴图/配方类型 GUI、黄铜炉与炉泪塔真实运行；前两批空罐/结构检测器/bloom/地图按钮项。自动冒烟 CI/packwiz 仍未实装；未开新内容。
- **验收反馈修复（机器名汉化缺失）**：`gmnh_machine_lang.js` 初版的 `event.add(key, value)` 两参重载默认写 `minecraft` 命名空间，导致 `gtceu` 的 `block.gtceu.*` 键无翻译；已改成三参 `event.add('gtceu', key, value)`（zh_cn/en_us 各 5 键）。临时客户端 probe（已删除）实测 `Component.translatable(key).getString()` 五个名称均正确返回中文；干净重启 KubeJS 6/6 startup、2/2 client、2/2 server 全 0 errors/0 warnings。jar 不变：95,169 bytes / SHA-256 `2396AA43BD71060519E838AA405A1B0CCB419F1CB6C49446BC2B7FD295AF7F6A`。
- **验收反馈修复（星髓符文数量异常：溢出矿误计为相邻矿脉）**：根因不是普通 GT 矿脉顶掉魔法矿脉，而是 `VeinedVeinGenerator` 的圆心随机偏移（±12）+ 半径（山铜 cluster 44→半径 22）导致矿脉边缘越界进入相邻 3×3 cell；旧扫描按 chunk 所属 cell 计入溢出矿，9 chunk 全扫后伪格也解锁符文。新增 `GmnhMagicVeinIndex` 以 GT 服务端 `ServerCache` 真实 `GeneratedVeinMetadata`（originChunk==cell 且 magic）校验；`MagicOreMode.scan`/`onChunkScanned` 过滤伪格；`GmnhRuneData.retainValid`+`pruneInvalidData`（login/respawn）清理旧污染。存档实证：旧 53 解锁/305 扫描格 → 清理 19 伪符文、270 无效/零计数格 → 34 真实解锁/35 格；溢出 chunk probe `(-20,-24)`/`(-25,-18)` 计数 0，真实格 `(-18,-24)` chunk 仍计 390 精金。jar 97,448 bytes，SHA-256 `D40FA076B7440AEBD6B55688A04E66E31F7F6A1D24B9E6A30383A91B55F8BE0D`；干净重启 KubeJS 6/6、2/2、2/2 全 0 errors/0 warnings。待主创在原位置重开探矿屏验收伪符文消失、真实矿脉仍正常显示。
- **主创追加：星髓符文发现限制（2027-01-03）**：新增 `GmnhRuneRules`。① 区域唯一：已解锁符文格 9 chunks（144 格，中心格坐标欧氏距离）内不再生成第二个符文；② 矿脉规模决定成功率：`chance = 1500 + min(total,2800)*7000/2800`（万分比：极小矿约 15%，≥2800 矿 85%，total=0→0），`rollFor(ox,oz)` 确定性坐标 roll(0..9999)，`roll < chance` 才解锁；每 cell 仅全扫 9 chunk 时评估一次，不可重掷。TOO_CLOSE/TOO_WEAK 有聊天提示与 `[GMNH Addon] rune blocked` 日志，失败仍保留矿脉发现但不解锁；`GmnhRuneOverlay` 不再显示“全扫但仍未解锁”的符文。既有真实解锁保留，8 模板/贴图不变。probe（已删）实测 `chance(0)=0, chance(63)=1657, chance(2800)=8500`；邻格 `(-18,-18)`→TOO_CLOSE，远区 `(300,300)` total=0→TOO_WEAK / total=5000→UNLOCK（roll=901）。最终 jar 101,108 bytes，SHA-256 `11FF7CD91D9AEE1C25F75D54914DE8A943F3754D34A18F64740376CC5A917150`；干净重启 KubeJS 6/6、2/2、2/2 全 0 errors/0 warnings；无 InvalidInjection/addon error。待主创实机验证提示与约束；参数在 `GmnhRuneRules` 常量可调。

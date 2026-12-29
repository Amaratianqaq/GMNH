# GMNH 整合包 · G0「原初期」+ G1「青铜蒸汽期」纵切

状态：已用 **PCL CE** 在测试实例中实跑机器、JSON 配方与 FTB 任务。G0 完成（10 个任务）。2026-12-28 按主创反馈把 G1 改成 **黄铜超压熔炉 + steel 阶段**：焦炉/原始高炉炼钢 → 高压设备用钢 → 黄铜超压熔炉的普通烧制概率副产炉泪粗矿 → 炉泪精炼塔 240 秒提纯 SC1。旧的集渣滤芯/超压炭化已删除。G1 共 **14 个任务**（G0+G1 合计 24 个）。2026-12-28 二改：副产从 ChanceLogic 汇总改成 **每份烧制独立 25% 掷骰**（每批 0~4 份）；炉体改用 **黄铜超压炉壁** 方块；塔改用 3 输入槽独立配方类型。贴图已采用主创确认的 **黄铜 brass-v1**（炉壁/炉口/塔正面）；2026-12-29 新增 **GMNH 黄铜蒸汽输入/输出总线与蒸汽输入仓**，与炉壁共用同一张 casing 纹理做无缝拼接（不改任何 `gtceu:` 原版贴图/模型）。7/7 startup、世界加载、结构成型与部件 overlay 已实测；投料与 UI 待主创实测。

## 当前版本锁定

| 项目 | 已锁定值 |
|---|---|
| Minecraft | 1.21.1 |
| 加载器 | NeoForge **21.1.268**（Java 21 运行时） |
| 科技主线 | GregTech CEu Modern **7.0.2** |
| KubeJS | **2101.7.1-build.181**（GTCEu 7.0.2 同代版本） |
| Rhino | 2101.2.8-build.91 |
| JEI | 19.76.1.484（需要 NeoForge ≥21.1.238） |
| 其它基础 mod | AE2 19.2.20、GuideME 21.1.22、JourneyMap 6.0.11、Jade 15.11.0、LDLib2 2.2.52、Configuration 3.1.1、MezzConfig 0.7.6 |
| 任务/团队 | FTB Quests 2101.1.42、FTB Library 2101.1.41、FTB Teams 2101.1.11、FTB XMod Compat 21.1.15、Architectury API 13.0.12 |

实际文件、来源和 SHA-512 在 [mods.lock.json](mods.lock.json)。当前锁定的 mod 数为 **16**；没有把第三方 jar 放进仓库。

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

## 第一台机器：GMNH 石窑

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
- **只执行 `electric_furnace`（普通烧制）配方**，不执行 alloy_smelter 合金配方。示例：铜粉→铜锭，基础 10 秒；4 并行 + 蒸汽修正后 Jade 显示 15 秒、28 mB/t。
- **副产物（真概率）**：机器自己的 recipe modifier 先调用 `SteamParallelMultiblockMachine.recipeModifier(machine, recipe)`，再 `.andThen(...)` 给 `outputs[ItemRecipeCapability.CAP]` 按 `modifiedRecipe.parallels` 逐份 `GTValues.RNG.nextInt(10000) < 2500` 掷骰，把成功次数 n 作为必出 Content（`chance == maxChance`，`Item.of('gmnh:raw_grace_ore', n)`）追加；n=0 不追加。**不写逐配方掉落表**，所有 electric_furnace 配方每份统一 25%、每份至多 1 份粗矿；4 并行每批 0~4 份，二项分布、期望 1 份。不再使用会被 ChanceLogic 汇总的 `Content.chance=2500`。
- 机器输出上限 `addOutputLimit(ItemRecipeCapability.CAP, 2)`；实际放两条蒸汽输出总线：主产物进一条、炉泪粗矿进另一条（测试中铜锭去了东侧总线，粗矿去了 NW 角总线）。只有一格输出空间时多出来的粗矿会丢——所以 G1 任务提示“输出总线留出位置”。
- 外观（已采用主创确认的 **brass-v1**）：`workableCasingModel('gmnh:block/brass_overpressure_casing','gmnh:block/machines/brass_overpressure_furnace')`；炉壁与正面 4 态 overlay 在 `kubejs/assets/gmnh/textures/block/...`，生成脚本 [art-candidates/brass-v1/build_brass_v1.py](../art-candidates/brass-v1/build_brass_v1.py)。**不改任何 gtceu: 原版贴图/模型**（之前对 steam 总线/蒸汽仓模型与 steel 外壳的覆盖已撤回；旧占位稿生成脚本已删）。物品 tooltip 写 electric_furnace 与 25% 概率。
- **结构观察（2026-12-29）**：控制器在 3×3×3 顶面正中时，四个水平面被同层炉壁遮住，所以 `workableCasingModel` 的炉口 overlay 看不到；可见的顶面显示 casing 黄铜纹理。这是当前 pattern 的结构结果，**不是贴图丢失**（用 execute 确认为控制器）。若要让炉口正面可见，需把控制器改到外墙（改 pattern）。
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

## 炉泪精炼塔

文件：[04_gmnh_grace_refining.js](kubejs/startup_scripts/04_gmnh_grace_refining.js)、[g1_grace_ingot_sc1.json](kubejs/data/gmnh/recipe/g1_grace_ingot_sc1.json)

- 注册 `gtceu:hp_gmnh_grace_refining_tower`（炉泪精炼塔），只生成高压蒸汽型（`hasLowPressure(false).hasHighPressure(true)`）；中文名“炉泪精炼塔”。
- 独立配方类型 **`gtceu:gmnh_grace_refining`**（3 物品输入槽、1 物品输出、EU 输入）：3 输入槽的默认 UI 模板正好放进 `SimpleSteamMachine.createUI` 的固定 176×166 背景（模板 y=32），修掉复用 `mixer` 6 输入 3×2 模板造成的 UI 偏下/溢出。`GTRecipeTypes` 的 loadClass/register 都放在 `gtceu:machine` 回调内（脚本顶层会提前初始化全部 recipe type，见坑记录）。HP 单方块蒸汽机，每 240 秒耗 8V/1A 的 ULV 蒸汽能量。
- 配方 `gmnh:g1_grace_ingot_sc1`：**12 炉泪粗矿 + 1 钢锭 + 2 焦煤 → 1 神赐金属锭 SC1，duration 4800 tick（240 秒）**。
- 合成配方 [g1_grace_refining_tower.json](kubejs/data/gmnh/recipe/g1_grace_refining_tower.json)：`SGS / GBG / SGS`，S=钢锭、G=玻璃、B=黄铜块。
- 物品模型手动补在 [hp_gmnh_grace_refining_tower.json](kubejs/assets/gtceu/models/item/hp_gmnh_grace_refining_tower.json)（KubeJS steam builder 的 auto item model 缺文件）。
- 外观（已采用主创确认的 **brass-v1**）：`workableSteamHullModel(true, 'gmnh:block/machines/grace_refining_tower')`，4 态正面 overlay 在 `kubejs/assets/gmnh/textures/block/machines/grace_refining_tower/`（active 暂取原动画首帧静态）；外壳仍是 GTCEu 原版高压钢壳（未改原版贴图）。物品 tooltip 写配方概要，配方 JSON 的 `type` 为 `gtceu:gmnh_grace_refining`。

**改版前实测（mixer 6 槽旧版）**：把塔临时放在 (1,71,5) 接 creative tank 的 South 输出，Jade 显示“炉泪精炼塔 / 蒸汽 16B”。放入 12 粗矿 + 1 钢锭 + 2 焦煤后开始运行，Jade 显示“17 / 240 s、配方输出：1× [神赐金属锭 · SC1]、无需维护”。（喂料放在 3×2 输入槽的同一排；放入第三样后配方立刻消耗并开始跑。）

![炉泪精炼塔已收到蒸汽（Jade 蒸汽 16B）](screenshots/g1-refining-tower-steam.png)

![炉泪精炼塔 240 秒精炼 SC1 运行中](screenshots/g1-refining-tower-running.png)

![炉泪精炼塔完成：Jade 显示 1× 神赐金属锭 · SC1，输出槽里是 SC1 锭](screenshots/g1-refining-tower-sc1-output.png)

> ⚠ 以上塔图/文字是**改版前**旧版（`gtceu:mixer` 6 槽 + 旧钢壳贴图），仅保留作流程验证记录；新的 3 输入槽 UI 与黄铜塔贴图尚未投料重测。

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

不再使用 KubeJS 的 GTCEu 配方 builder（7.0.2 的 `output()` 会把输出写进 `ALL_INPUTS`，见 [GTCEu issue #3635](https://github.com/GregTechCEu/GregTech-Modern/issues/3635)）。自定义配方都是纯 **datapack JSON**，放在 `kubejs/data/gmnh/recipe/`。格式要点：物品 `inputs.item[].content = {ingredient:{item:"..."},count:n}`（也支持 `ingredient:{tag:"c:ingots/iron"}`）；能量 `inputs.eu[].content = {voltage:8,amperage:1}`；输出放 `outputs.item[].content`；`duration` 在顶层。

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

搭黄铜超压熔炉（3×3×3 **黄铜超压炉壁**，中心留空气，**控制器在顶面中心**）：

```mcfunction
fill 0 70 5 2 72 7 gmnh:brass_overpressure_casing
setblock 1 71 6 minecraft:air
setblock 1 71 5 gtceu:steam_input_hatch
setblock 0 71 6 gtceu:steam_input_bus
setblock 2 71 6 gtceu:steam_output_bus
setblock 0 70 5 gtceu:steam_output_bus
setblock 1 72 6 gtceu:gmnh_brass_overpressure_furnace
```

按 `F3` 可确认：控制器的 `facing` 可任意水平朝向；`rotationState(NON_Y_AXIS)` 不影响“顶面中心”的成型。旧存档里原来铺的 `gtceu:brass_block` 不再算壳体，要用上面的炉壁重新铺。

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
- ⚠ 尚未重测：新炉壁 tag 的结构成型、真概率下每批 0~4 份粗矿的分布、塔 3 输入槽的新 UI 布局及 240 秒跑完——等你实测反馈。

尚未完成（下一步）：

- G0 还没用真正的生存新档从头手玩到锅炉；目前是“配方/物品/任务逻辑”验证（G1 也还是创造/指令实测）。
- G0/G1 任务仍无奖励、无章节图。
- G1 的完整“锅炉供水加煤→管道→石窑/高炉→黄铜超压熔炉”生存流程还没有手动跑通；本轮机器测试用 creative tank 直接供汽，且把塔临时塞进炉壳位置测试。
- “高压石窑/锅炉用钢锭升级”“黄铜超压熔炉/炉泪精炼塔合成”只验证了 JSON 加载与物品 ID；没有逐个走工作台的合成预览。
- G2（电磁与空间恶魔）尚未开始；T0/T1 魔法金属材料/矿脉尚未开始。
- 独立 `gmnh_stone_kiln` 配方类型、Java `gmnh-core` 仍后置；G3 NeoVitae 血魔法/坠星尚未安装（等 G1/G2）。还没有 `packwiz` manifest。

## 贴图自绘工具：像素工坊

- **ClastarStudio v1.2.0**（Pixel Workshop，MIT）：[GitHub Release](https://github.com/lyingice/ClastarStudio/releases/tag/v1.2.0)。本机已下载 Windows 便携包并解压到 `F:\GMNH\.tools\ClastarStudio-v1.2.0-portable\clastar-studio.exe`（SHA-256 校验与 Release 一致），桌面快捷方式「像素工坊」。
- 当前 `gmnh:` 贴图均为已采纳的 **brass-v1**：`brass_overpressure_casing.png`（炉壁）、`brass_overpressure_furnace/overlay_front*.png`（熔炉正面四态）、`grace_refining_tower/overlay_front*.png`（塔正面四态）、`brass_steam_{input_bus,output_bus,input_hatch}/overlay_front*.png`（3 组黄铜部件）。改完贴图后游戏内 `F3+T` 重载资源即可看效果（没改 startup 脚本时）。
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

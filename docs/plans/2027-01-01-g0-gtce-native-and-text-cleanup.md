# 2027-01-01 G0 改用 GTCEu 原生路线（移除 GMNH 石窑）+ 文本清理

## 1. 彻底移除 GMNH 石窑

删除：
- `kubejs/startup_scripts/01_gmnh_stone_kiln_machine.js`（`gtceu:gmnh_stone_kiln` steam 构建器 → lp/hp 两个石窑）
- 配方：`g0_gmnh_stone_kiln.json`、`g1_high_pressure_stone_kiln.json`
- 旧的自定义配方（转为 GTCEu 自带配方）：
  - `g0_crude_bronze.json`（工作台 3 铜 + 1 锡 → 4 青铜）
  - `g0_low_pressure_solid_boiler.json`（铜+玻璃+熔炉）
  - `g1_high_pressure_solid_boiler.json`（钢+玻璃+低压锅炉）
  - `alloy_smelter/charcoal_from_logs.json`（石窑时代验证木炭用的合金炉配方）
- `assets/gtceu/models/item/lp_gmnh_stone_kiln.json`、`hp_gmnh_stone_kiln.json`
- 任务：G0 的 7181「石窑」、7151「石砖×4」。

替换为 GTCEu 自带配方：
- 青铜：`mortar_grind_copper/tin`（研钵锭→粉）→ 工作台 `dust_bronze`（3 铜粉 + 1 锡粉 → 3 青铜粉）→ 熔炉 → 青铜锭。
- 青铜板：`plate_bronze`（'h','I','I' → 1 板，VanillaRecipeHelper 的 h 自动当锤子工具）→ `gtceu:bronze_hammer`（5 青铜锭+棍）。
- 扳手：`gtceu:bronze_wrench`（3 青铜板 + 棍）。
- 砖块：`minecraft:bricks`（黏土→红砖→砖块）。
- 锅炉：GTCEu 原生 `steam_boiler_coal_bronze`（5 青铜板 + 2 砖块 + 熔炉 + 扳手）/ `steam_boiler_coal_steel`（钢板）。
- 黄铜超压熔炉控制器配方：中间核心 `gtceu:hp_gmnh_stone_kiln` → `gtceu:hp_steam_alloy_smelter`（高压蒸汽合金炉）。

## 2. G0 任务书重写（10 → 16 个 quest；总 35）

顺序：橡木原木 → 工作台 → 熔炉 → 木炭 → 铜×4+锡×2 → 燧石研钵 → 铜粉×3+锡粉×1 → 青铜粉×3
→ 青铜锭×4 → 青铜锤 → 青铜板×5 → 砖块×2 → 青铜扳手 → 低压蒸汽固体锅炉 → 低压蒸汽合金炉。

- 新 id：7301/7311/7321/7331/7341/7351/7361/7371（task 7401…7471）。
- G1 的 8101 依赖改到新的 G0 末任务 7371；8451 任务物品 `hp_gmnh_stone_kiln` → `gtceu:hp_steam_alloy_smelter`。
- 任务描述统一精简：删掉摆放说明（3×3×3 怎么放、控制器位置、层数公式、总线数量等）、开发过程吐槽/提示
  （“输出总线留出位置”“只有朝向 UP 才成型”等）；G1 新 5 个任务的啰嗦说明也收短。
- 任务/物品文案中的 “SC1” → 一级神赐金属。

## 3. 物品 tooltip 精简

- 03 黄铜超压熔炉：3 行 → 1 行「烧制普通配方，每份有 25% 概率额外产出炉泪粗矿」。
- 04 炉泪精炼塔：5 行（十字砖塔层数/并行公式/仓室数量/…）→ 2 行「以炉泪粗矿、钢锭和焦炭提纯一级神赐金属」「层数越多，并行越高」。
- 06 三个黄铜蒸汽部件：去掉“同纹/PartsAbility 可混用”等开发口吻 → 「蒸汽输入总线，4 格物品输入」等各 1 行。
- 07 结构检测工具：删掉「只做检测，不会直接强制成型」。
- 02 炉泪粗矿：2 行 → 1 行「黄铜超压熔炉的副产物，可在炉泪精炼塔提纯」。

## 4. 验证（日志）

- `Loaded 8/8 KubeJS startup scripts … 0 errors`（删掉 01 后为 8 个）。
- `FTB Quests: Loaded 2 chapter groups, 2 chapters, 35 quests`（G0 16 + G1 19）。
- 临时探针确认新任务物品都存在：`gtceu:flint_mortar / bronze_hammer / bronze_wrench / copper_dust / tin_dust / bronze_dust / bronze_plate / bronze_ingot`。
- 日志里 `ServerRecipeBook: Tried to load unrecognized recipe: gmnh:g0_crude_bronze … removed now` 是旧存档配方书引用已删配方，游戏会自动移除，无害。


## 5. 追加：FTB 任务书的语言回退提示（多余文本）

- 截图里的「当前语言环境 '标题' 中没有 zh_cn 的翻译 回退至 'en_us'」是 FTB Quests 的缺翻译提示：任务 lang 只有 en_us.snbt（内容本身是中文）。
- 修复：复制同内容 gmnh-modpack/ftbquests/quests/lang/zh_cn.snbt（en_us.snbt 的副本）。
- 日志验证：loaded translation tables for 2 language(s)；client 收到 	ranslation table en_us (45 entries) 与 zh_cn (45 entries)。

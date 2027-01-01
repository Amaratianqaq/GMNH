# 2027-01-01 G1 收尾：GTCEu 机器链 + 一级神赐金属材质

## 1. G1 阶段补充（GTCEu 机器 / 组装机配方 / 任务书）

### 配方
- **炉泪精炼塔主方块**（`gtceu:hp_gmnh_grace_refining_tower`）：从工作台配方改为 **GTCEu 组装机配方**
  `data/gmnh/recipe/assembler/g1_grace_refining_tower.json`
  - 6 黄铜板 + 2 钢锭 + 2 玻璃 → 1 主方块；300 tick；EUt 30。
- **炉泪塔砖**（`gmnh:grace_tower_brick`）：从工作台配方改为 **组组装机配方**
  `data/gmnh/recipe/assembler/g1_grace_tower_brick.json`
  - 4 黄铜板 + 1 钢锭 → 4 塔砖；200 tick；EUt 30。
  - ⚠ GT 的 lookup 会用**输入签名**判重：塔砖和主方块原来都是 brass_plate+steel+glass → 塔砖被判冲突（`failed to add recipe … g1_grace_tower_brick`）。
    去掉塔砖的玻璃后才区分开（不要改回同输入）。
- 黄铜板：GT 自带自动配方 `bend_brass_to_plate`（弯曲机/卷板机，黄铜锭→黄铜板，`GENERATE_PLATE` 驱动），无需自写；
  同理 黄铜杆/齿轮等来自 GT 默认配方。
- 旧的两个 crafting 配方 JSON 已删。

### 任务书（G1：14 → 19 个 quest）
在 `8491`（炉泪精炼塔）前插入 5 个 quest（id 8601/8611/8621/8631/8641，task 8602/…/8642）：
1. **蒸汽轮机 → LV 电**：`gtceu:lv_steam_turbine`（基础蒸汽轮机）。desc：把蒸汽变成 LV 电（EU），电缆接机器。
2. **基础卷板机**：`gtceu:lv_bender`。desc：把金属锭轧成板——黄铜板是塔部件的材料。
3. **黄铜板**：`gtceu:brass_plate` ×8。
4. **基础组装机**：`gtceu:lv_assembler`。
5. **炉泪塔砖**：`gmnh:grace_tower_brick` ×16（4 黄铜板 + 1 钢锭 → 4 塔砖）。
依赖链：8481（炉泪粗矿×12）→8601→8611→8621→8631→8641→**8491 炉泪精炼塔**（原依赖 8481 已改）。
- 文案更新：8441 合金炉加到「合金炉（或蒸汽合金炉）」；8491 描述改为"在基础组装机里用黄铜板、钢锭和玻璃组装…"；
  84A1/84B1 的 SC1 → 一级神赐金属锭。
- 加载验证：FTB Quests `Loaded 2 chapter groups, 2 chapters, 29 quests, 0 reward tables`。

## 2. 一级神赐金属（GTCEu 材质）

- 新 `startup_scripts/08_gmnh_grace_material.js`：`GTCEuStartupEvents.registry('gtceu:material', …)` →
  `event.create('gtceu:grace_sc1')`
  - `.langValue('Tier I Grace Metal')`（英文）；中文靠我们的 zh_cn 键 `material.gtceu.grace_sc1 = 一级神赐金属`。
  - `.ingot()`、`.fluid(FluidStorageKeys.MOLTEN, MaterialFluidState.LIQUID)`（"熔融一级神赐金属"）、
    `.color(0xFFD23F).secondaryColor(0xB07A1A).iconSet(SHINY)`（和 brass 同 SHINY 锭/板贴图，自动标准锭形）。
  - flags：GENERATE_PLATE / ROD / LONG_ROD / BOLT_SCREW / GEAR / SMALL_GEAR。
  - 自动生成 15 物品：`gtceu:grace_sc1_ingot/plate/double_plate/nugget/bolt/screw/rod/long_rod/gear/small_gear/dust/small_dust/tiny_dust/block` + `molten_grace_sc1_bucket`；
    流体 `gtceu:molten_grace_sc1` / `flowing_molten_grace_sc1`。
  - ⚠ Rhino 重载歧义：`.fluid(MOLTEN, new FluidBuilder()…)` 会在 MaterialFluidState/FluidBuilder 两个重载间 ambiguous；
    传枚举 `.fluid(MOLTEN, MaterialFluidState.LIQUID)` 绕过（温度交给默认推断）。
- 旧 `gmnh:grace_ingot_sc1` **已删除**（02_gmnh_grace_items.js 只留 raw_grace_ore）；精炼配方输出改 `gtceu:grace_sc1_ingot`，任务物品同步改。
  ⚠ 老存档里已有的 `gmnh:grace_ingot_sc1` 物品变成 invalid（日志 `Tried to load invalid item`），会消失，需重新炼一块。
- **炉泪粗矿**（`gmnh:raw_grace_ore`）贴图换成 GTCEu `raw_ore`（metallic）形状染金（灰阶 × 金系数）；不再是金黄色水滴/宝石形。

## 3. 中文补丁（GTCEu 8.0 zh_cn 键改名导致的英文残留）

- 8.0 把 tagprefix 语言键 `tagprefix.<name>` → `tag_prefix.gtceu.<name>`，zh_cn 还是旧键 → 物品中文名出现 "一级神赐金属 Ingot" 这种半英文。
  - 我们的 `kubejs/assets/gtceu/lang/zh_cn.json` 批量加 104 个 `tag_prefix.gtceu.*`（取旧 `tagprefix.*` 的 zh 值）。
  - 之后 client 实测：`gtceu:grace_sc1_ingot`→一级神赐金属锭、plate/ nugget/bolt/rod/gear/block 都是纯中文。
- 旧 zh 的 `block.gtceu.*`/`item.gtceu.*`（1227 个）→ 新 `machine.gtceu.*`（8.0 机器名键改名）：批量搬到我们的覆盖文件。
  实测 `machine.gtceu.lv_bender`→基础卷板机，`lv_assembler`→基础组装机。
- 补 `material.gtceu.fluid_type.{molten,gas_generic,gas_vapor,generic,liquid_generic,plasma}` 的中文。
- 覆盖文件现在 ~1342+ 条（最初 4 条 jade 占位符修复也在）。


## 追加（15:30）JEI 配方类型中文 + 预览 UI 尺寸

### JEI 配方类型文字仍英文
- 8.0 的 
ecipe_type.gtceu.* 在 zh_cn 里**全缺**（62 个）。从 GTCEu 7.0.2 的 zh_cn 里同名键复用 58 个；8.0 新增 spooling→绕线、welder→焊接机；我们自定义的 
ecipe_type.gtceu.gmnh_grace_refining→炉泪精炼。
- 另补 6 个 
ecipeviewer.gtceu.category.*：multiblock_info→多方块信息、ore_processing→矿石处理流程图、ore_veins→矿脉、bedrock_fluids→基岩流体、bedrock_ores→基岩矿石、programmed_circuit→可编程电路。
- 从 7.0.2 zh 总共复用 80 条（不只 recipe type）。实测 client 里配方页标题显示「炉泪精炼」「多方块信息」。
- 现在 recipe_type 60/60 都有中文；gtceu zh 仍缺 1273 条（多为 machine tooltip/gui）。

### 多方块预览 UI 太大看不全
- 原因不是塔的 pattern：GTCEu 8.0 的 MUI 预览 UI 尺寸固定（MultiblockPreviewWidget.MAX_WIDTH=300 / MAX_HEIGHT=210，schema 150 宽），
  而主创窗口 858×527 + guiScale:0(auto→2) → 逻辑 429×263，垂直放不下 → 被屏幕底截断（实机截图确认）。上游 #5746 也是类似；快照 88f6516 已含 #5803 sizing 修复。
- 处理：把实例 options.txt guiScale:0 → **guiScale:1**（视频设置→界面尺寸可随时改回），或把窗口最大化。
  - ⚠ 用 PowerShell -replace 重写 options.txt 曾触发 Welcome 引导并把 lang/guiScale 重存为默认（en_us/0）——已重新用 Python 按行设置 lang:zh_cn, guiScale:1 并验证保存成功。
  - 实测 scale1 下 JEI 多方块信息页完整可见（含标题「多方块信息」）。
- 预览控件默认支持：滚轮缩放、拖动旋转/平移（MUI SchemaWidget enableRotation/Translation/Scaling 默认 true）；预览页顶部还有层数筛选、翻转、谓词图标等。

- **15:40 回退**：主创反馈 guiScale=1 之后整个 UI 太小看不清 → 已把 options.txt 恢复 guiScale:0（自动，原样；lang 仍 zh_cn）。后续需要看全预览时把窗口最大化 / 临时调界面尺寸即可；当前默认小窗口下预览仍会底部截断（GTCEu UI 固定尺寸）。

# GMNH 开发计划 · 2026-12-30

> 状态：**2026-12-30 晚已处理（代码修改 + 日志/数值/脚本冒烟）**。2026-12-29 晚由主创口述的 5 项见下，已逐项勾选；视觉/交互验收按 [AGENTS.md](../../AGENTS.md) 分工留主创。
> 相关：黄铜超压熔炉、炉泪精炼塔（十字砖塔）、GMNH 黄铜蒸汽部件、GTLCore 参考（`referrance/gtlcore-1.2.3.4-fix1.jar`）。

## 待办（按主创顺序）

- [x] **1. 修复黄铜蒸汽输入仓运作时贴图变为透明的问题**
  - 三个黄铜蒸汽部件改静态 `simpleModel` + `removeModelProperty(RecipeLogic.STATUS_PROPERTY)`，绕开 GTCEu 7.0.2 renderState identity 查不到 active 模型的问题；实测 `hatchRenderStateHasStatus` 由 true→false。**透明是否消失留主创视觉确认。**
- [x] **2. 修复炉泪精炼塔不能共用结构方块的问题**
  - 04 的 `' '` 由 `Predicates.air()` 改 `Predicates.any()`；实测两座错位共用砖的 2 层塔都 `formed=true`（parts 3 / 1）。
- [x] **3. 添加 GTL（GTLCore）中的结构检测工具**
  - 新物品 `gmnh:structure_detector`（结构检测工具，16×16 放大镜图标）+ server script 右键逻辑：不完整时显示 PatternError 坐标/当前方块/可接受候选（前12）。**右键交互留主创验收。**
- [x] **4. 解决炉泪精炼塔蒸汽缺少后吞材料的问题（存疑）**
  - 根因不是吞料，是 GTCEu 7.0.2 `SteamEnergyRecipeHandler` 用 `EnergyStack.EMPTY(0,1)` 做 reduce 初值使 totalEU 翻倍→**耗汽×2**：4并行实测112 mB/t；500000 mB 跑不完4800tick，progress 回退1，补汽又耗尽→永远无产物。
  - 修复：SteamParallel modifier 后加 `ModifierFunction.builder().eutMultiplier(0.5).build()`（塔04 + 炉03）。复测2并行 28 mB/t 正确，240s 出 `2× gmnh:grace_ingot_sc1`。
- [x] **5. 补充炉泪精炼塔对各个输入/输出舱室的纹理兼容**
  - 新增 3 个 `gtceu:hp_gmnh_grace_tower_steam_{input_bus,output_bus,input_hatch}`：`grace_tower_brick` casing + 泵/管线 overlay；3条“黄铜部件+塔砖→炉泪塔部件”转换配方。

## 2026-12-30 冒烟结果

- `8/8 startup scripts, 0 errors 0 warnings`；`2/2 server scripts`；`Found 30801 recipes`；无缺失模型/纹理警告。
- 详细根因/验证/文件清单见 [gmnh-modpack/README.md](../../gmnh-modpack/README.md) 的“2026-12-30 五项修复与冒烟验证”。

## 主创待跑的视觉/交互验收

1. 黄铜蒸汽输入仓运行中是否仍变透明（应正常显示泵 overlay）。
2. 两座错位重叠的塔（共用砖）是否 Jade 都显示“结构已成型”。
3. `/give @s gmnh:structure_detector`，故意缺一块塔砖后右键未成型控制器：聊天应报错误坐标+当前方块+可接受候选。
4. 缺汽→等待→补汽：应继续进度并最终产出，不再永远待机无产物。
5. `hp_gmnh_grace_tower_steam_*` 三种炉泪塔部件在塔上的砖壳/overlay 是否协调。

## 备注

- 视觉验证按 [AGENTS.md](../../AGENTS.md)：AI 只做代码/启动/日志数值冒烟；多方块搭建、贴图、GUI、实机手感等交主创，AI 只给步骤。

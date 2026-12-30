# GMNH 开发计划 · 2026-12-30

> 状态：**2026-12-30 晚已处理（代码修改 + 日志/数值/脚本冒烟）**。2026-12-29 晚由主创口述的 5 项见下，已逐项勾选；视觉/交互验收按 [AGENTS.md](../../AGENTS.md) 分工留主创。
> 相关：黄铜超压熔炉、炉泪精炼塔（十字砖塔）、GMNH 黄铜蒸汽部件、GTLCore 参考（`referrance/gtlcore-1.2.3.4-fix1.jar`）。

## 待办（按主创顺序）

- [x] **1. 修复黄铜蒸汽输入仓运作时贴图变为透明的问题**
  - 三个黄铜蒸汽部件改静态 `simpleModel` + `removeModelProperty(RecipeLogic.STATUS_PROPERTY)`，绕开 GTCEu 7.0.2 renderState identity 查不到 active 模型的问题；实测 `hatchRenderStateHasStatus` 由 true→false。**透明是否消失留主创视觉确认。**
- [x] **2. 修复炉泪精炼塔不能共用结构方块的问题**
  - 04 的 `' '` 由 `air()` 改 `any()`；两座错位共用砖塔能同时 formed。
  - 当晚主创反馈纠正：读存档发现用户的四向 4 塔是 **5 层(y97~101)**，第5层 y101 的 output bus 不在结构内（最多4层）→ 成型但没输出总线、不工作。不是共享砖本身。
  - 已用 JavaAdapter 给黄铜蒸汽输入仓 SteamHatchPartMachine 加 `canShared=false`（实测 true→false）；原版 gtceu:steam_input_hatch 仍默认 shareable（postInit 时机错过，未完成）。
- [x] **3. 添加 GTL（GTLCore）中的结构检测工具**
  - 新物品 `gmnh:structure_detector` + 右键脚本。**主创反馈右键只开UI**：原因是 KubeJS BlockRightClickedKubeEvent 的 item 参数永远 null；已改用 `event.player.getItemInHand(event.hand)`。修后交互待主创再试。
- [x] **4. 解决炉泪精炼塔蒸汽缺少后吞材料的问题（存疑）**
  - 根因不是吞料，是 GTCEu 7.0.2 `SteamEnergyRecipeHandler` 用 `EnergyStack.EMPTY(0,1)` 做 reduce 初值使 totalEU 翻倍→**耗汽×2**：4并行实测112 mB/t；500000 mB 跑不完4800tick，progress 回退1，补汽又耗尽→永远无产物。
  - 修复：SteamParallel modifier 后加 `ModifierFunction.builder().eutMultiplier(0.5).build()`（塔04 + 炉03）。复测2并行 28 mB/t 正确，240s 出 `2× gmnh:grace_ingot_sc1`。
- [x] **5. 补充炉泪精炼塔对各个输入/输出舱室的纹理兼容**（已纠正，不再注册专用部件）
  - 删掉 3 个 tower 专用 part 及其模型/配方。改 GTCEu 原生 replaceable_textures：04 用 `sidedWorkableCasingModel`(bottom/top/side textureOverride) + 塔砖三面贴图；黄铜 part model builder 调 `addReplaceableTextures("bottom","top","side")`，底模改 bottom/top/side。原版蒸汽仓/总线自带 replaceable → 自动被塔 casing 覆写。

## 2026-12-30 冒烟结果

- `8/8 startup scripts, 0 errors 0 warnings`；`2/2 server scripts`；`Found 30801 recipes`；无缺失模型/纹理警告。
- 详细根因/验证/文件清单见 [gmnh-modpack/README.md](../../gmnh-modpack/README.md) 的“2026-12-30 五项修复与冒烟验证”。

## 主创待跑的视觉/交互验收

1. 黄铜蒸汽输入仓运行中是否仍变透明（应正常显示泵 overlay）。
2. 两座错位重叠的塔（共用砖）是否 Jade 都显示“结构已成型”。
3. `/give @s gmnh:structure_detector`，故意缺一块塔砖后右键未成型控制器：聊天应报错误坐标+当前方块+可接受候选。
4. 缺汽→等待→补汽：应继续进度并最终产出，不再永远待机无产物。
5. 原版蒸汽仓/总线放在塔上时外壳是否自动变塔砖纹（replaceable）；黄铜部件放塔也应跟塔砖。

## 备注

- 视觉验证按 [AGENTS.md](../../AGENTS.md)：AI 只做代码/启动/日志数值冒烟；多方块搭建、贴图、GUI、实机手感等交主创，AI 只给步骤。


## 2026-12-30 晚崩溃调查
- 21:58 `Cannot encode empty FluidStack` = GTCEu 7.0.2 拆空 creative tank 的 QuantumTankMachine.save 报错（issue #3710）。空罐 BE 不入档→读档重建空 BE→每次存盘继续抛错，chunk 的许多 BE 已丢（无旧备份）。
- 已离线清掉 (31,100,29)/(1,71,4) 的 creative_tank→air（备份 .backups/2026-12-30_before_tank_repair_r.0.0.mca）。7.0.2 不要拆空量子/创造储罐。

## 2026-12-30 晚二轮（主创反馈后）
- 03 黄铜炉 `' '` air→any：可与邻炉共用炉壁（wallshare）。
- 炉泪塔规则改定：最高 **5 层**，并行 = **层数-1**（2层=1、3=2、4=3、5=4并行）；底层不计并行。04 MAX_LAYERS=5、setMaxParallels(max(1,min(4,layers-1)))、tooltip/README 同步。
- 结构检测工具实机已验证可用：修了 isClientSide（Rhino Boolean truthy）提前return、块内const重声明、state.error（无getError）。Cua 右键未成型控制器，聊天出现“第一处错误在31,130,31…该位置可接受…”。
- 残留：原版 gtceu:steam_input_hatch 仍可共享；黄铜 hatch 已 canShared=false。

## 2026-12-30 深夜：空创造储罐拆除崩溃保护
- 新增 client_scripts/gmnh_tank_break_guard.js：leftClicked 判断空储罐→提示+cancel。客户端空罐 getStored()=null 要当空；cancel 会把提示截断，所以提示放 cancel 前。
- 实机：同一点击未处理=2~3s后 crash；加 guard 后不崩（进程存活），罐方块消失。彻底修好的方案是上游 #3710；这是 7.0.2 的客户端护栏。

# GTCEu 7.0.2 → 8.0.0-SNAPSHOT 迁移任务清单（2026-12-31 起）

> 目标：把实例从 GTCEu 7.0.2 换到 1.21.1 的 8.0.0-SNAPSHOT（与 GTL 1.21.1 同线），修复多方块舱室
> 纹理不随成形状态实时切换的问题（7.0.2 客户端 controllerPositions 被同步成错坐标）。
> **本文件是暂停/续做的检查点**：每完成一小步就勾选并 commit。

## 当前状态（每次提交后更新）

- 起始 commit：`16be11e`（7.0.2 最后状态，实例可玩）。
- 试跑结论（2026-12-31 23:39）：换 8.0.0 必须同时升 **KubeJS 2101.7.2-build.381**；之后能过 mod 加载，
  到 KubeJS startup 脚本层报 API 变更（见下）。实例已先还原 7.0.2；8.0.0 jar / 381 jar 在 `.tmp_ref/`。
- 迁移进度：**进行中**。

## 待下载 / 备份位置（.tmp_ref，gitignored）

- `gtceu-1.21.1-8.0.0-SNAPSHOT.jar`（17,303,124 B，`8.0.0-SNAPSHOT+88f6516`，release tag `latest-1.21`，2026-12-31）
- `kubejs-neoforge-2101.7.2-build.381.jar`（2,295,092 B）
- `gtceu-1.21.1-7.0.2.jar.bak`、`kubejs-neoforge-2101.7.1-build.181.jar.bak`（回滚用）
- `gtceu_8_sources.jar`（8.0.0 源码，查新 API 用）

## 任务清单

- [x] **T0 试跑**：8.0.0 + KubeJS 381 能过 mod 加载（7.1 build.181 会 `NoSuchMethodError: BuilderTypeRegistry$Callback.add`）。
- [x] **T1 迁移计划文档**（本文件）。
- [ ] **T2 实例切换 8.0.0 + KubeJS 381**（换 jar；暂时不改 `mods.lock.json`，等跑通再落盘）。
- [ ] **T3 类路径迁移**（8.0.0 源码确认）：
  - `com.gregtechceu.gtceu.api.multiblock.FactoryBlockPattern` → **无**；改用 `api.multiblock.pattern.MultiblockPatternBuilder`
    （`slice(...)` / `sliceRepeatable(min,max,...)` / `where(char, MultiPredicate)` / `build()` → `StructurePattern`）
  - `com.gregtechceu.gtceu.data.recipe.GTRecipeTypes` → `com.gregtechceu.gtceu.common.data.GTRecipeTypes`
  - `com.gregtechceu.gtceu.api.machine.RotationState` → `com.gregtechceu.gtceu.api.data.RotationState`
  - `com.gregtechceu.gtceu.integration.kjs.GTKubeJSPlugin` → `...integration.kjs.GregTechKubeJSPlugin`
  - `com.gregtechceu.gtceu.api.gui.GuiTextures` → `com.gregtechceu.gtceu.common.mui.GTGuiTextures`
  - `com.gregtechceu.gtceu.api.machine.trait.RecipeLogic` → `com.gregtechceu.gtceu.api.machine.trait.recipe.RecipeLogic`
- [ ] **T4 迁移 03 黄铜超压熔炉**（multiblock builder / pattern / recipe_type / recipeModifier / 概率副产）
- [ ] **T5 迁移 04 炉泪精炼塔**（同上 + 自定义层数扫描 / parallel / modifier）
- [ ] **T6 迁移 06 黄铜蒸汽部件、05 外壳、07 结构检测器、00 overlay、02 物品等**
- [ ] **T7 启动到世界**；服务端脚本（gmnh_g1_recipes.js / gmnh_tank_break_guard.js）与配方加载（0 failed）
- [ ] **T8 验证**：原本 7.0.2 的功能（黄铜炉 4 并行、塔、结构检测器、部件纹理切换）逐项验；更新 `mods.lock.json` / 文档。

## 8.0.0 已知 API 变更（源码 2026-12-31 快照）

- `MultiblockPartMachine` 重写：新增 `@ClientFieldChangeListener(fieldName="controllerPositions")` /
  `syncDataHolder.markClientSyncFieldDirty("controllerPositions")`；`IS_FORMED` 用 `GTMachineModelProperties.IS_FORMED`。
  → 7.0.2 的客户端 controllerPositions 串坐标 bug 应已修，之前写的 `client_scripts/gmnh_part_texture_refresh.js`
  自愈/刷新脚本在 8.0.0 上是否还需要、是否兼容待验证。
- KubeJS 机器构建器：`MachineBuilderJS`、`KJSSteamMachineBuilder`（字段 `hasLowPressure`、`machine`、`definition` 函数）、
  `MultiblockMachineBuilderJS.pattern(Function<MultiblockMachineDefinition, StructurePattern>)`。
- 依赖：neoforge≥21.1、configuration≥3.1.1、kubejs≥2101（实际要 2101.7.2-build.381）；**不再要求 ldlib**。
- 试跑时尾部有 `GTPackSource.loadPacks` NPE（PackRepository）——疑似 startup 脚本全挂的连带，迁移后复查。

## 回滚

- 实例换回 `gtceu-1.21.1-7.0.2.jar` + `kubejs-neoforge-2101.7.1-build.181.jar`（.tmp_ref 里有备份）。
- 仓库：`git checkout 16be11e -- gmnh-modpack/kubejs ...`；或回退本次迁移提交。

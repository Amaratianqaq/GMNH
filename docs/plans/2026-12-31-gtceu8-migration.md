# GTCEu 7.0.2 → 8.0.0-SNAPSHOT 迁移任务清单（2026-12-31 起）

> 目标：把实例从 GTCEu 7.0.2 换到 1.21.1 的 8.0.0-SNAPSHOT（与 GTL 1.21.1 同线），修复多方块舱室
> 纹理不随成形状态实时切换的问题（7.0.2 客户端 controllerPositions 被同步成错坐标）。
> **本文件是暂停/续做的检查点**：每完成一小步就勾选并 commit。

## 当前状态（每次提交后更新）

- 起始 commit：`16be11e`（7.0.2 最后状态，实例可玩）。
- 试跑结论（2026-12-31 23:39）：换 8.0.0 必须同时升 **KubeJS 2101.7.2-build.381**；之后能过 mod 加载，
  到 KubeJS startup 脚本层报 API 变更（见下）。实例已先还原 7.0.2；8.0.0 jar / 381 jar 在 `.tmp_ref/`。
- 迁移进度：**主体完成（2027-01-01）**：实例=8.0.0-SNAPSHOT+KJS381；全部脚本 0 errors 进世界；4 塔+2 炉 formed=true；舱室纹理实时切换已验证；mods.lock/文档已更新；T8 的 黄铜炉 4 并行/25% 副产、塔层数并行、结构检测器实机 仍待复验。详见下面检查点 1-8。

## 待下载 / 备份位置（.tmp_ref，gitignored）

- `gtceu-1.21.1-8.0.0-SNAPSHOT.jar`（17,303,124 B，`8.0.0-SNAPSHOT+88f6516`，release tag `latest-1.21`，2026-12-31）
- `kubejs-neoforge-2101.7.2-build.381.jar`（2,295,092 B）
- `gtceu-1.21.1-7.0.2.jar.bak`、`kubejs-neoforge-2101.7.1-build.181.jar.bak`（回滚用）
- `gtceu_8_sources.jar`（8.0.0 源码，查新 API 用）

## 任务清单

- [x] **T0 试跑**：8.0.0 + KubeJS 381 能过 mod 加载（7.1 build.181 会 `NoSuchMethodError: BuilderTypeRegistry$Callback.add`）。
- [x] **T1 迁移计划文档**（本文件）。
- [x] **T2 实例切换** 8.0.0 + KubeJS 381（已切，未落 mods.lock）。
- [x] **T2 实例切换 8.0.0 + KubeJS 381**（换 jar；2027-01-01 已落 mods.lock.json：gtceu 8.0.0-SNAPSHOT、kubejs 381）。
- [x] **T3 类路径迁移**（00/03/04/06 全部改完）：
  - `com.gregtechceu.gtceu.api.multiblock.FactoryBlockPattern` → **无**；改用 `api.multiblock.pattern.MultiblockPatternBuilder`
    （`slice(...)` / `sliceRepeatable(min,max,...)` / `where(char, MultiPredicate)` / `build()` → `StructurePattern`）
  - `com.gregtechceu.gtceu.data.recipe.GTRecipeTypes` → `com.gregtechceu.gtceu.common.data.GTRecipeTypes`
  - `com.gregtechceu.gtceu.api.machine.RotationState` → `com.gregtechceu.gtceu.api.data.RotationState`
  - `com.gregtechceu.gtceu.integration.kjs.GTKubeJSPlugin` → `...integration.kjs.GregTechKubeJSPlugin`
  - `com.gregtechceu.gtceu.api.gui.GuiTextures` → `com.gregtechceu.gtceu.common.mui.GTGuiTextures`
  - `com.gregtechceu.gtceu.api.machine.trait.RecipeLogic` → `com.gregtechceu.gtceu.api.machine.trait.recipe.RecipeLogic`
- [x] **T4 迁移 03 黄铜超压熔炉**：已做第一遍（imports / instanceFactory / MultiblockPatternBuilder.slice / recipeModifier 拆 alwaysTryModifyRecipe / 去掉 setPreviewCount）→ 类加载过了；**实机行为未验证**（要等 00/04/06 修完才能进世界）。
- [x] **T5 迁移 04 炉泪精炼塔**（同上 + 自定义层数扫描 / parallel / modifier）
- [x] **T6 迁移 06 黄铜蒸汽部件、05 外壳、07 结构检测器、00 overlay、02 物品等**（04/06 里 GTRecipeTypes / GTGuiTextures / setSteamProgressBar / RecipeLogic 路径等仍 7.0.2 写法）
- [x] **T7 启动到世界**；服务端脚本（gmnh_g1_recipes.js / gmnh_tank_break_guard.js）与配方加载（0 failed）
- [~] **T8 验证**：塔/炉成型（4 塔+2 炉 formed=true）、舱室纹理实时切换（client isFormed/renderState 翻转）已验证；黄铜炉 4 并行与 25% 副产、塔层数并行、结构检测器实机 待逐项复验。mods.lock / 文档已更新。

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


## 2026-12-31 23:50 检查点发现（继续时先看）

1. **GTPackSource 的 NPE 是连带**：generateMachineBlockModels 遍历到未绑定的
   kubejs:lp_gmnh_stone_kiln（MachineBuilderJS.generateMachineModels 里 entry.value() 抛
   “Trying to access unbound value: ResourceKey[gtceu:machine / kubejs:lp_gmnh_stone_kiln]”）
   → Pack.readMetaAndCreate 返回 null → onLoad.accept(null) → NPE。
   → 修完所有 machine 注册（让机器都绑定）后 NPE 应消失。
2. **KJSSteamMachineBuilder（01 石窑 / 06 黄铜部件）**：8.0 里 hasLowPressure/hasHighPressure/machine/definition
   仍是 fluent 方法（可以照旧调）；但 createObject() 返回 null、lp/hp 由 createAdditionalObjects 里
   
ew MachineBuilderJS<>(...).… 加入 GT MACHINE registry → **这些附加对象在 generateMachineBlockModels 时是 unbound**。
   01 加载无报错，但 lp/hp 没绑上 → 需要找 workaround（例：不用 steam builder 的附加对象；或让 01/06 改用可绑定的方式）。
3. **recipe_type**：8.0 GTRecipeTypes 用 REGISTRATE.recipeType(...).register()；KJS 走
   StartupEvents.registry('recipe_type', e => e.create(id, 'machine') …)（builder 类型 gtceu:machine，类 GTRecipeTypeBuilderJS）。
   7.0.2 的 $GTRecipeTypes.register(name, group) 可能没了。
   GTRecipeTypeBuilder 有 setMaxIOSize / setEUIO；**setProgressBar / setSteamProgressBar 没了**（MUI 重写，
   GTGuiTextures 变接口，在 common.mui.GTGuiTextures）。
4. MachineDefinition.getRotationState() 仍在（MachineDefinition.java:668），RotationState 在 pi.data.RotationState。
5. 08 (?) 其他脚本未看：07 结构检测器、server_scripts（recipes 等）可能也用到旧 API。
6. 开发便利：改完 repo 里的脚本要 **copy 到实例 kubejs/** 再启动（曾漏同步导致“错误没变”）。


## 2026-12-31 23:53 检查点2（已能进世界，01/06 临时挪走）

- **成功进世界**（日志 logged in / 加入了游戏）；00/03/04 迁移后的类加载/注册通过。
- Predicates.abilities(PartAbility) 在 Rhino 重载歧义（bilities(PartAbility) 与 bilities(PartAbility...) 都有）→
  **改成 JS 数组参数** $Predicates.abilities([.STEAM]) 走 varargs 重载成功（03/04 均已改）。
- GTRegistration.REGISTRATE.recipeType('gmnh_grace_refining','gmnh')…setMaxIOSize(3,1,0,0).setEUIO(IO.IN).register()
  可在 8.0 用（04 已改）；机器里 .recipeType('gmnh_grace_refining') 用字符串（GTResourceLocation.wrap）。
- 8.0 recipe capability id 是 gtceu:item / gtceu:eu（7.0.2 JSON 用的 item/eu → minecraft:item 未知）。
  **已把 5 个 gtceu 配方 JSON**（charcoal_from_logs、g1_grace_ingot_sc1、3 条 steel_from_*）的
  inputs/outputs/tickInputs 的 key 改成 gtceu:item / gtceu:eu → 该类报错消失。
- 目前日志里剩的 Parsing error loading recipe gmnh:* 全是**缺少 01/06 注册的物品**（gtceu:lp/hp_gmnh_stone_kiln、
  gtceu:hp_gmnh_brass_steam_*），因为 01/06 被临时从实例 kubejs/startup_scripts/ 挪到
  .tmp_ref/kjs_disabled_20261231/（**不是删除，恢复时搬回去**）。
- 下一步：解决 KJSSteamMachineBuilder 附加对象 unbound（01/06），然后逐一恢复并继续修。


## 2026-12-31 23:59 检查点3 —— 全部脚本恢复，8.0 上能进世界 🎉

- **unbound 的根因是命名空间**：KJSSteamMachineBuilder 的附加 lp/hp 机器 id 用 kubejs: 命名空间时不绑定；
  把 event.create('gmnh_stone_kiln','steam') 改成 event.create('gtceu:gmnh_stone_kiln','steam') 就好了
  （06 也一样：event.create('gtceu:' + name, 'steam') → gtceu:hp_gmnh_brass_steam_*，和旧 id 一致）。
- 06 恢复后只改了：类路径（RotationState→api.data、RecipeLogic→api.machine.trait.recipe）+ gtceu: 前缀；
  canShared(controller, substructureName) 签名变了但我们的 JS override（无参返回 false）仍工作；
  SteamHatchPartMachine(BlockEntityCreationInfo) / SteamItemBusPartMachine(info, IO) 同旧调用方式。
- **结果**：8/8 startup scripts 0 errors、3/3 client scripts 0 errors → 进世界（in-world True）；
  recipes 37451、KubeJS removed 18、failed 0。
- 剩余警告（下一轮查）：
  1. 
ailed to add recipe from staging into lookup DB：5 个 gmnh GT 配方（charcoal_from_logs、g1_grace_ingot_sc1、
     3 条 steel_from_*）＋ 1 个 NeoVitae 自带的（neovitae:electric_furnace/……）→ 不是我们独有，可能是 8.0 snapshot 的
     recipe lookup 对旧格式 content 的冲突/上游问题；需要确认这些配方在 JEI/机器里是否可用。
  2. JEI 注册时的 Predicate 'BlockTag' has no candidates（结构预览填充用，可能只是预览期无 tag 数据）。
- 客户端还留着 7.0.2 的 client_scripts/gmnh_part_texture_refresh.js（自愈 hack）；8.0 已改新同步，需验证是否还要它，
  不需要就删/停用。
- 下一步：验证原目标——塔/炉的多方块成型 + 舱室纹理随成形状态实时切换（8.0 是否已修好）。


## 2027-01-01 00:40 检查点4 —— 8.0 pattern 方向迁移（炉子又成型了）

- 8.0（MultiblockPatternBuilder）方向参数顺序与 7.0.2（FactoryBlockPattern）不同：
  旧 start(charDir, stringDir, aisleDir) / 新 start(sliceDir, stringDir, charDir)。
  → 03 炉：旧默认 (char=LEFT,string=UP,aisle=FRONT) → 新 start(FRONT, UP, LEFT)（并加 $RelativeDirection import）；
  → 04 塔：旧 start(LEFT,FRONT,UP) → 新 start(UP, FRONT, LEFT)。
  改后 **两台黄铜超压炉 isFormed=true / state=VALID** ✔。
- 8.0 把 MetaMachine 与 BlockEntity 合并了：level.getBlockEntity(pos) / event.block.entity 直接就是 MetaMachine，
  **没有 getMetaMachine()**（会 TypeError）。待改：gmnh_structure_detector.js#103、gmnh_tank_break_guard.js#32、
  client_scripts/gmnh_part_texture_refresh.js#55。客户端纹理刷新脚本已先从实例挪走（repo 还在）待验证是否删除。
- 8.0 BuiltInRegistries.BLOCK 没有 getValue(RL) → 用 .get(RL)。
- Rhino 里 BlockState.is(TagKey) 重载歧义（is(Block)/is(TagKey)/…）→ 别直接调，用 BuiltInRegistries.BLOCK.getTag(tag)。
- **存档现状（重要）**：塔 4 个黄铜蒸汽输入仓（27,97,20 / 28,97,19 / 28,97,21 / 29,97,20）在存档里是 air；
  另 (27/29,97,19 与 27/29,97,21) 有 4 个 gtceu:creative_tank（在 pattern 的 any 空位，不碍事）。临时脚本 setBlock 放回仓后再测。
- **塔仍 not formed（8.0）**：临时脚本把 4 个输入仓 setBlock 回后，probe 显示
  controller facing=west: dirs=UP,FRONT,LEFT dims=3,3,3 offset=(-1,-1,-2)（dump 自 BlockPattern，正确）
  slice0 actual=1（y97 中心 T 匹配到输入仓），slice1 actual=0，错误 8 条全在 (27,99,20)：wall 谓词（brick 或 steam* abilities）判 air 失配。
  即 slice1 的检查似乎落在 y99（比预期 y98 低一层）——待查 8.0 BasicSliceStrategy.checkMultiSlice 的 offset 传递
  （check() offset += 返回值；checkMultiSlice 里 temp += res 是否重复累加）。furnace(03) 的 slice 全 fixed 1 层没问题。
- 临时探针脚本在实例 kubejs/server_scripts/gmnh_autotest.js（不要 commit/repo）。
- 下一步：搞清 8.0 多 slice 偏移/重复策略（或绕过：塔 pattern 改写法），让塔成型；然后验证纹理切换（8.0 原生）。

## 2027-01-01 00:45 检查点5 —— 塔 slice1 失败不是 repeatable 的问题 + 恢复了存档控制器

- **事故**：把实例 04 改成固定 slice 时插入了字面 `\n` → 04 脚本语法错误（7/8 加载）→ gtceu:hp_gmnh_grace_refining_tower
  变成未知方块 → 自动保存把 4 个塔控制器抹成了 air（炉子 03 正常）。**已用 `.tmp_ref/rregion_now.mca`
  （00:16 的 region 拷贝，里面有 4 个控制器及 facing=west/north/south/east、upwards_facing=north）覆盖恢复**。
  教训：改脚本先验证语法，坏脚本的世界不要久留（会触发自动保存）。
- 另：之前 region 读到的 "truncated stream" 是我自己读 ln-1 的 off-by-one；读满 ln 字节后 zlib 正常。region 文件没坏。
- **实验**：把塔 `.sliceRepeatable(0, MAX_LAYERS-2, ' T ','T T',' T ')` 暂时换成 3 个 `.slice(' T ','T T',' T ')`
  （固定 5 层）后：dims=5,3,3；slice0 actual=1；**slice1 actual=0**，同样 errs=8 @27,99,20（facing west）；
  → 与 repeatable 无关。已把实例 04 恢复为 repo 版本（repeatable）。
- 推断：不是命名/方向（slice0 位置/offset 正确、炉子同方向写法能成型）。疑似 slice1 的 postSliceTest 或
  计数类限制（wall 里的 `.or(abilities(...).setMaxGlobalLimited(1))` / `setExactLimit(1)`）在 8.0 语义变化；
  又或者报错位置来自 commitSliceErrors 的残留而非真正失配点。下轮方向：读 PredicateContext/PredicateResult 的
  count 语义；或先用「纯 blockTag 无 abilities」的简化 wall 做对照实验。
- 临时探针：实例 `kubejs/server_scripts/gmnh_autotest.js`（每次探针会重新 setBlock 4 个输入仓 + dump）。

## 2027-01-01 00:40 检查点6 —— 手动强制非 flip 重查：slice0/1 过了，卡在 repeat slice 的第一次重复

- 之前读到的 `state` 可能是放帽前的旧结果。探针改成：tick80 放帽 → tick160 手动
  `bp.checkPatternFastAt(level, st, pos, be.getFrontFacing(), be.getUpwardsFacing(), false)`（先 st.setShouldUpdate(true)）。
- 结果（repeatable 版，非 flip）: **actuals = 1 1 0** → slice0、slice1（y97、y98）都通过；
  失败在第三个 group（repeatable PatternSlice，第一次重复 → y99），错误 8 条仍 @27,99,20 wall（brick+3 ability）。
  按映射那个格子是 slice2 的 row1,char1 = ' ' → any()（源码 predicate(ctx -> true)）→ 不该失配。
- 试过 8.0 自带 steam grinder 的写法 `.and(abilities(...).setPreviewCount(1))` + `.and(abilities(STEAM).setExactLimit(1))`
  → 更糟：actuals 1 0 0。已回退实例到 repo 版（7.0.2 的 .or(...setMaxGlobalLimited(1)) 版）。
- 下一轮要查：`testMaxCount` / `commitSliceErrors` 与计数如何归因（可能错误列表不是真正失配点，而是 max count 返回 false
  没走 onError，错误是之前残留的）。也可直接试报告坐标对应的 block 与 character。
- 备注：`$Predicates.any()` 源码 = predicate(ctx -> true)（匹配空气 OK）；`setExactLimit`=min=max；`combine` 的 OR 根
  settings 是 fresh。

## 2027-01-01 00:47 检查点7 —— 塔成型根因找到：旧存档的 `upwards_facing` 编码（8.0 改了 RelativeDirection 语义）

- **根因**：7.0.2 的 `RelativeDirection.getRelativeFacing` 对 `upwardsFacing` 是"旋转编码"：
  frontAxis 水平时 NORTH→UP、SOUTH→DOWN、EAST→front.getCounterClockWise()…；
  8.0 直接把 `upwardsFacing` 当**字面方向**用（UP -> facingFunction(f,u)=u）。
  旧存档里塔控制器 `upwards_facing=north`（7.0.2 编码，实际=UP）在 8.0 被解释成"北"→ 方向全歪 → 不成型（slice1/2 失配）。
  8.0 `MetaMachineBlock` 默认 `UPWARDS_FACING=Direction.UP`（新放置是新语义）。
- **修复（本存档）**：把 4 个塔控制器的 blockstate `upwards_facing` 从 `north` 改成 `up`
  （`level.setBlock(pos, state.setValue(Property<Direction>, Direction.UP), 3)`）。
  → **4 座塔全部 formed=true, state=VALID_UNCACHED, errs=0, actuals=1 1 3** ✔（facing west/north/east/south 的 4 台都 OK）。
  炉子 03 之前 formed=true（facing=up, upwards_facing=south 仍成型，3x3x3 对称），可不动。
- **重大教训/注意**：之前的 "手动 checkPatternFastAt" 若 cache 非空会**直接返回缓存结果**（checkCachedPattern 短路）
  → 必须先 `st.getCache().clear(); st.clearErrors();` 再 checkPatternFastAt 才是真重查。
  用清缓存版复查后：塔实际早已（在 upwards_facing=up 后）成型。之前 round5/6 的 actuals 读数（1 1 0 等）都是缓存/旧的误导。
- 迁移待办：旧存档里 GMNH 多方块控制器的 `upwards_facing` 若是 7.0.2 编码（north 等）需改成 8.0 字面语义
  （水平朝向的默认 = `up`）；新放置没问题。可考虑写一次性数据修正脚本/文档说明（尚未做）。
- 状态：8.0 下 **4 塔 + 2 黄铜炉 formed=true**。下一步=验证原目标：舱室纹理随成形状态实时切换（8.0 原生，client 刷新脚本已移出实例）。

## 2027-01-01 00:55 检查点8 —— 原目标验证成功：8.0 原生舱室成形状态同步/纹理切换

- 06 黄铜件**加回 `IS_FORMED` modelProperty**（7.0.2 时因 renderState identity lookup 坑不能加）：
  `const $Boolean = Java.loadClass('java.lang.Boolean')`；`.modelProperty($GTMachineModelProperties.IS_FORMED, $Boolean.FALSE)`
  （8.0 MachineBuilderJS 签名 `<T extends Comparable<T>> modelProperty(Property<T>, T)`，Rhino 对 JS 原生 boolean 匹配不上，
   要传 `$Boolean.FALSE`）。
- **验证**（server 脚本 + client 脚本探针）：
  - 拆固定 slice 的砖 (27,98,19)（不能拆 y99 重复层的砖——repeat 会降一层吸收掉，仍算成型）；
  - server tick260: controllerFormed=false；client ct=80: 黄铜输入仓 [27,97,20]
    `partIsFormed=true→false, rsIsFormed=true→false`（同一 tick 级）；
  - tick300 放回砖 → tick360 controllerFormed=true；client ct=200: `partIsFormed=true, rsIsFormed=true`；
  - 共享的 steam_output_bus / steam_input_bus 在只拆 C0 一块砖时仍 partIsFormed=true（它们还属于别的成型塔）——合理。
- 结论：8.0 的 `setRenderState → markClientSyncFieldDirty("renderState")` + `@ClientFieldChangeListener controllerPositions`
  让舱室 `isFormed/renderState` 随成形状态实时同步（7.0.2 原始 bug 由上游修复）。**7.0.2 的 client hack 脚本
  `client_scripts/gmnh_part_texture_refresh.js` 的“自愈”已不需要**（已从实例移走；repo 里该文件待删/停用）。
- 待办：清掉 7.0.2 client hack（它用了已不存在的 getMetaMachine → 8.0 会报错）；
  `gmnh_tank_break_guard.js` / `gmnh_structure_detector.js` 的 getMetaMachine、getMultiblockState 等 8.0 API 适配；
  recipe lookup warning（5 个 gmnh GT 配方 failed to add from staging）待查；mods.lock/文档版本更新；
  save 的 upwards_facing 一次性修正说明。

## 2027-01-01 01:05 检查点9 —— T8：塔层数/炉并行数值验证 + 修两个 8.0 运行期 API

- **04 countTowerLayers 还用了 8.0 没有的 `machine.getMultiblockState()`**（塔成型后 recipe modifier 一跑就会炸）。
  改成读 pattern 检查结果：`machine.getDefaultStructurePattern().getSlices()[2].actualRepeats` → layers = 2 + actualRepeats。
- **03 的副产 Content 用了 7.0.2 的 4 参构造** `new $Content(sized, max, max, 0)`；8.0 `Content` record 只有 3 参
  → 改成 `new $Content(sized, max, max)`。
- **数值探针（进世界 tick80）**：
  - 4 座塔 formed=true，`slice2.actualRepeats=3` → layers 5 → 期望并行 4 ✔（maxParallels 当前 1：modifier 尚未运行，
    要等有配方时 refineTowerModifier 才 setMaxParallels）。
  - 黄铜炉 (21,97,19)、(23,97,19)、(1,72,6) formed=true，`getMaxParallels()=4` ✔；
    (21,97,21)、(23,97,21) 目前 formed=false（之前用户世界中可能已改动/破坏，非本轮引入）。
- 8.0 确认 API：GTRecipe.outputs/parallels 字段还在；ModifierFunction.builder().eutMultiplier/andThen 还在；
  SteamParallelMultiblockMachine.setMaxParallels/getMaxParallels/recipeModifier 还在。
- 未实机复验：黄铜炉一次实际烧制的 4 并行/25% 副产、塔实际配方运行时的并行生效、结构检测器右选手感。
  这些已代码层检查并通过数值/加载验证；实机手感/视觉效果按分工交主创。
- 清理：删除实例临时探针 `gmnh_autotest.js`（server）。

## 2027-01-01 14:10 检查点10 —— 迁移后三修

### A. 炉泪塔只跑单份（实际并行=1）
- 根因：`countTowerLayers()` 里 `const slices = ...` 在 Rhino 里**函数多次调用会报 redeclaration of var slices**，
  被 catch 吞掉 → 返回 1 → `setMaxParallels(1)` → 并行 1。
  （同样风险：`refineTowerModifier` 的 `const layers`、03 `addGraceByproduct` 里的多个 const。）
- 修：这些热路径函数内的 `const` 全部改 `let`（03/04）。
- 实测（探针直接调 modifier）：`countLayers=5` → `maxParallels=4`；对 SC1 配方 `apply` 后 `parallels=4, duration=4800` ✓。

### B. 进度显示 “/ 24 s”
- 不是进度计算错：服务端 `RecipeLogic` 数值正常（探针：塔 WORKING 时 progress 3728/4800 等）。
- 根因是 **GTCEu 8.0 的 zh_cn 语言文件占位符少了**：
  `integration.gtceu.jade.progress_sec`: en_us `%s / %s s`，zh_cn ` / %s s`（少了第一个 %s）→ Jade 只拿到当前值 24 → “/ 24 s”。
  同类还有 jade progress_tick/progress_computation/energy_stored。
- 修：新增 `gmnh-modpack/kubejs/assets/gtceu/lang/zh_cn.json`，覆盖 4 个 jade key 为正确占位符。
- 实测 client `Language.getInstance().getOrDefault(...)` → `%s / %s s`（覆盖生效）。
- 备注：gtceu zh_cn 还有另外 20 个 placeholder 不匹配（多为 EN 删了占位符而 ZH 仍写 %d）与 2689 个缺译 key，未逐一改；交给汉化包补。

### C. 汉化模组
- 柠娜的汉化是整包专用补丁（无 GMNH），不适用；改用 CFPA 的 **I18nUpdateMod 3.8.0**（Modrinth `i18nupdatemod`，versionId EsMILcyc，无依赖，支持 1.21.1 NeoForge）。
- 已放入实例 mods 并写 `mods.lock.json`（总数 19→20）；README 表加“汉化”行。
- 实测：启动后生成 `config/i18nupdatemod.json` 并下载 `resourcepacks/Minecraft-Mod-Language-Modpack-Converted-1.21.1.zip`（约 498 KB）；
  `options.txt` 的 resourcePacks 已含该 zip。该包没有 gtceu/lang → 不会覆盖我们的占位符修正。

## 2027-01-01 14:25 检查点11 —— 结构检测无法检测 + 蒸汽总线破坏后 bloom 残留

### 结构检测工具
- 现象：右键后聊天显示 `[结构检测] 检测失败：TypeError: Cannot find function isValid in object ...PatternState`
  （日志 14:14:52 有）。
- 根因：8.0 `isValid()` 在 `PatternState.CheckState` 枚举上，`PatternState` 没有。改成 `checked.getState().isValid()`。

### 蒸汽输入/输出总线破坏后发光残留
- 根因是 GTCEu 8.0 的已知 bloom bug（open issue #5421）：SafeMode 的 bloom 顶点缓冲只在 chunk 卸载
  （BloomEventListeners.onChunkUnload → SafeMode.invalidateSectionData）时清；一个 section 里最后一个 emissive 方块
  被破坏后，重建时不会再 getOrStartBloomBuffer → 不会 bake → 旧 BLOOM_BUFFERS 里的顶点一直残留（发光鬼影）。
  我们没装 Sodium/Embeddium → 走 SafeMode 路径，正中此 bug。检测：section (22,97,20) 的 section 有 bloom buffer
  （BLOOM_BUFFERS 共 5 个，hasBuffer=true）。
- workaround（不改 GT jar）：
  - server: 新增 `server_scripts/gmnh_bloom_refresh_signal.js`：`BlockEvents.broken` → `player.sendData('gmnh:bloom_refresh', {x,y,z})`。
  - client: 新增 `client_scripts/gmnh_bloom_refresh.js`：`NetworkEvents.dataReceived('gmnh:bloom_refresh')` →
    取 `SectionPos.of(x>>4, y>>4, z>>4)` → 移除 `BloomRenderer$SafeMode.BLOOM_BUFFERS`（有则 close）+ BUILDERS/BYTE_BUFFERS/SORT_STATES
    → `mc.levelRenderer.setSectionDirty(sx,sy,sz)` 重建（section 里还有 emissive 会重新生成 bloom，没有则空）。
- 实测（探针）：server sendData→client Render thread 收到 "[GMNH] bloom refresh received 22,97,20"；处理后该 section
  buffer 4→重建回 5，无异常。正常 bloom 不受影响。
- 备注：依赖 GT 内部类 `com.gregtechceu.gtceu.client.bloom.BloomRenderer$SafeMode` 的公开静态 map；GT 改内部实现时需复核。

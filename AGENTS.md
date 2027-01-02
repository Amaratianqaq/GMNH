# GMNH 仓库协作约定

> 2026-12-29 主创确认。适用于本仓库的 GMNH 整合包 / GMNH Core 开发。

## 多方块机器：主方块必须露在外侧，正面朝外

- 机器主方块（控制器）是玩家检查运行状态的入口，**必须露在结构外侧**；有正面的机器要让**正面朝向塔外/机器外**（玩家站在外面能直接看到炉口、窗口或运行状态）。
- 不要为了 pattern 好看或对称，把唯一能显示运行状态的正面藏进结构里，或让主方块正面朝内。
- 写多方块 pattern / 摆测试结构时，把“玩家站在外面能看到主方块正面”当作硬约束；测试步骤要专门检查这一点。
- 例：炉泪精炼塔的控制器放在十字塔第 2 层一条边的中点时，必须 `facing` 朝塔外（南边 `facing=south`，北边 `facing=north`）。

## 分工：AI 写代码 + 冒烟，主创做游戏内验证

**AI 负责（代码层面）**

- 定位/修复 bug、改 KubeJS/数据/贴图生成脚本/配置，补资源模型与语言。
- 解决游戏启动、加载、构建、crash、日志报错等问题。
- 先做纯文本/数值冒烟：startup `loaded N/N 0 errors`、配方加载数/0 failed、JSON 解析、必要的一次性脚本日志断言。
- 冒烟通过后，把需要进游戏看/感觉/长时间操作的部分交给主创。

**对 AI 很难、对主创却很容易，尽量交给主创**

- **多方块搭建与检查**：位置、朝向、能否成型、air 冲突、能否共用结构方块、主方块正面是否外露可见。
- **视觉 / 多模态**：贴图、overlay、透明、错位、动画、颜色、亮度、GUI 布局、进度条与状态文字、模型朝向。
- **真实游玩感受**：拿放、扳手旋转、供汽、喂料、等待出产等交互和长时间运行；间歇性/只在实机出现的问题。
- **设计验收**：结构看起来像不像炉子/塔，视觉基调对不对。

**协作方式**

- AI 完成代码修改并通过冒烟测试后，给主创简短的测试步骤：坐标、命令（如 `/setblock`、`/give`）、站在哪里看、预期看到什么；由主创实机看后反馈。
- 除非主创明确要求“你自己看一下/查一下”，不要自己用 CUA 反复截图或用多模态慢试错。
- 日志、数值、JSON、`/data get` 返回、`is_formed` 日志等纯文本断言 AI 自己做，不推给主创。

## 2026-12-31 主创确认：后续开发规则（必须严格遵守）

> 与上文冲突时以本节为准（更晚确认）。适用于 GMNH 整合包与 GMNH Core 的后续开发。

### 1. 多方块结构先注册方块做原理性验证，合成配方后置

- 先只注册多方块结构所需的方块（结构方块、主机/控制器、仓室等），**不必先写合成配方**。
- 先通过**原理性验证**（即多方块结构能正常工作：成型、共用结构、运行、产出等），再决定其合成配方。
- 不得在原理性验证通过前先写配方，或把“结构能加载/注册了”当作验证完成。

### 2. 不同电压等级的机器要与原版 GTM 机器联动

- 对于不同电压等级的机器，应当与原版 GTM（GTCEu）的机器有联动（配方/材料/工艺衔接）。
- 背景设定并未完全舍弃现代科技，不要把流程做成与原版 GTM 脱节的孤立配方。

### 3. 配方复杂度的原则

- **流程必须且需求量大的合成**：合成步数 **不超过 3 步**。不包含上一流程的步数——例如某步需要 MV 材料，而该材料在 LV 已能量产，则不计入该 LV 材料的合成步数。
- **流程必须但需求量少的**：合成步数可适量增加（往往为章节关键材料或作为催化剂使用，可适当增长流程以凸显其重要性）。
- **流程不必须的材料**：有用且性价比高的材料，应当具备“步骤稍复杂但原料获取简单”的特点（如 GTNH 的大苯环）；性价比较低的材料一般不重要，尽量避免这种东西的出现。

### 4. 多方块结构开发流程

1. AI 先注册结构方块及主机（控制器）。
2. 主创在设计档中搭建结构并用结构工具导出。
3. AI 再根据导出的结构进行 KJS 内的编写（pattern 等）。

- 不要 AI 自己先搭结构或先猜 pattern；结构与朝向的最终确认按上文分工留主创。

### 5. 配方类型与引入章节：先提建议，主创决定后实装

- 配方类型包括：**合成配方**（需要工作台参与）、**加工配方**、**概率配方**（产出物含概率产出物品）、**循环配方**、**含催化剂配方**（如固化机配方）、**固定数量比例配方**（类溶解罐配方）、**类装配线配方**等；也可以提出新类型的想法。
- 这往往也由产物重要性决定。引入哪些配方类型、在什么章节引入，要由 AI 给出建议，**主创决定后再实装**；不得擅自实装新的配方类型或章节配方。

### 6. 尽量减少屏幕操纵

- 操纵屏幕（GUI 点击、截图/多模态验证等）AI 应尽量减少，这部分交由主创完成。
- AI 主要通过日志、NBT、`/data get`、数值断言等纯文本方式做代码侧测试与游戏正常启动验证。

### 7. 提前做好标签 / 辞典统一，保证后续 mod 兼容

- mod 还在开发中，中途不可避免引入新 mod：要**提早**做好物品标签统一、矿物辞典、作物辞典等兼容工作。
- 新增材料/物品/方块时沿用统一 tag（GTCEu tag / KubeJS tag）与矿物辞典；避免按单一 mod 的物品 id 硬编码。

### 8. 程序性能：避免 O(n²) 及以上复杂度

- 编写程序时应考虑优化，尽量避免时间/空间复杂度达到 O(n²) 及以上的算法（如循环套循环的全量扫描、重复全量查找等）。
- 能用查表、缓存、集合/索引的直接查找就不要重复扫描；优先 O(n)、O(n log n)。

## 2027-01-02 主创确认：基线、分层、代码风格与验证协定（最新，必须严格遵守）

> 依据主创转述的 2027-01-02 外部复盘建议（固定基线/升级复验、G0/G1 完整验收、稳定逻辑迁 Java、自动冒烟与 packwiz、少追新内容）。详细版为 [docs/plans/2027-01-02-baseline-tech-stack-and-code-style.md](docs/plans/2027-01-02-baseline-tech-stack-and-code-style.md)。与旧日期文档冲突时，以本节 + 该文件为准。**只更新协定与文档，不等于自动冒烟/packwiz/G0-G1 完整验收已完成。**

### 1. 固定基线，不追 latest

- 当前精确基线：MC 1.21.1 / NeoForge 21.1.268 / Java 21；GTCEu Modern `1.21.1-8.0.0-SNAPSHOT+20261231-071633-88f6516`（固定快照，jar 名与 SHA-512 锁在 `gmnh-modpack/mods.lock.json`）；KubeJS 2101.7.2-build.381 + Rhino 2101.2.8-build.91；第三方 21 个；第一方 GMNH Addon 0.1.0（`gmnh_addon`，`gmnh-addon/`，jar 在 `gmnh-modpack/addon/`，不进第三方 lock）。
- 升级前记录旧版本/旧哈希/可回退点并读上游迁移说明；**一次只升一个库的一个精确版本**，同步更新 `mods.lock.json` 与 README 锁定表。
- 升级后必做小规模机器/物品回归：addon 重编 + 启动 `0 errors`、`InvalidInjection` 无、`gmnh:*_vein` 定义数（当前 3）、配方 `0 failed`、FTB Quests 加载、黄铜超压熔炉/炉泪精炼塔/魔法探矿仪/符文/FTB 地图至少各冒烟一次、关键存档 NBT 读回；视觉/长流程交主创。

### 2. 技术栈分层（数据/JSON → KubeJS → Java）

- **数据/JSON**：静态配方（能纯 datapack JSON 优先）、标签/辞典、模型/贴图/语言、FTB Quests；不塞运行时逻辑，不按单一 mod 物品 id 硬编码。
- **KubeJS**：只做内容快速迭代（物品/方块/材质注册、配方增删改、简单事件/兼容胶水、原型）；**不要**把高频 tick/扫描循环/网络与持久数据/渲染与地图钩子/mixin 写成长驻 KJS，也不要与 Java 重复实现同一规则。
- **Java `gmnh-addon`**：README 里原计划的 GMNH Core 的当前最小形态（modId 暂为 `gmnh_addon`，不另起空壳工程）。稳定机器/规则、自定义 `ProspectorMode`、mixin/AT、持久 `SavedData`、payload、MapIcon/GUI 钩子、性能敏感逻辑放这里。当前已有：`MagicOreMode`、过滤/符文/地图 icons、`GmnhOreVeinFactory`；2027-01-03 已迁入 `GmnhMachineRules`（黄铜超压熔炉/炉泪精炼塔的实例并行默认值与 recipe modifier）、`SteamHatchSharingMixin`（所有蒸汽输入仓不可共享）、结构检测器/高亮 tick、SafeMode bloom 刷新 payload、地图按钮对齐，以及**第三批整机注册** `GmnhMachines`（两台多方块的 recipeType/pattern/tooltip/模型 builder/实例工厂/部件、3 个黄铜蒸汽部件）+ `GmnhMachineModels`/`GTDynamicResourcePackMixin`（运行时模型生成与 20 overlay track）；旧空储罐保护已删（8.0 存档路径已改）、Rhino JavaAdapter hack 已删、KJS startup 00/03/04/06 已删。当前剩余 KJS 仅内容/本地化：startup `02/05/07/08/09/10`、client `gmnh_machine_lang.js`（仅显示名）、server `gmnh_magic_veins.js`（矿脉数值）+ `gmnh_g1_recipes.js`（配方删改）；无机器注册/pattern/tick/网络/状态/渲染逻辑。机器长流程与视觉项待主创实机验收；后续只做内容迭代或必要兼容小修，不一次重写。
- 达到「稳定 / 热路径 / 要持久化 / 要测试 / KJS 做不到」之一就迁 Java；纯内容数值/配方继续留在数据或 KJS。每次迁移后删除重复 KJS 逻辑。
- 当前还没有 packwiz manifest（`mods.lock.json` 是唯一 lock）；计划补 `pack.toml`/index，不提交第三方 jar，**未实装前不得写成已有**。

### 3. 代码 / 语言 / 注释风格

- **Java**（`gmnh-addon`）：Java 21；包根 `gmnh.addon`、mixin `gmnh.addon.mixin`；类 `CeilingCase`，方法/字段 `camelCase`，常量 `UPPER_SNAKE_CASE`；4 空格、K&R；新代码优先显式类型；公共 API 中文 Javadoc（保留英文技术术语）。注释用中文讲「为什么/边界/踩坑」，不写复述代码的废话。
- **Mixin**：只钩必要目标；GTCEu/FTB 等 mod 目标 `remap=false`；一个 mixin 单一职责并注明目标/注入点/理由；新增 mixin 写进 `gmnh-addon/README.md` 的结构表和冒烟；临时 probe 用 `zz_gmnh_*`、放实例、用完删，**不入库也不留在实例**（`/reload` 会重跑旧脚本卡服务器）。
- **KubeJS**：文件 `gmnh_<feature>.js`；回调内 `const $Foo = Java.loadClass(...)`；避免顶层易冲突 `const/let`（`/reload` 复用作用域）；中文注释讲设定/坑；`zh_cn.json`/`en_us.json` key 成对。
- **日志/提交**：Java 日志前缀 `[GMNH Addon]`，KJS `[GMNH]`；提交信息用 `feat|fix|tweak|docs|refactor|test(...):`，一条提交一件事并写验证证据（启动行、定义数、泄漏=0、解锁日志等）；生成物/README/实例 jar 版本 & SHA-256 对齐；改功能同步改对应 md。

### 4. 验证门槛与优先级

- 每次提交前 AI 最低门槛：KubeJS startup/client/server 加载 `0 errors and 0 warnings`；addon `initialized` / `client map hooks registered`；无 mixin invalid injection/依赖崩溃；改到的 JSON + FTB Quests 可解析；`Found N recipes`、0 failed；按改动范围做日志/NBT/数值断言（如 `ORE-mode magic leak=0`、`gmnh_star_runes_v2.dat`、玩家 `gmnh_magic_v2`）；build/pack/实例 jar SHA-256 一致；未验收的视觉/长流程明确写「待主创实机」。
- **自动冒烟脚本（校验语言/JSON、启动日志断言、固定测试档 NBT/数值断言）为下一步优先，但 2027-01-02 本次尚未实装；不得宣称已有 CI/自动测试。** 先做最小「锁版本 + 启动即验」，不先做大型 CI；packwiz 同理后续补。
- **优先级按复盘建议调整**：P0 基线/协定（本次）→ P1 **先把 G0/G1 完整生存流程、任务奖励/美术实机验收做完** → P2 稳定机器/规则 KJS→Java 小步迁移 → P3 最小自动冒烟 + packwiz → P4 才扩 G2/G3 和更多原创内容（顺序 4 的低产链/矿苗/T1 月球/坠星也在 P4）。没有外部反馈/主创验收前不追求 core/add 体量。
- 旧文档（`docs/plans/modpack-foundation.md`、`docs/plans/2026-12-30-*`、modpack README 中 7.0.2/石窑/已删功能章节等）自动视为**历史/阶段快照**；发现矛盾时同一次提交里修正或加历史标注，禁止把过期内容当当前规划。交接必须写清当前基线、启动结果、实例同步文件、未完成项与踩坑。

## 参考教材：KubeJS 教程视频（B 站 UP 主 1029hdjj）

- 来源：<https://space.bilibili.com/322380958> 的投稿，共 7 个；主创剔除 1 个与 KubeJS 无关的，**6 个视频**下载在 `referrance/`（该目录 gitignored，不入库）。
- **完整解析笔记**：[docs/research/kubejs-tutorial-videos-2026-12-31.md](docs/research/kubejs-tutorial-videos-2026-12-31.md)。做 KubeJS / GTCEu 相关内容（多方块 pattern、配方类型、矿脉、发电机/锅炉/轮机、连续材质方块）前先读它。
- ⚠ 视频环境是 **MC 1.20.1 / Forge 47.4.20 / GTCEu 7.3.0 / KubeJS GT addon build 16**；本仓库是 **1.21.1 + GTCEu 8.0.0-SNAPSHOT（固定 20261231 快照，见上/基线文档）+ KubeJS 2101.7.2-build.381**，API 差异很大——**抄写法前先在当前 GTCEu 8.0.0-SNAPSHOT 源码/jar 或本仓库既有脚本里核实**（例：`ore_vein` 在 8.0 是 data pack registry，不能用视频里的 `GTCEuStartupEvents.registry` 写法；7.0.2 历史记录只作参考）。
- 视频无字幕轨、本机没配 ASR：笔记是逐帧看幻灯片/屏幕画面整理的，**没有口播内容**；API 拼写按画面辨认，可能有误，以视频原文为准。

| 参考视频 | BV | 主要内容 |
|---|---|---|
| 【kubeJS】如何使用kubeJS创建GT矿脉与矿石类型（02:12） | BV1F8SgzTEH3 | `GTCEuStartupEvents.registry('gtceu:ore_vein', …)`：`weight` / `clusterSize` / `density` / `layer` / `dimensions` / `biomes` / `heightRangeUniform|Triangle` / `surfaceBlock`·`surfaceRock` + radius/density；世界生成层 targets；矿石类型 `baseModelLocation` / `unificationEnabled(true)` / `generationCondition(hasOreProperty)` / `state` |
| 【kubeJS】如何使用kubeJS创建格雷科技单方块机器及配方（01:25） | BV18T8E65ESV | 先注册 `gtceu:recipe_type`（`category` / `setEUIO` / `setMaxIOSize` / SlotOverlay / ProgressBar / Sound）→ 注册 `gtceu:machine` simple 机器绑 `recipeTypes` → `event.recipes.gtceu.<type>(id)` 配 `inputItems/inputFluids/outputItems`、`duration(300)`、`EUt(120,3)` |
| 【kubeJS】如何使用kubeJS为格雷科技添加发电机，锅炉，轮机（02:26） | BV1WF8668Ea9 | 发电机：`setEUIO('out')` + 多方块 `generator(true)` + `OUTPUT_ENERGY` 仓，EUt 负数为输出；轮机：`LargeTurbineMachine.recipeModifier` + `ROTOR_HOLDER` 转子仓 pattern；锅炉为游戏内 GUI 示例（温度/蒸汽/效率） |
| 【kubeJS】如何使用kubeJS制作格雷科技的多方块结构（02:15） | BV1ms8V6tEMg | `FactoryBlockPattern.start().aisle(...)`、`Predicates.controller(Predicates.blocks(definition.get()))`、casing `.or(Predicates.abilities(...).setExactLimit(1))`、`Predicates.any()`、`appearanceBlock(...)`、`workableCasingModel(casing, overlay)`；overlay 贴图参考 `assets/gtceu/textures/block/multiblock` |
| 【kubeJS教程】如何制作出连续材质的方块（02:42） | BV1xHTy6HEPw | `StartupEvents.registry('block', … event.create('kubejs:block'))`；`kubejs/assets/kubejs/` 放 `block.png` / `block.json`；`block.png.mcmeta` 写 `"connection": "kubejs:block"` 让相邻贴图连续；实机演示 |
| 多方块结构介绍-超算单元（00:47） | BV16ZHB6YEqV | 概念介绍（非代码）：产出算力 CWU/t 的超算单元；被动散热 vs 主动散热（冷却液消耗→散热换算）；计算组件决定算力/散热；每配方约 1 秒 |

- 解析方法（需要再读视频时）：`video_probe` → `video_storyboard`（`detail:'high'`）→ 对关键段落 `video_zoom` 或 `ffmpeg -ss <t> -i <mp4> -frames:v 1` 抽帧放大。需 `ffmpeg`/`ffprobe` 在 PATH（本机已从 QQBrowser/机械动力空岛自带构建复制一份，见 `docs/research/` 笔记；不要再下载）。

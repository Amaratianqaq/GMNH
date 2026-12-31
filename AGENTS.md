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

## 参考教材：KubeJS 教程视频（B 站 UP 主 1029hdjj）

- 来源：<https://space.bilibili.com/322380958> 的投稿，共 7 个；主创剔除 1 个与 KubeJS 无关的，**6 个视频**下载在 `referrance/`（该目录 gitignored，不入库）。
- **完整解析笔记**：[docs/research/kubejs-tutorial-videos-2026-12-31.md](docs/research/kubejs-tutorial-videos-2026-12-31.md)。做 KubeJS / GTCEu 相关内容（多方块 pattern、配方类型、矿脉、发电机/锅炉/轮机、连续材质方块）前先读它。
- ⚠ 视频环境是 **MC 1.20.1 / Forge 47.4.20 / GTCEu 7.3.0 / KubeJS GT addon build 16**；本仓库是 **1.21.1 + GTCEu 7.0.2**，API 可能有差异——**抄写法前先在 GTCEu 7.0.2 源码/jar 或本仓库已有脚本里核实**。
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

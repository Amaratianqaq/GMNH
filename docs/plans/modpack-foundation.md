# GMNH 整合包方向：基础版本、现有 mod 与开发工具梳理

> 记录日期：2026-12-22。状态：**方向已转为 Minecraft 整合包**；本文件是首轮选型清单，不代表已经下载或安装。
> 版本信息来自当日 Modrinth API / CurseForge 页面，最终开工时必须把每个 mod 固定到具体文件与 hash，不追“最新”。
>
> **2027-01-02：本文件是历史/选型快照（superseded），不是当前基线。** 文中 GTCEu 7.0.2、KubeJS 2101.7.1、16 个 mod、GMNH 石窑等均为当时状态；当前锁定为 MC 1.21.1 / NeoForge 21.1.268 / Java 21、GTCEu `1.21.1-8.0.0-SNAPSHOT+20261231-071633-88f6516`（固定快照）、KubeJS 2101.7.2-build.381 + Rhino 2101.2.8-build.91、第三方 21 个、第一方 `gmnh-addon 0.1.0`（GMNH Core 当前最小形态）。**当前技术栈/分层/代码风格/升级复验/优先级**见 [2027-01-02 基线文档](2027-01-02-baseline-tech-stack-and-code-style.md) 与 [AGENTS.md](../../AGENTS.md)。石窑已删除，不再是第一台机器/当前内容。

## 1. 建议结论

| 项目 | 建议 |
|---|---|
| 游戏 | Minecraft Java Edition **1.21.1** |
| 加载器 | **NeoForge 21.1.x**（与 mod 对应的稳定版本） |
| Java | **Java 21** |
| 整合包定位 | GTNH 式长线科技 → GMNH 独有的奇术工业；不重写基础科技/仓储/任务/地图 |
| GMNH 自有代码 | 一个薄的 **GMNH Core mod**；能写在数据/脚本层的不要写进核心 mod |
| 现有桌面版 | 转为规则与表现验证原型，不再扩建自研引擎；其中的石窑、7³ 剖切检视器与内容种子可迁移 |

### 为什么不选 Fabric / Forge 1.20.1

- **NeoForge 1.21.1 是当前首选**：GTCEu Modern、AE2、JEI/EMI、FTB 系列、JourneyMap、Jade、KubeJS、ModernFix 等候选都在 1.21.1 有 NeoForge 构建，且 Java 21 与现有开发环境一致。
- **Fabric** 也能运行其中一部分 mod，但这次要用的 GTNH 式科技主线和 FTB 任务/团队体系以 NeoForge/Forge 为主要落点；走 Fabric 需要额外桥接或替代 mod，先阶段不值得引入这种变量。
- **Forge 1.20.1** 是保守回退方案：如果开工时发现某个不可或缺的旧 mod 只有 1.20.1 版本，再切换；不要同时维护两个版本。
- 不默认采用 **1.7.10 GTNH 本体**。除非目标改成“GTNH 附属/整合”，否则旧 API、旧 Java 环境与旧美术管线的成本不适合一个新整合包。

## 2. 候选 mod 清单

> 版本号是 2026-12-22 在 Modrinth（或 CurseForge）看到的候选；同一 mod 的不同 1.21.1 文件可能面向不同 NeoForge 小版本。**先定 NeoForge 构建，再按依赖页下载匹配文件。**

### 2.1 核心科技与基础依赖

| 类别 | Mod | 候选版本 | 说明 |
|---|---|---|---|
| 科技主线 | **GregTech CEu Modern** | `mc1.21.1-7.0.2`（beta，2025-07-20） | GTNH 式矿物处理、电压等级、多方块。GMNH 科技主线的首选骨架 |
| GTCEu 强制依赖 | **LDLib** | 跟 GTCEu 依赖页选择 | 渲染/界面库 |
| GTCEu 强制依赖 | **Configuration** | 跟 GTCEu 依赖页选择 | 配置库 |
| 科技主线替代 | Modern Industrialization | `2.5.14`（release，2026-11-28） | 若想降低 GT 深度，可替代 GTCEu Modern；**不要与 GTCEu 同时当两套主线** |

`GTCEu Modern` 的 1.21.1 版本不是最新才刚出的 alpha，但仍标为 beta；开工时先在独立测试实例里跑完整流程（加载、矿物处理、多方块、AE2 总线/仓口），确认后再固定 lockfile。

### 2.2 自动存储、物流与配方显示

| 类别 | Mod | 候选版本 | 说明 |
|---|---|---|---|
| 存储/自动合成 | **Applied Energistics 2 (AE2)** | `19.2.20`（release，2026-11-18） | 不做自制品；直接复用 AE2 的 ME 网络、终端、合成计划 |
| AE2 强制依赖 | **GuideME** | 跟 AE2 依赖页选择 | AE2 的指南/文档库，必须 |
| 配方查询 | **JEI** | `19.76.1.484`（release，2026-11-29） | 用户要求的 NEI/JEI 等价物；核心 mod 可写 JEI 分类 |
| JEI 强制依赖 | MezzConfig | 跟 JEI 依赖页选择 | JEI 1.21.1 的必需依赖 |
| 配方查询替代 | EMI | `1.1.24+1.21.1+neoforge` | 可选；AE2/GTCEu 对它支持不错。**先 JEI 或 EMI 二选一，不要同时装两个主配方查询器** |

不建议同时装 Refined Storage 与 AE2 作为两套主存储；若以后要加，先作为可选/趣味道具，避免玩家不知道用哪套。

### 2.3 任务、指南与地图

| 类别 | Mod | 候选版本 | 说明 |
|---|---|---|---|
| 任务书 | **FTB Quests** | `2101.1.40`（2026-12-07，CurseForge） | 直接复用；GMNH 用任务章节点出独有内容 |
| FTB 必需库 | **FTB Library** | `2101.1.33`（2026-07-15） | FTB 系列公共库；以当前 Quests 的依赖页最低版本为准 |
| FTB 团队 | **FTB Teams** | `2101.1.12`（1.21.1） | 单人任务可先不启用团队系统，但 FTB 任务/区块依赖时保留 |
| FTB 兼容库 | **FTB XMod Compat** | 按 FTB Quests 当前依赖页选择 | 新版本 Quests 需要的跨 mod 兼容层 |
| 地图 | **JourneyMap** | `1.21.1-6.0.11+neoforge`（release，2026-12-08） | 首选地图/路径点；GMNH 的任务与勘矿点可直接挂 waypoint |
| 地图替代 | Xaero's World Map | `neoforge-1.21.1-1.47.0`（2026-10-05） | 只用一套也可；JourneyMap/Xaero 二选一，避免键位和地图占屏冲突 |
| 可选地图扩展 | FTB Chunks | 1.21.1 NeoForge 对应版本 | 只有确实要做区块认领/团队领地时再加 |
| 游戏内指南 | Patchouli | `1.21.1-93-neoforge` | 可选用；如果 FTB Quests 已足够解释玩法，可以先不加 |

### 2.4 信息、便利与性能（建议轻量起步）

| 类别 | Mod | 候选版本 | 说明 |
|---|---|---|---|
| 方块信息 | Jade | `15.11.0+neoforge`（beta，2026-12-08） | 看机器名称/能量/流体；GTCEu、AE2 对其收录较好 |
| 背包 | Sophisticated Backpacks | `1.21.1-3.26.27.2292`（2026-12-11） | 可选便利；不是玩法核心 |
| 饰品栏 | Curios API | `9.6.1+1.21.1`（2026-11-25） | 若附加装备/饰品 mod 需要才加 |
| 鼠标操作 | Mouse Tweaks | `1.21-2.26.1-neoforge` | 可选；降低 AE2/合成台拖动物品的摩擦 |
| 世界生成前置 | TerraBlender | `4.1.0.8`（beta，2025-01-05） | 仅在要添加自定义生物群系时必需；1.21.1 版本偏旧，先不要无脑加 |
| 性能 | ModernFix | `5.28.0+mc1.21.1`（2026-11-28） | 建议，排查加载/内存问题；不要与未知优化 mod 堆叠 |
| 性能分析 | spark | `1.10.124-neoforge` | 开发/排障用 profiler，不必作为玩家默认内容 |

### 2.5 脚本与内容扩展（按需）

| 类别 | Mod | 候选版本 | 说明 |
|---|---|---|---|
| 魔改脚本 | KubeJS | `2101.7.2-build.381`（2026-11-01） | 配方/标签/小改动用它，少量独有逻辑再进核心 mod |
| KubeJS 依赖 | Rhino / Better Advanced Tooltips | 按 KubeJS 当前依赖页选择 | 它们是 1.21.1 KubeJS 的必需依赖 |
| 共享库 | Architectury API | `13.0.12+neoforge` | 某些 mod 的通用依赖；只有被依赖时再加，不把它当玩法 mod |

**暂不纳入首版**：Create 及其附属、两套科技主线并行、多个地图同时在屏、多个配方查询器、大型魔法 mod（等 GMNH 自己的奇术工业内容定下来再决定兼容对象）。先把核心链路验证小、验证稳定。

## 3. GMNH Core mod 的职责边界

### 建议写入核心 mod

- `stone_kiln` 的真实多方块机器与规则（可先复用 GTCEu 的机器框架/配方体系）；
- GMNH 独有的奇术工业内容、方块、物品与进度；
- 从桌面版迁移的 **星图/切片检视物品**：7×7×7 局部等距检视、X/Y/Z 剖切、只读/显式可编辑开关（先做检视工具；涉及改方块的“工程编辑模式”必须独立权限/物品）；
- JEI 分类、FTB Quests 自定义任务/奖励的接口对接（优先用现有 API；能用 KubeJS/数据完成就不写 Java）；
- 叙事、世界观文本与初始任务入口。

### 不写入核心 mod（交给现有 mod）

- 通用矿物处理、电压等级、机器 GUI/加速/超频的整个 GT 系统；
- ME 存储/合成计划/网络、线缆与总线；
- 配方查询 UI 和配方树；
- 任务编辑器与任务书 UI；
- 地图、路径点、区块认领。

### 3.1 多方块机器与验证约定（2026-12-29 主创确认）

- **主方块必须露在外侧，正面朝外。** 控制器/主方块是玩家检查运行状态的入口。有正面的机器（如炉泪精炼塔）必须把正面放在外露的一侧、朝塔外；不要为了 pattern 对称把正面藏进结构或朝内。做 pattern 与验收时，把“玩家站在外面能看到主方块正面/炉口/运行状态”当硬约束。
- **AI 只做代码层面操作**（改 bug、修启动/加载问题、KubeJS/数据/贴图脚本）并做日志/数值/JSON 冒烟；**多方块搭建/朝向/成型检查、贴图透明/overlay/GUI/动画等视觉多模态、长时间实机游玩尽量交由主创**（对 AI 艰难、对主创容易）。冒烟通过后 AI 只给测试步骤（坐标/命令/观察点/预期），不自己反复用 CUA 截图试错。日志、数值、JSON 等纯文本断言仍由 AI 做。

## 4. 开发环境与工具

### 4.1 必装工具

| 工具 | 用途 |
|---|---|
| JDK 21（Temurin/Adoptium 或本机 JDK 21） | 1.21.1 mod 编译与运行 |
| Git + 远程仓库 | 版本管理；mod/整合包配置分开提交 |
| IntelliJ IDEA Community（或 VS Code + Java 扩展） | 推荐 IDEA 写 NeoForge mod；安装可选 **Minecraft Development** 插件辅助 mixin/资源语法 |
| NeoForge 1.21.1 **MDK / ModDevGradle** | 核心 mod 工程骨架；Gradle wrapper 随项目提交，不依赖全局 Gradle |
| NeoForge 文档/官方工具链 | `runClient`、`runServer`、`runData`（数据生成）、GameTests |
| Prism Launcher（或 Modrinth App） | 建立隔离的测试实例；不要用日常存档试挂 mod |
| packwiz + packwiz-installer-bootstrap | 维护整合包索引/固定版本/分发；只放 manifest 与配置，不把第三方 jar 直接塞进仓库 |
| JEI API / FTB Quests API / FTB Library API | 核心 mod 与现有 UI 的集成入口 |

### 4.2 建议安装的开发插件 / 依赖

- **NeoForge MDK 模板**：`build.gradle` / `settings.gradle` / `gradle.properties` 先由官方模板生成，再改 mod id 为 `gmnh`。
- **ModDevGradle**：NeoForge 的现代构建插件；`runData` 生成 blockstate/model/loot/recipe/tag，减少手写 JSON。
- **Mixin**（NeoForge 自带环境，按需）：仅用于必须的第三方 UI/渲染钩子；尽量用事件/API，不写大范围 coremod。
- **KubeJS + ProbeJS**（可选）：ProbeJS 帮助写脚本时查看 API；若 1.21.1 可用，作为脚本开发辅助，不当运行时必需。
- **FTB Quests 游戏内编辑器**：写任务、奖励、章节；核心 mod 只注册需要用到的物品/实体。
- **packwiz**：`packwiz init/refresh` 维护 modrinth/curseforge 来源、`packwiz-installer-bootstrap` 生成玩家启动器；提交 `pack.toml` 与 index 文件。
- **Spark**：进游戏后 ` /spark profiler` 定位 TPS/帧率问题；配合 `ModernFix` 做基线对比。
- **Blockbench + Pixelorama/Aseprite**（美术阶段）：方块/物品模型与像素贴图；不是首日用。
- **Crafting/AE/GT 的测试存档模板**：开发专用超平坦或固定种子地图，测试机器与配方后复制。

### 4.3 运行时验证清单（开工第一周）

1. 独立 Prism 实例：MC 1.21.1 + 固定 NeoForge 21.1.x + 候选 mod；启动至主菜单并创建新世界。
2. 确认 AE2 终端、JEI 配方、FTB Quests 任务书、JourneyMap 地图、Jade 提示都能打开。
3. 跑通一条 GTCEu Modern 基础矿物处理（或备选 Modern Industrialization 的等价流程），记录耗时/崩溃。
4. 核心 mod 空工程 `runClient` 能加载；写一个测试方块、物品、机器与 JEI 分类。
5. 固定 lockfile（精确文件版本 + hash）并写进 `pack.toml`/依赖清单；不要留“最新版”。
6. 再决定是否加 KubeJS/脚本、世界生成与美术 mod。

## 5. 许可与分发注意

- 不把 Minecraft 客户端/服务端本体放进仓库；玩家需自备正版。
- 第三方 mod 的 jar 是否可再分发各不相同（例如 AE2 明确允许非商业整合包随包分发；GTCEu 是 LGPL；FTB 系列常为 All Rights Reserved）。公开整合包优先用 **packwiz/启动器从官方源下载** 的方式，不把全部 jar 提交进 Git。
- 核心 mod 的源码和许可先定为独立项目（包名 `com.gmnh`），不要混进旧 `game-core`/`game-server`。

## 6. 待主创拍板的三件事

1. **科技骨架**：GTCEu Modern（更接近 GTNH、较重）还是 Modern Industrialization（较轻、先跑通）？
2. **首版是否允许 KubeJS**：允许则配方/数值迭代更快；不允许则全部进 Java mod（更稳但更慢）。
3. **GMNH 独有奇术工业的最小一炉是什么**：先定一个机器/一个仪式/一条任务线的纵切，不要先铺完整科技树。

## 6.1 主创已拍板与 2026-12-22 落地状态

- 科技主线选 **GTCEu Modern**；**允许 KubeJS**；**第一台机器**已落地为 `GMNH 石窑`（低压/高压两个蒸汽机器）。详见 [gmnh-modpack/README.md](../../gmnh-modpack/README.md)。
- 实际测试栈：MC **1.21.1** + NeoForge **21.1.268** + GTCEu Modern **7.0.2** + KubeJS **2101.7.1-build.181** + JEI **19.76.1.484** + AE2 19.2.20、JourneyMap、Jade、FTB Quests 2101.1.42、FTB Library 2101.1.41、FTB Teams 2101.1.11、FTB XMod Compat 21.1.15、Architectury 13.0.12 等共 **16** 个锁定 mod（[mods.lock.json](../../gmnh-modpack/mods.lock.json)）。ModernFix、Spark、世界生成尚未装入。
- 已用 **PCL CE** 的隔离实例 `GMNH-1.21.1` 启动并通过测试：石窑注册为 `gtceu:lp_gmnh_stone_kiln` / `gtceu:hp_gmnh_stone_kiln`，模型/中文名/Jade 信息/GUI 正常；放入 6 铜 + 2 锡并用创造模式储罐供蒸汽，石窑实跑内置 `alloy_smelter` 配方约 20 秒，输出 **8 青铜锭**（3铜+1锡→4青铜×2）。
- 当前石窑第一版 **复用 GTCEu 内置 alloy_smelter 配方类型**。自定义炭化配方已定位到上游 7.0.2 的 `output()` 写入 `ALL_INPUTS` bug（issue #3635）；KubeJS 手动搬输出的 workaround 加载成功但机器 idle，已弃用并改为 **纯 datapack JSON**（[gmnh-modpack/kubejs/data/gmnh/recipe](../../gmnh-modpack/kubejs/data/gmnh/recipe)）。2026-12-22 实测：1 橡木原木→1 木炭配方让石窑 Jade 显示输入/输出/进度并实际产出木炭；另加 G0 的粗法青铜、GMNH 石窑合成、低压蒸汽固体锅炉合成 3 个 JSON 配方，`/recipe give` 可解锁。
- **G0 原初期任务已落地并验证**：第一章“炉火初燃”扩为 **10 个任务**（原木→工作台→熔炉→木炭→石砖→铜锡→粗青铜→GMNH 石窑→低压蒸汽固体锅炉）；日志 `Loaded 2 chapter groups, 1 chapters, 10 quests`。用指令给齐物品后完成链全部通过并弹出“章节已完成”，退出后进度文件持久化；[任务源](../../gmnh-modpack/ftbquests/quests) · [G0 验证记录](../../gmnh-modpack/README.md) · [完成截图](../../gmnh-modpack/screenshots/g0-chapter-complete.png)。**注意 FTB Quests 不在 `/reload` 重读任务，需退出世界后替换章节文件再进入。**
- **G1 青铜蒸汽期二次改版：黄铜超压熔炉 + steel 阶段（2026-12-28）**：章节组“第一幕：炉火与铜汽”下 G1“青铜蒸汽期 · 炉泪”扩为 **14 个任务**（低压锅炉点火 checkmark→青铜×16→GTCEu 焦炉→焦炭×32→原始高炉→钢锭×8→黄铜锭×16→高压 GMNH 石窑→高压固体锅炉→黄铜超压熔炉→炉泪粗矿×12→炉泪精炼塔→SC1 神赐金属锭→结业 checkmark），日志 `Loaded 2 chapter groups, 2 chapters, 24 quests`。**钢阶段**：复用 GTCEu 焦炉/原始高炉；用正则移除 18 条内置 `gtceu:primitive_blast_furnace/steel_from_*` 快钢配方，改为 `1 铁锭 + 2 焦炭 → 1 钢锭 240 秒`（煤/木炭 360 秒）；高压石窑/锅炉升级配方改为 4 钢锭 + 4 玻璃 + 低压机器。**黄铜超压熔炉** `gtceu:gmnh_brass_overpressure_furnace`：3×3×3 自绘黄铜超压炉壁（`gmnh:brass_overpressure_casing`，tag `gmnh:brass_furnace_casing`；中心空气、控制器顶面中心），只跑 `electric_furnace` 普通烧制、4 并行；每份烧制各自独立 25% 掷骰额外 1 炉泪粗矿（recipeModifier 内按 parallels 用 GTValues.RNG 逐份判定，成功 n 次追加 n 份必出 Content；4 并行每批 0~4 份，不用会被 ChanceLogic 汇总的 `Content.chance`），主产物与粗矿走两条蒸汽输出总线。炉壁/炉口/塔正面用主创确认的 **brass-v1** 黄铜贴图；不覆盖 gtceu: 原版。**2026-12-29** 新增 GMNH 专属黄铜蒸汽输入/输出总线与输入仓（复用原版 part machine 类、同 PartAbility，可混用；与炉壁同一 casing 无缝，转换配方=原版部件+1炉壁）；用 00_gmnh_overlay_tracking.js 的 trackGenerated 让 WorkableOverlays 看到 gmnh overlay。**炉泪精炼塔** `gtceu:hp_gmnh_grace_refining_tower`：高压单方块 + `gmnh:` brass-v1 塔形 overlay（已采纳），独立配方类型 `gtceu:gmnh_grace_refining`（3 输入槽，修掉 mixer 6 槽 UI 偏下）；`12 炉泪粗矿 + 1 钢锭 + 2 焦煤 → 1 SC1，4800 tick / 240 秒，8V/1A`。旧的集渣滤芯/超压炭化流程与 `gmnh:soot_filter` 已删除。**改版前实测**：熔炉结构成型、4 并行烧铜粉 15 秒/批，8 铜粉→+8 铜锭/+2 粗矿、4 铜粉→+4 铜锭/+1 粗矿；精炼塔蒸汽 16B、240 秒跑完并实产 1× SC1 神赐金属锭。**二改后**：2026-12-29 startup 7/7、30797 配方 0 失败；高空黄铜炉壁+3 个黄铜部件+控制器 is_formed=true，输入仓 pump 与输出总线红框 overlay 可见；投料与 3 槽新 UI 仍未重测。坑记录与复现见 [gmnh-modpack/README.md](../../gmnh-modpack/README.md)。
- **2026-12-29 晚二改（朝向 + 十字塔 + tickInputs 修复）**：黄铜超压熔炉改 `RotationState.Y_AXIS`（放置默认 facing=up；H 谓词 `Predicates.states(upState)` 只接受 facing=up；底心 C 纯炉壁）；炉泪精炼塔改 `SteamParallelMultiblockMachine` **十字砖塔**（第1层中心1砖、第2层四边中点=1主方块+3砖、第3层起四边中点全砖到第4层；蒸汽仓恰1、输入/输出总线各≤1；层数2~4=并行2~4；塔砖 `gmnh:grace_tower_brick` 由 bricked_bronze 重映射到黄铜）。修复 7.0.2 SteamParallel 配方 EU 必须写 `tickInputs.eu`（写 `inputs.eu` → `insufficient_out: eu` 永远 IDLE）。quickplay 自动测试：2层/4层 `is_formed=true`、4层 `maxParallels=4`、status=WORKING、duration=4800、48粗矿/4钢/8焦一次扣完（4并行）；未等满240秒。详见 README。
- 已确认的品牌/内容决策：GregMagic 只做元数据 fork、保留 `gtceu` ID；**非商业公开整合包**；血魔法用 **NeoVitae**（MIT，Meteo 坠星，待装）；空间恶魔仅作文本设定。详见 [gregmagic-progression.md](gregmagic-progression.md)。
- 兼容性结论：JEI 最新版需要 NeoForge ≥21.1.238，因此升级到 21.1.268；KubeJS 最新版删除了 GTCEu 7.0.2 仍调用的 `ServerEvents`，因此固定在 2101.7.1-build.181。**不要同时追最新版 KubeJS/JEI 与 GTCEu 7.0.2**。

## 7. 参考来源（2026-12-22 查询）

- [GregTech CEu Modern on Modrinth](https://modrinth.com/mod/gregtechceu-modern) — 1.21.1 NeoForge 构建与依赖
- [Applied Energistics 2 on Modrinth](https://modrinth.com/mod/ae2) — 1.21.1 NeoForge/依赖
- [JEI on Modrinth](https://modrinth.com/mod/jei) — 1.21.1 NeoForge
- [FTB Quests (NeoForge) on CurseForge](https://www.curseforge.com/minecraft/mc-mods/ftb-quests-forge) — 1.21.1 版本与依赖说明
- [JourneyMap on Modrinth](https://modrinth.com/mod/journeymap) — 1.21.1 NeoForge
- [Jade on Modrinth](https://modrinth.com/mod/jade) — 1.21.1 NeoForge
- [KubeJS on Modrinth](https://modrinth.com/mod/kubejs) — 1.21.1 NeoForge
- [NeoForge documentation](https://docs.neoforged.net/) — MDK / 开发文档入口
- [packwiz documentation](https://packwiz.infra.link/) — 整合包索引与分发

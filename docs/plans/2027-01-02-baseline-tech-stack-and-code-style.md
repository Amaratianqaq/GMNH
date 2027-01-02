# 2027-01-02 基线、技术栈、代码风格与验证协定

> 状态：**生效中（active）**。依据 2027-01-02 主创转述的外部复盘建议整理，主创要求「先推送之前的提交，然后修改对应的协定/代码语言风格/技术栈等，更新入 md」。
> 本文件是**当前基线 / 技术栈 / 分层边界 / 代码风格 / 验证门槛 / 优先级**的单一事实来源；与旧日期文档冲突时以本文件 + [AGENTS.md](../../AGENTS.md) 为准。
> 本轮范围：只落协定与文档（加上基线自查）；**自动冒烟脚本、packwiz 分发、G0/G1 完整实机流程验收、机器逻辑迁 Java 是已确认的后续工作，本次未实装，不写成已完成**。
> **2027-01-03 进展**：主创追加确认后，P2 首批已迁入现有 `gmnh-addon` 的 `GmnhMachineRules`（黄铜超压熔炉与炉泪精炼塔的实例并行默认值 + recipe modifier；见 [任务记录](2027-01-03-development-tasks.md)）；自动冒烟 CI、packwiz、G0/G1 完整实机验收、机器注册/pattern 全迁 Java 与长流程验收仍未完成。

## 1. 当前基线（2027-01-02，精确锁定，不追 latest）

| 项 | 固定值 | 位置 / 说明 |
|---|---|---|
| 游戏 | Minecraft Java **1.21.1** | `GMNH-1.21.1` 实例 |
| 加载器 | NeoForge **21.1.268**（Java 21） | 不随 PCL 默认最新版漂移 |
| 科技主线 | GTCEu Modern **`1.21.1-8.0.0-SNAPSHOT+20261231-071633-88f6516`**（`latest-1.21` 快照，jar 精确版本与 SHA-512 已锁） | `gmnh-modpack/mods.lock.json`（slug `gregtechceu-modern`）；上游尚无经本包复验的 8.0 稳定发布前，固定该快照而不是每次拉新；见 §3 升级清单 |
| 魔改脚本 | KubeJS **2101.7.2-build.381** + Rhino **2101.2.8-build.91** | 与 GTCEu 8.0 匹配，固定 |
| 渲染/配置库 | LDLib2 2.2.52、Configuration 3.1.1、MezzConfig 0.7.6 | 由 GTCEu/JEI 依赖带 |
| 地图/任务 | FTB Chunks 2101.1.25、FTB Library 2101.1.41、FTB Quests 2101.1.42、FTB Teams 2101.1.11、FTB XMod Compat 21.1.15、Architectury 13.0.12；JourneyMap 6.0.11、Jade 15.11.0 | `mods.lock.json` |
| 其它第三方 | 共 **21** 个锁定 jar（含 AE2、JEI、GuideME、NeoVitae 等） | 不在仓库提交第三方 jar；来源/哈希见 `mods.lock.json` |
| 第一方 Java 层 | **GMNH Addon 0.1.0**（modId `gmnh_addon`，包 `gmnh.addon`），源码 `gmnh-addon/`，jar `gmnh-modpack/addon/gmnh-addon-0.1.0.jar` | 自研第一方，不计入 `mods.lock.json`；它是 README 原计划的 **GMNH Core** 的当前最小落地，不另起空壳工程 |
| 实例 | `D:\Game\PCL\.minecraft\versions\GMNH-1.21.1\` | 启动约 100–105s；本地实验配置（如 `gtceu.yaml` 的 FTB 集成、`pauseOnLostFocus`）不一定入仓库，换实例要记录重做 |
| 说明 | 2027-01-01 曾是 GTCEu 7.0.2 + KubeJS 2101.7.1-build.181；旧 7.0.2 段落只作历史 | `docs/plans/2026-12-31-gtceu8-migration.md` |

**基线纪律**

- 任何「最新版 / SNAPSHOT 自动追新」都不算可复现基线；升级必须改 `mods.lock.json`（精确文件名 + SHA-512）并按 §3 清单回验。
- 文档、交接、脚本注释里出现的版本号必须与本节一致；历史段落必须显式标「历史 / superseded」，不能与当前事实混写。
- 本轮基线自查：`mods.lock.json` 为 21 个第三方 mod；GTCEu 版本 `1.21.1-8.0.0-SNAPSHOT+20261231-071633-88f6516`；KubeJS `2101.7.2-build.381`；自研 addon 0.1.0。

## 2. 技术栈分层与职责边界（KJS / Java / 数据）

> 原则：**能放数据/脚本的不要写进 Java；不能只停在脚本的稳定逻辑必须进 Java。** 两层是工程分层，不是二选一。

| 层 | 放什么 | 不放什么 / 边界 |
|---|---|---|
| **数据 / JSON**（`kubejs/data`、`kubejs/assets`、FTB Quests NBT/SNBT、标签） | 静态配方（能纯 datapack JSON 的优先）、标签/矿石辞典、模型/贴图/语言、任务书、进度条件 | 不要塞运行时逻辑；不要按单一 mod 物品 id 硬编码，优先 tag |
| **KubeJS**（`kubejs/startup_scripts`、`server_scripts`、`client_scripts`） | 内容快速迭代：物品/方块/材质注册、配方增删改、简单 GUI 事件、兼容胶水、原型验证 | **热路径 / 高频 tick / 扫描循环 / 网络与存档协议 / mixin/AT / 地图 UI 钩子 / 需要确定性性能与迁移的数据** 不放 KJS；不得与 Java 重复实现同一规则 |
| **Java `gmnh-addon`（GMNH Core 的当前形态）** | 稳定机器/规则、自定义 `ProspectorMode`、mixin/AT、客户端渲染/MapIcon、持久数据 `SavedData`、payload 网络、性能敏感算法、KJS 做不到的 API | 不接管通用 GT/地图/任务/存储系统；不把仅内容迭代的数值/配方硬编码进 Java；不写大范围 coremod |
| **packwiz（计划）** | 整合包 index / 固定版本 / 分发（只放 manifest 与配置，第三方 jar 从官方源下载） | 当前还没有 packwiz manifest；`mods.lock.json` 暂时是唯一 lock 事实来源。**不要声称已完成分发改造** |

**现有 Java 层（`gmnh-addon 0.1.0`）职责**

- `MagicOreMode` + `GmnhOreFilter` + 相关 mixin：魔法矿专属探测与普通 ORE 过滤；
- `GmnhMagicTracker` / `GmnhRuneData` / `GmnhRuneOverlay` / payload：魔法矿脉发现、符文解锁持久化、屏幕符文绘制与同步；
- `GmnhOreVeinIcon` / `GmnhMagicVeinIcon` / `GmnhRuneMapIcon` / `LargeMapScreenMixin`：FTB Chunks 自定义矿脉/符文图标与独立图层按钮；
- `GmnhOreVeinFactory`：KJS 建矿脉时绕过 Rhino 重载歧义的最小 Java 入口；
- 这些模块是「稳定逻辑迁 Java」的首批样本；**后续把稳定的黄铜超压熔炉/炉泪精炼塔等规则迁入同一 Java 层**时，按 P2 小步迁移（一次一条规则 + 回归断言），KJS 只保留内容迭代。

**命名说明**：`gmnh_addon` 是当前 modId（jar/实例/存档已使用，短期不强行重命名）；文档里的 `GMNH Core` 指同一个自研 Java 层的目标形态，不另建第二套并行 addon。若未来改 modId 为 `gmnh_core`，必须先给出兼容/迁移方案再改。

## 3. 版本升级复验清单（每次升级 GTCEu / KubeJS / 其它基础库必做）

升级前：

1. 记录当前基线：`mods.lock.json` 中旧 jar 文件名/SHA-512、`git rev-parse HEAD`、可回退的测试存档副本或新测试世界。
2. 阅读上游变更/迁移说明；确认 NeoForge / Java / 依赖版本兼容矩阵；只升**一个**主要库的**一个精确版本**（不要同时追多库 latest）。
3. 更新 `mods.lock.json`（filename/version/sha512）。若新增/移除 mod，更新 modpack README 的锁定表、模块数字与许可说明。

构建/启动冒烟（升级后第一轮小规模回归）：

4. `gmnh-addon/build.ps1` 重新编译通过；核对 `META-INF/accesstransformer.cfg`、mixin 目标类/方法仍存在（日志无 `InvalidInjection`/mixin apply 错误）。
5. 启动最终日志：`Loaded N/N KubeJS startup scripts ... 0 errors and 0 warnings`、client/server 脚本行数 0 errors；无 `Tried to set null recipe type`、无配置 NPE 崩启动。
6. 注册表自检：GTCEu `ore_vein` 定义（当前 `gmnh:*_vein` = 3 条）、物品/方块注册、`Found <n> recipes` 且 0 failed、FTB Quests 章节/任务数加载。
7. 小规模机器/物品回归（不是只进主菜单）：
   - 原版 GT 基础链可用（焦炉/原始高炉/合金炉或当前 G0/G1 使用的 GT 路径）；
   - 自研/魔改重点：黄铜超压熔炉、炉泪精炼塔、GMNH Addon 的魔法探矿仪/符文/FTB 地图至少各做一次启动+最小交互；
   - 存档关键 NBT：`gmnh_star_runes_v2.dat`（unlocked 数组）、玩家 `gmnh_magic_v2`（cells）能读回；旧档不崩。
8. 视觉/长流程由主创验收（GUI 位置、贴图、联机/显示、完整 G0→G1 生存链路）；AI 只给测试步骤，不替代正式验收。
9. 更新文档：迁移/升级记录追加日期 + 旧→新版本 + 证据；若 API 行为改变（例如 GTCEu 8.0 的 `ore_vein` 是 data pack registry、`StandardVeinGenerator` codec bug、`veinedVeinGenerator` 半径），写入踩坑记录与 addon README。
10. 失败时优先回退到旧锁定 jar（不要边改边追），保留日志与崩溃报告，再评估是否改代码适配。

## 4. 代码 / 语言 / 注释风格

### 4.1 Java（`gmnh-addon`）

- 语言级别 **Java 21**；包根 `gmnh.addon`（mixin 子包 `gmnh.addon.mixin`）；类名 `CeilingCase`，方法/字段 `camelCase`，常量 `UPPER_SNAKE_CASE`。
- 4 空格缩进，K&R 大括号；优先显式类型（当前源码不使用 `var` 风格），公共 API 写 Javadoc（中文为主，保留英文技术术语）。
- **注释语言**：中文解释「为什么/踩坑/边界」，类/公共方法用中文 Javadoc；不要写无信息量的「// 设置 X」注释。协议/注册表/资源 ID 用英文 `gmnh:` 命名空间 + `snake_case`。
- Mixin 约束：只钩必要目标，`remap=false` 用于 GTCEu/FTB 等 mod 目标；每个 mixin 文件单一职责，注释写清目标类/方法、注入点、取消/重定向理由；新增 mixin 必须在 README 的「结构/关键实现」表登记并写进冒烟。
- 日志前缀：`[GMNH Addon]`（Java）/`[GMNH]`（KJS）；关键成功路径用 INFO 日志（如注册、解锁、sync），高频路径不刷屏。
- 临时 probe/调试 utility 只能留在实例、用 `zz_gmnh_*` 命名，用完立即删；不得提交到仓库，也不得留在实例（`/reload` 会重跑旧脚本卡服务器线程）。
- 编译用 stub（`src/main/java-stub`）只用于绕过 javac 看不到运行时 AT 的限制，绝不打包；AT 变更必须在 README 与提交信息写明影响。
- 不写大范围 coremod / 万能工具类；性能遵守 AGENTS §8（避免 O(n²)，缓存/索引/集合直查，客户端 icon 按 sync 版本缓存，别每帧 new）。

### 4.2 KubeJS

- 文件名 `gmnh_<feature>.js`（`snake_case`），`server_scripts` / `client_scripts` / `startup_scripts` 分目录。
- 回调顶部 `const $JavaClass = Java.loadClass(...)`；**不要**在模块顶层 `const/let` 声明易与 `/reload` 冲突的变量（`/reload` 复用作用域，重复 `const` 会 redeclaration；需要持久变量时放函数内或用唯一名）。
- 中文注释说明设定/坑；语言文件同时维护 `zh_cn.json` 与 `en_us.json` 的 key（当前 GMNH 物品/矿脉名/地图按钮等都要成对）。
- 静态配方/标签优先 datapack JSON；KJS builder 只用于需要运行时对象/快速迭代的场景；不把稳定逻辑写成超长 KJS（达到「稳定/热路径/要持久化/要测试」门槛就迁 Java 层）。
- 客户端仅做轻量事件（如 GTCEu 图层按钮状态对齐）；不要过早调用会缓存空值的 API（例：`ButtonState.getAllButtons()` 必须等 `Layers.allKeys()` 非空）。

### 4.3 提交 / 文档 / 命名

- Commit 前缀：`feat|fix|tweak|docs|refactor|test`（当前历史多为 `feat(addon):` / `tweak(...)` / `docs: ...`），一次提交一件事；提交信息写清验证证据（启动 10/10、定义=3、泄漏=0 等）。
- 每个功能提交同步更新对应 md（设计/计划/README/CHANGELOG/交接）；旧文档改为 `historical / superseded` 并给新入口链接，不让过期说法继续指导下一轮。
- 生成物（addon jar）与源码/README 的版本号保持一致；构建后核对 build / 整合包 addon / 实例 mods 三处 SHA-256 一致。
- 不提交 `.tmp_ref/`、临时 probe、日志、截图调试稿；`gmnh-addon/build/` 已在 `.gitignore`。

## 5. 验证与自动化冒烟（当前门槛 + 下一步）

### 5.1 每次代码提交前的最低门槛（AI 必做）

- 启动冒烟：KubeJS startup/client/server 脚本加载行 `0 errors and 0 warnings`；addon `initialized` / `client map hooks registered`；无 mixin invalid injection / 缺依赖崩溃。
- 数据静态校验：改到的 JSON 全部可解析（`kubejs/assets/**/lang/*.json`、`kubejs/data/**/recipe/*.json`、FTB Quests 文件）；配方加载 `Found N recipes` 0 failed；必要标签/辞典存在。
- 行为断言（按改动范围）：GTCEu 矿脉定义数（当前 3）、魔法探矿 `ORE-mode magic leak=0`、魔法探矿屏解锁/隐藏日志、`map sync` 登录/解锁、存档 NBT 读回。
- 最终产物核对：`gmnh-addon/build/gmnh-addon-0.1.0.jar`、`gmnh-modpack/addon/…jar`、实例 `mods/…jar` SHA-256 一致。
- 文字测试证据写进提交/文档：命令、日志关键行、已知未覆盖的视觉/长流程项（交主创）。

### 5.2 自动化（已确认要补，当前未实装，不得宣称已有）

- **最小自动冒烟脚本（下一步优先）**：
  1. `python`/PowerShell 脚本校验 `kubejs/assets/**/*.json`、`kubejs/data/**/*.json`、`gmnh-modpack/**/quests` 解析；语言 key 奇偶缺失；
  2. 启动日志断言（脚本加载 0 errors、关键注册行、无致命/ mixin 错误）；
  3. 固定测试世界跑一次性 NBT/数值断言（`gmnh_star_runes_v2.dat`、玩家 `gmnh_magic_v2`、配方数量、物品/方块存在）；
  4. 能复现「锁版本 + 启动即验」，不先做大型 CI。
- **packwiz**：补 `pack.toml` / index，把第三方来源与哈希固定在 manifest，玩家用 packwiz-installer；仓库不提交第三方 jar。当前只有 `mods.lock.json`，不要写成已接入。
- 主创验收项：G0/G1 完整生存链路实机、机器 GUI/贴图/朝向、任务奖励/美术、长时间游玩；AI 给步骤，不代替签字验收。

## 6. 建议的下一步顺序（主创已确认按复盘建议调整）

1. **P0（本次）**：推送既有提交；更新本协定、AGENTS、README 基线/历史标识与代码风格/技术栈文档。
2. **P1**：完成 **G0/G1 完整生存流程实机验证**（原版 GT 路线 + 当前魔改机器/任务奖励/图像），主创确认可玩性；不再先铺 G2/G3/新内容。
3. **P2**：把稳定的机器/规则从 KJS 小步迁入现有 Java 层（`gmnh-addon`，目标名 `gmnh-core`）：
   - **2027-01-03 已完成首批**：`GmnhMachineRules` 承接黄铜超压熔炉（4 并行、每份独立 25% 炉泪粗矿副产）/炉泪精炼塔（层数 2..5→并行 1..4）的 modifier、实例并行默认值、蒸汽 EUt×0.5；03/04 KJS 重复规则已删除。未迁机器注册/pattern/配方数值；机器实际长流程待主创验收，不能据编译通过宣称实机通过。
   - 候选：黄铜超压熔炉、炉泪精炼塔及其部件/规则；每迁一条：先冻结当前行为/断言 → Java 实现 → 启动 + 小规模回归 → 删除重复 KJS → 文档；
   - KJS 只留内容迭代（材质/物品/配方数值/任务调整/兼容胶水）；不要一次重写。
4. **P3**：补最小自动冒烟脚本（§5.2）+ packwiz 分发 manifest；固定 lock + 启动即验。
5. **P4**：再加入 G2/G3 与更多原创内容（含顺序 4 的低产加工链、指示矿苗、T1 月球、坠星），并接收外部反馈后再决定投入；没有外部反馈/验收前不追求 core/add 体量。

## 7. 文档生命周期与清理规则

- 活跃文档：`AGENTS.md`（协作硬约束）、本文件（基线/技术栈/风格）、`gmnh-modpack/README.md`（当前整合包事实，但含历史长记录）、`gmnh-addon/README.md`（addon 实现）、`docs/plans/2027-01-01-session-handoff.md`（最近交接）、`docs/plans/2027-01-01-star-runes-ftbchunks.md` §9（本轮实现）。
- 历史/阶段快照：`docs/plans/modpack-foundation.md`（2026-12-22 选型）、`docs/plans/2026-12-30-*`、`docs/plans/gregmagic-progression.md` 的旧版本段、modpack README 中 7.0.2 / 石窑 / 已删除功能章节。**顶部必须保留日期/状态，当前有效结论以本文件为准**；发现新的过期说法时，在同一功能提交里修正或加历史标注，不让旧内容冒充当前规划。
- 交接文档更新时必须写：当前基线版本、最后启动/冒烟结果、实例同步文件（jar + kubejs 变更）、未完成项与下一步顺序、踩坑（API/版本/临时 probe 清理）。
- 文档说「已完成」只针对于有启动/日志/NBT/数值证据或主创已验收的内容；GUI/长流程/美术未验收时写「待主创实机验收」。

---

**本次变更边界再声明**：本文件是协定与计划更新；`gmnh-addon 0.1.0` 的代码与 jar（含 2027-01-02 的扫描范围 2→3 调整、2027-01-03 的显示修复与 P2 首批规则迁移）已在前序提交中。自动冒烟脚本、packwiz manifest、G0/G1 完整实机验收与 KJS→Java 机器全量迁移尚未实装，后续按 §6 顺序推进。

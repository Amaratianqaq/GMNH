# 更新日志

## 2027-01-02 · GMNH Addon 0.1.0（顺序 1–3 项）

- 新增自研 NeoForge Java addon `gmnh-addon`（`gmnh-modpack/addon/gmnh-addon-0.1.0.jar`）：`MagicOreMode` 魔法金属专属探矿 + 普通 ORE 过滤魔法矿；探矿屏 3×3 矿点按 8 模板连线 → 解锁持久化 → 2.6s 庆祝后消失 → FTB 地图符文标记；普通 GT 矿脉自定义 `GmnhOreVeinIcon`（3×3 中心、最高含量单图标、tooltip 全部矿物）；魔法矿脉独立 `show_magic_veins` 图层与独立地图按钮。
- 修复魔法矿脉注册从未生效：`ore_vein` 迁到 `server_scripts/gmnh_magic_veins.js` 的 `ServerEvents.registry('gtceu:ore_vein', …)`，生成器换 GT 铜/铁同款 `veinedVeinGenerator`（实测覆盖 3×3 区块）。旧 KubeJS 星髓符文 9-bit 逻辑已删除。
- 启动 `10/10 startup / 4/4 client / 4/4 server 0 errors`；`gmnh vein definitions=3`；新区块 24×24 取样 21 条魔法脉；普通 ORE 魔法泄漏 0；实开探矿屏解锁新格符文。详见 [`docs/plans/2027-01-01-star-runes-ftbchunks.md`](docs/plans/2027-01-01-star-runes-ftbchunks.md) §9。
- 调整：魔法探矿仪扫描范围 `ProspectorScannerBehavior(2→3, …)`，屏幕从 5×5 chunk 扩到 7×7 chunk（49 chunk）；符文 overlay 动态按 chunkRadius 适配。
- 未做：低产加工链、地表指示矿苗、T1 月球（`ad_astra:moon`）、坠星。

## 2027-01-02 · 基线、技术栈、代码风格与验证协定（复盘建议落地为文档）

- 新增 [docs/plans/2027-01-02-baseline-tech-stack-and-code-style.md](docs/plans/2027-01-02-baseline-tech-stack-and-code-style.md)：固定精确基线（GTCEu `1.21.1-8.0.0-SNAPSHOT+20261231-071633-88f6516` 快照 + SHA-512、KubeJS 2101.7.2-build.381、第三方 21 个、第一方 `gmnh-addon 0.1.0`）、升级复验清单、数据/JSON→KubeJS→Java 分层与迁移门槛、Java/KJS 代码/注释/日志/提交风格、验证门槛、文档生命周期。
- `AGENTS.md` 追加 2027-01-02 最高优先级协定，并修正参考教材段落里过期的 GTCEu 7.0.2 基线；root README / `gmnh-modpack/README.md` / `docs/plans/modpack-foundation.md` 增加 2027-01-02 基线入口与「历史/已删除（石窑）」标注，清理 7.0.2/8.0 混用与石窑悬挂。
- 路线按复盘建议调整为：P0 基线/协定 → P1 **G0/G1 完整生存流程实机验收** → P2 稳定机器/规则 KJS→Java（`gmnh-addon`/GMNH Core）小步迁移 → P3 最小自动冒烟脚本 + packwiz → P4 再扩 G2/G3 与新内容（顺序 4 的低产链/矿苗/T1 月球/坠星后置）。
- **本次只更新协定与文档**：自动冒烟脚本、packwiz manifest、G0/G1 完整实机验收、机器迁 Java 尚未实装；不再宣称已有 CI/自动测试或 packwiz。

## 未发布 · W 轨（W1.1–W1.3，2026-12-17 收工检查点）

- W1.1：[ADR 0002 世界架构](docs/adr/0002-world-map-architecture.md)（俯视32px瓦片、32×32区块、5×5有限世界、REST权威、离线冻结）。
- W1.2：core `WorldState`/`WorldTile`/`WorldGeometry`/`WorldGenerator`；确定性 seed+坐标生成、出生区块保底资源、100 seeds 可步行接近、跨区块高度/湿度连续。
- W1.3：`SaveGame.world` 兄弟字段，schema **v4**；`LegacySaveV3` 与 `fromV3`；v1/v2/v3 链式迁移补默认世界；`WorldStateValidator` 与 `GameService` 持有并持久化世界；当前 **88** 项测试（core72+server16）。
- **尚无** `GET /api/world`、移动/采集 API、世界 Canvas、真实多方块、容器或怪物；下一步 W1.4。详见 [2026-12-17 交付与交接](docs/handoff/2026-12-17.md)。

## v0.2.0 · 石器纵切（2026-12-17，S1.13）

本版把「荒野手作」从早期框架补成一条可玩的石器—青铜纵切，并完成首轮平衡调参。2D 开放世界地图（W 轨）尚未包含，随后开始。

### 新增

- **石器内容链**：燧石起手与工作台、木/燧石工具、熔炉/研钵、砖/焦炉砖、焦炉木炭+杂酚油联产、煤→焦煤、火把、6 处矿点与矿物探测器。
- **冶炼与铸造**：熔岩燃料、熔融铜/锡/青铜；矿石 1:1 熔化不翻倍；3 熔融铜 + 1 熔融锡 → 4 熔融青铜 → 4 青铜锭；黏土锭模一次性/石质锭模 `reusableInputs` 不消耗；青铜斧头/镐头部件铸件；3×3 焦炉与冶炼炉蓝图元数据（真实摆放仍在 W 轨）。
- **铁工具组**：铁锤/铁锉/铁锯/铁螺丝刀/铁扳手/铁剪（tier 3、128 耐久）及铁板/铁棒/铁齿轮/铁螺丝/铁丝/铁框架的工具条件配方。
- **任务书与引导**：11 个数据驱动任务（6 主线 + 5 可选）、一次性资源奖励、右侧“下一步 · 主线任务”卡、条件进度、领取状态、下一步与新解锁任务提示。
- **平衡模拟**：`StoneAgeBalanceSimulator` 三种策略（积极、放置、偏科），首轮报告与统一时长旋钮；结果见 [S1.12 平衡报告](docs/balance/stone-age-s1.12.md)。

### 变更

- `bronze_age` 更名为「铸出第一炉青铜」，要求 **冶炼炉×1 + 累计青铜锭×4**；旧线 `炭窑/粗炼炉/青铜工坊` 保留并标「旧线」，不再计入收束。
- 新增统一节奏系数 `gearbound.duration-scale-percent`，默认 **550（×5.5）**；基础周期、成本与产出数量不变。实际 `durationMillis` 从 `/api/catalog` 与界面读出。
- 存档升为 **schema v3**，新增 `claimedQuests`；v1/v2 自动迁移到 v3。旧线 ID、已领取旧里程碑与旧工具耐久保留。

### 修复/兼容

- 旧线设备与配方 ID 不删除；旧 v1 旧线存档、v2 带工具/背包存档有迁移回归测试。
- 制作/采矿工具条件、缺工具停手、缺料不扣投入、模具耗尽停机等规则在移动/工具/冶炼测试中固定。
- 旧 `iron_hammer` 测试夹具更名为 `test_iron_hammer`，避免与内置铁锤 ID 冲突。

### 验证

- `.\mvnw.cmd clean package`：**80 项测试通过**，构建成功。
- 无头 Chrome 1440×900 与 1024×768：五页导航、任务书/奖励、旧线标签、冶炼炉/铁工具、时代里程碑与 ×5.5 界面周期读数；无横向溢出、控制台错误 0。
- 详情与回滚：[S1.13 发布与迁移说明](docs/release/s1-13.md)。

### 已知边界

- 2D 世界地图、区块探索、真实多方块摆放/校验、世界容器与怪物生成尚未包含（下一阶段 W 轨）。
- 焦炉/冶炼炉目前是抽象设备 + 蓝图元数据；铁工具组之外的部分旧蒸汽机器仍使用旧线产出的青铜板/齿轮/管。
- 平衡是首轮统一时长调参，成本/产出仍是原型数值。

## v0.1.0 · 框架原型（历史）

Java 21 多模块骨架、原生 Web 面板、确定性放置循环、离线结算、可靠 JSON 存档与蒸汽时代基础产线（木炭/青铜/蒸汽）。旧版本界面截图保存为 v0.2.0 前的预览图。

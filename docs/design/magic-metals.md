# 魔法金属（T0 / T1）——主创已确认设定

> 来源：本工作区会话存档（`session-72df9c51-…` 第一个会话，turn 64 提案 → 同一轮主创回复确认；
> 另两个会话 `session-a45af94b-…`、`session-3d47a795-…` 只是引用该表，没有新修订）。
> 2027-01-01 主创又逐条确认了 ID / 矿脉与产量原则 / 地表指示矿苗 / 命名。
> **本文件只记录已被主创点名确认的内容**；仍未定的放最后「待定」。

## 1. 定义（已确认）

- **魔法金属是一族金属**：不同金属有不同的魔导率、结构强度与用途，**不是**同一个材料的六个纯度等级。
- 命名参考神话/奇幻文学/电影；**尽量避开 Uru、Vibranium、Adamantium 等强 IP 专名**。
- 主创回复原文（turn 64 之后）：
  > 「4，采用，记得为他们绘制粗矿//粉碎含杂矿这种gt里的矿物形态，以及对应锭/板/螺栓/杆等零件；5，可以」

## 2. 六种魔法金属（全部采用）

### T0：地球魔法金属（主世界）

| 金属 | 英文 / 材料 ID | 参考 | 定位 | 建议矿脉分布 | 解锁次序 |
|---|---|---|---|---|---|
| **山铜** | Orichalcum · `gmnh:orichalcum` | 柏拉图《克里提亚斯》中的亚特兰蒂斯金属 | 基础导魔金属，最先用于魔导线和低阶导印 | 主世界普通石层/深板岩，Y -24～48，中等稀有度 | G4 魔能工业化最早解锁 |
| **精金** | Adamant · `gmnh:adamant` | 希腊语 adamas，“不可征服” | 结构金属，抗压、耐温，用于导印底座、屏蔽场骨架 | 主世界深层，Y -48～-8，较稀有 | G4 后期～G5 |
| **秘银** | Mithril · `gmnh:mithril` | 托尔金《魔戒》 | 高效超导魔金属，用于高级线圈、透镜、低损耗导线 | 主世界山地/深层，Y -16～64，极稀有 | G5 后期，作为 T0 的顶点 |

### T1：月球魔法金属（月球，Ad Astra 路线）

| 金属 | 英文 / 材料 ID | 名称来源 | 定位 | 建议矿脉分布 | 解锁次序 |
|---|---|---|---|---|---|
| **月银** | Lunargent · `gmnh:lunargent` | Luna + Argent，“月球银” | T1 基础导魔金属，月面主线导线 | 月海低地/玄武岩平原，数量较多 | 初次登月后第一批 T1 |
| **月金** | Selenaurum · `gmnh:selenaurum` | Selene + Aurum，“月之金” | 高容量魔能储存、月面机器外壳 | 月陆高地，较稀有 | 月球阶段中期 |
| **陨星金** | Astrite · `gmnh:astrite` | 陨击成因，非现实元素名 | T1 顶级导魔金属，用于星髓/月面到地球的转运设备 | 撞击坑/撞击角砾岩附近，极稀有 | 月球阶段末期 |

## 3. 命名 / ID（2027-01-01 主创确认）

- 材料 ID：`gmnh:orichalcum`、`gmnh:adamant`、`gmnh:mithril`、`gmnh:lunargent`、`gmnh:selenaurum`、`gmnh:astrite`（**是**，就用这六个英文名）。
  - ⚠ 实现偏差（2027-01-01 实测）：T0 材质必须挂在 **`gtceu:` 命名空间**（`gtceu:orichalcum` / `gtceu:adamant` / `gtceu:mithril`），否则 GTCEu 的自动粗矿块 `gmnh:raw_*_block` 注册时 NPE 崩启动（unbound value）。显示名仍是 Orichalcum 等；矿脉 id 仍为 `gmnh:<metal>_vein`。
- 矿脉 ID：`gmnh:<metal>_vein` → `gmnh:orichalcum_vein`、`gmnh:adamant_vein`、`gmnh:mithril_vein`、`gmnh:lunargent_vein`、`gmnh:selenaurum_vein`、`gmnh:astrite_vein`（**是**）。
- 中文名用上表写法（**不用**其它备选名）。
- **要加地表指示矿苗**（**是**）；具体 id 实施时定（建议 `gmnh:<metal>_ore_indicator` 一类）。
- 主创追加：六种金属都要有 **GT 式矿物形态 —— 粗矿 / 粉碎含杂矿 等**，以及对应 **锭 / 板 / 螺栓 / 杆** 等零件。

## 4. 分布与产量原则（2027-01-01 主创确认，取代具体数值）

主创原话：

> 「不清楚具体参数含义，但是需要以下原则：分布需要涉及到整个 3*3 区块，但是粗矿和产物比例需要很低，因为大多数魔法金属都是游离态在矿石中，这样产量不会太高，经过一定矿物处理流程后提升产量，但还是比较捉襟见肘，所以后期需要坠星来大量获取」

据此：

- **分布覆盖整个 3×3 区块**：矿脉本体要占据完整的 3×3 chunk（不能只集中在中心一小块）。
- **保持 GT 风格的高密度生成**（2027-01-01 主创补充）：**不**用稀疏矿脉；矿脉照样密、照样大（对照 GT 铜/铁：clusterSize 40–52、density 1.0），**低产完全靠「粗矿和产物的比例低」间接达成**（矿多但每个矿出得极少）。
- 对应实现（2027-01-02 更新）：材质在 `startup_scripts/10_gmnh_magic_metals.js`；三条脉定义在 `server_scripts/gmnh_magic_veins.js`（GTCEu 8.0 的 `ore_vein` 是 data pack registry，必须走 `ServerEvents.registry('gtceu:ore_vein', …)`；旧 startup registry 写法从未生效）。生成器用 GT 铜/铁同款 `veinedVeinGenerator`（`radius = clusterSize/2` 块，覆盖完整 3×3 区块），山铜 weight30/cluster44/density1.0、精金 18/42/1.0、秘银 10/40/1.0；weight 逐级下降保持稀有度梯度。详见 `docs/plans/2027-01-01-star-runes-ftbchunks.md` §9。
- **产量天生很低**：大多数魔法金属以**游离态**存在于矿石中 → 粗矿 / 产物的比例很低，直接挖矿的产量不会高。
- **选矿处理可提升一点，但仍捉襟见肘**：经过一定的矿物处理流程（粉碎/洗矿/离心等）能提升回收，但总量仍偏紧。
- **后期靠「坠星」大量获取**（坠星是后期主要/大量来源；具体形态与阶段待定）。
- 具体 `weight / clusterSize / density / heightRange(Uniform/Triangle)` 数值未由主创指定 → **实施时按以上原则选值，并用新世界采样验证**；不把某一组数字当已确认设定。

## 5. 其余已确认的分布原则（turn 64 随六种金属一并确认）

- **T0 全部用主世界 GTCEu `ore_vein` 注册**，走 GT 矿脉体系（3×3 区块、矿脉整体生成、JEI 矿脉信息），不是普通随机矿块。
- **T1 走 Ad Astra 月球路线**（主创答复「可以」）；月球维度 `ad_astra:moon`。等太空 mod 确定后再注册到月球维度。
- 矿脉参数先对照 GTCEu 的铜/锡/铁脉设置，稀有度按上表逐级下降（具体数值见 §4）。
- **星髓不再作为 T0 地壳矿物**；它属于后续太空科技阶段，等月球/太空流程确定后再定。
- 第一版只做**矿石、粗矿、锭、粉**和对应熔炼/加工基础链；「魔法透镜能看见矿脉」等能力留到 G4。

## 6. 待定（尚未确认，实施/后续再定）

1. 具体矿脉参数（weight / clusterSize / density / heightRange 类型 / 深板岩是否都生成）——按 §4 原则实施时取样确定。
2. 地表指示矿苗的具体 id、方块与生成方式（确认了「要加」，形式待定）。
3. **坠星**的具体机制/阶段/物品形态（后期大量获取的途径）。
4. T1 月球实际注册的时机（等太空 mod 选型确认后）。
5. 「粉碎含杂矿」等中间形态的具体物料名与加工链数值。

## 7. 已废弃的旧提案（勿再引用）

- 会话早期（turn < 64）曾提「单一材料 `gmnh:magic_metal`，主世界深层矿脉（Y -48~+24）」。主创改为「一族金属、T0/T1 分级」后，该单一材料提案**已被取代**，不再作为实现依据。

## 8. 相关

- 星髓符文（8 种 3×3 符文解锁 + FTB Chunks 标记）：`docs/plans/2027-01-01-star-runes-ftbchunks.md`
- 进度/章节总设定：`docs/plans/gregmagic-progression.md`（G4 魔导金属段落）

## 9. 2027-01-02 实现/验证状态

- **材质**：T0 三材质 `gtceu:orichalcum` / `gtceu:adamant` / `gtceu:mithril` 已注册（`.ingot().ore()` + plate/rod/long rod/bolt 等 flags；`startup_scripts/10_gmnh_magic_metals.js` 只保留材质部分）。启动日志 `Loaded 10/10 startup scripts 0 errors`；探针确认 `GTRegistries.MATERIALS` 含 `gtceu:orichalcum`。
- **矿脉定义**：`server_scripts/gmnh_magic_veins.js` 用 `ServerEvents.registry('gtceu:ore_vein', …)` + `veinedVeinGenerator` 注册 `gmnh:orichalcum_vein` / `gmnh:adamant_vein` / `gmnh:mithril_vein`，深板岩层、主世界、Y 范围与 weight/cluster/density 按 §4。最终启动日志 `gmnh vein definitions=3`、三行 `registered magic ore vein … (veined, …)`，服务端加载 0 errors。
- **真实生成**：24×24 全新 chunk 冒烟区域查询 GT `ServerCache.getNearbyVeins` 得 21 条魔法脉，三种金属均出现；逐 chunk 扫描确认多数 3×3 格 9/9 chunk 有矿，格总量从数百到数千块不等（veined 高密度，与铜/铁同源参数）。旧 `StandardVeinGenerator` cluster 40–44 实测只覆盖原点约 2×2 chunk，且 `withMaterial` codec 在 GTCEu 8.0.0-SNAPSHOT 有 NPE，已弃用。
- **探测隔离**：魔法矿只被 `gmnh:arcane_prospector` 的 `MagicOreMode` 扫到；普通 `ProspectorMode.ORE` 已由 addon mixin 过滤（冒烟 `ORE-mode magic leak=0`；普通探矿屏侧栏无三魔法金属），普通矿脉发现缓存/聊天/地图也过滤魔法矿脉。
- **符文/地图**：魔法探矿仪屏幕内 3×3 格连线、9 chunk 解锁、世界存档 `gmnh_star_runes_v2.dat`、FTB 地图符文标记与独立 `show_magic_veins` 图层/按钮已完成；普通 GT 矿脉统一为 3×3 中心、最高含量单一图标、tooltip 列全部矿物。详见 `docs/plans/2027-01-01-star-runes-ftbchunks.md` §9 与 `gmnh-addon/README.md`。
- **仍未做（按主创顺序 4）**：低产加工链（粗矿/粉碎含杂矿 → 锭低比例；选矿略提但仍紧）、地表指示矿苗、T1 月球（`ad_astra:moon`，月银/月金/陨星金）、坠星。矿脉本体仍按“高密度”生成，低产靠后续加工比例实现；当前未注册对应配方/矿苗。

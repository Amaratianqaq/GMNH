> **状态：历史提示（superseded，2027-01-02 标注）。** 本文件是 2027-01-01 开工前的旧交接提示，其中「矿脉未验证 / 星髓符文还是旧版 / 要做 1–4」等描述已被实际进展取代，**不要按此执行**。当前状态、基线、优先级与下一步请看：
> - [docs/plans/2027-01-01-session-handoff.md](2027-01-01-session-handoff.md) §7–§8（最新交接）
> - [docs/plans/2027-01-02-baseline-tech-stack-and-code-style.md](2027-01-02-baseline-tech-stack-and-code-style.md)（精确基线/技术栈/代码风格/验证协定/优先级）
> - [docs/plans/2027-01-01-star-runes-ftbchunks.md](2027-01-01-star-runes-ftbchunks.md) §9（GMNH Addon 0.1.0 实现与冒烟）
> - [AGENTS.md](../../AGENTS.md)（硬约束）

接手 GMNH（仓库 `F:\GMNH`，`main`，最新提交 `1e4f6b1`，已 push）。

**先读这三份文档**（里面有全部细节、踩过的坑和确认过的设定）：
- `docs/plans/2027-01-01-session-handoff.md`（交接总览）
- `docs/plans/2027-01-01-star-runes-ftbchunks.md`（FTB Chunks 矿脉图标 + 星髓符文实现与坑）
- `docs/design/magic-metals.md`（主创确认的魔法金属设定）

**环境**：实例 `D:\Game\PCL\.minecraft\versions\GMNH-1.21.1\`；启动约 100–105s：
`Start-Process cmd.exe -ArgumentList '/c','F:\GMNH\.tmp_ref\quickplay_gmnh.bat' -WindowStyle Hidden`；
杀进程：`Get-Process | Where-Object {$_.ProcessName -match '^javaw?$' -and $_.Id -ne 29064} | Stop-Process -Force`；
日志 `实例\logs\latest.log`（按 gbk 读）。改仓库 `gmnh-modpack\kubejs\...` 后要拷到实例 `kubejs\...` 再重启。
Python：`C:\Users\lenovo\.dsh\dsh-runtimes\dsh-next-primary-runtime\dependencies\python\python.exe`。
CUA 尽量少用（把 `cua.getCapabilities()` 先看；窗口是 java，`displayName==='java'`；`pressKey('m')` 能开地图/探矿屏，`activate()` 常被拒但按键仍生效）。

**已完成 / 当前状态**
- FTB Chunks 2101.1.25 已装（mods.lock 21）。GTCEu 自带 FTB Chunks 矿脉图标已通：靠实例本地 `config/gtceu.yaml` 的 `compat.minimap.toggle.ftbChunksIntegration: true` + `local/gtceu/client-config.snbt` 的 `ore_veins: true`（扁平 group key）。只显示玩家自己发现过的矿脉（per-player 缓存；已删登录全量同步）。图层开关=大地图左侧粗铁按钮（client 脚本已把 ButtonState 状态与 config 对齐）。
- 魔法金属：`startup_scripts/10_gmnh_magic_metals.js` 注册了 T0 三材质 `gtceu:orichalcum/adamant/mithril`（**材质必须 gtceu: 命名空间**，`gmnh:` 会崩启动）和三条主世界矿脉 `gmnh:<metal>_vein`（`gtceu:ore_vein` KJS builder、深板岩层、高密度 cluster 40–44/density 1.0、weight 30/18/10，Y -24..48 / -48..-8 / -16..64）。**矿脉是否真的生成尚未验证**；低产配方、指示矿苗、T1 月球、坠星都未做。
- 魔法探矿仪 `gmnh:arcane_prospector` 已改成 KubeJS `createCustom` → GTCEu `ComponentItem` + `ElectricStats(100000, LV)` + `ProspectorScannerBehavior(2, 8, ProspectorMode.ORE)`；主创已确认右键能打开和 GTCEu 探矿仪同款的 ModularUI 屏幕。
- 星髓符文现在还是**旧版**逻辑：`server_scripts/gmnh_star_runes.js`（9 个 chunk bit 累计 → 解锁 → `gmnh:rune_sync`）+ `client_scripts/gmnh_star_runes_client.js`（MapIconEvent → SimpleMapIcon 符文图标），待按主创新要求重做。

**这一轮要做的（按主创原话要求的顺序，做完一样提交一样并更新文档）**
1. **魔法金属矿脉只能被魔法探矿仪探到**：`ProspectorMode` 构造器包级私有、抽象方法一大堆 → KubeJS 做不了子类；需要写一个小 Java addon 或 mixin：新增 `MagicOreMode extends ProspectorMode<...>`（只匹配 orichalcum/adamant/mithril 的 ore 方块），并让普通 `ORE` 模式过滤掉 magic 材质（现在普通探矿仪也能扫到），再把 09 脚本的模式换成它。
2. **符文屏内 3×3 连线**：在探矿仪屏幕里对完整 3×3 区块的矿脉节点按 8 种模板连线 → 齐全显示完整符文 → 解锁（持久化）→ 解锁后屏幕内符文消失 → FTB 地图上出现符文标记（复用现有 rune_sync/MapIcon 图标）。要取代旧的 9-bit 聊天进度逻辑；注意 `ItemEvents.rightClicked` 可能已被 ComponentItem 的 use 接管。
3. **普通 GT 矿脉显示规整**：3×3 区块正中央、只画「含量最高矿物」一个图标（不是 GTCEu 的 OreVeinIcon 原始样式）、鼠标悬浮列出该 3×3 区域内全部矿物种类 → 需自定义 `MapIcon`（覆写 getPos/getIconScale/draw/addTooltip）。**魔法矿脉的图层开关要与 GT 的 `ore_veins` 分开**（独立层 + 按钮）。
4. 之后：低产加工链（粗矿/粉碎含杂矿 → 锭的低比例；选矿略提但仍紧）、地表指示矿苗、T1 月球（Ad Astra `ad_astra:moon`）、坠星机制。

**重要坑**：Rhino 里 `javaObj === null` 会误判为 true（别写 `if (dim === null) return`）；KubeJS 的 `level.dimension` 属性是 **ResourceLocation** 不是 ResourceKey（要 `ResourceKey.create(Registries.DIMENSION, ...)`）；Java String 用 `.equals(...)`；PowerShell here-string 会插值 `$`（写 JS/PY 文件请用 write 工具）；`ButtonState.getAllButtons()` 不能提前调（会锁死空按钮列表）；`ClientCacheManager.init` 会 clear `oreElements`。
实例本地：`InventoryProfilesNext 2.2.5` 已改名 `.jar.disabled`（启动崩），别贸然恢复；偶发 `FMLConfig … is null` 启动崩溃重试即可。

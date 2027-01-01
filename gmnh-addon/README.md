# gmnh-addon（GMNH Addon 0.1.0）

GMNH 的**自研 NeoForge Java addon**（modId `gmnh_addon`），补上 KubeJS/Rhino 做不了的三件事：

> 2027-01-02 起本模块被定为 README 原计划的 **GMNH Core** 的当前最小形态（暂不重命名 modId）：稳定机器/规则、mixin/AT、持久化/网络、渲染与地图钩子、性能敏感逻辑归这一层；KubeJS 只做内容快速迭代。精确基线、升级复验清单、Java/KJS 代码风格与验证门槛见 [../docs/plans/2027-01-02-baseline-tech-stack-and-code-style.md](../docs/plans/2027-01-02-baseline-tech-stack-and-code-style.md) 与 [../AGENTS.md](../AGENTS.md)。自动冒烟脚本 / packwiz / 稳定机器从 KJS 迁入仍是后续 P2/P3，不在 0.1.0 内宣称完成。

1. **魔法金属专属探矿模式 `MagicOreMode`**
   - 继承 GTCEu `ProspectorMode`，只匹配 `gtceu:orichalcum / adamant / mithril` 的矿石方块。
   - `OreModeScanMixin` 替换普通 `ProspectorMode.ORE` 的 `scan` 实现（同一实例，仍保留 `mode == ProspectorMode.ORE` 的判定），过滤三种魔法金属。
   - `GTClientCacheMixin` + `FTBChunksRendererMixin` 把魔法矿脉挡在普通 `ore_veins` 的发现聊天/缓存/地图之外；普通探矿仪右键矿石、地表岩也看不到魔法矿脉。
   - `09_gmnh_arcane_prospector.js` 的 `ProspectorScannerBehavior` 使用 `MagicOreMode.INSTANCE`。

2. **探矿仪屏幕内的星髓符文**
   - 魔法矿脉占用的 3×3 区块（中心 chunk = 原点 chunk，GT 3 格网格）就是符文格。
   - 探矿屏当前为 7×7 chunk（`ProspectorScannerBehavior(3, 8, …)` → 内部 radius 4；原 5×5），完整包含该 3×3 时，`GmnhRuneOverlay` 在 `ProspectorMapTexture.draw` 末尾画模板连线；节点按已扫描 chunk 逐个点亮，模板节点齐全时显示完整符文。`GmnhRuneOverlay` 按 `chunkRadius` 动态适配，不写死 5×5。
   - 玩家用魔法探矿仪扫完该 3×3 全部 9 个 chunk 且存在魔法矿 → 服务端解锁并写入世界存档 `data/gmnh_star_runes_v2.dat`（`GmnhRuneData`）→ 客户端保留约 2.6 秒完整符文庆祝，之后屏幕内消失。
   - 解锁后经 `GmnhMapSyncPayload` 同步，FTB Chunks 大地图/小地图在该 3×3 中心显示符文图标（`GmnhRuneMapIcon`，复用 `textures/map/rune_0..7.png`）。
   - 8 模板位掩码沿用旧版：186/495/341/471/79/484/463/455；模板由中心 chunk 坐标确定性哈希分配（`RuneTemplates`）。玩家扫描进度存 `ServerPlayer.getPersistentData()` → `gmnh_magic_v2`。
   - 旧 KubeJS 9-bit 聊天进度脚本（`gmnh_star_runes.js` / `gmnh_star_runes_client.js`）已删除。

3. **普通 GT 矿脉规整显示 + 魔法矿脉独立图层**
   - `GmnhOreVeinIcon extends OreVeinIcon`（由 `FTBChunksRendererMixin` 的 `NEW` redirect 替换）：
     - `getPos` = 原点 chunk（3×3 中心）的方块中心，而不是带随机偏移的 `vein.center()`；
     - `getIconScale` = 大地图 `oreIconSize / 8`，小地图 1；
     - `draw` 只画含量最高的矿物（`VeinGenerator.getAllMaterials()` 已按权重降序；取第一个）；
     - `addTooltip` 标题后列出 3×3 矿脉内全部矿物种类（去重）。
   - 魔法金属矿脉由 `MagicOreMode` 扫描发现，按玩家持久化记录；FTB Chunks 单独图层显示：
     - 独立客户端配置 `gmnh_addon-client.toml` 的 `show_magic_veins`；
     - `LargeMapScreenMixin` 在 GTCEu 的 3 个地图按钮下方加一个独立按钮（不注册进 GTCEu `ButtonState`，所以不会和 `ore_veins` 互斥）；
     - `GmnhMagicVeinIcon` 在 3×3 中心画含量最高的魔法金属图标，悬浮列出各金属探测计数；`GmnhRuneMapIcon` 画已解锁符文。
   - 客户端 map 图标列表按同步快照缓存，避免小地图每帧重复创建对象。

## 构建 / 安装

```powershell
# 编译并打包到 gmnh-addon\build\gmnh-addon-0.1.0.jar（需要 JDK 21 javac/jar）
pwsh -File gmnh-addon\build.ps1

# 同时拷贝到整合包 addon 目录和实例 mods 目录
pwsh -File gmnh-addon\build.ps1 -DeployToPack -Install
```

默认路径：实例 `D:\Game\PCL\.minecraft\versions\GMNH-1.21.1`、libraries `D:\Game\PCL\.minecraft\libraries`；
可用 `-Instance` / `-Libs` 覆盖。依赖版本：NeoForge 21.1.268、GTCEu 1.21.1-8.0.0-SNAPSHOT、FTB Chunks 2101.1.25、FTB Library 2101.1.41。
构建脚本会把 GTCEu jar 的 `META-INF/jarjar/*`（ModularUI、Registrate、Configuration）解到 `build/jarjar` 作为编译依赖。
最终 jar 提交在 [`gmnh-modpack/addon/gmnh-addon-0.1.0.jar`](../gmnh-modpack/addon/gmnh-addon-0.1.0.jar)，实例 `mods\gmnh-addon-0.1.0.jar` 由同一文件拷贝而来。它是第一方 addon，**不写入**第三方 `mods.lock.json`（锁文件仍是 21 个第三方 mod）。

## 结构 / 关键实现

| 文件 | 作用 |
|---|---|
| `src/main/java/gmnh/addon/MagicOreMode.java` | 魔法矿探矿模式（只扫三种魔法矿；`getItemIcon`/颜色/序列化/排序提示） |
| `src/main/java/gmnh/addon/GmnhOreFilter.java` | 普通 ORE 的过滤版 scan（仍返回非魔法矿 + blockstate 兜底） |
| `src/main/java/gmnh/addon/GmnhMagicTracker.java` | 服务端扫描进度、解锁、玩家 NBT、聊天提示、网络同步；含 `probeScan` 冒烟辅助 |
| `src/main/java/gmnh/addon/GmnhRuneData.java` | 世界级 `SavedData`（解锁集合） |
| `src/main/java/gmnh/addon/GmnhRuneOverlay.java` | 探矿屏符文连线绘制（部分节点/完整符文/庆祝态） |
| `src/main/java/gmnh/addon/GmnhOreVeinIcon.java` / `GmnhMagicVeinIcon.java` / `GmnhRuneMapIcon.java` | 三类自定义 FTB `MapIcon` |
| `src/main/java/gmnh/addon/GmnhOreVeinFactory.java` | KubeJS 建矿脉时绕过 Rhino 重载歧义的 Java 配置入口 |
| `src/main/java/gmnh/addon/mixin/` | `OreModeScanMixin`、`ProspectorMapHandlerMixin`、`ProspectorMapTextureMixin`、`LargeMapScreenMixin`、`FTBChunksRendererMixin`、`GTClientCacheMixin` |
| `src/main/java-stub/.../ProspectorMode.java` | **仅编译用 stub**，不打包。真实构造器包级私有 |
| `src/main/resources/META-INF/accesstransformer.cfg` | 运行时把 `ProspectorMode(String,int)` 构造器放宽为 public |
| `src/main/resources/gmnh_addon.mixins.json` | 6 个 mixin 配置（client 2 个 + common 4 个） |

### 为什么有 stub + AT

`ProspectorMode` 构造器是包级私有、抽象方法很多，KubeJS 无法在运行时扩展。addon 通过 `META-INF/accesstransformer.cfg` 把构造器放宽为 public；
但 `javac` 不读取运行时 AT，所以 `build.ps1` 先把 `src/main/java-stub` 里同签名、构造器 public 的 `ProspectorMode` 编到 `build/stub-classes`，
并把它放在编译 classpath 最前。**stub 不进入 jar**。依赖的 GTCEu 类方法签名按当前锁定源码核实（`gtceu_8_sources.jar`）。

## 排查记录（2027-01-02）

- **旧矿脉注册从未生效**：GTCEu 8.0 的 `ore_vein` 是 data pack registry，`GTCEuStartupEvents.registry('gtceu:ore_vein', …)` 不触发（startup 0 errors 但注册表 0 条）。正确写法是
  `server_scripts/gmnh_magic_veins.js` 里的 `ServerEvents.registry('gtceu:ore_vein', event => event.create(...))`（KubeJS 的 data pack registry 事件）。改完 `/reload` 不够，需要重启让 registry 重新加载。
- **StandardVeinGenerator.withMaterial 的 codec bug**：8.0.0-SNAPSHOT 的 `CODEC_SEPARATE` 编码会读 `ext.block.get()`，而 `withMaterial` 没填 block supplier → `NullPointerException: ext.block is null`。另外实测 cluster 40–44 的 Standard 生成器只在原点约 2×2 chunk 内成矿。
- **改为 veinedVeinGenerator**（GT 铜/铁同款，8.0 内置矿脉用的就是它）：`radius = clusterSize/2`（块），cluster 42–44 / density 1.0 / richness 同铜铁，实际生成跨满 3×3 区块（冒烟日志 24×24 chunk 区域 21 条魔法脉；多数格 9/9 chunk 有矿）。
- **Rhino 重载歧义**：`veinedVeinGenerator` 的 `oreBlock(Material,int)` / `oreBlock(BlockState,int)` 以及 `VeinBlockDefinition` 构造器在 Rhino 里都报 ambiguous（即使传 Material 或 BlockState）。改由 Java `GmnhOreVeinFactory.configureVeined(g, name)` 设置。
- **普通 ORE 过滤已验证**：冒烟 `GmnhOreFilter.countMagicViaOreMode` 对真实魔法矿 chunk 返回 0；普通探矿屏侧栏只列非魔法矿。
- **客户端验证**：获得 `gmnh:arcane_prospector` 后右键打开同款 ModularUI；在刚生成的魔法矿脉中心格打开屏幕 → 自动扫描 25 chunk → 解锁符文日志；已解锁格再次打开屏幕，符文隐藏；FTB 大地图正常打开、左侧新增独立符文按钮、无 addon 报错。
- 测试存档被冒烟写入 21 个已解锁符文 / 27 条玩家已发现魔法脉（都在远区块 300–600 附近）；玩家已传送回出生点附近 `12.5 118 186.5`。

### 需主创实机确认的观感项（AI 不擅长）

- 未解锁 / 刚解锁时屏幕内符文连线、节点、2.6 秒庆祝的视觉效果与大小/颜色；
- 普通矿脉新图标是否在 3×3 正中、只显示含量最高矿物、悬浮列出全部矿物；
- 魔法图层按钮的位置、图标、开/关工具条，以及魔法矿脉/符文标记在小地图与大地图上的观感；
- 长线游玩：新世界找魔法矿脉 → 开屏扫描 → 看到符文 → 解锁 → 地图标记出现的完整体验（当前冒烟用远区块 + 脚本模拟/实开屏幕，非正式新世界开局）。

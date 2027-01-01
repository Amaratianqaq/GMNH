# 2027-01-01 星髓符文地图标记（FTB Chunks）

主创选型：**FTB Chunks**（替换原草稿里「FTB Chunks 或 JourneyMap」的二选一）。

## 1) 装 FTB Chunks
- 新增 `ftb-chunks-neoforge-2101.1.25.jar`（sha512 记入 `gmnh-modpack/mods.lock.json`，slugs 20→21；README mod 数改 21）。
  来源：`https://maven.ftb.dev/releases/dev/ftb/mods/ftb-chunks-neoforge/2101.1.25/...jar`。
- 依赖满足：ftblibrary 2101.1.41 ≥2101.1.41、ftbteams 2101.1.11 ≥2101.1.9、architectury 13.0.12 ≥13.0.11。
- 日志：FTB Chunks 2101.1.25 加载成功；GTCEu 的 `gtceu-ftbchunks.mixins` / NeoVitae claim 检查也接上。
- **GTNH 式矿脉图标是 GTCEu 8.0 自带的 FTB Chunks 集成**（`FTBChunksPlugin` → `MapIconEvent.LARGE_MAP/MINIMAP` → `OreVeinIcon`）；
  装上 FTB Chunks 后，用 GTCEu 探矿器扫描矿脉即会在 FTB Chunks 地图出现矿脉图标（layer `ore_veins`）。

## 2) 星髓符文（GMNH 侧）实现
- `startup_scripts/09_gmnh_arcane_prospector.js`：物品 **`gmnh:arcane_prospector` 魔法探矿仪**
  （epic；tooltip「右键：扫描当前区块的星髓符文」；lang zh/en 已加）。**暂无合成配方**（终局内容，先用 `/give` 测）。
- `server_scripts/gmnh_star_runes.js`：
  - 8 个 3×3 模板位掩码（bit=(dz+1)*3+(dx+1)）：十字 186 / 方环 495 / X 341 / 王 471 / 角 79 / 反角 484 / 弓 463 / 二 455。
  - 每世界 8 个符文实例：`new Random(worldSeed + 20270101)` 在出生点周围环形布点（半径 12..23 chunk，带抖动、互不重叠）；
    种子 3335597088561720300 的实例中心 chunk：`(19,0) (12,9) (-2,14) (-11,13) (-14,1) (-15,-12) (0,-13) (11,-9)`。
  - 数据存 `server.persistentData` 的 `gmnh_star_runes` 根：`i0..i7 {cx,cz,mask(9bit),unlocked}`；落在存档 `world/kubejs_persistent_data.nbt`。
  - `ItemEvents.rightClicked` 魔法探矿仪（仅主世界）：取当前区块与实例中心差 `dx,dz∈[-1,1]` → 置对应 bit；
    聊天反馈进度 `星髓符文共鸣：n/9`；`mask==511` → `unlocked=1` + 「✦ <名> 完整苏醒！」；
    解锁后用 `player.sendData('gmnh:rune_sync', tag)` 向全服玩家发已解锁列表（登录时也发一次）。
- `client_scripts/gmnh_star_runes_client.js`：
  - `NetworkEvents.dataReceived('gmnh:rune_sync')` → `gmnhRuneMapIcons=[{id,x,z}]`（只含已解锁）。
  - `MapIconEvent.LARGE_MAP` & `MINIMAP`：`event.add(new SimpleMapIcon(new Vec3(x,64,z), new ImageIcon(gmnh:textures/map/rune_<id>.png)))`。
    中心区块中心坐标 = `cx*16+8, cz*16+8`。
- `assets/gmnh/textures/map/rune_0..7.png`：16×16 金色（255,210,63）3×3 格符文小图（8 个模板）。
- 存储：`kubejs_persistent_data.nbt` 曾在测试中保存过强制解锁的 rune0（mask=511/unlocked=1）。**已删除该文件重 init**（该文件当时只有 gmnh_star_runes 数据），
  重启后同种子同坐标、全部 locked。

## 3) 验证（日志 / CUA）
- 9/9 startup、4/4 client、4/4 server `0 errors`；`[GMNH] star runes initialized (seed …, spawn chunk 0,0)`。
- 强制解锁探针：客户端收到 `gmnh:rune_sync count=1 id0=0`；打开 FTB Chunks 地图 → `MapIconEvent.LARGE_MAP` 触发 →
  我们的 handler `dimOk=true icons=1`、`add icon 0 @312,8`、`tex exists=true isEmpty=false`（无 ERR）。
- 在地图上放大约 (737,282) 处可见一个 ~6px 的十字形小图标（3-4 个灰白小格）——但**颜色偏灰、很淡**，没能确认是否最终视觉效果正确；
  图标尺寸由 FTB Chunks 决定 `s=max(6, tileSize/128*getIconScale)`（getIconScale 默认 1 → 6px）。

## 4) Rhino / API 坑（记录）
- **Java String 与 JS 字符串比较**：`dim.location().toString() !== 'minecraft:overworld'`、`String(x) !== '…'`、`''+x !== '…'` 都会判不等（Rhino 包装对象）；
  用 `resourceLocation.equals(ResourceLocation.parse('minecraft:overworld'))` 才可靠。
- `MapIconEvent` 用 Architectury 的 Consumer loop；KubeJS 里 `$MapIconEvent.LARGE_MAP.register(fn)` 可注册。
- 在 `console.log` 之间出现无法解释的停顿（部分日志缺失）最终通过把维度判断改成 `.equals` + 把条件计算拆成变量解决（见上）。

## 5) 未完成 / 待主创
- 魔法探矿仪暂无合成配方/任务（设定里是终局内容；G4 之后）。
- 符文作用/数值（暂定）。
- 图标在实机上的最终观感（6px 很小、颜色偏灰）；可调 `getIconScale` / 贴图 / 加大亮度。
- 「矿脉节点连成符文」暂未做（目前符文实例在出生点周围环形独立布点，不强制与真实矿脉重合）。

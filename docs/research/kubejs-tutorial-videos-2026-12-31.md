# 参考视频笔记：1029hdjj 的 KubeJS 教程（2026-12-31）

- 来源：B 站 UP 主 [1029hdjj](https://space.bilibili.com/322380958) 的投稿。主页共 7 个视频，主创剔除了与 KubeJS 无关的 1 个，6 个放在 `referrance/`（gitignored）。
- 读取方式：本地视频 → `video_probe` / `video_storyboard` / `video_zoom` + ffmpeg 抽帧看画面。
- 视频**没有字幕轨，本机没配 ASR**：以下内容全是**看幻灯片/屏幕画面**整理的，**没有听口播**；个别 API 拼写/参数按画面辨认，可能有误，以视频原文为准。
- 教程环境（视频内）：MC 1.20.1、Forge 47.4.20、GTCEu 7.3.0、KubeJS GT addon build 16。本仓库是 1.21.1 + GTCEu 7.0.2，API 可能有差异，仅作思路参考。

| # | 标题 | BV | 时长 |
|---|---|---|---|
| 1 | 【kubeJS】如何使用kubeJS创建GT矿脉与矿石类型 | BV1F8SgzTEH3 | 02:12 |
| 2 | 【kubeJS】如何使用kubeJS创建格雷科技单方块机器及配方 | BV18T8E65ESV | 01:25 |
| 3 | 【kubeJS】如何使用kubeJS为格雷科技添加发电机，锅炉，轮机 | BV1WF8668Ea9 | 02:26 |
| 4 | 【kubeJS】如何使用kubeJS制作格雷科技的多方块结构 | BV1ms8V6tEMg | 02:15 |
| 5 | 【kubeJS教程】如何制作出连续材质的方块 | BV1xHTy6HEPw | 02:42 |
| 6 | 多方块结构介绍-超算单元 | BV16ZHB6YEqV | 00:47 |

---

## 1. 创建 GT 矿脉与矿石类型（2:12）

**矿脉（vein）侧**：注册矿脉后逐项设置：

- `vein.weight(100)` —— 数值越大生成概率越高。
- `vein.clusterSize(30)` —— 以矿脉中心为原点，在直径 30 的圆内生成。
- `vein.density(0.35)` —— 区域内每个方块有 0.35 的概率变成矿物。
- `vein.layer("blockium")` —— 绑定到对应的世界生成层（layer 名）。
- `vein.dimensions("minecraft:overworld")`、`vein.biomes("#minecraft:is_overworld")` —— 限制只在哪些维度 / 群系（tag 写法）生成。
- `vein.heightRangeUniform(-20, 30)` / `heightRangeTriangle(min, max)` —— 高度范围；三角形分布越靠中间越多。
- 地表指示物：`surfaceBlock(GTMaterials.Gold)`、`surfaceRock(GTMaterials.get('mythril'))`（自定义材料写法）；配 `.radius(4)`、`.density(0.2)` 之类控制指示物的半径/密度。
- 视频里还演示了自定义矿物的 `block`/`layer`/`weight`/`clusterSize`/`density`/`dimensions`/`biomes`/`heightRange`/`surfaceBlock`… 一整条链式调用。

**世界生成层**：`GTWorldGenLayers`（画面写作 WorldGenLayer 的注册回调）里 `event.create('blockium') { ... }`，设 `targets('#minecraft:stone_ore_replaceables')`（可被替换的方块 tag）、`dimensions('minecraft:overworld')` —— 告诉矿脉“哪里可以生成”。

**矿石类型**：注册时给矿石方块设 `baseModelLocation('minecraft:block/cobblestone')`（方块模型资源路径）、`unificationEnabled(true)`（开启 GT 材料统合，把不同模组的同种材料统一）、`generationCondition(GenerationCondition.hasOreProperty)`（只把带矿石 tag 的方块转成该矿石类型）、`.state(...)` 定义方块状态等。最后进游戏看矿脉的实际生成效果（地图/地下/下界）。

## 2. 单方块机器及配方（1:25）

- 先注册**配方类型**（`GTCEuStartupEvents.registry('gtceu:recipe_type', ...)`）：`event.create('test').category('test')`，以及 `setEUIO('in')`、`setMaxIOSize(1,1,1,1)`、`setSlotOverlay(false, false, GuiTextures.SOLIDIFIER_OVERLAY)`、`setProgressBar(GuiTextures.PROGRESS_BAR_ARROW, FillDirection.LEFT_TO_RIGHT)`、`setSound(GTSoundEntries.COOLING)` 等 UI/IO 配置。
- 再注册**单方块机器**（`GTCEuStartupEvents.registry('gtceu:machine', ...)` `event.create(... , 'simple')`）：机器绑定上一步的 `recipeTypes(...)`、设置 `rotationState(...)`、外观/贴图模型等。
- **配方**：`event.recipes.gtceu.<配方类型>(id)` → `.inputItems(...)`、`.inputFluids('minecraft:water 1000')`、`.outputItems(...)`、`.duration(300)`（tick）、`.EUt(120, 3)`（每 tick 电量, 电流）等；还提了电压等级相关的设置。
- 视频末尾进游戏给机器通电/投料演示。

## 3. 发电机、锅炉、轮机（2:26）

- **发电机**：配方类型 `setEUIO('out')`；多方块 `generator(true)` + `recipeTypes(...)` + `rotationState(RotationState.NON_Y_AXIS)` + `appearanceBlock(...)` + `pattern(...)` + `workableCasingModel(...)`。结构里必须有 `PartAbility.OUTPUT_ENERGY`（`setMaxGlobalLimited(1)`）的仓室。
- EUt 写 **负数** 表示输出电力；视频给了“总输出 = 时间 × 每 tick 输出 × 电流”的换算。
- **锅炉**：视频中段用游戏内 GUI 展示了蒸汽锅炉的温度/蒸汽输出/效率等（是示例机器，不是新的注册写法）。示例显示“最大功率/最大配方等级”等信息。
- **大型轮机**（steam/gas/plasma turbine）：`generator(true)`；`recipeModifier` 用对应的 `LargeTurbineMachine.recipeModifier(machine, recipe)`（还有带“有损超频”的修饰器示例）；转子影响发电。结构 pattern 用 `AAA/ADA/AAA`、`AAA/AEA/AAA`、`AAA/ABA/AAA`，`B` 控制器；`A` casing + `IMPORT_FLUIDS`/`EXPORT_FLUIDS`/`OUTPUT_ENERGY`（各 `setExactLimit(1)`）；`D = PartAbility.ROTOR_HOLDER`（转子仓）；`E = Predicates.any()`。
- 轮机的配方也是和发电机同一套格式；结尾游戏内演示。

## 4. 制作格雷科技的多方块结构（2:15）

- machine 注册里用 `pattern(definition => FactoryBlockPattern.start() ... .build())`；示例：
  - `.aisle('AAA','ADA','AAA')` 等三层；
  - `.where('B', Predicates.controller(Predicates.blocks(definition.get())))` —— 控制器；
  - `.where('A', Predicates.blocks('gtceu:...').or(Predicates.abilities(PartAbility.IMPORT_ITEMS).setPreviewCount(1)).or(...EXPORT_ITEMS).or(...OUTPUT_ENERGY).setMaxGlobalLimited(1))` —— 炉壁可兼作各仓；
  - `.where('C', Predicates.any())` 之类的空位；
  - `.appearanceBlock(GTBlocks.BRONZE_HULL)`；
  - `.workableCasingModel('gtceu:block/casings/solid/machine_casing_bronze_plated_bricks', 'gtceu:block/multiblock/processing_array')` —— 外壳贴图 + 正面 overlay。
- 提醒了 overlay 贴图一般在 `[格雷科技现代版] gtceu-1.20.1-7.3.0\assets\gtceu\textures\block\multiblock` 下（照抄/自绘参考）。
- 之后游戏内演示了搭建、成型、放置仓室等情况。

## 5. 制作连续材质的方块（2:42）

- KubeJS 注册方块：`StartupEvents.registry('block', event => { event.create('kubejs:block') })`（`startup_scripts/block.js`）。
- 在 `kubejs/assets/kubejs/` 下放方块贴图 `block.png`、方块模型 `block.json` 等资源；再用 `block.png.mcmeta` 写 `"connection": "kubejs:block"`（或 `kubejs:block/block`，按画面）启用“连续材质”（相邻方块的贴图会连成一片）。
- 视频里先讲了 16x16 贴图拼 2×2 = 32x32 的接缝概念，再在游戏内演示：单独放是每块各画各的，连起来后蓝红纹理跨方块连续。

## 6. 多方块结构介绍：超算单元（0:47）

- 属于某 GT 系模组（画面标题「多方块机器 · 本期介绍」）的**超算单元**：一台消耗/产出“算力（CWU/t）”的多方块。
- 讲了被动散热（不耗冷却液）与主动散热（要供冷却液）；主动散热示例里给了冷却液消耗与散热值的换算（提到多氯联苯冷却液一类）。
- 算力/散热量由装进去的“计算组件”等决定；每运行一个配方耗时约 1 秒，产出算力。是概念介绍，不是 KubeJS 代码教学。

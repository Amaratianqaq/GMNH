// GMNH · G1 炉泪精炼塔（多方块，2026-12-29 第二次改版：十字砖塔）
//
// 形状（3×3 九宫格坐标，y 向上；最低 2 层、最高 MAX_LAYERS=5 层）：
//   第1层：九宫格中心 1 格炉泪精炼塔砖；
//   第2层：四条边的中点 4 格 = 1 台控制器 + 3 块塔砖（中心与四角空）；
//   第3层起：四条边的中点 4 格全是塔砖，可再叠到第 5 层（aisleRepeatable 0..3）。
//   配合方块：蒸汽输入仓恰好 1 个；蒸汽输入总线、输出总线各最多 1 个（可缺）。
//   → 仓室只能在 T 位，且输入/输出总线各≤1、蒸汽仓恰1，不能全用仓室代替塔砖逃造价。
// 并行：最底层不计并行 = 层数-1（成型 2 层→1 并行；3→2，4→3，最高 5 层→4 并行）。
// 2027-01-03 P2 迁移：layers/并行/recipeModifier/蒸汽 EUt 修正已迁入 Java
// `gmnh.addon.GmnhMachineRules.graceRefiningTowerModifier` 与 `createGraceRefiningTower`；
// 本脚本只保留机器注册、pattern、tooltip、贴图模型等内容部分。
// 朝向：NON_Y_AXIS（只能东西南北，不存在上/下朝向）。H 在 facing 正前方的第2层边中点：
// 控制器正面朝塔外（facing 方向就是外露正面，方便看运行状态）；塔身向控制器背后延伸。
// facing=north 时控制器在北边；facing=south 时控制器在南边，以此类推。
//
// 配方（类型仍在回调内注册）：12 炉泪粗矿 + 1 钢锭 + 2 焦煤 → 1 SC1。
// 蒸汽多方块 modifier 固定 duration×1.5，所以 JSON duration 写 3200（→ 4800 tick = 240 秒）。
// 壳用 gmnh:grace_tower_brick（黄铜砖）；正面 overlay 沿用 brass-v1 的 grace_refining_tower 四态
// (gmnh:block/machines/grace_refining_tower/overlay_front*.png；00_gmnh_overlay_tracking.js 已 track)。
//
// ⚠ GTRecipeTypes 的 Java.loadClass 与 register 只能在 gtceu:machine 回调里执行：脚本加载期
// loadClass 会提前触发 GTRecipeTypes 静态初始化（早于 GTCEu 材料注册），把所有 recipe type 变 null。

StartupEvents.registry('gtceu:machine', event => {
    const $IO = Java.loadClass('com.gregtechceu.gtceu.api.capability.recipe.IO')
    const $GTRegistration = Java.loadClass('com.gregtechceu.gtceu.common.registry.GTRegistration')
    const $RL = Java.loadClass('net.minecraft.resources.ResourceLocation')
    const $Component = Java.loadClass('net.minecraft.network.chat.Component')
    const $MultiblockPatternBuilder = Java.loadClass('com.gregtechceu.gtceu.api.multiblock.pattern.MultiblockPatternBuilder')
    const $Predicates = Java.loadClass('com.gregtechceu.gtceu.api.multiblock.Predicates')
    const $PartAbility = Java.loadClass('com.gregtechceu.gtceu.api.machine.multiblock.PartAbility')
    const $RotationState = Java.loadClass('com.gregtechceu.gtceu.api.data.RotationState')
    const $RelativeDirection = Java.loadClass('com.gregtechceu.gtceu.api.multiblock.util.RelativeDirection')
    const $TagKey = Java.loadClass('net.minecraft.tags.TagKey')
    const $Registries = Java.loadClass('net.minecraft.core.registries.Registries')
    const $GmnhRules = Java.loadClass('gmnh.addon.GmnhMachineRules')

    const MAX_LAYERS = 5
    const brickTag = $TagKey.create($Registries.BLOCK, $RL.parse('gmnh:grace_tower_brick'))

    const graceRefiningType = $GTRegistration.REGISTRATE.recipeType('gmnh_grace_refining', 'gmnh')
        .setMaxIOSize(3, 1, 0, 0)
        .setEUIO($IO.IN)
        .register()

    event.create('gtceu:hp_gmnh_grace_refining_tower', 'multiblock')
        .instanceFactory(info => $GmnhRules.createGraceRefiningTower(info))
        .langValue('炉泪精炼塔')
        .tooltips(
            $Component.literal('§7以炉泪粗矿、钢锭和焦炭提纯一级神赐金属'),
            $Component.literal('§7层数越多，并行越高')
        )
        .rotationState($RotationState.NON_Y_AXIS)
        .recipeType('gmnh_grace_refining')
        .recipeModifier((machine, recipe) => $GmnhRules.graceRefiningTowerModifier(machine, recipe))
        .alwaysTryModifyRecipe(true)
        .pattern(definition => {
            // 防止用仓室替代结构砖逃避造价：输入、输出总线各至多 1 个；
            // 蒸汽输入仓仍 setExactLimit(1)（恰好 1 个）。
            const wall = $Predicates.blockTag(brickTag)
                .or($Predicates.abilities([$PartAbility.STEAM_IMPORT_ITEMS]).setMaxGlobalLimited(1))
                .or($Predicates.abilities([$PartAbility.STEAM_EXPORT_ITEMS]).setMaxGlobalLimited(1))
                .or($Predicates.abilities([$PartAbility.STEAM]).setExactLimit(1))
            // start(charDir, stringDir, aisleDir)：把 aisle 方向设为 UP，
            // 这样 aisleRepeatable 才是竖直叠层（默认 start() 的 aisle 是水平轴）。
            // 每行=沿 FRONT(z)，每字符=沿 LEFT(x)，每个 aisle=一个水平层。
            // 以 facing=north 为例：字符 index→世界 x=1-a；H 在第2层最北（facing 正向）的边中点
            // （正面朝外），整座塔往南（控制器背后）延伸。
            return $MultiblockPatternBuilder.start($RelativeDirection.UP, $RelativeDirection.FRONT, $RelativeDirection.LEFT)
                .slice('   ', ' T ', '   ')              // 第1层：九宫格中心 1 格
                .slice(' T ', 'T T', ' H ')              // 第2层：四边中点；H 在 facing 正向边（正面朝外）
                .sliceRepeatable(0, MAX_LAYERS - 2,      // 第3层起：四边中点皆 T（0~3 层→总 2~5 层）
                    ' T ', 'T T', ' T ')
                .where('T', wall)
                // 2026-12-30 第2项：空位用 any 而非 air —— 允许相邻/错位的多座塔重叠共用塔砖
                // （GTCEu wallshare）。若强制空气，塔中心/四角这些空位会把另一座塔的砖判为冲突。
                .where(' ', $Predicates.any())
                .where('H', $Predicates.controller($Predicates.blocks(definition.getBlock())))
                .build()
        })
        .sidedWorkableCasingModel('gmnh:block/grace_tower_brick', 'gmnh:block/machines/grace_refining_tower')
})

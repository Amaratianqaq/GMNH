// GMNH · G1 炉泪精炼塔（多方块，2026-12-29 第二次改版：十字砖塔）
//
// 形状（3×3 九宫格坐标，y 向上；最低 2 层、最高 MAX_LAYERS=5 层）：
//   第1层：九宫格中心 1 格炉泪精炼塔砖；
//   第2层：四条边的中点 4 格 = 1 台控制器 + 3 块塔砖（中心与四角空）；
//   第3层起：四条边的中点 4 格全是塔砖，可再叠到第 5 层（aisleRepeatable 0..3）。
//   配合方块：蒸汽输入仓恰好 1 个；蒸汽输入总线、输出总线各最多 1 个（可缺）。
//   → 仓室只能在 T 位，且输入/输出总线各≤1、蒸汽仓恰1，不能全用仓室代替塔砖逃造价。
// 并行：最底层不计并行 = 层数-1（成型 2 层→1 并行；3→2，4→3，最高 5 层→4 并行）。由 recipeModifier
// 按每层（塔砖或部件所在的 y 层）动态 setMaxParallels(layers-1)，再调用
// SteamParallelMultiblockMachine.recipeModifier（它在被调用时读 maxParallels 字段）。
// 层数是用当前机器 controllerPos 周围 ±2 格、controller 上下 ±4 格扫
// gmnh:grace_tower_brick 的 tag **或 GTCEu 机器方块（蒸汽仓/总线/控制器）** 所在 y 层数得到的
// （per-machine，不依赖共享 BlockPattern 数组）。不能只数塔砖：第2层若 3 个 T 全放了
// 蒸汽仓+输入总线+输出总线，该层就没有砖，只数砖会把 4 层算成 3 层。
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
    const $GTRecipeTypes = Java.loadClass('com.gregtechceu.gtceu.data.recipe.GTRecipeTypes')
    const $RL = Java.loadClass('net.minecraft.resources.ResourceLocation')
    const $Component = Java.loadClass('net.minecraft.network.chat.Component')
    const $GuiTextures = Java.loadClass('com.gregtechceu.gtceu.api.gui.GuiTextures')
    const $FillDirection = Java.loadClass('com.lowdragmc.lowdraglib.gui.texture.ProgressTexture$FillDirection')
    const $SteamMulti = Java.loadClass('com.gregtechceu.gtceu.common.machine.multiblock.steam.SteamParallelMultiblockMachine')
    const $FactoryBlockPattern = Java.loadClass('com.gregtechceu.gtceu.api.multiblock.FactoryBlockPattern')
    const $Predicates = Java.loadClass('com.gregtechceu.gtceu.api.multiblock.Predicates')
    const $PartAbility = Java.loadClass('com.gregtechceu.gtceu.api.machine.multiblock.PartAbility')
    const $RotationState = Java.loadClass('com.gregtechceu.gtceu.api.machine.RotationState')
    const $RelativeDirection = Java.loadClass('com.gregtechceu.gtceu.api.multiblock.util.RelativeDirection')
    const $TagKey = Java.loadClass('net.minecraft.tags.TagKey')
    const $Registries = Java.loadClass('net.minecraft.core.registries.Registries')
    const $ModifierFunction = Java.loadClass('com.gregtechceu.gtceu.api.recipe.modifier.ModifierFunction')

    // GTCEu 7.0.2 的 SteamEnergyRecipeHandler 用 EnergyStack.EMPTY(0,1) 做 reduce 初值，
    // EnergyStack.sum 会同时相加 voltage 与 amperage → totalEU = voltage×2，蒸汽耗量翻倍
    // （上游 PR #3575“drawing twice as much steam as they should”修的就是它）。
    // 在 SteamParallel modifier 之后把 EUt 再乘 0.5，抵消旧的蒸汽 handler，恢复正确耗汽。
    const HALVE_STEAM_EUT = $ModifierFunction.builder().eutMultiplier(0.5).build()

    const MAX_LAYERS = 5
    const brickTag = $TagKey.create($Registries.BLOCK, $RL.parse('gmnh:grace_tower_brick'))

    const graceRefiningType = $GTRecipeTypes.register('gmnh_grace_refining', 'gmnh')
        .setMaxIOSize(3, 1, 0, 0)
        .setEUIO($IO.IN)
        .setProgressBar($GuiTextures.PROGRESS_BAR_ARROW, $FillDirection.LEFT_TO_RIGHT)
        .setSteamProgressBar($GuiTextures.PROGRESS_BAR_ARROW_STEAM, $FillDirection.LEFT_TO_RIGHT)

    function countTowerLayers(machine) {
        if (!machine.isFormed()) return 1
        const state = machine.getMultiblockState()
        const level = state.getWorld()
        const pos = state.controllerPos
        let layers = 0
        for (let dy = -MAX_LAYERS; dy <= MAX_LAYERS; dy++) {
            let found = false
            for (let dx = -2; dx <= 2 && !found; dx++) {
                for (let dz = -2; dz <= 2 && !found; dz++) {
                    var bp = pos.offset(dx, dy, dz)
                    // 该层有塔砖或带 BlockEntity 的机器（仓室/总线/控制器，GTCEu 机器都带 BE）
                    // 都算一层。用 getBlockEntity 判断最直接，也不依赖 JS 的 instanceof。
                    if (level.getBlockState(bp).is(brickTag) || level.getBlockEntity(bp) != null) found = true
                }
            }
            if (found) layers++
        }
        return Math.max(1, Math.min(MAX_LAYERS, layers))
    }

    function refineTowerModifier(machine, recipe) {
        const layers = countTowerLayers(machine)
        // 2026-12-30 主创定稿：最底层不计并行；2层→1并行 … 5层→4并行（层数-1，最低1）
        machine.setMaxParallels(Math.max(1, Math.min(MAX_LAYERS - 1, layers - 1)))
        return $SteamMulti.recipeModifier(machine, recipe).andThen(HALVE_STEAM_EUT)
    }

    event.create('gtceu:hp_gmnh_grace_refining_tower', 'multiblock')
        .machine(info => {
            const machine = new $SteamMulti(info)
            machine.setMaxParallels(1)
            return machine
        })
        .langValue('炉泪精炼塔')
        .tooltips(
            $Component.literal('§7十字砖塔：第1层中心砖；第2层四边=1主方块+3砖；第3~5层四边皆砖（最高5层）'),
            $Component.literal('§7并行=层数-1（最底层不计；2层=1并行 … 5层=4并行）'),
            $Component.literal('§7蒸汽输入仓恰好 1 个；蒸汽输入/输出总线各至多 1 个'),
            $Component.literal('§712 炉泪粗矿 + 1 钢锭 + 2 焦煤 → 1 神赐金属锭·SC1，240 秒'),
            $Component.literal('§7只能东西南北；控制器放在边中点时，正面朝外（朝塔外，方便看运行状态）')
        )
        .rotationState($RotationState.NON_Y_AXIS)
        .recipeType(graceRefiningType)
        .recipeModifier((machine, recipe) => refineTowerModifier(machine, recipe), true)
        .pattern(definition => {
            // 防止用仓室替代结构砖逃避造价：输入、输出总线各至多 1 个；
            // 蒸汽输入仓仍 setExactLimit(1)（恰好 1 个）。
            const wall = $Predicates.blockTag(brickTag)
                .or($Predicates.abilities($PartAbility.STEAM_IMPORT_ITEMS).setMaxGlobalLimited(1).setPreviewCount(1))
                .or($Predicates.abilities($PartAbility.STEAM_EXPORT_ITEMS).setMaxGlobalLimited(1).setPreviewCount(1))
                .or($Predicates.abilities($PartAbility.STEAM).setExactLimit(1))
            // start(charDir, stringDir, aisleDir)：把 aisle 方向设为 UP，
            // 这样 aisleRepeatable 才是竖直叠层（默认 start() 的 aisle 是水平轴）。
            // 每行=沿 FRONT(z)，每字符=沿 LEFT(x)，每个 aisle=一个水平层。
            // 以 facing=north 为例：字符 index→世界 x=1-a；H 在第2层最北（facing 正向）的边中点
            // （正面朝外），整座塔往南（控制器背后）延伸。
            return $FactoryBlockPattern.start($RelativeDirection.LEFT, $RelativeDirection.FRONT, $RelativeDirection.UP)
                .aisle('   ', ' T ', '   ')              // 第1层：九宫格中心 1 格
                .aisle(' T ', 'T T', ' H ')              // 第2层：四边中点；H 在 facing 正向边（正面朝外）
                .aisleRepeatable(0, MAX_LAYERS - 2,      // 第3层起：四边中点皆 T（0~3 层→总 2~5 层）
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

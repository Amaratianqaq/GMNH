// GMNH · G1 蒸汽多方块部件（黄铜炉 + 炉泪精炼塔两套外壳）
//
// 黄铜炉部件：gmnh_brass_steam_{input_bus,output_bus,input_hatch}
//   原版 SteamItemBusPartMachine / SteamHatchPartMachine 的行为，PartAbility 相同；
//   casing = gmnh:block/brass_overpressure_casing（与 3×3×3 黄铜炉壁无缝）。
//
// 炉泪塔部件（2026-12-30 新增，第 5 项“纹理兼容”）：
//   gmnh_grace_tower_steam_{input_bus,output_bus,input_hatch}
//   casing = gmnh:block/grace_tower_brick（炉泪精炼塔砖），复用泵/管线 overlay；
//   炉泪塔 pattern 本来就按 PartAbility 匹配，所以这些专用部件可直接放上塔。
//   黄铜版 / 原版蒸汽部件仍可混用。
//
// 2026-12-30（第 1 项修复）：黄铜蒸汽输入仓在多方块 WORKING 时“贴图变透明”。
//   根因链：workableCasingModel 会注册 recipe_logic_status modelProperty →
//   WorkableMultiblockMachine.notifyStatusChanged 给所有 part setRenderState →
//   GTCEu 7.0.2 的 MachineRenderState 用 identity lookup，非 interned 状态会查不到模型
//   （上游 PR #4303 的同一类问题）→ 运行中整块不渲染。
//   这些 part 不需要 active 状态贴图（4 态图本来就相同），所以改用静态 simpleModel：
//   不注册 recipe_logic_status，控制器状态变化不再改 part 的 renderState。
//   模型 JSON 在 kubejs/assets/gmnh/models/block/machines/ ：
//     parent=gtceu:block/machine/template/cube_all/sided，all=外壳贴图，
//     overlay_front=gmnh:block/machines/brass_steam_*/overlay_front
//   物品模型直接 parent 这些静态模型（不再依赖 KJS 自动 block/machine 路径）。
//
// 只在 gtceu:machine 事件回调里 loadClass GTCEu 类（脚本顶层会提前初始化，见 04 注释）。

StartupEvents.registry('gtceu:machine', event => {
    const $IO = Java.loadClass('com.gregtechceu.gtceu.api.capability.recipe.IO')
    const $PartAbility = Java.loadClass('com.gregtechceu.gtceu.api.machine.multiblock.PartAbility')
    const $RotationState = Java.loadClass('com.gregtechceu.gtceu.api.machine.RotationState')
    const $SteamItemBusPartMachine = Java.loadClass('com.gregtechceu.gtceu.common.machine.multiblock.part.SteamItemBusPartMachine')
    const $SteamHatchPartMachine = Java.loadClass('com.gregtechceu.gtceu.common.machine.multiblock.part.SteamHatchPartMachine')
    const $Component = Java.loadClass('net.minecraft.network.chat.Component')
    const $RL = Java.loadClass('net.minecraft.resources.ResourceLocation')
    const $RecipeLogic = Java.loadClass('com.gregtechceu.gtceu.api.machine.trait.RecipeLogic')

    const MODEL_PREFIX = 'gmnh:block/machines/'

    function addPart(name, machineFactory, ability, modelName, lang, tip1, tip2) {
        event.create(name, 'steam')
            .hasLowPressure(false)
            .hasHighPressure(true)
            .machine(machineFactory)
            .definition((isHighPressure, builder) => {
                builder
                    .rotationState($RotationState.ALL)
                    .abilities(ability)
                    .simpleModel($RL.parse(MODEL_PREFIX + modelName))
                    // KJSSteamMachineBuilder 在 definition 前默认调过 workableSteamHullModel，
                    // 自带 recipe_logic_status modelProperty（还会被 status 同步改 renderState）。
                    // 换成静态模型后必须把该属性移掉，part 才不再随控制器 WORKING 切换模型。
                    .removeModelProperty($RecipeLogic.STATUS_PROPERTY)
                    .langValue(lang)
                    .tooltips($Component.literal(tip1), $Component.literal(tip2))
                    .allowCoverOnFront(true)
            })
    }

    const inBus = (info, hp) => new $SteamItemBusPartMachine(info, $IO.IN)
    const outBus = (info, hp) => new $SteamItemBusPartMachine(info, $IO.OUT)
    const steamHatch = (info, hp) => new $SteamHatchPartMachine(info)

    // 黄铜炉外壳（固定静态模型，不再随 controller status 换 model）
    addPart('gmnh_brass_steam_input_bus', inBus, $PartAbility.STEAM_IMPORT_ITEMS,
        'brass_steam_input_bus', '黄铜蒸汽输入总线',
        '§7与黄铜超压炉壁同纹的蒸汽输入总线，4 格物品输入',
        '§7与原版蒸汽总线相同的 PartAbility，可混用')
    addPart('gmnh_brass_steam_output_bus', outBus, $PartAbility.STEAM_EXPORT_ITEMS,
        'brass_steam_output_bus', '黄铜蒸汽输出总线',
        '§7与黄铜超压炉壁同纹的蒸汽输出总线，4 格物品输出',
        '§7与原版蒸汽总线相同的 PartAbility，可混用')
    addPart('gmnh_brass_steam_input_hatch', steamHatch, $PartAbility.STEAM,
        'brass_steam_input_hatch', '黄铜蒸汽输入仓',
        '§7与黄铜超压炉壁同纹的蒸汽输入仓，容量 64000 mB（静态正面，不随运行状态消失）',
        '§7与原版蒸汽输入仓相同的 PartAbility，可混用')

    // 炉泪精炼塔外壳（grace_tower_brick），overlay 沿用 黄铜版泵/管线图
    addPart('gmnh_grace_tower_steam_input_bus', inBus, $PartAbility.STEAM_IMPORT_ITEMS,
        'grace_tower_steam_input_bus', '炉泪精炼塔蒸汽输入总线',
        '§7炉泪精炼塔砖外壳的蒸汽输入总线，4 格物品输入',
        '§7与原版/黄铜蒸汽部件相同 PartAbility，可混用')
    addPart('gmnh_grace_tower_steam_output_bus', outBus, $PartAbility.STEAM_EXPORT_ITEMS,
        'grace_tower_steam_output_bus', '炉泪精炼塔蒸汽输出总线',
        '§7炉泪精炼塔砖外壳的蒸汽输出总线，4 格物品输出',
        '§7与原版/黄铜蒸汽部件相同 PartAbility，可混用')
    addPart('gmnh_grace_tower_steam_input_hatch', steamHatch, $PartAbility.STEAM,
        'grace_tower_steam_input_hatch', '炉泪精炼塔蒸汽输入仓',
        '§7炉泪精炼塔砖外壳的蒸汽输入仓，容量 64000 mB',
        '§7与原版/黄铜蒸汽输入仓相同 PartAbility，可混用')
})

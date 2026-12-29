// GMNH · G1 黄铜蒸汽部件（与黄铜超压炉壁“纹理拼接”的专属版本）
//
// 背景：GTCEu 的 steam_input_bus / steam_output_bus / steam_input_hatch 的 casing
// 用原版 bronze/steel 贴图。直接覆盖它们的模型会改到全部 GTCEu 蒸汽多方块（已撤回，
// 不再做）。这里改为注册 GMNH 专属部件：机器行为直接复用原版 part machine 类，
// 只把外观的 casing 换成 gmnh:block/brass_overpressure_casing，并配自己的 overlay。
// 因此它们和 3×3×3 炉壁是同一张 16×16 贴图、同一网格，相邻时纹理连续。
// 原版 part 类 + 相同 PartAbility => 03 的 pattern 谓词（abilities 匹配）自动兼容，
// 原版蒸汽总线/蒸汽输入仓也仍然可以放进结构（虽然显示原版铜色）。
//
// KubeJS 的 steam builder 的 .machine(...) 返回类型是 MetaMachine，所以可以
// 返回 SteamItemBusPartMachine / SteamHatchPartMachine，而不是 SimpleSteamMachine。
// 外观用 workableCasingModel（不是 workableSteamHullModel）：casing 用 gmnh 炉壁，
// 正面 overlay 在 gmnh:block/machines/<part>/overlay_front*.png。
// 只在 gtceu:machine 事件回调里 loadClass GTCEu 类（脚本顶层会提前初始化，见 04 注释）。

StartupEvents.registry('gtceu:machine', event => {
    const $IO = Java.loadClass('com.gregtechceu.gtceu.api.capability.recipe.IO')
    const $PartAbility = Java.loadClass('com.gregtechceu.gtceu.api.machine.multiblock.PartAbility')
    const $RotationState = Java.loadClass('com.gregtechceu.gtceu.api.machine.RotationState')
    const $SteamItemBusPartMachine = Java.loadClass('com.gregtechceu.gtceu.common.machine.multiblock.part.SteamItemBusPartMachine')
    const $SteamHatchPartMachine = Java.loadClass('com.gregtechceu.gtceu.common.machine.multiblock.part.SteamHatchPartMachine')
    const $Component = Java.loadClass('net.minecraft.network.chat.Component')
    const $RL = Java.loadClass('net.minecraft.resources.ResourceLocation')

    const CASING = 'gmnh:block/brass_overpressure_casing'
    const OVERLAY_PREFIX = 'gmnh:block/machines/'

    // 输入总线：原版 SteamItemBusPartMachine(IO.IN)，PartAbility.STEAM_IMPORT_ITEMS
    event.create('gmnh_brass_steam_input_bus', 'steam')
        .hasLowPressure(false)
        .hasHighPressure(true)
        .machine((info, isHighPressure) => new $SteamItemBusPartMachine(info, $IO.IN))
        .definition((isHighPressure, builder) => {
            builder
                .rotationState($RotationState.ALL)
                .abilities($PartAbility.STEAM_IMPORT_ITEMS)
                .workableCasingModel(CASING, $RL.parse(OVERLAY_PREFIX + 'brass_steam_input_bus'))
                .langValue('黄铜蒸汽输入总线')
                .tooltips(
                    $Component.literal('§7与黄铜炉壁同纹的蒸汽输入总线，4 格物品输入'),
                    $Component.literal('§7与原版蒸汽总线相同的 PartAbility，可混用')
                )
                .allowCoverOnFront(true)
        })

    // 输出总线：原版 SteamItemBusPartMachine(IO.OUT)，PartAbility.STEAM_EXPORT_ITEMS
    event.create('gmnh_brass_steam_output_bus', 'steam')
        .hasLowPressure(false)
        .hasHighPressure(true)
        .machine((info, isHighPressure) => new $SteamItemBusPartMachine(info, $IO.OUT))
        .definition((isHighPressure, builder) => {
            builder
                .rotationState($RotationState.ALL)
                .abilities($PartAbility.STEAM_EXPORT_ITEMS)
                .workableCasingModel(CASING, $RL.parse(OVERLAY_PREFIX + 'brass_steam_output_bus'))
                .langValue('黄铜蒸汽输出总线')
                .tooltips(
                    $Component.literal('§7与黄铜炉壁同纹的蒸汽输出总线，4 格物品输出'),
                    $Component.literal('§7与原版蒸汽总线相同的 PartAbility，可混用')
                )
                .allowCoverOnFront(true)
        })

    // 蒸汽输入仓：原版 SteamHatchPartMachine（64B 蒸汽），PartAbility.STEAM
    event.create('gmnh_brass_steam_input_hatch', 'steam')
        .hasLowPressure(false)
        .hasHighPressure(true)
        .machine((info, isHighPressure) => new $SteamHatchPartMachine(info))
        .definition((isHighPressure, builder) => {
            builder
                .rotationState($RotationState.ALL)
                .abilities($PartAbility.STEAM)
                .workableCasingModel(CASING, $RL.parse(OVERLAY_PREFIX + 'brass_steam_input_hatch'))
                .langValue('黄铜蒸汽输入仓')
                .tooltips(
                    $Component.literal('§7与黄铜炉壁同纹的蒸汽输入仓，容量 64000 mB'),
                    $Component.literal('§7与原版蒸汽输入仓相同的 PartAbility，可混用')
                )
                .allowCoverOnFront(true)
        })
})

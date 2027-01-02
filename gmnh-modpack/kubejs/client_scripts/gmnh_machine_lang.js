// GMNH · machine display names (localization content only).
// Machine registration / patterns / rules moved to gmnh-addon Java; the addon jar cannot ship a
// gtceu lang file without overriding GTCEu's full translations, so KubeJS supplies just these keys.
ClientEvents.lang('zh_cn', event => {
    // 3 参数：命名空间必须给 gtceu，否则 KubeJS 默认写进 minecraft 命名空间，gtceu 机器名查不到。
    event.add('gtceu', 'block.gtceu.gmnh_brass_overpressure_furnace', '黄铜超压熔炉')
    event.add('gtceu', 'block.gtceu.hp_gmnh_grace_refining_tower', '炉泪精炼塔')
    event.add('gtceu', 'block.gtceu.hp_gmnh_brass_steam_input_bus', '黄铜蒸汽输入总线')
    event.add('gtceu', 'block.gtceu.hp_gmnh_brass_steam_output_bus', '黄铜蒸汽输出总线')
    event.add('gtceu', 'block.gtceu.hp_gmnh_brass_steam_input_hatch', '黄铜蒸汽输入仓')
})

ClientEvents.lang('en_us', event => {
    event.add('gtceu', 'block.gtceu.gmnh_brass_overpressure_furnace', 'Brass Overpressure Furnace')
    event.add('gtceu', 'block.gtceu.hp_gmnh_grace_refining_tower', 'Grace Refining Tower')
    event.add('gtceu', 'block.gtceu.hp_gmnh_brass_steam_input_bus', 'Brass Steam Input Bus')
    event.add('gtceu', 'block.gtceu.hp_gmnh_brass_steam_output_bus', 'Brass Steam Output Bus')
    event.add('gtceu', 'block.gtceu.hp_gmnh_brass_steam_input_hatch', 'Brass Steam Input Hatch')
})

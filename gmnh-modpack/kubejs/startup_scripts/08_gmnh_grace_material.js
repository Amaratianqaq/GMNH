// GMNH · 一级神赐金属（GTCEu 材质）
// 之前 SC1 只是 gmnh:grace_ingot_sc1 单物品；这里改为 GTCEu 材质 grace_sc1（显示名 一级神赐金属），
// 由 GT 自动生成 锭/粒/块/板/杆/螺栓/齿轮/熔融态 等系列物品与默认加工配方。
GTCEuStartupEvents.registry('gtceu:material', event => {
    const $MaterialFlags = Java.loadClass('com.gregtechceu.gtceu.api.data.chemical.material.info.MaterialFlags')
    const $MaterialIconSet = Java.loadClass('com.gregtechceu.gtceu.api.data.chemical.material.info.MaterialIconSet')
    const $FluidStorageKeys = Java.loadClass('com.gregtechceu.gtceu.api.fluids.store.FluidStorageKeys')
    const $FluidBuilder = Java.loadClass('com.gregtechceu.gtceu.api.fluids.FluidBuilder')
    const $MaterialFluidState = Java.loadClass('com.gregtechceu.gtceu.api.fluids.MaterialFluidState')

    event.create('gtceu:grace_sc1')
        .langValue('Tier I Grace Metal')
        .ingot()
        .fluid($FluidStorageKeys.MOLTEN, $MaterialFluidState.LIQUID)
        .color(0xFFD23F).secondaryColor(0xB07A1A).iconSet($MaterialIconSet.SHINY)
        .flags(
            $MaterialFlags.GENERATE_PLATE,
            $MaterialFlags.GENERATE_ROD,
            $MaterialFlags.GENERATE_LONG_ROD,
            $MaterialFlags.GENERATE_BOLT_SCREW,
            $MaterialFlags.GENERATE_GEAR,
            $MaterialFlags.GENERATE_SMALL_GEAR
        )
})

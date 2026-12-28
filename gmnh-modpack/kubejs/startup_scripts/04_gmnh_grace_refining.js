// GMNH · G1 炉泪精炼塔
// 只注册高压蒸汽版本（gtceu:hp_gmnh_grace_refining_tower），配方为：
// 12 炉泪粗矿 + 1 钢锭 + 2 焦煤 → 1 SC1 神赐金属锭，240 秒，8 V/1 A（ULV 蒸汽）。
//
// 独立配方类型 gtceu:gmnh_grace_refining（3 个物品输入槽）——之前复用 mixer 的
// 6 输入模板比 SimpleSteamMachine 固定 176×166 背景大，UI 会偏下/溢出。
//
// ⚠ 关键：GTRecipeTypes 的 Java.loadClass 与 register 都只能在 gtceu:machine 注册回调
// 里执行。脚本加载期（20:54 的日志）就 loadClass('GTRecipeTypes') 会提前触发它的静态
// 初始化（早于 GTCEu 材料注册），让所有机器的 recipe type 变 null。以前踩过的
// “脚本顶层 register 崩所有机器”其实是这个初始化时序，而不是 register 方法本身。
//
// 自绘塔形正面 overlay：kubejs/assets/gmnh/textures/block/machines/grace_refining_tower/
// overlay_front{,_active,_emissive,_active_emissive}.png；高压外壳由
// gtceu:block/casings/steam/steel/* 的黄铜覆盖贴图统一。

StartupEvents.registry('gtceu:machine', event => {
    // 必须在回调里 loadClass（此时材料已注册，事件尚未冻结）
    const $IO = Java.loadClass('com.gregtechceu.gtceu.api.capability.recipe.IO')
    const $GTRecipeTypes = Java.loadClass('com.gregtechceu.gtceu.data.recipe.GTRecipeTypes')
    const $RL = Java.loadClass('net.minecraft.resources.ResourceLocation')
    const $Component = Java.loadClass('net.minecraft.network.chat.Component')
    const $GuiTextures = Java.loadClass('com.gregtechceu.gtceu.api.gui.GuiTextures')
    const $FillDirection = Java.loadClass('com.lowdragmc.lowdraglib.gui.texture.ProgressTexture$FillDirection')

    const graceRefiningType = $GTRecipeTypes.register('gmnh_grace_refining', 'gmnh')
        .setMaxIOSize(3, 1, 0, 0)
        .setEUIO($IO.IN)
        .setProgressBar($GuiTextures.PROGRESS_BAR_ARROW, $FillDirection.LEFT_TO_RIGHT)
        .setSteamProgressBar($GuiTextures.PROGRESS_BAR_ARROW_STEAM, $FillDirection.LEFT_TO_RIGHT)

    event.create('gmnh_grace_refining_tower', 'steam')
        .hasLowPressure(false)
        .hasHighPressure(true)
        .definition((isHighPressure, builder) => {
            builder
                .recipeType(graceRefiningType)
                .workableSteamHullModel(true, $RL.parse('gmnh:block/machines/grace_refining_tower'))
                .tooltips(
                    $Component.literal('§712 炉泪粗矿 + 1 钢锭 + 2 焦煤 → 1 神赐金属锭·SC1，240 秒'),
                    $Component.literal('§7高压蒸汽单方块；配方类型：炉泪精炼')
                )
                .langValue('炉泪精炼塔')
        })
})

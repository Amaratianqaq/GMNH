// GMNH · G1 炉泪精炼塔
// 只注册高压蒸汽版本（gtceu:hp_gmnh_grace_refining_tower），配方为：
// 12 炉泪粗矿 + 1 钢锭 + 2 焦煤 → 1 SC1 神赐金属锭，240 秒，8 V/1 A（ULV 蒸汽）。
//
// 独立配方类型 gtceu:gmnh_grace_refining（3 个物品输入槽）——之前复用 mixer 的
// 6 输入模板比 SimpleSteamMachine 固定 176×166 背景大，UI 会偏下/溢出。
// 不能把 GTRecipeTypes.register 放在脚本顶层：那会在 GTCEu 材料注册之前触发
// GTRecipeTypes 的静态初始化，导致所有机器的 recipe type 变 null。放到
// gtceu:machine 注册回调里（此时材料和内置配方类型已初始化、注册表尚未冻结）就正常。
//
// 自绘塔形正面 overlay：kubejs/assets/gmnh/textures/block/machines/grace_refining_tower/
// overlay_front{,_active,_emissive,_active_emissive}.png；高压外壳由
// gtceu:block/casings/steam/steel/* 的黄铜覆盖贴图统一。

const $GraceIO = Java.loadClass('com.gregtechceu.gtceu.api.capability.recipe.IO')
const $GraceRecipeTypes = Java.loadClass('com.gregtechceu.gtceu.data.recipe.GTRecipeTypes')
const $GraceRL = Java.loadClass('net.minecraft.resources.ResourceLocation')
const $GraceComponent = Java.loadClass('net.minecraft.network.chat.Component')
const $GraceGuiTextures = Java.loadClass('com.gregtechceu.gtceu.api.gui.GuiTextures')
const $GraceFillDirection = Java.loadClass('com.lowdragmc.lowdraglib.gui.texture.ProgressTexture$FillDirection')

StartupEvents.registry('gtceu:machine', event => {
    const graceRefiningType = $GraceRecipeTypes.register('gmnh_grace_refining', 'gmnh')
        .setMaxIOSize(3, 1, 0, 0)
        .setEUIO($GraceIO.IN)
        .setProgressBar($GraceGuiTextures.PROGRESS_BAR_ARROW, $GraceFillDirection.LEFT_TO_RIGHT)
        .setSteamProgressBar($GraceGuiTextures.PROGRESS_BAR_ARROW_STEAM, $GraceFillDirection.LEFT_TO_RIGHT)

    event.create('gmnh_grace_refining_tower', 'steam')
        .hasLowPressure(false)
        .hasHighPressure(true)
        .definition((isHighPressure, builder) => {
            builder
                .recipeType(graceRefiningType)
                .workableSteamHullModel(true, $GraceRL.parse('gmnh:block/machines/grace_refining_tower'))
                .tooltips($GraceComponent.literal('§712 炉泪粗矿 + 1 钢锭 + 2 焦煤 → 1 神赐金属锭·SC1，240 秒'), $GraceComponent.literal('§7高压蒸汽单方块；配方类型：炉泪精炼'))
                .langValue('炉泪精炼塔')
        })
})

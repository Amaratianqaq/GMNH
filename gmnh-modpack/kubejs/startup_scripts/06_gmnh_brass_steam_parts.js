// GMNH · G1 蒸汽多方块部件（黄铜）
//
// 黄铜炉部件：gmnh_brass_steam_{input_bus,output_bus,input_hatch}
//   原版 SteamItemBusPartMachine / SteamHatchPartMachine 的行为，PartAbility 相同；
//   默认外壳 = gmnh:block/brass_overpressure_casing（与 3×3×3 黄铜炉壁同纹）。
//
// 2026-12-30 #5 纹理兼容（已纠正）：**不注册任何“炉泪塔专用部件”**。
//   塔在 04 使用 GTCEu 的 sidedWorkableCasingModel：控制器模型的 textureOverrides 带
//   bottom/top/side；原版蒸汽仓/总线（colorOverlaySteamHullModel）与我们的黄铜部件模型都
//   声明 replaceable_textures=["bottom","top","side"]，由 GTCEu 原生渲染机制自动被
//   塔砖 casing 覆写（MachineModel.renderPartOverrides / TextureOverrideModel）。
//   放在黄铜炉里时黄铜模型默认贴图仍是黄铜 casing。一个机制覆盖以后所有同类机器。
//
// 2026-12-30 #1 透明修复：黄铜部件在多方块 WORKING 时“贴图变透明”。
//   根因链：workableCasingModel 会注册 recipe_logic_status modelProperty →
//   WorkableMultiblockMachine.notifyStatusChanged 给所有 part setRenderState →
//   GTCEu 7.0.2 的 MachineRenderState 用 identity lookup，非 interned 状态会查不到模型
//   （上游 PR #4303 的同一类问题）→ 运行中整块不渲染。
//   这些 part 四态图原本相同，所以改静态 simpleModel 并在 definition 里
//   removeModelProperty(RecipeLogic.STATUS_PROPERTY)（KJS steam builder 默认会先加它）。
//   静态模型在 kubejs/assets/gmnh/models/block/machines/brass_steam_*.json ；
//   黄铜壳模板 brass_steam_part.json 是 GTCEu cube_all/sided 的副本，把底面贴图键由 all
//   拆成 bottom/top/side，并声明 replaceable_textures（供塔的 casing 覆写用）。
//
// 2026-12-30 #2 / 2027-01-03：**蒸汽输入仓不可共享**。GTCEu 的
//   MultiblockPartMachine.canShared() 默认 true。现由 Java mixin `SteamHatchSharingMixin`
//   对全部 SteamHatchPartMachine（含原版 gtceu:steam_input_hatch 与黄铜输入仓）返回 false；
//   不再在 KJS 用 Rhino JavaAdapter 造匿名子类，也不再依赖未生效的 postInit supplier 替换。
//   输入/输出总线仍沿用 GTCEu 默认（可共享）；只有蒸汽输入仓禁止共享。
//
// 只在 gtceu:machine 事件回调里 loadClass GTCEu 类（脚本顶层会提前初始化，见 04 注释）。

StartupEvents.registry('gtceu:machine', event => {
    const $IO = Java.loadClass('com.gregtechceu.gtceu.api.capability.recipe.IO')
    const $PartAbility = Java.loadClass('com.gregtechceu.gtceu.api.machine.multiblock.PartAbility')
    const $RotationState = Java.loadClass('com.gregtechceu.gtceu.api.data.RotationState')
    const $SteamItemBusPartMachine = Java.loadClass('com.gregtechceu.gtceu.common.machine.multiblock.part.SteamItemBusPartMachine')
    const $SteamHatchPartMachine = Java.loadClass('com.gregtechceu.gtceu.common.machine.multiblock.part.SteamHatchPartMachine')
    const $Component = Java.loadClass('net.minecraft.network.chat.Component')
    const $RL = Java.loadClass('net.minecraft.resources.ResourceLocation')
    const $RecipeLogic = Java.loadClass('com.gregtechceu.gtceu.api.machine.trait.recipe.RecipeLogic')
    const $GTMachineModelProperties = Java.loadClass('com.gregtechceu.gtceu.api.machine.property.GTMachineModelProperties')
    const $Boolean = Java.loadClass('java.lang.Boolean')

    const MODEL_PREFIX = 'gmnh:block/machines/'

    function addPart(name, machineFactory, ability, modelName, lang, tip1) {
        event.create('gtceu:' + name, 'steam')
            .hasLowPressure(false)
            .hasHighPressure(true)
            .machine(machineFactory)
            .definition((isHighPressure, builder) => {
                builder
                    .rotationState($RotationState.ALL)
                    .abilities(ability)
                    // 不用 .simpleModel（那样 addReplaceableTextures 没地方注册）：
                    // builder.model 的 initializer 里直接拿到 GTCEu 的 MachineModelBuilder，
                    // 除了为所有状态用同一个静态模型，还声明 bottom/top/side 可被多方块 casing 覆写。
                    // 这是 GTCEu 原生“part 跟随控制器外壳贴图”的机制：塔(04) sided casing model
                    // 的 textureOverrides 会匹配这些 replaceable key；放在黄铜炉里则用默认黄铜贴图。
                    .model((ctx, prov, modelBuilder) => {
                        modelBuilder.forAllStatesModels(state => prov.models().getExistingFile($RL.parse(MODEL_PREFIX + modelName)))
                        modelBuilder.addReplaceableTextures('bottom', 'top', 'side')
                    })
                    // 8.0 的 renderState 同步已重做；IS_FORMED 让已成型部件跟随控制器 casing，
                    // 未成型时仍用默认黄铜模型。
                    .modelProperty($GTMachineModelProperties.IS_FORMED, $Boolean.FALSE)
                    // KJSSteamMachineBuilder 在 definition 前默认调过 workableSteamHullModel，
                    // 自带 recipe_logic_status modelProperty（还会被 status 同步改 renderState）。
                    // 换成静态模型后必须把该属性移掉，part 才不再随控制器 WORKING 切换模型。
                    .removeModelProperty($RecipeLogic.STATUS_PROPERTY)
                    .langValue(lang)
                    .tooltips($Component.literal(tip1))
                    .allowCoverOnFront(true)
            })
    }

    const inBus = (info, hp) => new $SteamItemBusPartMachine(info, $IO.IN)
    const outBus = (info, hp) => new $SteamItemBusPartMachine(info, $IO.OUT)
    const steamHatch = (info, hp) => new $SteamHatchPartMachine(info)

    // 黄铜炉外壳（固定静态模型，不再随 controller status 换 model）
    addPart('gmnh_brass_steam_input_bus', inBus, $PartAbility.STEAM_IMPORT_ITEMS,
        'brass_steam_input_bus', '黄铜蒸汽输入总线',
        '§7蒸汽输入总线，4 格物品输入')
    addPart('gmnh_brass_steam_output_bus', outBus, $PartAbility.STEAM_EXPORT_ITEMS,
        'brass_steam_output_bus', '黄铜蒸汽输出总线',
        '§7蒸汽输出总线，4 格物品输出')
    addPart('gmnh_brass_steam_input_hatch', steamHatch, $PartAbility.STEAM,
        'brass_steam_input_hatch', '黄铜蒸汽输入仓',
        '§7蒸汽输入仓，容量 64000 mB')
})

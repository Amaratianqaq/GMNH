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
// 2026-12-30 #2：**蒸汽输入仓不可共享**。GTCEu 的 IMultiPart.canShared() 默认 true。
//   用 Rhino JavaAdapter 生成 SteamHatchPartMachine 的 canShared=false 子类；
//   黄铜蒸汽输入仓用它；postInit 里也把原版 gtceu:steam_input_hatch 的 machineSupplier
//   换掉（GTMachines.STEAM_HATCH.setMachineSupplier）。这样蒸汽仓被一个主方块持有后，
//   其它控制器检查 pattern 时在 BlockPattern 的 canShared 检查处失败
//   （multiblocked.pattern.error.share），不会“蹭”同一个仓。
//   输入/输出总线仍沿用 GTCEu 默认（可共享）；只有“至少一个”的蒸汽输入仓禁止共享。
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

    // KubeJS 没把 Rhino 的 JavaAdapter 注入脚本全局。它的 init 是 caller-sensitive
    // （反射 invoke / setAccessible 都被拒），所以手动准备等价的状态，然后直接调用
    // JavaAdapter 实例的 public execIdCall：
    //   JavaAdapter.init 原本= new JavaAdapter() + new IdFunctionObject(ja,"JavaAdapter",1,"JavaAdapter",1,scope)
    //   + markAsConstructor(null) + exportAsScopeProperty(ctx)
    // 这里不导出脚本全局（IdFunctionObject 作为 JS Function 包装后方法调不到）：
    // 我们只要 create 用的 args = [SuperClass, overridesObject, ctorArgs...]。
    let jaImpl = null
    let jaIdFn = null
    let jaCtx = null
    let jaScope = null
    try {
        let kjsMain = Java.loadClass('dev.latvian.mods.kubejs.KubeJS')
        jaCtx = kjsMain.getStartupScriptManager().contextFactory.enter()
        jaScope = jaCtx.topLevelScope
        let $RhinoJA = Java.loadClass('dev.latvian.mods.rhino.JavaAdapter')
        let $IdFn = Java.loadClass('dev.latvian.mods.rhino.IdFunctionObject')
        jaImpl = new $RhinoJA()
        jaIdFn = new $IdFn(jaImpl, 'JavaAdapter', 1, 'JavaAdapter', 1, jaScope)
        console.log('[GMNH] JavaAdapter execIdCall helper ready')
    } catch (jaInitErr) {
        jaImpl = null
        console.log('[GMNH] WARN JavaAdapter manual setup failed: ' + jaInitErr)
    }

    // Rhino 的 JavaAdapter(SuperClass, overrides, ...ctorArgs) 返回的是**实例**（不是类）。
    // 直接用 jaImpl.execIdCall 创建 SteamHatchPartMachine 的 canShared=false 匿名子类实例。
    function makeExclusiveSteamHatch(info) {
        if (jaImpl != null) {
            try {
                // 直接把这个 IdFunctionObject 当 JS 函数调用（无需 export/markAsConstructor）：
                // Rhino 会用 JS 实参调用 execIdCall → js_createAdapter(SuperClass, overrides, info)。
                // 这样 $SteamHatchPartMachine 以 NativeJavaClass 原样传入，不会被 Object[] 转成 Class。
                // 第4个参数：空 Object[] —— SteamHatchPartMachine 的超构造器是
                // (IMachineBlockEntity, Object... args)，动态 adapter 的构造器签名要显式传 varargs 数组。
                let made = jaIdFn($SteamHatchPartMachine, {
                    canShared: function () { return false }
                }, info, [])
                if (made != null) return made
            } catch (adapterErr) {
                console.log('[GMNH] WARN JavaAdapter SteamHatchPartMachine failed: ' + adapterErr)
            }
        }
        return new $SteamHatchPartMachine(info)
    }

    function addPart(name, machineFactory, ability, modelName, lang, tip1, tip2) {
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
                    // 8.0：7.0.2 的 MachineRenderState identity lookup 坑已修（8.0 重做了 renderState 同步）。
                    // 加回 IS_FORMED modelProperty：成形→取控制器 casing 外观；未成形→默认黄铜模型，随同步实时切换。
                    .modelProperty($GTMachineModelProperties.IS_FORMED, $Boolean.FALSE)
                    // KJSSteamMachineBuilder 在 definition 前默认调过 workableSteamHullModel，
                    // 自带 recipe_logic_status modelProperty（还会被 status 同步改 renderState）。
                    // 换成静态模型后必须把该属性移掉，part 才不再随控制器 WORKING 切换模型。
                    .removeModelProperty($RecipeLogic.STATUS_PROPERTY)
                    // ⚠ 2026-12-31 二次：曾试过加 GTCEu 的 IS_FORMED modelProperty（7.0.2 的
                    // addedToController/removedFromController 只有 renderState 有这个属性时才会
                    // setRenderState → scheduleRenderUpdate）。但 7.0.2 的 MachineRenderState 是
                    // identity lookup（上游 PR #4303 之前的坑）：setValue 后的 state 同步到客户端后
                    // 查不到 modelsByState → 整个部件变透明（和 12-30 recipe_logic_status 同款）。
                    // 所以不能加这个属性。未成形纹理回退改由 client_scripts/gmnh_part_texture_refresh.js
                    // 监听成形状态变化 → part.scheduleRenderUpdate()（blockEvent → 客户端重烘焙）。
                    .langValue(lang)
                    .tooltips($Component.literal(tip1), $Component.literal(tip2))
                    .allowCoverOnFront(true)
            })
    }

    const inBus = (info, hp) => new $SteamItemBusPartMachine(info, $IO.IN)
    const outBus = (info, hp) => new $SteamItemBusPartMachine(info, $IO.OUT)
    const exclusiveSteamHatch = (info, hp) => makeExclusiveSteamHatch(info)

    // 黄铜炉外壳（固定静态模型，不再随 controller status 换 model）
    addPart('gmnh_brass_steam_input_bus', inBus, $PartAbility.STEAM_IMPORT_ITEMS,
        'brass_steam_input_bus', '黄铜蒸汽输入总线',
        '§7与黄铜超压炉壁同纹的蒸汽输入总线，4 格物品输入',
        '§7与原版蒸汽总线相同的 PartAbility，可混用')
    addPart('gmnh_brass_steam_output_bus', outBus, $PartAbility.STEAM_EXPORT_ITEMS,
        'brass_steam_output_bus', '黄铜蒸汽输出总线',
        '§7与黄铜超压炉壁同纹的蒸汽输出总线，4 格物品输出',
        '§7与原版蒸汽总线相同的 PartAbility，可混用')
    addPart('gmnh_brass_steam_input_hatch', exclusiveSteamHatch, $PartAbility.STEAM,
        'brass_steam_input_hatch', '黄铜蒸汽输入仓',
        '§7与黄铜超压炉壁同纹的蒸汽输入仓，容量 64000 mB；不可与他人共用',
        '§7与原版蒸汽输入仓相同的 PartAbility，可混用')
})

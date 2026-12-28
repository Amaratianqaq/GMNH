// GMNH · G1 黄铜超压熔炉（GTCEu 7.0.2 SteamParallelMultiblockMachine）
// 3×3×3 「黄铜超压炉壁」炉体；控制器在顶面中心；壳上可放蒸汽仓、蒸汽入/出口总线。
// 只执行 electric_furnace（普通烧制）配方，不执行 alloy_smelter 合金配方。
//
// 副产物规则（主创确认）：每一份烧制（每个并行配方）独立 25% 概率额外产出 1 份炉泪粗矿。
// 不用 Content.chance 的原因：GTCEu 7.0.2 的 ChanceLogic.OR 会把 chance 按
// parallels × batchParallels 汇总成确定性产出（4 并行 + 25% => 每批必定 1 份，不随机）。
// 这里自己在 recipe modifier 里按 modifiedRecipe.parallels 掷骰，把成功次数作为
// chance == maxChance 的“必出”Content 追加（0 份就不追加）：每批 0~4 份，期望仍是
// parallels × 25%。RecipeRunner 只把 chance < maxChance 的 Content 交给 ChanceLogic，
// 所以这个必出 Content 不会再被并行放大。

const $SteamMulti = Java.loadClass('com.gregtechceu.gtceu.common.machine.multiblock.steam.SteamParallelMultiblockMachine')
const $FactoryBlockPattern = Java.loadClass('com.gregtechceu.gtceu.api.multiblock.FactoryBlockPattern')
const $Predicates = Java.loadClass('com.gregtechceu.gtceu.api.multiblock.Predicates')
const $PartAbility = Java.loadClass('com.gregtechceu.gtceu.api.machine.multiblock.PartAbility')
const $ResourceLocation = Java.loadClass('net.minecraft.resources.ResourceLocation')
const $ItemRecipeCapability = Java.loadClass('com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability')
const $Content = Java.loadClass('com.gregtechceu.gtceu.api.recipe.content.Content')
const $ChanceLogic = Java.loadClass('com.gregtechceu.gtceu.api.recipe.chance.logic.ChanceLogic')
const $GTValues = Java.loadClass('com.gregtechceu.gtceu.api.GTValues')
const $Component = Java.loadClass('net.minecraft.network.chat.Component')
const $TagKey = Java.loadClass('net.minecraft.tags.TagKey')
const $Registries = Java.loadClass('net.minecraft.core.registries.Registries')

const GRACE_BYPRODUCT_CHANCE = 2500 // 10000 为 100%，即每份烧制 25%

function addGraceByproduct(machine, recipe) {
    const base = $SteamMulti.recipeModifier(machine, recipe)
    return base.andThen(modifiedRecipe => {
        if (modifiedRecipe == null) return null
        const itemCap = $ItemRecipeCapability.CAP
        let outputs = modifiedRecipe.outputs.get(itemCap)
        if (outputs == null) {
            outputs = new java.util.ArrayList()
            modifiedRecipe.outputs.put(itemCap, outputs)
        }
        // 每个并行配方单独掷骰；成功多少份就给多少份。
        const rolls = Math.max(1, modifiedRecipe.parallels)
        let bonus = 0
        for (let i = 0; i < rolls; i++) {
            if ($GTValues.RNG.nextInt(10000) < GRACE_BYPRODUCT_CHANCE) bonus++
        }
        if (bonus > 0) {
            // chance == maxChance → 必出、不经过 ChanceLogic 的并行放大。
            const max = $ChanceLogic.getMaxChancedValue()
            const sized = itemCap.of(Item.of('gmnh:raw_grace_ore', bonus))
            outputs.add(new $Content(sized, max, max, 0))
        }
        return modifiedRecipe
    })
}

StartupEvents.registry('gtceu:machine', event => {
    event.create('gtceu:gmnh_brass_overpressure_furnace', 'multiblock')
        // Rhino 的整数字面量会被装箱为 Double，构造函数 varargs 只认 Integer；
        // 直接传 4 会退回配置默认值 8。构造后调用 setMaxParallels(4) 才是可靠的。
        .machine(info => {
            const machine = new $SteamMulti(info)
            machine.setMaxParallels(4)
            return machine
        })
        .langValue('黄铜超压熔炉')
        .tooltips(
            $Component.literal('§7只处理普通烧制配方（electric_furnace）'),
            $Component.literal('§7每份烧制独立 25% 概率额外产出 1 份炉泪粗矿')
        )
        .rotationState(RotationState.NON_Y_AXIS)
        .recipeType('electric_furnace')
        .recipeModifier((machine, recipe) => addGraceByproduct(machine, recipe), true)
        .addOutputLimit($ItemRecipeCapability.CAP, 2)
        .pattern(definition => {
            // 用 block tag 取黄铜炉壁：不依赖方块注册时序；tag 文件在
            // kubejs/data/gmnh/tags/block/brass_furnace_casing.json
            const casingTag = $TagKey.create($Registries.BLOCK, $ResourceLocation.parse('gmnh:brass_furnace_casing'))
            // 7.0.2 的 TraceabilityPredicate 只有 or()，没有 8.x 的 and()。
            // 与 GTCEu 自带 steam_grinder 的 predicates 写法保持一致。
            const casing = $Predicates.blockTag(casingTag)
                .setMinGlobalLimited(12)
                .or($Predicates.abilities($PartAbility.STEAM_IMPORT_ITEMS).setPreviewCount(1))
                .or($Predicates.abilities($PartAbility.STEAM_EXPORT_ITEMS).setPreviewCount(1))
                .or($Predicates.abilities($PartAbility.STEAM).setExactLimit(1))
            return $FactoryBlockPattern.start()
                .aisle('BBB', 'BBB', 'BBB')
                .aisle('BBB', 'B B', 'BHB')
                .aisle('BBB', 'BBB', 'BBB')
                .where('B', casing)
                .where(' ', $Predicates.air())
                .where('H', $Predicates.controller($Predicates.blocks(definition.getBlock())))
                .build()
        })
        .workableCasingModel('gmnh:block/brass_overpressure_casing', 'gmnh:block/machines/brass_overpressure_furnace')
})

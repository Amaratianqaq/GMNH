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
const $MultiblockPatternBuilder = Java.loadClass('com.gregtechceu.gtceu.api.multiblock.pattern.MultiblockPatternBuilder')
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
const $RotationState = Java.loadClass('com.gregtechceu.gtceu.api.data.RotationState')
const $ModifierFunction = Java.loadClass('com.gregtechceu.gtceu.api.recipe.modifier.ModifierFunction')
const $RelativeDirection = Java.loadClass('com.gregtechceu.gtceu.api.multiblock.util.RelativeDirection')
const $GTBlockStateProperties = Java.loadClass('com.gregtechceu.gtceu.api.block.property.GTBlockStateProperties')
const $Direction = Java.loadClass('net.minecraft.core.Direction')

// GTCEu 7.0.2 SteamEnergyRecipeHandler 的 EnergyStack.EMPTY reduce 会多加 1 amperage →
// totalEU×2 → 蒸汽耗量翻倍。SteamParallel modifier 之后把 EUt 再乘 0.5 抵消（同炉泪塔）。
const HALVE_STEAM_EUT = $ModifierFunction.builder().eutMultiplier(0.5).build()

const GRACE_BYPRODUCT_CHANCE = 2500 // 10000 为 100%，即每份烧制 25%

function addGraceByproduct(machine, recipe) {
    const base = $SteamMulti.recipeModifier(machine, recipe)
    return base.andThen(HALVE_STEAM_EUT).andThen(modifiedRecipe => {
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
        .instanceFactory(info => {
            const machine = new $SteamMulti(info)
            machine.setMaxParallels(4)
            return machine
        })
        .langValue('黄铜超压熔炉')
        .tooltips(
            $Component.literal('§7只处理普通烧制配方（electric_furnace）'),
            $Component.literal('§7每份烧制独立 25% 概率额外产出 1 份炉泪粗矿'),
            $Component.literal('§7默认朝上放置；只有朝向 UP 时才成型，炉口就在顶面正中')
        )
        // 改成 Y_AXIS：GTCEu 的 getStateForPlacement 对 Y_AXIS 永远写 facing=UP
        // （不像 ALL 会按玩家朝向给 horizontal）。Y_AXIS 的可选值为 UP/DOWN，默认 UP。
        // “只有 UP 成形”的硬约束在 pattern 里：H 用 Predicates.states(...) 列出所有
        // facing=UP 的 controller BlockState（PredicateStates 做 BlockState 相等判断），
        // facing=DOWN 一个都不包含 → 永远匹配不上。注意 UP 要列全四种 upwards_facing
        // （2026-12-31 二修，见 pattern 内的注释）。
        // 另外把底心 C 设为不可替换成仓室的纯炉壁（多一层防止拿仓室塞满；不影响成型）。
        .rotationState($RotationState.Y_AXIS)
        .recipeType('electric_furnace')
        .recipeModifier((machine, recipe) => addGraceByproduct(machine, recipe))
        .alwaysTryModifyRecipe(true)
        .addOutputLimit($ItemRecipeCapability.CAP, 2)
        .pattern(definition => {
            // 用 block tag 取黄铜炉壁：不依赖方块注册时序；tag 文件在
            // kubejs/data/gmnh/tags/block/brass_furnace_casing.json
            const casingTag = $TagKey.create($Registries.BLOCK, $ResourceLocation.parse('gmnh:brass_furnace_casing'))
            // 7.0.2 的 TraceabilityPredicate 只有 or()，没有 8.x 的 and()。
            // 与 GTCEu 自带 steam_grinder 的 predicates 写法保持一致。
            const casing = $Predicates.blockTag(casingTag)
                .setMinGlobalLimited(12)
                .or($Predicates.abilities([$PartAbility.STEAM_IMPORT_ITEMS]))
                .or($Predicates.abilities([$PartAbility.STEAM_EXPORT_ITEMS]))
                .or($Predicates.abilities([$PartAbility.STEAM]).setExactLimit(1))
            // C = 只能是纯炉壁（不能放任何仓室/总线），位置是底心。
            const plainCasing = $Predicates.blockTag(casingTag)
            // 2026-12-31 二修（四联失败）：之前只用 defaultBlockState() 得到的 upState，
            // 它的 upwards_facing 是默认值 north。但 GTCEu 的 MetaMachineBlock.getStateForPlacement
            // 对 facing=UP 的 Y_AXIS 机器会写 upwards_facing = 玩家放置时朝向
            // （north/south/east/west 四种都可能）。玩家从另一侧放的扩展炉 (21,97,19)/(23,97,19)
            // 就是 facing=up,upwards_facing=south：pattern 的坐标映射已按 upwardsFacing 旋转
            // （south 的映射本身对得上 2×2 四联的摆法），只有 H 的 states(upState) 精确相等比较
            // 拒绝了它们 → 检测器在控制器自身坐标报“只接受：黄铜超压熔炉”。
            // 现在 H 接受所有 facing=UP 的状态（四种 upwards_facing），仍不接受 facing=DOWN。
            const verticalProp = definition.getRotationState().property
            const upwardsProp = $GTBlockStateProperties.UPWARDS_FACING
            const upBase = definition.getBlock().defaultBlockState().setValue(verticalProp, $Direction.UP)
            const upStates = [
                upBase.setValue(upwardsProp, $Direction.NORTH),
                upBase.setValue(upwardsProp, $Direction.SOUTH),
                upBase.setValue(upwardsProp, $Direction.EAST),
                upBase.setValue(upwardsProp, $Direction.WEST)
            ]
            // ⚠ 朝向 UP 的坐标轴（2026-12-31 读存档 + 结构检测日志实测确认）：
            // rotationState(Y_AXIS)+facing=UP 时，GTCEu 的 RelativeDirection 把 pattern 转置了：
            //   aisle 索引 → 世界 Y（竖直层，aisle[0] 在最下面）；每行字符串索引 → 世界 Z；
            //   每行里的字符索引 → 世界 X（翻转 X 的 isFlipped 变体也会被尝试）。
            // 所以朝上的熔炉必须把“竖直的三层”写成三条 aisle：
            //   第 1 条 aisle = 控制器下方 2 格的底层（整面炉壁，中心为纯炉壁 C）
            //   第 2 条 aisle = 控制器下方 1 格的中层（炉壁环，中心是炉腔空位 ' '）
            //   第 3 条 aisle = 控制器所在的顶层（整面炉壁/仓室，中心 H=控制器）
            // 2026-12-30 之前的写法（aisle=BBB / BCB,B B,BHB / BBB）是“每行=竖直层”的
            // 水平朝向写法：换成 UP 后实际要求控制器位于中间层、且在 Z 方向贴边，
            // 与“3×3×3 炉体、控制器在顶面正中”的实机摆法不符 → 任何炉子（包括单独一台）
            // 都 pattern 匹配失败。存档里用户摆的双共用结构 (21,97,21)/(23,97,21) 在
            // 23:31:56 被结构检测工具报第一处错误 (24,96,23) 空气，就是这个错位。
            // 这不是共用/壁共享判定失败（isFormed=false，根本没到 parts 共享那步）。
            return $MultiblockPatternBuilder.start($RelativeDirection.FRONT, $RelativeDirection.UP, $RelativeDirection.LEFT)
                // 底层（控制器 y-2）：整面炉壁；中心 C 只接受纯炉壁（不能放仓室）
                .slice('BBB', 'BCB', 'BBB')
                // 中层（控制器 y-1）：炉壁环，中心 ' ' 为炉腔空位（any，允许被相邻炉占用）
                .slice('BBB', 'B B', 'BBB')
                // 顶层（控制器 y，即控制器所在的顶面正中）：炉壁/仓室，中心 H 是控制器
                .slice('BBB', 'BHB', 'BBB')
                .where('B', casing)
                .where('C', plainCasing)
                // 2026-12-30：空位用 any 而非 air —— 与炉泪塔一样允许相邻炉子重叠共用炉壁
                // （GTCEu wallshare）；强制空气会把另一台的炉壁/控制器判为冲突。
                .where(' ', $Predicates.any())
                .where('H', $Predicates.controller($Predicates.states(upStates[0], upStates[1], upStates[2], upStates[3])))
                .build()
        })
        .workableCasingModel('gmnh:block/brass_overpressure_casing', 'gmnh:block/machines/brass_overpressure_furnace')
})

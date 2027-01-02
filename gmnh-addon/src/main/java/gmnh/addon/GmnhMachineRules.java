package gmnh.addon;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.blockentity.BlockEntityCreationInfo;
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability;
import com.gregtechceu.gtceu.api.multiblock.pattern.BlockPattern;
import com.gregtechceu.gtceu.api.multiblock.pattern.PatternSlice;
import com.gregtechceu.gtceu.api.multiblock.pattern.StructurePattern;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.chance.logic.ChanceLogic;
import com.gregtechceu.gtceu.api.recipe.content.Content;
import com.gregtechceu.gtceu.api.recipe.modifier.ModifierFunction;
import com.gregtechceu.gtceu.common.machine.multiblock.steam.SteamParallelMultiblockMachine;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * GMNH 稳定机器规则（2027-01-03 从 KJS 迁入 Java 的第一批）。
 *
 * <p>迁移原则：只把已经定稿、必须在服务端稳定执行且包含随机/并行计算的规则迁入 Java；
 * KJS 继续保留机器注册、结构 pattern、贴图/模型与数值内容。这里两个规则与迁移前的
 * KubeJS 实现逐行等价，后续回归断言以这些规则为准。</p>
 */
public final class GmnhMachineRules {

    /** 黄铜超压熔炉：4 并行上限（原 KJS instanceFactory 的 setMaxParallels(4)）。 */
    public static final int BRASS_MAX_PARALLELS = 4;
    /** 炉泪精炼塔：最多 5 层，并行 = 层数 - 1（最低 1，最高 4）。 */
    public static final int GRACE_MAX_LAYERS = 5;
    /** 每份烧制独立 25% 触发炉泪粗矿额外产出。 */
    public static final int GRACE_BYPRODUCT_CHANCE = 2500;
    private static final int CHANCE_DENOMINATOR = 10000;
    private static final ModifierFunction HALVE_STEAM_EUT = ModifierFunction.builder().eutMultiplier(0.5).build();
    private static final ResourceLocation RAW_GRACE_ORE = ResourceLocation.fromNamespaceAndPath("gmnh", "raw_grace_ore");

    private GmnhMachineRules() {}

    public static SteamParallelMultiblockMachine createBrassOverpressureFurnace(BlockEntityCreationInfo info) {
        SteamParallelMultiblockMachine machine = new SteamParallelMultiblockMachine(info);
        machine.setMaxParallels(BRASS_MAX_PARALLELS);
        return machine;
    }

    public static SteamParallelMultiblockMachine createGraceRefiningTower(BlockEntityCreationInfo info) {
        SteamParallelMultiblockMachine machine = new SteamParallelMultiblockMachine(info);
        machine.setMaxParallels(1);
        return machine;
    }

    /**
     * 黄铜超压熔炉规则：
     * 1) 调用 GTCEu SteamParallelMultiblockMachine 原生修正（1.5x 时长 / 并行 / EUt 上限）；
     * 2) 抵消旧蒸汽 EUt 翻倍（乘 0.5）；
     * 3) 按 {@code modifiedRecipe.parallels} 每份独立 25% 掷骰，产出 n 份炉泪粗矿。
     *    n 以 chance==maxChance 的必出 Content 追加，避免 ChanceLogic.OR 把概率按并行汇总成确定产出。
     */
    public static ModifierFunction brassOverpressureFurnaceModifier(SteamParallelMultiblockMachine machine, GTRecipe recipe) {
        ModifierFunction base = SteamParallelMultiblockMachine.recipeModifier(machine, recipe);
        return base.andThen(HALVE_STEAM_EUT).andThen(GmnhMachineRules::addGraceByproduct);
    }

    private static GTRecipe addGraceByproduct(GTRecipe modifiedRecipe) {
        if (modifiedRecipe == null) return null;
        ItemRecipeCapability itemCap = ItemRecipeCapability.CAP;
        List<Content> outputs = modifiedRecipe.outputs.get(itemCap);
        if (outputs == null) {
            outputs = new ArrayList<>();
            modifiedRecipe.outputs.put(itemCap, outputs);
        }
        int rolls = Math.max(1, modifiedRecipe.parallels);
        int bonus = 0;
        for (int i = 0; i < rolls; i++) {
            if (GTValues.RNG.nextInt(CHANCE_DENOMINATOR) < GRACE_BYPRODUCT_CHANCE) bonus++;
        }
        if (bonus > 0) {
            Item rawGraceOre = BuiltInRegistries.ITEM.get(RAW_GRACE_ORE);
            int max = ChanceLogic.getMaxChancedValue();
            outputs.add(new Content(itemCap.of(new ItemStack(rawGraceOre, bonus)), max, max));
        }
        return modifiedRecipe;
    }

    /**
     * 炉泪精炼塔规则：先按已成型结构读取可重复层的 actualRepeats 得到层数（2..5），
     * 设 maxParallels = clamp(层数-1, 1, 4)，再走 GTCEu 蒸汽并行修正并抵消旧蒸汽 EUt 翻倍。
     */
    public static ModifierFunction graceRefiningTowerModifier(SteamParallelMultiblockMachine machine, GTRecipe recipe) {
        int layers = countTowerLayers(machine);
        machine.setMaxParallels(Math.max(1, Math.min(GRACE_MAX_LAYERS - 1, layers - 1)));
        return SteamParallelMultiblockMachine.recipeModifier(machine, recipe).andThen(HALVE_STEAM_EUT);
    }

    private static int countTowerLayers(SteamParallelMultiblockMachine machine) {
        if (!machine.isFormed()) return 1;
        try {
            StructurePattern pattern = machine.getDefaultStructurePattern();
            if (pattern instanceof BlockPattern blockPattern) {
                PatternSlice[] slices = blockPattern.getSlices();
                if (slices.length >= 3) {
                    return Math.max(2, Math.min(GRACE_MAX_LAYERS, 2 + slices[2].getActualRepeats()));
                }
            }
        } catch (RuntimeException ignored) {
            // 结构与 GTCEu 预期不一致时退回旧行为（1 层/无并行），不把状态机打崩。
        }
        return 1;
    }
}

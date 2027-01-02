package gmnh.addon;

import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.api.block.property.GTBlockStateProperties;
import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability;
import com.gregtechceu.gtceu.api.data.RotationState;
import com.gregtechceu.gtceu.api.machine.MachineDefinition;
import com.gregtechceu.gtceu.api.machine.MachineInstanceFactory;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;
import com.gregtechceu.gtceu.api.machine.multiblock.PartAbility;
import com.gregtechceu.gtceu.api.machine.property.GTMachineModelProperties;
import com.gregtechceu.gtceu.api.machine.steam.SimpleSteamMachine;
import com.gregtechceu.gtceu.api.machine.trait.recipe.RecipeLogic;
import com.gregtechceu.gtceu.api.multiblock.MultiPredicate;
import com.gregtechceu.gtceu.api.multiblock.Predicates;
import com.gregtechceu.gtceu.api.multiblock.pattern.MultiblockPatternBuilder;
import com.gregtechceu.gtceu.api.multiblock.pattern.StructurePattern;
import com.gregtechceu.gtceu.api.multiblock.util.RelativeDirection;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.modifier.ModifierFunction;
import com.gregtechceu.gtceu.api.registry.registrate.builder.MachineBuilder;
import com.gregtechceu.gtceu.api.registry.registrate.builder.MultiblockMachineBuilder;
import com.gregtechceu.gtceu.api.registry.registrate.entry.MachineEntry;
import com.gregtechceu.gtceu.common.machine.multiblock.part.SteamHatchPartMachine;
import com.gregtechceu.gtceu.common.machine.multiblock.part.SteamItemBusPartMachine;
import com.gregtechceu.gtceu.common.machine.multiblock.steam.SteamParallelMultiblockMachine;
import com.gregtechceu.gtceu.common.registry.GTRegistration;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * GMNH 多方块机器与黄铜蒸汽部件的 Java 注册（2027-01-03 第三批，从 KJS startup 03/04/06 迁入）。
 *
 * <p>注册使用 GTCEu 的 {@link GTRegistration#REGISTRATE}（命名空间仍是原本的 gtceu:），
 * ID、pattern、tooltip、模型参数、规则 modifier 与原 KJS 版逐项一致：</p>
 * <ul>
 *   <li>gtceu:gmnh_brass_overpressure_furnace（3×3×3，Y_AXIS、electric_furnace、4 并行概率副产）</li>
 *   <li>gtceu:hp_gmnh_grace_refining_tower（十字塔 2..5 层、NON_Y_AXIS、gmnh_grace_refining 类型）</li>
 *   <li>gtceu:hp_gmnh_brass_steam_{input_bus,output_bus,input_hatch}（黄铜蒸汽部件）</li>
 * </ul>
 * <p>注册后把 builder + entry 交给 {@link GmnhMachineModels} 在客户端资源打包时生成 blockstate/model；
 * 显示名由仅含本地化内容的 client_scripts/gmnh_machine_lang.js 提供（addon jar 不能安全覆盖
 * gtceu 命名空间的整份 lang 文件，否则会盖掉 GTCEu 的全部翻译）。</p>
 */
public final class GmnhMachines {

    private static final TagKey<Block> BRASS_FURNACE_CASING_TAG =
            TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("gmnh", "brass_furnace_casing"));
    private static final TagKey<Block> GRACE_TOWER_BRICK_TAG =
            TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("gmnh", "grace_tower_brick"));
    private static final ResourceLocation BRASS_CASING_MODEL =
            ResourceLocation.fromNamespaceAndPath("gmnh", "block/brass_overpressure_casing");
    private static final ResourceLocation BRASS_FURNACE_MODEL =
            ResourceLocation.fromNamespaceAndPath("gmnh", "block/machines/brass_overpressure_furnace");
    private static final ResourceLocation GRACE_BRICK_MODEL =
            ResourceLocation.fromNamespaceAndPath("gmnh", "block/grace_tower_brick");
    private static final ResourceLocation GRACE_TOWER_MODEL =
            ResourceLocation.fromNamespaceAndPath("gmnh", "block/machines/grace_refining_tower");
    private static final int MAX_LAYERS = 5;
    private static boolean registered = false;

    private GmnhMachines() {}

    /** 在 addon 构造阶段调用一次；不依赖 KubeJS startup 脚本。 */
    public static void register() {
        if (registered) return;
        registered = true;
        // 原 KJS 在 gtceu:machine 回调内注册；addon 依赖 GTCEu（mods.toml ordering AFTER），此时可安全注册。
        GTRegistration.REGISTRATE.recipeType("gmnh_grace_refining", "gmnh")
                .setMaxIOSize(3, 1, 0, 0)
                .setEUIO(IO.IN)
                .register();

        registerBrassOverpressureFurnace();
        registerGraceRefiningTower();
        registerBrassSteamParts();
        GmnhAddon.LOGGER.info("[GMNH Addon] machines registered (Java): 2 multiblocks + 3 steam parts, recipe type gmnh_grace_refining");
    }

    private static void registerBrassOverpressureFurnace() {
        MultiblockMachineBuilder<SteamParallelMultiblockMachine> builder =
                GTRegistration.REGISTRATE.multiblock("gmnh_brass_overpressure_furnace",
                        GmnhMachineRules::createBrassOverpressureFurnace);
        builder
                .lang("黄铜超压熔炉")
                .tooltips(Component.literal("§7烧制普通配方，每份有 25% 概率额外产出炉泪粗矿"))
                .rotationState(RotationState.Y_AXIS)
                .recipeType(DeferredHolder.create(Registries.RECIPE_TYPE, GTCEu.id("electric_furnace")))
                .recipeModifier((machine, recipe) -> brassRule(machine, recipe))
                .alwaysTryModifyRecipe(true)
                .addOutputLimit(ItemRecipeCapability.CAP, 2)
                .pattern(GmnhMachines::brassPattern)
                .workableCasingModel(BRASS_CASING_MODEL, BRASS_FURNACE_MODEL);
        MachineEntry<MultiblockMachineDefinition> entry = builder.register();
        GmnhMachineModels.track(builder, entry);
    }

    private static ModifierFunction brassRule(MetaMachine machine, GTRecipe recipe) {
        if (!(machine instanceof SteamParallelMultiblockMachine steamMachine)) return ModifierFunction.NULL;
        return GmnhMachineRules.brassOverpressureFurnaceModifier(steamMachine, recipe);
    }

    private static StructurePattern brassPattern(MultiblockMachineDefinition definition) {
        MultiPredicate casing = Predicates.blockTag(BRASS_FURNACE_CASING_TAG)
                .setMinGlobalLimited(12)
                .or(Predicates.abilities(PartAbility.STEAM_IMPORT_ITEMS))
                .or(Predicates.abilities(PartAbility.STEAM_EXPORT_ITEMS))
                .or(Predicates.abilities(PartAbility.STEAM).setExactLimit(1));
        MultiPredicate plainCasing = Predicates.blockTag(BRASS_FURNACE_CASING_TAG);
        DirectionProperty verticalProp = definition.getRotationState().property;
        Property<Direction> upwardsProp = GTBlockStateProperties.UPWARDS_FACING;
        BlockState upBase = definition.getBlock().defaultBlockState().setValue(verticalProp, Direction.UP);
        BlockState[] upStates = {
                upBase.setValue(upwardsProp, Direction.NORTH),
                upBase.setValue(upwardsProp, Direction.SOUTH),
                upBase.setValue(upwardsProp, Direction.EAST),
                upBase.setValue(upwardsProp, Direction.WEST)
        };
        return MultiblockPatternBuilder.start(RelativeDirection.FRONT, RelativeDirection.UP, RelativeDirection.LEFT)
                // 底层（控制器 y-2）：整面炉壁；中心 C 只接受纯炉壁（不能放仓室）
                .slice("BBB", "BCB", "BBB")
                // 中层（控制器 y-1）：炉壁环，中心 ' ' 为炉腔空位（any，允许被相邻炉占用）
                .slice("BBB", "B B", "BBB")
                // 顶层（控制器 y）：炉壁/仓室，中心 H 是控制器
                .slice("BBB", "BHB", "BBB")
                .where('B', casing)
                .where('C', plainCasing)
                .where(' ', Predicates.any())
                .where('H', Predicates.states(upStates).setController(true))
                .build();
    }

    private static void registerGraceRefiningTower() {
        MultiblockMachineBuilder<SteamParallelMultiblockMachine> builder =
                GTRegistration.REGISTRATE.multiblock("hp_gmnh_grace_refining_tower",
                        GmnhMachineRules::createGraceRefiningTower);
        builder
                .lang("炉泪精炼塔")
                .tooltips(
                        Component.literal("§7以炉泪粗矿、钢锭和焦炭提纯一级神赐金属"),
                        Component.literal("§7层数越多，并行越高"))
                .rotationState(RotationState.NON_Y_AXIS)
                .recipeType(DeferredHolder.create(Registries.RECIPE_TYPE, GTCEu.id("gmnh_grace_refining")))
                .recipeModifier((machine, recipe) -> graceTowerRule(machine, recipe))
                .alwaysTryModifyRecipe(true)
                .pattern(GmnhMachines::graceTowerPattern)
                .sidedWorkableCasingModel(GRACE_BRICK_MODEL, GRACE_TOWER_MODEL);
        MachineEntry<MultiblockMachineDefinition> entry = builder.register();
        GmnhMachineModels.track(builder, entry);
    }

    private static ModifierFunction graceTowerRule(MetaMachine machine, GTRecipe recipe) {
        if (!(machine instanceof SteamParallelMultiblockMachine steamMachine)) return ModifierFunction.NULL;
        return GmnhMachineRules.graceRefiningTowerModifier(steamMachine, recipe);
    }

    private static StructurePattern graceTowerPattern(MultiblockMachineDefinition definition) {
        MultiPredicate wall = Predicates.blockTag(GRACE_TOWER_BRICK_TAG)
                .or(Predicates.abilities(PartAbility.STEAM_IMPORT_ITEMS).setMaxGlobalLimited(1))
                .or(Predicates.abilities(PartAbility.STEAM_EXPORT_ITEMS).setMaxGlobalLimited(1))
                .or(Predicates.abilities(PartAbility.STEAM).setExactLimit(1));
        return MultiblockPatternBuilder.start(RelativeDirection.UP, RelativeDirection.FRONT, RelativeDirection.LEFT)
                // 第1层：九宫格中心 1 格；第2层：四边中点（H 在 facing 正向边，正面朝外）
                .slice("   ", " T ", "   ")
                .slice(" T ", "T T", " H ")
                // 第3层起：四边中点皆 T（0~3 层 → 总 2~5 层）
                .sliceRepeatable(0, MAX_LAYERS - 2, " T ", "T T", " T ")
                .where('T', wall)
                .where(' ', Predicates.any())
                .where('H', Predicates.controller(definition))
                .build();
    }

    private static void registerBrassSteamParts() {
        MachineInstanceFactory<SteamItemBusPartMachine> inBusFactory =
                info -> new SteamItemBusPartMachine(info, IO.IN);
        MachineInstanceFactory<SteamItemBusPartMachine> outBusFactory =
                info -> new SteamItemBusPartMachine(info, IO.OUT);
        MachineInstanceFactory<SteamHatchPartMachine> hatchFactory = SteamHatchPartMachine::new;
        registerSteamPart("gmnh_brass_steam_input_bus", inBusFactory, PartAbility.STEAM_IMPORT_ITEMS,
                "brass_steam_input_bus", "黄铜蒸汽输入总线", "§7蒸汽输入总线，4 格物品输入");
        registerSteamPart("gmnh_brass_steam_output_bus", outBusFactory, PartAbility.STEAM_EXPORT_ITEMS,
                "brass_steam_output_bus", "黄铜蒸汽输出总线", "§7蒸汽输出总线，4 格物品输出");
        registerSteamPart("gmnh_brass_steam_input_hatch", hatchFactory, PartAbility.STEAM,
                "brass_steam_input_hatch", "黄铜蒸汽输入仓", "§7蒸汽输入仓，容量 64000 mB");
    }

    /**
     * 等价于原 KJS KJSSteamMachineBuilder（hasLowPressure=false, hasHighPressure=true）+ definition 回调：
     * 只注册 gtceu:hp_<name> 一个高压部件；固定静态黄铜模型（不与控制器 WORKING 状态切换），
     * 但用 IS_FORMED 在成型时跟随控制器 casing 覆写 bottom/top/side。
     */
    @SuppressWarnings({"rawtypes", "unchecked"})
    private static <M extends MetaMachine> void registerSteamPart(String name, MachineInstanceFactory<M> factory,
                                                                  PartAbility ability, String modelName,
                                                                  String langName, String tip) {
        MachineBuilder builder = GTRegistration.REGISTRATE.machine("hp_" + name, factory);
        builder
                .lang(langName)
                .tooltips(Component.literal(tip))
                .rotationState(RotationState.ALL)
                .abilities(ability)
                .tier(1)
                .recipeModifier(SimpleSteamMachine::recipeModifier)
                .modelProperty(GTMachineModelProperties.VENT_DIRECTION, RelativeDirection.BACK)
                .model((ctx, prov, modelBuilder) -> {
                    modelBuilder.forAllStatesModels(state -> prov.models().getExistingFile(
                            ResourceLocation.fromNamespaceAndPath("gmnh", "block/machines/" + modelName)));
                    modelBuilder.addReplaceableTextures("bottom", "top", "side");
                })
                .modelProperty(GTMachineModelProperties.IS_FORMED, false)
                .removeModelProperty(RecipeLogic.STATUS_PROPERTY)
                .allowCoverOnFront(true);
        MachineEntry<?> entry = builder.register();
        GmnhMachineModels.track(builder, entry);
    }
}

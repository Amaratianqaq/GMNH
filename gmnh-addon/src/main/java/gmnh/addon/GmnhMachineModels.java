package gmnh.addon;

import com.gregtechceu.gtceu.api.block.MetaMachineBlock;
import com.gregtechceu.gtceu.api.machine.MachineDefinition;
import com.gregtechceu.gtceu.api.registry.registrate.builder.MachineBuilder;
import com.gregtechceu.gtceu.api.registry.registrate.entry.MachineEntry;
import com.gregtechceu.gtceu.common.data.models.GTMachineModels;
import com.gregtechceu.gtceu.utils.data.RuntimeBlockstateProvider;
import com.gregtechceu.gtceu.utils.data.RuntimeExistingFileHelper;
import com.tterrag.registrate.providers.DataGenContext;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.List;

/**
 * 2027-01-03 第三批：Java 注册的机器在运行时复用 GTCEu 自己的模型生成器补 blockstate/model。
 *
 * <p>原 KJS 入口由 GregTechKubeJSPlugin.generateMachineBlockModels 为 MachineBuilderJS 调
 * GTMachineModels.createMachineModel(...) + RuntimeBlockstateProvider；Java 注册的 builder 不在
 * KJS 的 builder 列表里，所以由 GTDynamicResourcePackMixin 在 GT 动态资源包构造后显式生成一次。
 * 同时把原 00_gmnh_overlay_tracking.js 的 20 个 gmnh overlay 纹理 trackGenerated 也挪到这里，
 * 确保 WorkableOverlays 能看见 gmnh: overlay。</p>
 */
public final class GmnhMachineModels {

    private record Pending(MachineBuilder<?, ?, ?> builder, MachineEntry<?> entry) {}

    private static final List<Pending> PENDING = new ArrayList<>();
    private static final String[] OVERLAY_BASES = {
            "block/machines/brass_overpressure_furnace",
            "block/machines/grace_refining_tower",
            "block/machines/brass_steam_input_bus",
            "block/machines/brass_steam_output_bus",
            "block/machines/brass_steam_input_hatch"
    };
    private static final String[] OVERLAY_SUFFIXES = {"", "_active", "_emissive", "_active_emissive"};
    private static boolean overlaysTracked = false;

    private GmnhMachineModels() {}

    public static void track(MachineBuilder<?, ?, ?> builder, MachineEntry<?> entry) {
        PENDING.add(new Pending(builder, entry));
    }

    /** 由 GTDynamicResourcePack 构造完成后的 mixin 调用；必须在 RuntimeBlockstateProvider.run() 之前。 */
    @SuppressWarnings({"rawtypes", "unchecked"})
    public static void generate() {
        trackOverlays();
        int generated = 0;
        for (Pending pending : PENDING) {
            try {
                MachineDefinition definition = pending.entry().value();
                MachineBuilder builder = pending.builder();
                DataGenContext<Block, MetaMachineBlock> context = new DataGenContext<>(
                        definition::getBlock, definition.getName(), definition.getId());
                if (builder.properties().blockModel() != null) {
                    builder.properties().blockModel().accept(context, RuntimeBlockstateProvider.INSTANCE);
                    generated++;
                } else if (builder.properties().model() != null) {
                    GTMachineModels.createMachineModel(builder.properties().model())
                            .accept(context, RuntimeBlockstateProvider.INSTANCE);
                    generated++;
                }
            } catch (Throwable t) {
                GmnhAddon.LOGGER.error("[GMNH Addon] machine model generate error {}",
                        pending.entry().getId(), t);
            }
        }
        if (generated > 0) {
            GmnhAddon.LOGGER.info("[GMNH Addon] generated runtime models for {} Java machines", generated);
        }
    }

    /** 原 00_gmnh_overlay_tracking.js 的 Java 等价物：只登记 gmnh 自己的 overlay 贴图。 */
    private static void trackOverlays() {
        if (overlaysTracked) return;
        overlaysTracked = true;
        int count = 0;
        for (String base : OVERLAY_BASES) {
            for (String suffix : OVERLAY_SUFFIXES) {
                RuntimeExistingFileHelper.INSTANCE.trackGenerated(
                        ResourceLocation.fromNamespaceAndPath("gmnh", base + "/overlay_front" + suffix),
                        PackType.CLIENT_RESOURCES, ".png", "textures");
                count++;
            }
        }
        GmnhAddon.LOGGER.info("[GMNH Addon] tracked {} gmnh overlay textures via RuntimeExistingFileHelper.INSTANCE", count);
    }
}

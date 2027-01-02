package gmnh.addon.mixin;

import com.gregtechceu.gtceu.api.data.worldgen.ores.GeneratedVeinMetadata;
import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.integration.map.journeymap.GTJourneyMapPlugin;
import com.gregtechceu.gtceu.integration.map.journeymap.JourneymapRenderer;
import com.mojang.blaze3d.platform.NativeImage;
import gmnh.addon.GmnhAddon;
import gmnh.addon.GmnhJourneyMapIcons;
import gmnh.addon.GmnhJourneyMapIndex;
import gmnh.addon.GmnhMaterials;
import journeymap.api.v2.client.IClientAPI;
import journeymap.api.v2.client.display.DisplayType;
import journeymap.api.v2.client.display.Overlay;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;

/**
 * JourneyMap（实际的小地图，FTB Chunks 小地图本实例为关闭）矿脉标记修复：
 * - addMarker：普通矿脉按 3×3 cell 只保留含量最高的 winner，替换时从 GT markers 表和 JourneyMap 移除旧标记；
 * - createMarker 的 {@code oreVein.center()} 改到 3×3 originChunk 中心（保留原 Y）；
 * - createMarker 的 {@code createOreImage(oreVein)} 改用 {@link GmnhJourneyMapIcons} 正确 ABGR 的 raw-ore 图标；
 * - 魔法矿脉不进入普通 JourneyMap 图层（与 FTB/GTClientCache 过滤口径一致）。
 */
@Mixin(value = JourneymapRenderer.class, remap = false)
public abstract class JourneymapRendererMixin {

    private static final String ADD_MARKER =
            "addMarker(Lnet/minecraft/network/chat/Component;Lnet/minecraft/resources/ResourceKey;Lcom/gregtechceu/gtceu/api/data/worldgen/ores/GeneratedVeinMetadata;Ljava/lang/String;)Z";
    private static final String REMOVE_MARKER =
            "removeMarker(Lnet/minecraft/resources/ResourceKey;Ljava/lang/String;)Z";
    private static final String CREATE_MARKER =
            "createMarker(Lnet/minecraft/network/chat/Component;Ljava/lang/String;Lnet/minecraft/resources/ResourceKey;Lcom/gregtechceu/gtceu/api/data/worldgen/ores/GeneratedVeinMetadata;)Ljourneymap/api/v2/client/display/MarkerOverlay;";

    @Shadow(remap = false)
    private static Map<String, Overlay> markers;

    @Inject(method = ADD_MARKER, at = @At("HEAD"), cancellable = true, remap = false)
    private void gmnh$normalizeJourneyOreMarker(Component name, ResourceKey<Level> dim, GeneratedVeinMetadata vein,
                                                String id, CallbackInfoReturnable<Boolean> cir) {
        if (GmnhMaterials.isMagicVein(vein)) {
            cir.setReturnValue(false);
            return;
        }
        IClientAPI api = GTJourneyMapPlugin.getJmApi();
        if (api == null || !api.playerAccepts(GTCEu.MOD_ID, DisplayType.Image)) {
            cir.setReturnValue(false);
            return;
        }
        GmnhJourneyMapIndex.Decision decision = GmnhJourneyMapIndex.beforeAdd(dim, id, vein);
        if (!decision.allow()) {
            cir.setReturnValue(false);
            return;
        }
        if (decision.removedId() != null) {
            Overlay old = markers.remove(decision.removedId());
            if (old != null) {
                try {
                    api.remove(old);
                } catch (Throwable t) {
                    GmnhAddon.LOGGER.error("[GMNH Addon] journey ore marker remove error old={}", decision.removedId(), t);
                }
            }
        }
    }

    @Redirect(method = CREATE_MARKER,
            at = @At(value = "INVOKE",
                    target = "Lcom/gregtechceu/gtceu/api/data/worldgen/ores/GeneratedVeinMetadata;center()Lnet/minecraft/core/BlockPos;"),
            remap = false)
    private BlockPos gmnh$journeyOriginCenter(GeneratedVeinMetadata vein) {
        ChunkPos origin = vein.originChunk();
        return origin.getMiddleBlockPosition(vein.center().getY());
    }

    @Redirect(method = CREATE_MARKER,
            at = @At(value = "INVOKE",
                    target = "Lcom/gregtechceu/gtceu/integration/map/journeymap/JourneymapRenderer;createOreImage(Lcom/gregtechceu/gtceu/api/data/worldgen/ores/GeneratedVeinMetadata;)Lcom/mojang/blaze3d/platform/NativeImage;"),
            remap = false)
    private NativeImage gmnh$journeyOreImage(GeneratedVeinMetadata vein) {
        return GmnhJourneyMapIcons.createOreImage(vein);
    }

    @Inject(method = REMOVE_MARKER, at = @At("RETURN"), remap = false)
    private void gmnh$forgetRemovedJourneyMarker(ResourceKey<Level> dim, String id, CallbackInfoReturnable<Boolean> cir) {
        GmnhJourneyMapIndex.remove(dim, id);
    }

    @Inject(method = "clear", at = @At("HEAD"), remap = false)
    private void gmnh$clearJourneyIndex(CallbackInfo ci) {
        GmnhJourneyMapIndex.clear();
        GmnhJourneyMapIcons.clear();
    }
}

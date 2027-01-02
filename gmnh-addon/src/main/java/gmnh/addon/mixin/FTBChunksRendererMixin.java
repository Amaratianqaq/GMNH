package gmnh.addon.mixin;

import com.gregtechceu.gtceu.api.data.worldgen.ores.GeneratedVeinMetadata;
import com.gregtechceu.gtceu.integration.map.ftbchunks.FTBChunksRenderer;
import gmnh.addon.GmnhMaterials;
import gmnh.addon.GmnhOreIconIndex;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * - 拒绝魔法矿脉进入普通 ore_veins 表（即使旧客户端缓存里有）；
 * - 取代 addMarker 的写表：普通矿脉按 3×3 cell 归并（{@link GmnhOreIconIndex}），
 *   同格只保留含量最高的一个 {@link gmnh.addon.GmnhOreVeinIcon}，替换时先删旧再加新；
 *   removeMarker/clear 同步清理 cell 索引。
 */
@Mixin(value = FTBChunksRenderer.class, remap = false)
public abstract class FTBChunksRendererMixin {

    private static final String ADD_MARKER =
            "addMarker(Lnet/minecraft/network/chat/Component;Lnet/minecraft/resources/ResourceKey;Lcom/gregtechceu/gtceu/api/data/worldgen/ores/GeneratedVeinMetadata;Ljava/lang/String;)Z";

    @Inject(method = ADD_MARKER, at = @At("HEAD"), cancellable = true, remap = false)
    private void gmnh$normalizeOreIcon(Component name, ResourceKey<Level> dim, GeneratedVeinMetadata vein, String id,
                                       CallbackInfoReturnable<Boolean> cir) {
        if (GmnhMaterials.isMagicVein(vein)) {
            cir.setReturnValue(false);
            return;
        }
        cir.setReturnValue(GmnhOreIconIndex.add(dim, id, name, vein));
    }

    @Inject(method = "removeMarker(Lnet/minecraft/resources/ResourceKey;Ljava/lang/String;)Z",
            at = @At("RETURN"), remap = false)
    private void gmnh$forgetRemovedOreIcon(ResourceKey<Level> dim, String id, CallbackInfoReturnable<Boolean> cir) {
        GmnhOreIconIndex.remove(dim, id);
    }

    @Inject(method = "clear", at = @At("HEAD"), remap = false)
    private void gmnh$clearOreIndex(CallbackInfo ci) {
        GmnhOreIconIndex.clear();
    }
}

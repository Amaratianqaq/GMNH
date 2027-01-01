package gmnh.addon.mixin;

import com.gregtechceu.gtceu.api.data.worldgen.ores.GeneratedVeinMetadata;
import com.gregtechceu.gtceu.integration.map.ftbchunks.FTBChunksRenderer;
import com.gregtechceu.gtceu.integration.map.ftbchunks.veins.ore.OreVeinIcon;
import gmnh.addon.GmnhMaterials;
import gmnh.addon.GmnhOreVeinIcon;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * - refuses magic veins in the regular ore_veins table (even if an old client cache contains one);
 * - substitutes GTCEu's OreVeinIcon with {@link GmnhOreVeinIcon} for regular GT veins.
 */
@Mixin(value = FTBChunksRenderer.class, remap = false)
public abstract class FTBChunksRendererMixin {

    private static final String ADD_MARKER =
            "addMarker(Lnet/minecraft/network/chat/Component;Lnet/minecraft/resources/ResourceKey;Lcom/gregtechceu/gtceu/api/data/worldgen/ores/GeneratedVeinMetadata;Ljava/lang/String;)Z";

    @Inject(method = ADD_MARKER, at = @At("HEAD"), cancellable = true, remap = false)
    private void gmnh$rejectMagicVein(Component name, ResourceKey<Level> dim, GeneratedVeinMetadata vein, String id,
                                      CallbackInfoReturnable<Boolean> cir) {
        if (GmnhMaterials.isMagicVein(vein)) {
            cir.setReturnValue(false);
        }
    }

    @Redirect(method = ADD_MARKER,
            at = @At(value = "NEW", target = "com.gregtechceu.gtceu.integration.map.ftbchunks.veins.ore.OreVeinIcon"),
            remap = false)
    private OreVeinIcon gmnh$createNormalizedIcon(Component name, GeneratedVeinMetadata vein) {
        return new GmnhOreVeinIcon(name, vein);
    }
}

package gmnh.addon.mixin;

import com.gregtechceu.gtceu.api.data.worldgen.ores.GeneratedVeinMetadata;
import com.gregtechceu.gtceu.integration.map.cache.client.GTClientCache;
import gmnh.addon.GmnhMaterials;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Magic veins never enter GTCEu's per-player ore cache (no regular map marker, no "found vein"
 * chat, no saved ore entry from ordinary prospecting / right-clicking an ore block). The
 * arcane prospector reports them through the separate GMNH magic layer instead.
 */
@Mixin(value = GTClientCache.class, remap = false)
public abstract class GTClientCacheMixin {

    @Inject(method = "addVein", at = @At("HEAD"), cancellable = true, remap = false)
    private void gmnh$skipMagicVein(ResourceKey<Level> dim, int gridX, int gridZ, GeneratedVeinMetadata vein,
                                    CallbackInfoReturnable<Boolean> cir) {
        if (GmnhMaterials.isMagicVein(vein)) {
            cir.setReturnValue(false);
        }
    }
}

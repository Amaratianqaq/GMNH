package gmnh.addon.mixin;

import com.gregtechceu.gtceu.api.data.chemical.material.Material;
import com.mojang.datafixers.util.Either;
import gmnh.addon.GmnhOreFilter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Replaces the scan body of GTCEu's ordinary ORE mode (anonymous ProspectorMode$1) with the
 * same scanning code minus the three magic metals. ORE stays the same instance, so GTCEu's
 * {@code mode == ProspectorMode.ORE} checks (ServerCache prospecting etc.) keep working.
 */
@Mixin(targets = "com.gregtechceu.gtceu.api.item.component.prospector.ProspectorMode$1", remap = false)
public abstract class OreModeScanMixin {

    @Inject(method = "scan", at = @At("HEAD"), cancellable = true, remap = false)
    private void gmnh$filterMagicOres(Either<Material, BlockState>[][][] storage, LevelChunk chunk, CallbackInfo ci) {
        GmnhOreFilter.scan(storage, chunk);
        ci.cancel();
    }
}

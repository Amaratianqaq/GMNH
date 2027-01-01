package gmnh.addon.mixin;

import com.gregtechceu.gtceu.api.item.component.prospector.ProspectorMode;
import com.gregtechceu.gtceu.common.mui.widgets.prospector.ProspectorMapHandler;
import gmnh.addon.GmnhScanContext;
import gmnh.addon.MagicOreMode;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Attributes each server-side chunk scan performed for a prospector screen to its player. */
@Mixin(value = ProspectorMapHandler.class, remap = false)
public abstract class ProspectorMapHandlerMixin {

    @Shadow(remap = false)
    @Final
    private ProspectorMode<?> mode;

    @Shadow(remap = false)
    @Final
    private Player player;

    @Inject(method = "scanOres", at = @At("HEAD"), remap = false)
    private void gmnh$beginScan(CallbackInfo ci) {
        if (mode instanceof MagicOreMode && player instanceof ServerPlayer sp) {
            GmnhScanContext.begin(sp);
        }
    }

    @Inject(method = "scanOres", at = @At("RETURN"), remap = false)
    private void gmnh$endScan(CallbackInfo ci) {
        GmnhScanContext.end();
    }
}

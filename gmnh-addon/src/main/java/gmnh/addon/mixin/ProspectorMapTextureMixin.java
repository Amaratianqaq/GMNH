package gmnh.addon.mixin;

import brachy.modularui.screen.viewport.GuiContext;
import brachy.modularui.theme.WidgetTheme;
import com.gregtechceu.gtceu.api.item.component.prospector.ProspectingUpdatePacket;
import com.gregtechceu.gtceu.common.mui.widgets.prospector.ProspectorMapHandler;
import com.gregtechceu.gtceu.common.mui.widgets.prospector.ProspectorMapTexture;
import gmnh.addon.GmnhRuneOverlay;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tracks scanned/has-magic state per chunk and draws the rune constellation overlay. */
@Mixin(value = ProspectorMapTexture.class, remap = false)
public abstract class ProspectorMapTextureMixin {

    @Shadow(remap = false)
    @Final
    private ProspectorMapHandler<?> mapHandler;

    @Unique
    private boolean[] gmnhScanned;
    @Unique
    private boolean[] gmnhHasMagic;

    @Inject(method = "updateTexture", at = @At("TAIL"), remap = false)
    private void gmnh$trackChunk(ProspectingUpdatePacket<?> packet, CallbackInfo ci) {
        try {
            int radius = mapHandler.getChunkRadius();
            int diameter = radius * 2 - 1;
            int size = diameter * diameter;
            if (gmnhScanned == null || gmnhScanned.length != size) {
                gmnhScanned = new boolean[size];
                gmnhHasMagic = new boolean[size];
            }
            int col = (radius - 1) + (packet.chunkX - mapHandler.getPlayerChunkPos().x);
            int row = (radius - 1) + (packet.chunkZ - mapHandler.getPlayerChunkPos().z);
            if (col < 0 || col >= diameter || row < 0 || row >= diameter) return;
            int idx = col * diameter + row;
            gmnhScanned[idx] = true;
            boolean has = false;
            Object[][][] data = packet.data;
            if (data != null) {
                for (int x = 0; x < data.length && !has; x++) {
                    for (int z = 0; z < data[x].length; z++) {
                        Object[] cell = data[x][z];
                        if (cell != null && cell.length > 0) {
                            has = true;
                            break;
                        }
                    }
                }
            }
            gmnhHasMagic[idx] = has;
        } catch (Throwable t) {
            gmnh.addon.GmnhAddon.LOGGER.error("[GMNH Addon] prospector texture tracking error", t);
        }
    }

    @Inject(method = "draw", at = @At("TAIL"), remap = false)
    private void gmnh$drawRunes(GuiContext context, int x, int y, int width, int height, WidgetTheme widgetTheme, CallbackInfo ci) {
        if (gmnhScanned == null) return;
        GuiGraphics graphics = context.getGraphics();
        if (graphics == null) return;
        GmnhRuneOverlay.draw(graphics, mapHandler, gmnhScanned, gmnhHasMagic, x, y, width, height);
    }
}

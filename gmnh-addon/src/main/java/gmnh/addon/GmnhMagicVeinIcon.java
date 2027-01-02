package gmnh.addon;

import com.gregtechceu.gtceu.api.data.chemical.material.Material;
import com.gregtechceu.gtceu.config.ConfigHolder;
import dev.ftb.mods.ftbchunks.api.client.icon.MapIcon;
import dev.ftb.mods.ftbchunks.api.client.icon.MapType;
import dev.ftb.mods.ftblibrary.icon.Color4I;
import dev.ftb.mods.ftblibrary.ui.BaseScreen;
import dev.ftb.mods.ftblibrary.ui.input.Key;
import dev.ftb.mods.ftblibrary.ui.input.MouseButton;
import dev.ftb.mods.ftblibrary.util.TooltipList;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A magic vein discovered by the arcane prospector: centered on its 3x3 chunk cell, one
 * icon of the dominant magic metal, hover lists all magic metals detected in the cell.
 */
public class GmnhMagicVeinIcon implements MapIcon {

    private final int originX;
    private final int originZ;
    private final int[] counts;
    private final int dominant;
    private final Vec3 pos;

    public GmnhMagicVeinIcon(int[] data) {
        this.originX = data[0];
        this.originZ = data[1];
        this.counts = new int[] {data.length > 2 ? data[2] : 0, data.length > 3 ? data[3] : 0, data.length > 4 ? data[4] : 0};
        int best = 0;
        int bestCount = -1;
        for (int i = 0; i < 3; i++) {
            if (counts[i] > bestCount) {
                best = i;
                bestCount = counts[i];
            }
        }
        this.dominant = best;
        this.pos = new Vec3(originX * 16 + 8.5, 64.0, originZ * 16 + 8.5);
    }

    @Override
    public Vec3 getPos(float partialTick) {
        double dx = GmnhMapLayout.offsetX(GmnhMapLayout.MAGIC, Level.OVERWORLD, originX, originZ);
        return new Vec3(pos.x + dx, pos.y, pos.z);
    }

    @Override
    public double getIconScale(MapType mapType) {
        return mapType.isLargeMap()
                ? Math.max(1.0D, ConfigHolder.INSTANCE.compat.minimap.oreIconSize / 8.0D)
                : 2.0D;
    }

    @Override
    public boolean onMousePressed(BaseScreen screen, MouseButton button) {
        return false;
    }

    @Override
    public boolean onKeyPressed(BaseScreen screen, Key key) {
        return false;
    }

    @Override
    public void draw(MapType mapType, GuiGraphics graphics, int x, int y, int w, int h, boolean outsideVisibleArea, int iconAlpha) {
        if (outsideVisibleArea || !GmnhConfig.showMagicVeins()) return;
        Material material = GmnhMaterials.magicMaterial(dominant);
        if (material == null) return;
        GmnhMapDraw.drawRawOre(graphics, material, x, y, w, h, false);
    }

    @Override
    public void addTooltip(TooltipList list) {
        Material dom = GmnhMaterials.magicMaterial(dominant);
        list.add(Component.translatable("gmnh.map.magic_vein",
                dom == null ? Component.literal("?") : dom.getLocalizedName()));
        list.add(Component.translatable("gmnh.map.tooltip.contains"));
        for (int i = 0; i < 3; i++) {
            if (counts[i] <= 0) continue;
            Material m = GmnhMaterials.magicMaterial(i);
            if (m == null) continue;
            list.add(Component.literal(ConfigHolder.INSTANCE.compat.minimap.oreNamePrefix)
                    .append(m.getLocalizedName())
                    .append(" ×" + counts[i]));
        }
    }
}

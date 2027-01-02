package gmnh.addon;

import com.gregtechceu.gtceu.api.data.chemical.material.Material;
import com.gregtechceu.gtceu.api.data.tag.TagPrefix;
import com.gregtechceu.gtceu.config.ConfigHolder;
import com.gregtechceu.gtceu.integration.map.ftbchunks.veins.ore.OreVeinIcon;
import com.gregtechceu.gtceu.integration.map.layer.builtin.OreRenderLayer;
import dev.ftb.mods.ftbchunks.api.client.icon.MapType;
import dev.ftb.mods.ftblibrary.util.TooltipList;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Normalized regular GT vein icon:
 * - getPos: exact center of the 3x3 chunk cell (originChunk), not the scattered vein center;
 * - getIconScale: same large-map raw-ore size as GTCEu;
 * - draw: exactly one icon, raw ore of the highest-content material;
 * - addTooltip: title + every mineral kind contained in the 3x3 vein.
 */
public class GmnhOreVeinIcon extends OreVeinIcon {

    private final ResourceKey<Level> dimension;

    public GmnhOreVeinIcon(Component name, com.gregtechceu.gtceu.api.data.worldgen.ores.GeneratedVeinMetadata veinMetadata,
                           ResourceKey<Level> dimension) {
        super(name, veinMetadata);
        this.dimension = dimension;
    }

    /** Highest-content mineral = getAllMaterials() is sorted by chance descending in GTCEu. */
    @Override
    public Material getMaterial() {
        try {
            List<Material> materials = veinMetadata.definition().value().veinGenerator().getAllMaterials();
            if (!materials.isEmpty()) return materials.get(0);
        } catch (RuntimeException ignored) {
        }
        return super.getMaterial();
    }

    @Override
    public Vec3 getPos(float partialTick) {
        Vec3 base = veinMetadata.originChunk().getMiddleBlockPosition(veinMetadata.center().getY()).getCenter();
        double dx = GmnhMapLayout.offsetX(GmnhMapLayout.ORE, dimension,
                veinMetadata.originChunk().x, veinMetadata.originChunk().z);
        return new Vec3(base.x + dx, base.y, base.z);
    }

    @Override
    public double getIconScale(MapType mapType) {
        return mapType.isLargeMap()
                ? (double) ConfigHolder.INSTANCE.compat.minimap.oreIconSize / 8.0D
                : 2.0D; // 小地图：GTCEu 默认 1.0 只有 ~2-4px，实际看起来像小点/外框；放大到可辨认的矿图标
    }

    @Override
    public void draw(MapType mapType, GuiGraphics graphics, int x, int y, int w, int h, boolean outsideVisibleArea, int iconAlpha) {
        if (outsideVisibleArea || !isEnabled()) return;
        // 小地图的 draw 在缩放 pose 内用 w=h=1 调用；若仍按 iconSize/16 画 border 会盖住整个图标
        // （只剩红色外轮廓），因此仅大地图绘制边框，小地图直接画完整 raw-ore 图标。
        GmnhMapDraw.drawRawOre(graphics, getMaterial(), x, y, w, h, veinMetadata.depleted(), mapType.isLargeMap());
    }

    @Override
    public void addTooltip(TooltipList list) {
        if (!isEnabled()) return;
        MutableComponent title = getName().copy();
        if (veinMetadata.depleted()) {
            title.append(" (").append(Component.translatable("minimap.gtceu.ore_vein.depleted")).append(")");
        }
        list.add(title);
        list.add(Component.translatable("gmnh.map.tooltip.contains"));
        Set<Material> kinds = new LinkedHashSet<>();
        try {
            kinds.addAll(veinMetadata.definition().value().veinGenerator().getAllMaterials());
        } catch (RuntimeException ignored) {
        }
        if (kinds.isEmpty()) {
            OreRenderLayer.getTooltip(getName(), veinMetadata).forEach(list::add);
            return;
        }
        String prefix = ConfigHolder.INSTANCE.compat.minimap.oreNamePrefix;
        for (Material material : kinds) {
            if (material == null) continue;
            list.add(Component.literal(prefix).append(TagPrefix.ore.value().getLocalizedName(material)));
        }
    }
}

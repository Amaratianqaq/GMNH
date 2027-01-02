package gmnh.addon;

import com.gregtechceu.gtceu.api.data.chemical.material.Material;
import com.gregtechceu.gtceu.api.data.chemical.material.info.MaterialIconSet;
import com.gregtechceu.gtceu.api.data.chemical.material.info.MaterialIconType;
import com.gregtechceu.gtceu.client.util.RenderUtil;
import com.gregtechceu.gtceu.config.ConfigHolder;
import com.gregtechceu.gtceu.integration.map.ftbchunks.veins.ore.OreVeinIcon;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;

/** Shared raw-ore map icon rendering (copied/adapted from GTCEu OreVeinIcon.draw). */
public final class GmnhMapDraw {

    private GmnhMapDraw() {}

    /** 不画边框（魔法矿脉图标/旧调用）的 raw-ore 绘制。 */
    public static void drawRawOre(GuiGraphics graphics, Material material, int x, int y, int w, int h, boolean depleted) {
        drawRawOre(graphics, material, x, y, w, h, depleted, false);
    }

    /**
     * @param border 是否绘制边框。小地图（MapType.MINIMAP）的 pose 把 1×1 逻辑单位放大到几像素，
     *               旧代码用 iconSize/16=2 个逻辑单位画边框会盖住整个图标，只剩外轮廓；小地图应传 false。
     */
    public static void drawRawOre(GuiGraphics graphics, Material material, int x, int y, int w, int h,
                                  boolean depleted, boolean border) {
        if (material == null) return;
        int iconSize = ConfigHolder.INSTANCE.compat.minimap.oreIconSize;
        int color = material.getMaterialARGB();
        int secondary = material.getMaterialSecondaryARGB();
        if (depleted) {
            color = RenderUtil.interpolateColor(color, OreVeinIcon.DEPLETED_COLOR, OreVeinIcon.DEPLETED_BLEND);
            secondary = RenderUtil.interpolateColor(secondary, OreVeinIcon.DEPLETED_COLOR, OreVeinIcon.DEPLETED_BLEND);
        }
        int borderColor = ConfigHolder.INSTANCE.compat.minimap.getBorderColor(color | 0xFF000000);
        int thickness = Math.max(1, iconSize / 16);
        if (border && (borderColor & 0xFF000000) != 0) {
            graphics.fill(x, y, x + w, y + h + thickness, borderColor);
            graphics.fill(x, y - thickness, x + w, y + h + thickness, borderColor);
            graphics.fill(x, y, x + w + thickness, y + h, borderColor);
            graphics.fill(x - thickness, y, x + w + thickness, y + h, borderColor);
        }
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        MaterialIconSet iconSet = material.getMaterialIconSet();
        float[] colors = RenderUtil.floats(color);
        ResourceLocation baseTexture = MaterialIconType.rawOre.getItemTexturePath(iconSet, true);
        if (baseTexture != null) {
            var sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(baseTexture);
            graphics.blit(x, y, 0, w, h, sprite, colors[0], colors[1], colors[2], 1.0F);
        }
        ResourceLocation secondaryTexture = MaterialIconType.rawOre.getItemTexturePath(iconSet, "secondary", true);
        if (secondaryTexture != null) {
            float[] secColors = RenderUtil.floats(secondary);
            var sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(secondaryTexture);
            graphics.blit(x, y, 0, w, h, sprite, secColors[0], secColors[1], secColors[2], 1.0F);
        }
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }
}

package gmnh.addon;

import com.gregtechceu.gtceu.api.data.chemical.material.Material;
import com.gregtechceu.gtceu.api.data.chemical.material.info.MaterialIconType;
import com.gregtechceu.gtceu.api.data.worldgen.ores.GeneratedVeinMetadata;
import com.gregtechceu.gtceu.integration.map.layer.builtin.OreRenderLayer;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * JourneyMap 小地图矿脉标识的图标绘制（修复 GTCEu 8.0.0-SNAPSHOT JourneyMap 集成）。
 *
 * <p>GTCEu 的 JourneymapRenderer.createOreImage 把 TextureAtlasSprite.getPixelRGBA 返回的
 * ABGR 像素当作 RGBA 去乘材质色，再 setPixelRGBA；通道错位后 alpha 来自贴图红通道，
 * 只剩稀少的“红色外轮廓”。这里用一致的 ABGR 通道重做乘法/混合（主色 + secondary），
 * 并缓存每个材质的 NativeImage，避免每次标记刷新都新建图像。</p>
 */
public final class GmnhJourneyMapIcons {

    private static final Map<Material, NativeImage> CACHE = new HashMap<>();

    private GmnhJourneyMapIcons() {}

    public static NativeImage createOreImage(GeneratedVeinMetadata vein) {
        Material material = dominantMaterial(vein);
        if (material == null) return null;
        NativeImage cached = CACHE.get(material);
        if (cached != null) return cached;
        NativeImage created = buildRawOreImage(material);
        CACHE.put(material, created);
        return created;
    }

    private static Material dominantMaterial(GeneratedVeinMetadata vein) {
        try {
            List<Material> materials = vein.definition().value().veinGenerator().getAllMaterials();
            if (!materials.isEmpty()) return materials.get(0);
        } catch (RuntimeException ignored) {
        }
        return OreRenderLayer.getMaterial(vein);
    }

    /** World unload / renderer clear 时释放静态 NativeImage 引用，避免跨世界保留旧图像。 */
    public static void clear() {
        CACHE.clear();
    }

    /** 用 ABGR 一致的通道乘法构建 raw-ore 材质图标（16x16）。 */
    private static NativeImage buildRawOreImage(Material material) {
        MaterialIconType iconType = MaterialIconType.rawOre;
        int width = 16;
        int height = 16;
        ResourceLocation baseTexture = iconType.getItemTexturePath(material.getMaterialIconSet(), true);
        TextureAtlasSprite baseSprite = null;
        if (baseTexture != null) {
            baseSprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(baseTexture);
            width = Math.max(1, baseSprite.contents().width());
            height = Math.max(1, baseSprite.contents().height());
        }
        NativeImage result = new NativeImage(NativeImage.Format.RGBA, width, height, true);
        int argb = material.getMaterialARGB();
        int alpha = (argb >>> 24) & 0xFF;
        if (alpha == 0) alpha = 0xFF;
        int r2 = (argb >>> 16) & 0xFF;
        int g2 = (argb >>> 8) & 0xFF;
        int b2 = argb & 0xFF;
        if (baseSprite != null) {
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    int pixel = baseSprite.getPixelRGBA(0, x, y); // ABGR
                    result.setPixelRGBA(x, y, multiplyAbgr(pixel, alpha, r2, g2, b2));
                }
            }
        }
        ResourceLocation secondaryTexture = iconType.getItemTexturePath(material.getMaterialIconSet(), "secondary", true);
        if (secondaryTexture != null) {
            TextureAtlasSprite secondarySprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(secondaryTexture);
            int secArgb = material.getMaterialSecondaryARGB();
            int secAlpha = (secArgb >>> 24) & 0xFF;
            if (secAlpha == 0) secAlpha = 0xFF;
            int sr = (secArgb >>> 16) & 0xFF;
            int sg = (secArgb >>> 8) & 0xFF;
            int sb = secArgb & 0xFF;
            int sw = Math.min(width, secondarySprite.contents().width());
            int sh = Math.min(height, secondarySprite.contents().height());
            for (int y = 0; y < sh; y++) {
                for (int x = 0; x < sw; x++) {
                    int pixel = secondarySprite.getPixelRGBA(0, x, y);
                    result.blendPixel(x, y, multiplyAbgr(pixel, secAlpha, sr, sg, sb));
                }
            }
        }
        return result;
    }

    /** pixel 为 ABGR；材质色分量为 ARGB 解出的 a/r/g/b；返回 ABGR。 */
    private static int multiplyAbgr(int pixel, int materialAlpha, int materialRed, int materialGreen, int materialBlue) {
        int a1 = (pixel >>> 24) & 0xFF;
        int b1 = (pixel >>> 16) & 0xFF;
        int g1 = (pixel >>> 8) & 0xFF;
        int r1 = pixel & 0xFF;
        int a = a1 * materialAlpha / 255;
        int r = r1 * materialRed / 255;
        int g = g1 * materialGreen / 255;
        int b = b1 * materialBlue / 255;
        return (a << 24) | (b << 16) | (g << 8) | r;
    }
}

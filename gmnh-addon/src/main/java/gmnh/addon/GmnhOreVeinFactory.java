package gmnh.addon;

import com.gregtechceu.gtceu.api.data.chemical.material.Material;
import com.gregtechceu.gtceu.api.data.worldgen.generator.veins.VeinedVeinGenerator;
import com.gregtechceu.gtceu.api.registry.GTRegistries;
import net.minecraft.resources.ResourceLocation;

/**
 * Java-side helper for the KubeJS ore vein script: Rhino cannot disambiguate
 * {@code oreBlock(Material,int)} / {@code oreBlock(BlockState,int)} (nor the VeinBlockDefinition
 * constructors) when called from script, so the single magic-material configuration lives here.
 *
 * <p>Uses GTCEu 8.0's veinedVeinGenerator (the generator used by built-in copper/iron veins),
 * which spreads over a radius of clusterSize/2 blocks around the vein origin and therefore
 * reaches the full 3x3 chunk cell. Cluster 40-44 / density 1.0 are GT-style high density; the
 * low yield is intended to come from low raw-ore/product ratios of magic metals (later work).</p>
 */
public final class GmnhOreVeinFactory {

    private GmnhOreVeinFactory() {}

    public static void configureVeined(VeinedVeinGenerator generator, String materialName) {
        Material material = GTRegistries.MATERIALS.get(ResourceLocation.fromNamespaceAndPath("gtceu", materialName));
        if (material == null) {
            throw new IllegalStateException("[GMNH] magic material not registered: gtceu:" + materialName);
        }
        generator.oreBlock(material, 1);
        generator.veininessThreshold(0.01F);
        generator.maxRichnessThreshold(0.175F);
        generator.minRichness(0.7F);
        generator.maxRichness(1.0F);
        generator.edgeRoundoffBegin(3);
        generator.maxEdgeRoundoff(0.1D);
    }
}

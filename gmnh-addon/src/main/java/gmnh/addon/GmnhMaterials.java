package gmnh.addon;

import com.gregtechceu.gtceu.api.data.chemical.ChemicalHelper;
import com.gregtechceu.gtceu.api.data.chemical.material.Material;
import com.gregtechceu.gtceu.api.data.chemical.material.stack.MaterialEntry;
import com.gregtechceu.gtceu.api.data.worldgen.GTOreDefinition;
import com.gregtechceu.gtceu.api.data.worldgen.ores.GeneratedVeinMetadata;
import com.gregtechceu.gtceu.api.registry.GTRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Optional;

/**
 * Shared helpers for the three T0 magic metals.
 */
public final class GmnhMaterials {

    public static final ResourceLocation ORICHALCUM_ID = ResourceLocation.fromNamespaceAndPath("gtceu", "orichalcum");
    public static final ResourceLocation ADAMANT_ID = ResourceLocation.fromNamespaceAndPath("gtceu", "adamant");
    public static final ResourceLocation MITHRIL_ID = ResourceLocation.fromNamespaceAndPath("gtceu", "mithril");
    public static final String[] MAGIC_NAMES = {"orichalcum", "adamant", "mithril"};
    private static final String[] MAGIC_VEIN_IDS = {"orichalcum_vein", "adamant_vein", "mithril_vein"};

    private GmnhMaterials() {}

    /** @return 0 orichalcum, 1 adamant, 2 mithril, -1 for every other material. */
    public static int magicIndex(Material material) {
        if (material == null) return -1;
        ResourceLocation id = material.getResourceLocation();
        if (ORICHALCUM_ID.equals(id)) return 0;
        if (ADAMANT_ID.equals(id)) return 1;
        if (MITHRIL_ID.equals(id)) return 2;
        return -1;
    }

    public static Material magicMaterial(int index) {
        if (index < 0 || index >= MAGIC_NAMES.length) return null;
        return GTRegistries.MATERIALS.get(magicMaterialId(index));
    }

    public static ResourceLocation magicMaterialId(int index) {
        if (index == 0) return ORICHALCUM_ID;
        if (index == 1) return ADAMANT_ID;
        return MITHRIL_ID;
    }

    /** MaterialEntry -> Either-like ore item. Returns null when the block is not an ore block. */
    public static MaterialEntry materialEntry(BlockState state) {
        try {
            return ChemicalHelper.getMaterialEntry(state.getBlock());
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** True for the GTCEu ore_vein definitions registered by 10_gmnh_magic_metals.js. */
    public static boolean isMagicVein(GeneratedVeinMetadata vein) {
        if (vein == null) return false;
        try {
            Optional<ResourceKey<GTOreDefinition>> key = vein.definition().unwrapKey();
            if (key.isEmpty()) return false;
            ResourceLocation id = key.get().location();
            if (!"gmnh".equals(id.getNamespace())) return false;
            String path = id.getPath();
            for (String veinId : MAGIC_VEIN_IDS) {
                if (veinId.equals(path)) return true;
            }
            return path.endsWith("_vein") && path.contains("orichalcum") || path.endsWith("_vein") && path.contains("adamant") || path.endsWith("_vein") && path.contains("mithril");
        } catch (RuntimeException e) {
            return false;
        }
    }
}

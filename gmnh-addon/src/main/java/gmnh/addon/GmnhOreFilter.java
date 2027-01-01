package gmnh.addon;

import com.gregtechceu.gtceu.api.data.chemical.ChemicalHelper;
import com.gregtechceu.gtceu.api.data.chemical.material.Material;
import com.gregtechceu.gtceu.api.data.chemical.material.stack.MaterialEntry;
import com.gregtechceu.gtceu.utils.TagUtil;
import com.mojang.datafixers.util.Either;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.apache.commons.lang3.ArrayUtils;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Replacement body for the regular GTCEu ORE prospector mode. It is byte-for-byte the same
 * accumulation logic as GTCEu's ORE mode, except magic metal ore blocks are never written to
 * the scan storage. That keeps magic veins invisible to ordinary prospectors (screen + list).
 */
public final class GmnhOreFilter {

    private static final Map<BlockState, Either<Material, BlockState>> CACHE = new ConcurrentHashMap<>();

    private GmnhOreFilter() {}

    public static Either<Material, BlockState> oreItem(BlockState state) {
        return CACHE.computeIfAbsent(state, s -> {
            MaterialEntry entry = ChemicalHelper.getMaterialEntry(s.getBlock());
            if (entry != null) return Either.left(entry.material());
            return Either.right(s);
        });
    }

    /**
     * Smoke-test helper: runs the real GTCEu ORE mode scan (therefore exercising OreModeScanMixin)
     * and returns how many magic-metal entries leaked into the result. Expected: 0.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static int countMagicViaOreMode(net.minecraft.server.level.ServerPlayer player, int chunkX, int chunkZ) {
        LevelChunk chunk = player.serverLevel().getChunk(chunkX, chunkZ);
        Either<Material, BlockState>[][][] raw = (Either[][][]) new Either[16][16][0];
        com.gregtechceu.gtceu.api.item.component.prospector.ProspectorMode.ORE.scan(raw, chunk);
        int magic = 0;
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                for (Object o : raw[x][z]) {
                    if (o instanceof Either<?, ?> either) {
                        Object left = either.left().orElse(null);
                        if (left instanceof Material material && GmnhMaterials.magicIndex(material) >= 0) magic++;
                    }
                }
            }
        }
        return magic;
    }

    @SuppressWarnings("unchecked")
    public static void scan(Either<Material, BlockState>[][][] storage, LevelChunk chunk) {
        final TagKey<Block> oreTag = TagUtil.createBlockTag("ores");
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int minY = chunk.getMinBuildHeight();
        int maxY = chunk.getMaxBuildHeight();
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                for (int y = maxY - 1; y >= minY; y--) {
                    pos.set(x, y, z);
                    BlockState state = chunk.getBlockState(pos);
                    if (!state.is(oreTag)) continue;
                    Either<Material, BlockState> item = oreItem(state);
                    Material material = item.left().orElse(null);
                    if (material != null && GmnhMaterials.magicIndex(material) >= 0) continue;
                    storage[x][z] = ArrayUtils.add(storage[x][z], item);
                }
            }
        }
    }
}

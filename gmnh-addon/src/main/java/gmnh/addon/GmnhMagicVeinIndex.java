package gmnh.addon;

import com.gregtechceu.gtceu.api.data.worldgen.ores.GeneratedVeinMetadata;
import com.gregtechceu.gtceu.integration.map.cache.server.ServerCache;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;

import java.util.List;

/**
 * 2027-01-02 修复：按 GTCEu 实际生成的矿脉元数据判断一个 3×3 cell 是否真的有魔法矿脉。
 *
 * <p>GTCEu 的 VeinedVeinGenerator 以带随机偏移的 {@code vein.center()} 为圆心、按 clusterSize/2
 * 半径生成；主世界 {@code oreVeinRandomOffset=12}，魔法矿 clusterSize=44 → 半径 22 格，圆心又
 * 可能偏离 origin chunk 中心 ±12 格，因此矿脉边缘会越界进入相邻 3×3 cell。旧逻辑只看“这个
 * 区块里有魔法矿”就把该区块所属的 3×3 cell 当成新矿脉格计数/解锁，于是靠边界的溢出矿会额外
 * 激活相邻 cell 的符文（一个魔法矿脉可污染周边 2~3 个伪符文格）。
 * 这里以 {@link ServerCache}（服务端持久化的 GT 生成矿脉记录）里 originChunk 恰好等于该 cell
 * 的魔法矿脉为准；只有真正生成了魔法矿脉的 cell 才会计数、绘制符文并解锁。</p>
 */
public final class GmnhMagicVeinIndex {

    /** 圆心可能偏离 origin chunk 中心 ±oreVeinRandomOffset(12)，32 格半径足够覆盖本 cell 的矿脉。 */
    private static final int LOOKUP_RADIUS = 32;

    private GmnhMagicVeinIndex() {}

    public static boolean hasMagicVein(ServerLevel level, int originChunkX, int originChunkZ) {
        if (!net.minecraft.world.level.Level.OVERWORLD.equals(level.dimension())) return false;
        try {
            BlockPos cellCenter = new BlockPos(originChunkX * 16 + 8, 0, originChunkZ * 16 + 8);
            List<GeneratedVeinMetadata> veins = ServerCache.instance.getNearbyVeins(
                    level.dimension(), cellCenter, LOOKUP_RADIUS);
            for (GeneratedVeinMetadata vein : veins) {
                ChunkPos origin = vein.originChunk();
                if (origin.x == originChunkX && origin.z == originChunkZ && GmnhMaterials.isMagicVein(vein)) {
                    return true;
                }
            }
        } catch (RuntimeException ignored) {
            // 服务端缓存异常时宁可暂时不计数，也不能把溢出的零散矿误判成新符文。
        }
        return false;
    }
}

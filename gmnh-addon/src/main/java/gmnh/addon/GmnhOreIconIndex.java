package gmnh.addon;

import com.gregtechceu.gtceu.api.data.worldgen.generator.VeinGenerator;
import com.gregtechceu.gtceu.api.data.worldgen.ores.GeneratedVeinMetadata;
import com.gregtechceu.gtceu.integration.map.ftbchunks.FTBChunksRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 普通 GT 矿脉图标按 3×3 区块 cell（维度 + origin chunk x/z）归并。
 *
 * <p>GTCEu 的 {@code FTBChunksRenderer.oreElements} 以 {@code ore_veins@[center.x,center.y,center.z]}
 * 为 key；同一 3×3 cell 里可能有不同 Y 的多条矿脉（例如石层/深板岩层各一条），旧实现会让多个
 * 图标叠在同一 x/z。这里每个 cell 只保留一个 winner：后发现的矿脉只有“含量更大”时才替换，
 * 替换时先从 {@code oreElements} 移除旧 entry 再放入新图标（先删后加，不重叠）。</p>
 */
public final class GmnhOreIconIndex {

    private record Cell(ResourceKey<Level> dim, int x, int z) {}

    private record Winner(String id, long score, GmnhOreVeinIcon icon) {}

    private static final Map<Cell, Winner> WINNERS = new ConcurrentHashMap<>();

    private GmnhOreIconIndex() {}

    /**
     * 取代 GTCEu {@code FTBChunksRenderer.addMarker} 的写表逻辑（由 FTBChunksRendererMixin 调用）。
     * @return true 已加入/替换；false 被拒绝（魔法矿脉、已有更高含量、或异常）
     */
    public static boolean add(ResourceKey<Level> dim, String id, Component name, GeneratedVeinMetadata vein) {
        try {
            ChunkPos origin = vein.originChunk();
            Cell cell = new Cell(dim, origin.x, origin.z);
            long score = contentScore(vein);
            Winner old = WINNERS.get(cell);
            if (old != null && !old.id.equals(id)) {
                if (score <= old.score) {
                    return false; // 保留已有更高/同级含量的图标，不产生第二个图标
                }
                GmnhOreVeinIcon replacement = new GmnhOreVeinIcon(name, vein, dim);
                // 先删旧图标，再写新图标：地图事件迭代时永远只有当前 winner。
                FTBChunksRenderer.oreElements.remove(dim, old.id);
                FTBChunksRenderer.oreElements.put(dim, id, replacement);
                WINNERS.put(cell, new Winner(id, score, replacement));
                GmnhAddon.LOGGER.info("[GMNH Addon] ore icon replace cell=({},{}) old={} new={} score={}->{}",
                        origin.x, origin.z, old.id, id, old.score, score);
                return true;
            }
            GmnhOreVeinIcon icon = new GmnhOreVeinIcon(name, vein, dim);
            FTBChunksRenderer.oreElements.put(dim, id, icon);
            WINNERS.put(cell, new Winner(id, score, icon));
            if (old == null) {
                GmnhAddon.LOGGER.info("[GMNH Addon] ore icon add cell=({},{}) id={} score={}",
                        origin.x, origin.z, id, score);
            }
            return true;
        } catch (Throwable t) {
            GmnhAddon.LOGGER.error("[GMNH Addon] ore icon add error cell={}", vein != null ? vein.originChunk() : null, t);
            return false;
        }
    }

    public static void remove(ResourceKey<Level> dim, String id) {
        if (id == null) return;
        WINNERS.entrySet().removeIf(entry ->
                entry.getKey().dim.equals(dim) && entry.getValue().id.equals(id));
    }

    public static void clear() {
        WINNERS.clear();
    }

    /** 当前 cell 是否有可见的普通矿脉图标（供 GMNH 图层布局做横向排列判断）。 */
    public static boolean hasEnabledOre(ResourceKey<Level> dim, int originChunkX, int originChunkZ) {
        Winner winner = WINNERS.get(new Cell(dim, originChunkX, originChunkZ));
        return winner != null && winner.icon.isEnabled();
    }

    /**
     * 含量比较：优先比较各矿物权重中的最大值（含量最高的矿物），同主矿物权重时比较总权重。
     * GTCEu 的 getAllEntries() 里 chance 是矿脉生成器的权重（越高含量越大）。
     */
    public static long contentScore(GeneratedVeinMetadata vein) {
        int best = 0;
        int total = 0;
        try {
            for (VeinGenerator.VeinEntry entry : vein.definition().value().veinGenerator().getAllEntries()) {
                int chance = Math.max(0, entry.chance());
                total += chance;
                if (chance > best) best = chance;
            }
        } catch (RuntimeException ignored) {
        }
        return (long) best * 1_000_000L + Math.min(total, 999_999);
    }
}

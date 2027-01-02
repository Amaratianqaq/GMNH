package gmnh.addon;

import com.gregtechceu.gtceu.api.data.worldgen.ores.GeneratedVeinMetadata;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * JourneyMap 矿脉标记的 3×3 cell 归并（与 FTBChunksRendererMixin 的 winner 规则同口径）。
 * GTCEu 的 JourneymapRenderer 以 center 为 id；不同 Y/同 cell 的多条矿脉会重复显示，
 * 这里只让含量最高者进入 JourneyMap，替换时由 mixin 从 GT 的 markers 表和 JourneyMap API 移除旧标记。
 */
public final class GmnhJourneyMapIndex {

    public record Decision(boolean allow, String removedId) {}

    private record Cell(ResourceKey<Level> dim, int x, int z) {}

    private record Winner(String id, long score) {}

    private static final Map<Cell, Winner> WINNERS = new ConcurrentHashMap<>();

    private GmnhJourneyMapIndex() {}

    public static Decision beforeAdd(ResourceKey<Level> dim, String id, GeneratedVeinMetadata vein) {
        ChunkPos origin = vein.originChunk();
        Cell cell = new Cell(dim, origin.x, origin.z);
        long score = GmnhOreIconIndex.contentScore(vein);
        Winner old = WINNERS.get(cell);
        if (old != null && !old.id.equals(id)) {
            if (score <= old.score) return new Decision(false, null);
            WINNERS.put(cell, new Winner(id, score));
            GmnhAddon.LOGGER.info("[GMNH Addon] journey ore icon replace cell=({},{}) old={} new={} score={}->{}",
                    origin.x, origin.z, old.id, id, old.score, score);
            return new Decision(true, old.id);
        }
        if (old != null) return new Decision(true, id); // 同 id 重新添加：先清掉旧 overlay，避免叠两个
        WINNERS.put(cell, new Winner(id, score));
        return new Decision(true, null);
    }

    public static void remove(ResourceKey<Level> dim, String id) {
        if (id == null) return;
        WINNERS.entrySet().removeIf(entry ->
                entry.getKey().dim.equals(dim) && entry.getValue().id.equals(id));
    }

    public static void clear() {
        WINNERS.clear();
    }
}

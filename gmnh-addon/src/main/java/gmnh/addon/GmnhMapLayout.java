package gmnh.addon;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * FTB Chunks 地图上同一 3×3 cell 内多个 GMNH/GT 图标的横向排布。
 *
 * <p>任务 1/2（2027-01-03）：普通 GT 矿脉图标、魔法矿脉图标、星髓符文都在同一 3×3 cell 中心时，
 * 按可见数量横向紧邻排开（顺序：普通矿脉 → 魔法矿脉 → 符文），逻辑归属仍是该 cell 中心；
 * 只有一个图标时偏移为 0（保持居中）。偏移量用世界坐标的 block 单位：大地图图标大小与地图缩放
 * 同比例变化，故 16/20 block 宽度的图标用固定世界宽度即可在任意缩放下保持不重叠。</p>
 */
public final class GmnhMapLayout {

    public static final int ORE = 0;
    public static final int MAGIC = 1;
    public static final int RUNE = 2;

    private static long magicVersion = -1L;
    private static Set<Long> magicCells = Collections.emptySet();

    private GmnhMapLayout() {}

    public static double offsetX(int slot, ResourceKey<Level> dim, int originChunkX, int originChunkZ) {
        if (!Level.OVERWORLD.equals(dim)) return 0.0D;
        ensureMagicCells();
        long key = RuneTemplates.cellKey(originChunkX, originChunkZ);
        boolean showMagic = GmnhConfig.showMagicVeins();
        boolean[] active = {
                GmnhOreIconIndex.hasEnabledOre(dim, originChunkX, originChunkZ),
                showMagic && magicCells.contains(key),
                showMagic && GmnhClientState.isRuneUnlocked(key)
        };
        int count = 0;
        for (boolean b : active) if (b) count++;
        if (count <= 1) return 0.0D;

        double factor = 1.0D;
        double[] widths = {16.0D, 16.0D, 20.0D}; // 大地图世界宽度：ore/magic scale=4 → 4*4；rune scale=5 → 4*5
        double gap = 2.0D;
        double total = 0.0D;
        int seen = 0;
        for (int i = 0; i < active.length; i++) {
            if (!active[i]) continue;
            if (seen > 0) total += gap * factor;
            total += widths[i] * factor;
            seen++;
        }
        double cursor = -total / 2.0D;
        for (int i = 0; i < active.length; i++) {
            if (!active[i]) continue;
            double center = cursor + widths[i] * factor / 2.0D;
            if (i == slot) return center;
            cursor += widths[i] * factor + gap * factor;
        }
        return 0.0D;
    }

    private static void ensureMagicCells() {
        long version = GmnhClientState.version();
        if (version == magicVersion) return;
        Set<Long> cells = new HashSet<>();
        for (int[] vein : GmnhClientState.magicVeins()) {
            cells.add(RuneTemplates.cellKey(vein[0], vein[1]));
        }
        magicCells = cells;
        magicVersion = version;
    }
}

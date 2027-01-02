package gmnh.addon;

import com.gregtechceu.gtceu.common.mui.widgets.prospector.ProspectorMapHandler;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.level.ChunkPos;

/**
 * Client-side rune drawing on the arcane prospector map.
 *
 * <p>The screen map covers a (2*chunkRadius-1) square of chunks (currently chunkRadius 4
 * = 7x7 after the arcane prospector scan range was increased). A magic vein's 3x3 chunk cell
 * is completely visible when its origin (the middle chunk, coords multiples of 3) is within
 * +-(chunkRadius-2) chunks of the player chunk. Template nodes sit at the selected chunk centers; a node is revealed
 * once that chunk has been scanned, edges connect revealed nodes. When every template node
 * is revealed the complete rune is shown. Once the server unlocks the rune it stays visible
 * for a short celebration, then disappears from the screen (the FTB map marker remains).</p>
 */
public final class GmnhRuneOverlay {

    private static final int COLOR_GLOW = 0x66FFD23F;
    private static final int COLOR_CORE = 0xE6FFD23F;
    private static final int COLOR_NODE_OUTER = 0x88FFD23F;
    private static final int COLOR_NODE_INNER = 0xFFFFF2B0;
    private static final int COLOR_FULL_GLOW = 0x99FFE27A;
    private static final int COLOR_FULL_CORE = 0xFFFFF2B0;

    private GmnhRuneOverlay() {}

    public static void draw(GuiGraphics gg, ProspectorMapHandler<?> handler, boolean[] scanned, boolean[] hasMagic,
                            int x, int y, int width, int height) {
        try {
            if (!(handler.getMode() instanceof MagicOreMode)) return;
            if (scanned == null || hasMagic == null) return;
            int radius = handler.getChunkRadius();
            int diameter = radius * 2 - 1;
            if (diameter * diameter != scanned.length) return;
            ChunkPos pc = handler.getPlayerChunkPos();
            int baseX = pc.x - radius + 1;
            int baseZ = pc.z - radius + 1;
            int maxX = baseX + diameter - 1; // inclusive
            int maxZ = baseZ + diameter - 1;
            float scale = width / (float) (diameter * 16 + 1);
            long now = System.currentTimeMillis();

            int firstOx = Math.floorDiv(baseX + 1 + 2, 3) * 3;
            int firstOz = Math.floorDiv(baseZ + 1 + 2, 3) * 3;
            for (int ox = firstOx; ox + 1 <= maxX; ox += 3) {
                if (ox - 1 < baseX) continue;
                for (int oz = firstOz; oz + 1 <= maxZ; oz += 3) {
                    if (oz - 1 < baseZ) continue;
                    boolean anyMagic = false;
                    int scannedMask = 0;
                    for (int dx = -1; dx <= 1; dx++) {
                        for (int dz = -1; dz <= 1; dz++) {
                            int col = (ox + dx) - baseX;
                            int row = (oz + dz) - baseZ;
                            int idx = col * diameter + row;
                            if (idx < 0 || idx >= scanned.length) continue;
                            if (hasMagic[idx]) anyMagic = true;
                            if (scanned[idx]) scannedMask |= 1 << ((dz + 1) * 3 + (dx + 1));
                        }
                    }
                    if (!anyMagic) continue;

                    long key = RuneTemplates.cellKey(ox, oz);
                    boolean unlocked = GmnhClientState.isRuneUnlocked(key);
                    long until = GmnhClientState.celebrateUntil(key);
                    boolean celebrating = unlocked && now < until;
                    if (unlocked && !celebrating) continue; // unlocked runes vanish from the screen
                    // 9 个 chunk 已全部扫描但仍未解锁：服务器按“附近已有符文 / 矿脉太稀薄”拒绝了本次共鸣，
                    // 屏幕不应继续显示完整符文或残留碎线（否则玩家会误以为已经点亮）。
                    if (!unlocked && (scannedMask & RuneTemplates.FULL_MASK) == RuneTemplates.FULL_MASK) continue;

                    int templateId = RuneTemplates.templateId(ox, oz);
                    int mask = RuneTemplates.mask(templateId);
                    boolean full = celebrating || (scannedMask & mask) == mask;

                    // edges
                    for (int[] edge : RuneTemplates.edges(templateId)) {
                        int a = edge[0];
                        int b = edge[1];
                        boolean active = full || (((scannedMask & (1 << a)) != 0) && ((scannedMask & (1 << b)) != 0));
                        if (!active) continue;
                        int ax = nodeScreenX(x, ox, a, baseX, scale);
                        int ay = nodeScreenY(y, oz, a, baseZ, scale);
                        int bx = nodeScreenX(x, ox, b, baseX, scale);
                        int by = nodeScreenY(y, oz, b, baseZ, scale);
                        if (full) {
                            line(gg, ax, ay, bx, by, COLOR_FULL_GLOW, 4);
                            line(gg, ax, ay, bx, by, COLOR_FULL_CORE, 2);
                        } else {
                            line(gg, ax, ay, bx, by, COLOR_GLOW, 3);
                            line(gg, ax, ay, bx, by, COLOR_CORE, 1);
                        }
                    }

                    // nodes
                    for (int bit = 0; bit < 9; bit++) {
                        if ((mask & (1 << bit)) == 0) continue;
                        boolean active = full || (scannedMask & (1 << bit)) != 0;
                        if (!active) continue;
                        int nx = nodeScreenX(x, ox, bit, baseX, scale);
                        int ny = nodeScreenY(y, oz, bit, baseZ, scale);
                        if (full) {
                            gg.fill(nx - 4, ny - 4, nx + 4, ny + 4, COLOR_FULL_GLOW);
                            gg.fill(nx - 2, ny - 2, nx + 2, ny + 2, COLOR_FULL_CORE);
                        } else {
                            gg.fill(nx - 3, ny - 3, nx + 3, ny + 3, COLOR_NODE_OUTER);
                            gg.fill(nx - 1, ny - 1, nx + 2, ny + 2, COLOR_NODE_INNER);
                        }
                    }
                }
            }
        } catch (Throwable t) {
            GmnhAddon.LOGGER.error("[GMNH Addon] rune overlay draw error", t);
        }
    }

    private static int nodeScreenX(int originPx, int cellOriginChunkX, int bit, int baseChunkX, float scale) {
        int dx = RuneTemplates.nodeDx(bit);
        float px = ((cellOriginChunkX + dx - baseChunkX) * 16 + 8) * scale;
        return originPx + Math.round(px);
    }

    private static int nodeScreenY(int originPy, int cellOriginChunkZ, int bit, int baseChunkZ, float scale) {
        int dz = RuneTemplates.nodeDz(bit);
        float py = ((cellOriginChunkZ + dz - baseChunkZ) * 16 + 8) * scale;
        return originPy + Math.round(py);
    }

    private static void line(GuiGraphics gg, int x1, int y1, int x2, int y2, int color, int thickness) {
        int dx = x2 - x1;
        int dy = y2 - y1;
        int steps = Math.max(Math.abs(dx), Math.abs(dy));
        if (steps == 0) {
            fillCentered(gg, x1, y1, color, thickness);
            return;
        }
        int half = thickness / 2;
        for (int i = 0; i <= steps; i++) {
            int px = x1 + Math.round(dx * (float) i / steps);
            int py = y1 + Math.round(dy * (float) i / steps);
            gg.fill(px - half, py - half, px - half + thickness, py - half + thickness, color);
        }
    }

    private static void fillCentered(GuiGraphics gg, int x, int y, int color, int thickness) {
        int half = thickness / 2;
        gg.fill(x - half, y - half, x - half + thickness, y - half + thickness, color);
    }
}

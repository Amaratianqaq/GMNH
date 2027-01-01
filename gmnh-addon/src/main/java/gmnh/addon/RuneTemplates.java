package gmnh.addon;

/**
 * 8 star-rune templates drawn on the 3x3 chunk cell of a magic ore vein.
 * Bit index = (dz + 1) * 3 + (dx + 1), identical to the old KubeJS data format.
 */
public final class RuneTemplates {

    public static final int GRID = 3;
    public static final int FULL_MASK = 511;
    public static final int[] MASKS = {186, 495, 341, 471, 79, 484, 463, 455};
    public static final String[] NAMES = {
            "星髓符文·十字", "星髓符文·方环", "星髓符文·交叉", "星髓符文·王",
            "星髓符文·角", "星髓符文·反角", "星髓符文·弓", "星髓符文·二"
    };
    /** Edge lists per template: pairs of node bit indices to connect. */
    private static final int[][][] EDGES = {
            {{1, 4}, {3, 4}, {4, 5}, {4, 7}},                         // 十字
            {{0, 1}, {1, 2}, {2, 5}, {5, 8}, {8, 7}, {7, 6}, {6, 3}, {3, 0}}, // 方环
            {{0, 4}, {2, 4}, {4, 6}, {4, 8}},                         // 交叉 (X)
            {{0, 1}, {1, 2}, {6, 7}, {7, 8}, {1, 4}, {4, 7}},         // 王
            {{0, 1}, {1, 2}, {0, 3}, {3, 6}},                         // 角
            {{2, 5}, {5, 8}, {6, 7}, {7, 8}},                         // 反角
            {{0, 1}, {1, 2}, {6, 7}, {7, 8}, {0, 3}, {3, 6}},         // 弓
            {{0, 1}, {1, 2}, {6, 7}, {7, 8}}                          // 二
    };

    private RuneTemplates() {}

    /**
     * A magic GT vein always has its origin chunk on GTCEu's 3-chunk grid (chunk coords multiples of 3).
     * Its 3x3 chunk cell is therefore origin + [-1..1]. Given any chunk, return the center chunk of the
     * 3x3 cell containing it.
     */
    public static int originOf(int chunkCoord) {
        return Math.floorDiv(chunkCoord + 1, 3) * 3;
    }

    public static int bitIndex(int chunkX, int chunkZ, int originX, int originZ) {
        int dx = chunkX - originX;
        int dz = chunkZ - originZ;
        if (dx < -1 || dx > 1 || dz < -1 || dz > 1) return -1;
        return (dz + 1) * 3 + (dx + 1);
    }

    public static int nodeDx(int bit) {
        return (bit % 3) - 1;
    }

    public static int nodeDz(int bit) {
        return (bit / 3) - 1;
    }

    /** Deterministic, well-distributed template id for a vein cell (same on client and server). */
    public static int templateId(int originChunkX, int originChunkZ) {
        int gx = Math.floorDiv(originChunkX, 3);
        int gz = Math.floorDiv(originChunkZ, 3);
        int h = (gx * 73856093) ^ (gz * 19349663);
        h ^= (h >>> 13);
        return Math.floorMod(h, 8);
    }

    public static int mask(int templateId) {
        return MASKS[Math.floorMod(templateId, MASKS.length)];
    }

    public static int[][] edges(int templateId) {
        return EDGES[Math.floorMod(templateId, EDGES.length)];
    }

    public static String name(int templateId) {
        return NAMES[Math.floorMod(templateId, NAMES.length)];
    }

    public static long cellKey(int originChunkX, int originChunkZ) {
        return ((long) originChunkX << 32) ^ ((long) originChunkZ & 0xFFFFFFFFL);
    }
}

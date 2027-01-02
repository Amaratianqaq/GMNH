package gmnh.addon;

/**
 * 星髓符文发现限制（2027-01-03，主创反馈“每次发现矿脉都给符文太简单”）：
 *
 * <ol>
 *   <li><b>区域唯一</b>：同一片区域只要已有符文苏醒，附近 {@link #MIN_DISTANCE_CHUNKS} 个 chunk
 *   半径内（以 3×3 cell 中心格坐标的欧氏距离计算）的其它魔法矿脉不会再生成符文；需要离开该范围
 *   继续探索。</li>
 *   <li><b>矿脉规模决定共鸣概率</b>：一个真实魔法矿脉 cell 被完整扫描 9 个 chunk 后，按该 cell
 *   实际探测到的魔法矿数量 total 计算概率：{@code 1500 + clamp(total,0,2800)*7000/2800} / 10000，
 *   即 15%（极小/稀疏）到 85%（≥2800 个矿的大矿脉）。每个 cell 用坐标哈希得到一次确定性 roll，
 *   同一 cell 的结果不会因重复打开屏幕而重掷（玩家扫描 mask 也会阻止重计）。</li>
 *   规则只约束以后新完成的扫矿；此前已经真实解锁的符文不会被回收，除已经被上一版溢出矿 bug
 *   污染的记录（由 GmnhMagicTracker.pruneInvalidData 清理）。
 * </ol>
 */
public final class GmnhRuneRules {

    public static final int MIN_DISTANCE_CHUNKS = 9;
    public static final int CHANCE_DENOMINATOR = 10000;
    public static final int CHANCE_BASE = 1500;
    public static final int RICHNESS_CAP = 2800;
    public static final int RICHNESS_BONUS = 7000;

    public enum Outcome {
        UNLOCK,
        TOO_CLOSE,
        TOO_WEAK
    }

    public record Decision(Outcome outcome, int totalOre, int chance, int roll) {}

    private GmnhRuneRules() {}

    public static Decision evaluate(GmnhRuneData runes, int originChunkX, int originChunkZ, int totalOre) {
        int chance = chanceFor(totalOre);
        int roll = rollFor(originChunkX, originChunkZ);
        if (hasNearbyUnlockedRune(runes, originChunkX, originChunkZ)) {
            return new Decision(Outcome.TOO_CLOSE, totalOre, chance, roll);
        }
        return new Decision(roll < chance ? Outcome.UNLOCK : Outcome.TOO_WEAK, totalOre, chance, roll);
    }

    /** GT 矿脉实际矿量越高，共鸣成功率越高；极稀疏矿最低 15%，大矿脉封顶 85%。 */
    public static int chanceFor(int totalOre) {
        if (totalOre <= 0) return 0;
        int richness = Math.min(totalOre, RICHNESS_CAP);
        return CHANCE_BASE + richness * RICHNESS_BONUS / RICHNESS_CAP;
    }

    /** 坐标确定性 roll（0..9999）：同 cell 结果固定，不随玩家/重扫变化，防止重掷。 */
    public static int rollFor(int originChunkX, int originChunkZ) {
        int gx = Math.floorDiv(originChunkX, 3);
        int gz = Math.floorDiv(originChunkZ, 3);
        int h = gx * 0x9E3779B9 ^ gz * 0x85EBCA6B;
        h ^= h >>> 16;
        h *= 0x7FEB352D;
        h ^= h >>> 15;
        h *= 0x846CA68B;
        h ^= h >>> 16;
        return Math.floorMod(h, CHANCE_DENOMINATOR);
    }

    /** 世界已解锁符文里，是否有与目标 cell 欧氏距离小于 9 chunks 的；同位置不算（已解锁会被调用方跳过）。 */
    public static boolean hasNearbyUnlockedRune(GmnhRuneData runes, int originChunkX, int originChunkZ) {
        long maxDistanceSq = (long) MIN_DISTANCE_CHUNKS * MIN_DISTANCE_CHUNKS;
        for (long key : runes.unlockedArray()) {
            int ox = (int) (key >> 32);
            int oz = (int) key;
            if (ox == originChunkX && oz == originChunkZ) continue;
            long dx = (long) ox - originChunkX;
            long dz = (long) oz - originChunkZ;
            if (dx * dx + dz * dz < maxDistanceSq) return true;
        }
        return false;
    }
}

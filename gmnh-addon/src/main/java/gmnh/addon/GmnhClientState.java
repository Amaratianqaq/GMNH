package gmnh.addon;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Client-side mirror of the server map sync payload. Kept free of Minecraft client classes so
 * the common payload handler may touch it on either dist.
 */
public final class GmnhClientState {

    public static final long CELEBRATE_MS = 2600L;

    private static volatile Set<Long> unlockedRunes = Collections.emptySet();
    /** each entry: int[]{originChunkX, originChunkZ, c0, c1, c2} */
    private static volatile List<int[]> magicVeins = Collections.emptyList();
    private static volatile long version = 0L;
    private static final Map<Long, Long> CELEBRATE_UNTIL = new ConcurrentHashMap<>();

    private GmnhClientState() {}

    public static void onMapSync(GmnhMapSyncPayload payload) {
        int[] r = payload.runes();
        Set<Long> set = new HashSet<>();
        for (int i = 0; i + 1 < r.length; i += 2) {
            set.add(RuneTemplates.cellKey(r[i], r[i + 1]));
        }
        unlockedRunes = Collections.unmodifiableSet(set);
        int[] v = payload.veins();
        List<int[]> list = new ArrayList<>();
        for (int i = 0; i + 4 < v.length; i += 5) {
            list.add(new int[] {v[i], v[i + 1], v[i + 2], v[i + 3], v[i + 4]});
        }
        magicVeins = Collections.unmodifiableList(list);
        version++;
    }

    public static long version() {
        return version;
    }

    public static void onCelebrate(GmnhRuneCelebratePayload payload) {
        long key = RuneTemplates.cellKey(payload.originChunkX(), payload.originChunkZ());
        CELEBRATE_UNTIL.put(key, System.currentTimeMillis() + CELEBRATE_MS);
    }

    public static Set<Long> unlockedRunes() {
        return unlockedRunes;
    }

    public static List<int[]> magicVeins() {
        return magicVeins;
    }

    public static boolean isRuneUnlocked(long key) {
        return unlockedRunes.contains(key);
    }

    public static long celebrateUntil(long key) {
        Long v = CELEBRATE_UNTIL.get(key);
        return v == null ? 0L : v;
    }

    public static void clear() {
        unlockedRunes = Collections.emptySet();
        magicVeins = Collections.emptyList();
        CELEBRATE_UNTIL.clear();
        version++;
    }
}

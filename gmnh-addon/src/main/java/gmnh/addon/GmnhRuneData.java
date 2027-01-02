package gmnh.addon;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.LongPredicate;

/**
 * World-level persistent record of unlocked star runes (keyed by center-chunk position).
 * Stored in the overworld's data storage as {@code data/gmnh_star_runes_v2.dat}.
 */
public class GmnhRuneData extends SavedData {

    public static final String DATA_NAME = "gmnh_star_runes_v2";
    private static final SavedData.Factory<GmnhRuneData> FACTORY =
            new SavedData.Factory<>(GmnhRuneData::new, GmnhRuneData::load, DataFixTypes.LEVEL);

    private final Set<Long> unlocked = new LinkedHashSet<>();

    public static GmnhRuneData get(ServerLevel anyLevel) {
        ServerLevel overworld = anyLevel.getServer().overworld();
        return overworld.getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
    }

    public static GmnhRuneData load(CompoundTag tag, HolderLookup.Provider registries) {
        GmnhRuneData data = new GmnhRuneData();
        long[] arr = tag.getLongArray("unlocked");
        for (long key : arr) data.unlocked.add(key);
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        long[] arr = new long[unlocked.size()];
        int i = 0;
        for (long key : unlocked) arr[i++] = key;
        tag.putLongArray("unlocked", arr);
        return tag;
    }

    public boolean isUnlocked(int originChunkX, int originChunkZ) {
        return unlocked.contains(RuneTemplates.cellKey(originChunkX, originChunkZ));
    }

    public boolean unlock(int originChunkX, int originChunkZ) {
        boolean added = unlocked.add(RuneTemplates.cellKey(originChunkX, originChunkZ));
        if (added) setDirty();
        return added;
    }

    public long[] unlockedArray() {
        long[] arr = new long[unlocked.size()];
        int i = 0;
        for (long key : unlocked) arr[i++] = key;
        return arr;
    }

    /** 2027-01-02：按真实 GT 魔法矿脉元数据清理旧版溢出矿污染留下的伪符文；有改动则标脏。 */
    public int retainValid(LongPredicate keep) {
        int before = unlocked.size();
        unlocked.removeIf(key -> !keep.test(key));
        int removed = before - unlocked.size();
        if (removed > 0) setDirty();
        return removed;
    }
}

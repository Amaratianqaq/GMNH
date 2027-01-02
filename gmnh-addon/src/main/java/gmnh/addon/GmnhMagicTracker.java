package gmnh.addon;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.network.PacketDistributor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

/**
 * Server-side progression:
 * - per-player NBT records every magic-prospector-scanned chunk in its 3x3 vein cell
 *   (9-bit scan mask + material counts), which both unlocks runes and feeds the magic map layer;
 * - unlocked runes are world-level SavedData;
 * - clients receive {@link GmnhMapSyncPayload} after login/discovery/unlock.
 */
public final class GmnhMagicTracker {

    public static final String ROOT = "gmnh_magic_v2";
    private static final String CELLS = "cells";
    private static final Logger LOGGER = LoggerFactory.getLogger(GmnhAddon.MODID);

    private GmnhMagicTracker() {}

    public static void onChunkScanned(LevelChunk chunk, int[] counts) {
        ServerPlayer player = GmnhScanContext.current();
        if (player == null) return;
        if (!(chunk.getLevel() instanceof ServerLevel level)) return;
        if (!level.dimension().equals(Level.OVERWORLD)) return;

        ChunkPos cp = chunk.getPos();
        int ox = RuneTemplates.originOf(cp.x);
        int oz = RuneTemplates.originOf(cp.z);
        int bit = RuneTemplates.bitIndex(cp.x, cp.z, ox, oz);
        if (bit < 0) return;
        if (!GmnhMagicVeinIndex.hasMagicVein(level, ox, oz)) return; // 溢出到相邻 cell 的零散矿不属于本格

        CompoundTag pd = player.getPersistentData();
        CompoundTag root = pd.contains(ROOT) ? pd.getCompound(ROOT) : new CompoundTag();
        CompoundTag cells = root.contains(CELLS) ? root.getCompound(CELLS) : new CompoundTag();
        String key = cellKeyString(ox, oz);
        CompoundTag cell = cells.contains(key) ? cells.getCompound(key) : new CompoundTag();
        if (!cell.contains("mask")) {
            cell.putInt("ox", ox);
            cell.putInt("oz", oz);
            cell.putInt("mask", 0);
            cell.putInt("c0", 0);
            cell.putInt("c1", 0);
            cell.putInt("c2", 0);
        }
        int mask = cell.getInt("mask");
        int bitValue = 1 << bit;
        if ((mask & bitValue) != 0) return; // this chunk was already counted for this player

        mask |= bitValue;
        cell.putInt("mask", mask);
        cell.putInt("c0", cell.getInt("c0") + Math.max(0, counts[0]));
        cell.putInt("c1", cell.getInt("c1") + Math.max(0, counts[1]));
        cell.putInt("c2", cell.getInt("c2") + Math.max(0, counts[2]));
        cells.put(key, cell);
        root.put(CELLS, cells);
        pd.put(ROOT, root);

        int total = cell.getInt("c0") + cell.getInt("c1") + cell.getInt("c2");
        if (total <= 0) return; // scanned empty chunks do not create a magic vein or rune

        boolean unlockedNow = false;
        if (mask == RuneTemplates.FULL_MASK) {
            GmnhRuneData runeData = GmnhRuneData.get(level);
            if (!runeData.isUnlocked(ox, oz)) {
                GmnhRuneRules.Decision decision = GmnhRuneRules.evaluate(runeData, ox, oz, total);
                if (decision.outcome() == GmnhRuneRules.Outcome.TOO_CLOSE) {
                    player.sendSystemMessage(Component.literal(
                            "§7附近的星髓符文已经苏醒；同一片区域不会出现第二个符文（至少间隔 "
                                    + GmnhRuneRules.MIN_DISTANCE_CHUNKS + " 区块）。"));
                    LOGGER.info("[GMNH Addon] rune blocked (too close): cell=({}, {}) player={}",
                            ox, oz, player.getGameProfile().getName());
                } else if (decision.outcome() == GmnhRuneRules.Outcome.TOO_WEAK) {
                    player.sendSystemMessage(Component.literal("§7这处矿脉的星髓过于稀薄，未能凝聚出符文。"));
                    LOGGER.info("[GMNH Addon] rune blocked (weak resonance): cell=({}, {}) total={} chance={}/{} roll={} player={}",
                            ox, oz, total, decision.chance(), GmnhRuneRules.CHANCE_DENOMINATOR,
                            decision.roll(), player.getGameProfile().getName());
                } else {
                    runeData.unlock(ox, oz);
                    unlockedNow = true;
                }
            }
        }

        if (unlockedNow) {
            int templateId = RuneTemplates.templateId(ox, oz);
            player.sendSystemMessage(Component.literal("§6✦ " + RuneTemplates.name(templateId) + " 完整苏醒！"));
            PacketDistributor.sendToPlayer(player, new GmnhRuneCelebratePayload(ox, oz));
            LOGGER.info("[GMNH Addon] rune unlocked: {} cell=(originChunk {}, {}) player={}",
                    RuneTemplates.name(templateId), ox, oz, player.getGameProfile().getName());
            for (ServerPlayer online : player.server.getPlayerList().getPlayers()) {
                sendSync(online, "unlock");
            }
        } else {
            sendSync(player, total > 0 ? "scan" : "empty");
        }
    }

    public static void sendSync(ServerPlayer player, String reason) {
        try {
            if ("login".equals(reason) || "respawn".equals(reason)) {
                pruneInvalidData(player);
            }
            GmnhRuneData data = GmnhRuneData.get(player.server.overworld());
            long[] runeKeys = data.unlockedArray();
            int[] runes = new int[runeKeys.length * 2];
            for (int i = 0; i < runeKeys.length; i++) {
                long key = runeKeys[i];
                runes[i * 2] = (int) (key >> 32);
                runes[i * 2 + 1] = (int) key;
            }

            CompoundTag pd = player.getPersistentData();
            CompoundTag cells = pd.contains(ROOT) && pd.getCompound(ROOT).contains(CELLS)
                    ? pd.getCompound(ROOT).getCompound(CELLS) : new CompoundTag();
            List<int[]> veins = new ArrayList<>();
            for (String key : cells.getAllKeys()) {
                CompoundTag cell = cells.getCompound(key);
                int c0 = cell.getInt("c0");
                int c1 = cell.getInt("c1");
                int c2 = cell.getInt("c2");
                if (c0 + c1 + c2 <= 0) continue;
                veins.add(new int[] {cell.getInt("ox"), cell.getInt("oz"), c0, c1, c2});
            }
            int[] veinData = new int[veins.size() * 5];
            for (int i = 0; i < veins.size(); i++) {
                System.arraycopy(veins.get(i), 0, veinData, i * 5, 5);
            }
            PacketDistributor.sendToPlayer(player, new GmnhMapSyncPayload(runes, veinData));
            LOGGER.info("[GMNH Addon] map sync ({}) -> {}: runes={} magicVeins={}",
                    reason, player.getGameProfile().getName(), runeKeys.length, veins.size());
        } catch (Throwable t) {
            LOGGER.error("[GMNH Addon] map sync failed for {}", player.getGameProfile().getName(), t);
        }
    }

    private static String cellKeyString(int ox, int oz) {
        return ox + "," + oz;
    }

    /**
     * 2027-01-02 清理旧版 bug 留下的污染数据：旧逻辑按“区块内有魔法矿”把溢出矿也算成独立
     * 矿脉格，已写入玩家 NBT 与世界解锁表。登录/重生时按真实 GT 矿脉元数据剔除不存在魔法矿脉的
     * cell（以及零计数 cell），保留真实矿脉的扫描进度与已解锁符文。
     */
    private static void pruneInvalidData(ServerPlayer player) {
        try {
            ServerLevel overworld = player.server.overworld();
            GmnhRuneData data = GmnhRuneData.get(overworld);
            int removedRunes = data.retainValid(key -> {
                int ox = (int) (key >> 32);
                int oz = (int) key;
                return GmnhMagicVeinIndex.hasMagicVein(overworld, ox, oz);
            });

            CompoundTag pd = player.getPersistentData();
            CompoundTag root = pd.getCompound(ROOT);
            CompoundTag cells = root.getCompound(CELLS);
            List<String> invalidKeys = new ArrayList<>();
            for (String cellKey : cells.getAllKeys()) {
                CompoundTag cell = cells.getCompound(cellKey);
                int ox = cell.getInt("ox");
                int oz = cell.getInt("oz");
                int total = cell.getInt("c0") + cell.getInt("c1") + cell.getInt("c2");
                if (total <= 0 || !GmnhMagicVeinIndex.hasMagicVein(overworld, ox, oz)) {
                    invalidKeys.add(cellKey);
                }
            }
            int removedCells = invalidKeys.size();
            for (String invalidKey : invalidKeys) cells.remove(invalidKey);
            if (removedCells > 0) {
                root.put(CELLS, cells);
                pd.put(ROOT, root);
            }
            if (removedRunes > 0 || removedCells > 0) {
                LOGGER.info("[GMNH Addon] pruned invalid rune data player={} removedRunes={} removedCells={}",
                        player.getGameProfile().getName(), removedRunes, removedCells);
            }
        } catch (Throwable t) {
            LOGGER.error("[GMNH Addon] prune invalid rune data failed for {}",
                    player.getGameProfile().getName(), t);
        }
    }

    /** Small debug utility for log-based smoke tests (called from a temporary KubeJS probe, never by gameplay). */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static int[] probeScan(ServerPlayer player, int chunkX, int chunkZ) {
        ServerLevel level = player.serverLevel();
        LevelChunk chunk = level.getChunk(chunkX, chunkZ);
        com.mojang.datafixers.util.Either<com.gregtechceu.gtceu.api.data.chemical.material.Material, net.minecraft.world.level.block.state.BlockState>[][][] raw =
                (com.mojang.datafixers.util.Either[][][]) new com.mojang.datafixers.util.Either[16][16][0];
        GmnhScanContext.begin(player);
        try {
            MagicOreMode.INSTANCE.scan(raw, chunk);
        } finally {
            GmnhScanContext.end();
        }
        int[] counts = new int[3];
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                for (Object o : raw[x][z]) {
                    if (o instanceof com.mojang.datafixers.util.Either<?, ?> e) {
                        Object left = e.left().orElse(null);
                        int idx = GmnhMaterials.magicIndex((com.gregtechceu.gtceu.api.data.chemical.material.Material) left);
                        if (idx >= 0) counts[idx]++;
                    }
                }
            }
        }
        return counts;
    }
}

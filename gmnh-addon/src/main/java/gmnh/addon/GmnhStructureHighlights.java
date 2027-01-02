package gmnh.addon;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * 结构检测器的亮红色粒子边框管理（2027-01-03 从 KJS ServerEvents.tick 迁入）。
 *
 * <p>原 KJS 用全局 JS 数组在每 tick 里重新筛一遍并累计 age，Rhino 重复回调容易踩作用域/装箱坑。
 * Java 版用 (维度, BlockPos) 的 HashMap，只在真的存在高亮时遍历；每条记录独立倒计时，
 * 每 2 tick 沿 12 条边各撒 9 个点（共 108 个），约 5 秒（100 tick）后删除。同一位置再次右键
 * 只刷新计时，不叠加。</p>
 */
public final class GmnhStructureHighlights {

    private static final int HIGHLIGHT_TICKS = 100;
    private static final int HIGHLIGHT_EVERY = 2;
    private static final int EDGE_STEPS = 8;
    private static final DustParticleOptions DUST = new DustParticleOptions(new Vector3f(1.0F, 0.18F, 0.08F), 1.4F);
    private static final Map<Key, Active> ACTIVE = new HashMap<>();

    private record Key(ResourceKey<Level> dimension, BlockPos pos) {}

    private static final class Active {
        final ResourceKey<Level> dimension;
        final BlockPos pos;
        int ticksLeft = HIGHLIGHT_TICKS;
        int age = 0;

        Active(ResourceKey<Level> dimension, BlockPos pos) {
            this.dimension = dimension;
            this.pos = pos;
        }
    }

    private GmnhStructureHighlights() {}

    public static void add(ServerLevel level, BlockPos pos) {
        BlockPos immutable = pos.immutable();
        Key key = new Key(level.dimension(), immutable);
        Active existing = ACTIVE.get(key);
        if (existing != null) {
            existing.ticksLeft = HIGHLIGHT_TICKS;
            existing.age = 0;
            return;
        }
        ACTIVE.put(key, new Active(level.dimension(), immutable));
    }

    public static void onServerTick(ServerTickEvent.Post event) {
        if (ACTIVE.isEmpty()) return;
        MinecraftServer server = event.getServer();
        Iterator<Map.Entry<Key, Active>> iterator = ACTIVE.entrySet().iterator();
        while (iterator.hasNext()) {
            Active highlight = iterator.next().getValue();
            highlight.ticksLeft--;
            if (highlight.ticksLeft < 0) {
                iterator.remove();
                continue;
            }
            highlight.age++;
            if (highlight.age % HIGHLIGHT_EVERY == 0) {
                ServerLevel level = server.getLevel(highlight.dimension);
                if (level != null) drawBox(level, highlight.pos);
            }
        }
    }

    /** 沿方块 12 条边撒 dust 点；bounds 稍微外扩 0.02 避免和方块表面 z-fighting。 */
    private static void drawBox(ServerLevel level, BlockPos pos) {
        double eps = 0.02D;
        double bx = pos.getX();
        double by = pos.getY();
        double bz = pos.getZ();
        double x0 = bx - eps;
        double y0 = by - eps;
        double z0 = bz - eps;
        double x1 = bx + 1.0D + eps;
        double y1 = by + 1.0D + eps;
        double z1 = bz + 1.0D + eps;
        for (int i = 0; i <= EDGE_STEPS; i++) {
            double t = (double) i / (double) EDGE_STEPS;
            double x = x0 + (x1 - x0) * t;
            double y = y0 + (y1 - y0) * t;
            double z = z0 + (z1 - z0) * t;
            // 沿 X 的四条边
            level.sendParticles(DUST, x, y0, z0, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            level.sendParticles(DUST, x, y0, z1, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            level.sendParticles(DUST, x, y1, z0, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            level.sendParticles(DUST, x, y1, z1, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            // 沿 Y 的四条边
            level.sendParticles(DUST, x0, y, z0, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            level.sendParticles(DUST, x1, y, z0, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            level.sendParticles(DUST, x0, y, z1, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            level.sendParticles(DUST, x1, y, z1, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            // 沿 Z 的四条边
            level.sendParticles(DUST, x0, y0, z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            level.sendParticles(DUST, x1, y0, z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            level.sendParticles(DUST, x0, y1, z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            level.sendParticles(DUST, x1, y1, z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
    }
}

package gmnh.addon;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * GTCEu 8.0 SafeMode bloom 残留 workaround 的服务端信号（2027-01-03 从 KJS 迁入）。
 *
 * <p>GTCEu SafeMode 的 bloom 顶点缓冲只在 chunk 卸载时 invalidate；一个 section 里最后一个
 * emissive 方块被破坏后旧 buffer 会残留（上游 #5421）。玩家破坏方块时把坐标发给同一玩家的
 * 客户端，由 {@link GmnhBloomRefreshClient} 清 SafeMode 缓存并重建该 section。</p>
 */
public final class GmnhBloomRefresh {

    private GmnhBloomRefresh() {}

    public static void onBlockBroken(BlockEvent.BreakEvent event) {
        try {
            if (!(event.getPlayer() instanceof ServerPlayer player)) return;
            BlockPos pos = event.getPos();
            PacketDistributor.sendToPlayer(player, new GmnhBloomRefreshPayload(pos.getX(), pos.getY(), pos.getZ()));
        } catch (Throwable t) {
            GmnhAddon.LOGGER.error("[GMNH Addon] bloom refresh signal error", t);
        }
    }
}

package gmnh.addon;

import net.minecraft.server.level.ServerPlayer;

/**
 * Set by ProspectorMapHandlerMixin around GTCEu's per-tick chunk scan so MagicOreMode can
 * attribute the scan to the player whose ModularUI screen is open (server thread only).
 */
public final class GmnhScanContext {
    private static final ThreadLocal<ServerPlayer> CURRENT = new ThreadLocal<>();

    private GmnhScanContext() {}

    public static void begin(ServerPlayer player) {
        CURRENT.set(player);
    }

    public static ServerPlayer current() {
        return CURRENT.get();
    }

    public static void end() {
        CURRENT.remove();
    }
}

package gmnh.addon;

import com.gregtechceu.gtceu.client.bloom.BloomRenderer;
import com.mojang.blaze3d.vertex.VertexBuffer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.SectionPos;

/**
 * GTCEu 8.0 SafeMode bloom 残留 workaround 的客户端处理（仅客户端加载）。
 * 收到坐标后清掉该 section 的 SafeMode 缓存，再让区块重建（重建时若还有 emissive 方块会重新生成；
 * 没有的话旧 buffer 也不再残留）。
 */
public final class GmnhBloomRefreshClient {

    private GmnhBloomRefreshClient() {}

    public static void refresh(int x, int y, int z) {
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null) return;
            int sx = x >> 4;
            int sy = y >> 4;
            int sz = z >> 4;
            SectionPos section = SectionPos.of(sx, sy, sz);
            VertexBuffer vertexBuffer = BloomRenderer.SafeMode.BLOOM_BUFFERS.remove(section);
            if (vertexBuffer != null) vertexBuffer.close();
            BloomRenderer.SafeMode.BLOOM_BUFFER_BUILDERS.remove(section);
            BloomRenderer.SafeMode.BLOOM_BYTE_BUFFERS.remove(section);
            BloomRenderer.SafeMode.BLOOM_BUFFER_SORT_STATES.remove(section);
            mc.levelRenderer.setSectionDirty(sx, sy, sz);
        } catch (Throwable t) {
            GmnhAddon.LOGGER.error("[GMNH Addon] bloom refresh client error", t);
        }
    }
}

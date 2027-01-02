package gmnh.addon;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** 服务端方块破坏后通知同一玩家客户端刷新该 section 的 GTCEu SafeMode bloom 缓存。 */
public record GmnhBloomRefreshPayload(int x, int y, int z) implements CustomPacketPayload {

    public static final Type<GmnhBloomRefreshPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(GmnhAddon.MODID, "bloom_refresh"));
    public static final StreamCodec<RegistryFriendlyByteBuf, GmnhBloomRefreshPayload> STREAM_CODEC =
            StreamCodec.of(GmnhBloomRefreshPayload::encode, GmnhBloomRefreshPayload::decode);

    public static void encode(RegistryFriendlyByteBuf buf, GmnhBloomRefreshPayload payload) {
        buf.writeVarInt(payload.x);
        buf.writeVarInt(payload.y);
        buf.writeVarInt(payload.z);
    }

    public static GmnhBloomRefreshPayload decode(RegistryFriendlyByteBuf buf) {
        return new GmnhBloomRefreshPayload(buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

package gmnh.addon;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server -> client snapshot: unlocked rune cells (pairs of center-chunk coords) and this
 * player's discovered magic vein cells (ox, oz, c0, c1, c2).
 */
public record GmnhMapSyncPayload(int[] runes, int[] veins) implements CustomPacketPayload {

    public static final Type<GmnhMapSyncPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(GmnhAddon.MODID, "map_sync"));
    public static final StreamCodec<RegistryFriendlyByteBuf, GmnhMapSyncPayload> STREAM_CODEC =
            StreamCodec.of(GmnhMapSyncPayload::encode, GmnhMapSyncPayload::decode);

    public static void encode(RegistryFriendlyByteBuf buf, GmnhMapSyncPayload payload) {
        buf.writeVarInt(payload.runes.length);
        for (int v : payload.runes) buf.writeVarInt(v);
        buf.writeVarInt(payload.veins.length);
        for (int v : payload.veins) buf.writeVarInt(v);
    }

    public static GmnhMapSyncPayload decode(RegistryFriendlyByteBuf buf) {
        int rn = buf.readVarInt();
        int[] runes = new int[rn];
        for (int i = 0; i < rn; i++) runes[i] = buf.readVarInt();
        int vn = buf.readVarInt();
        int[] veins = new int[vn];
        for (int i = 0; i < vn; i++) veins[i] = buf.readVarInt();
        return new GmnhMapSyncPayload(runes, veins);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

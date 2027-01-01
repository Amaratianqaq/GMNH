package gmnh.addon;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Server -> unlocking player: keep drawing the completed rune for a short celebration. */
public record GmnhRuneCelebratePayload(int originChunkX, int originChunkZ) implements CustomPacketPayload {

    public static final Type<GmnhRuneCelebratePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(GmnhAddon.MODID, "rune_celebrate"));
    public static final StreamCodec<RegistryFriendlyByteBuf, GmnhRuneCelebratePayload> STREAM_CODEC =
            StreamCodec.of(GmnhRuneCelebratePayload::encode, GmnhRuneCelebratePayload::decode);

    public static void encode(RegistryFriendlyByteBuf buf, GmnhRuneCelebratePayload p) {
        buf.writeVarInt(p.originChunkX);
        buf.writeVarInt(p.originChunkZ);
    }

    public static GmnhRuneCelebratePayload decode(RegistryFriendlyByteBuf buf) {
        return new GmnhRuneCelebratePayload(buf.readVarInt(), buf.readVarInt());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

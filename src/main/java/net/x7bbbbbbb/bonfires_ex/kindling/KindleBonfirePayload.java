package net.x7bbbbbbb.bonfires_ex.kindling;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.x7bbbbbbb.bonfires_ex.BonfiresExtended;

public record KindleBonfirePayload(BlockPos pos) implements CustomPayload {

    public static final Id<KindleBonfirePayload> ID = new Id<>(Identifier.of(BonfiresExtended.MOD_ID, "kindle_bonfire"));

    public static final PacketCodec<RegistryByteBuf, KindleBonfirePayload> CODEC =
            PacketCodec.tuple(BlockPos.PACKET_CODEC, KindleBonfirePayload::pos, KindleBonfirePayload::new);

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}

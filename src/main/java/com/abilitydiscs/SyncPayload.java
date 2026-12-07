package com.abilitydiscs;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Server -> client: the configured throw damage, so the GUI shows the real value. */
public record SyncPayload(float damage) implements CustomPayload {
    public static final CustomPayload.Id<SyncPayload> ID =
            new CustomPayload.Id<>(Identifier.of(AbilityDiscsMod.MOD_ID, "sync"));
    public static final PacketCodec<ByteBuf, SyncPayload> CODEC =
            PacketCodecs.FLOAT.xmap(SyncPayload::new, SyncPayload::damage);

    public static SyncPayload fromConfig() {
        return new SyncPayload(DiscConfig.INSTANCE.throwDamage);
    }

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() { return ID; }
}

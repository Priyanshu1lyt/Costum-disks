package com.abilitydiscs;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

import java.util.List;

/** Server -> client: configured cooldown seconds per disc (enum order) so the GUI shows real values. */
public record SyncPayload(List<Integer> cooldowns) implements CustomPayload {
    public static final CustomPayload.Id<SyncPayload> ID =
            new CustomPayload.Id<>(Identifier.of(AbilityDiscsMod.MOD_ID, "sync"));
    public static final PacketCodec<ByteBuf, SyncPayload> CODEC =
            PacketCodecs.VAR_INT.collect(PacketCodecs.toList()).xmap(SyncPayload::new, SyncPayload::cooldowns);

    public static SyncPayload fromConfig() {
        DiscConfig c = DiscConfig.INSTANCE;
        return new SyncPayload(java.util.Arrays.stream(DiscType.values()).map(t -> t.cooldownSeconds(c)).toList());
    }

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() { return ID; }
}

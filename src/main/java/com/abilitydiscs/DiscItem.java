package com.abilitydiscs;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

public class DiscItem extends Item {
    private final DiscType type;

    public DiscItem(Settings settings, DiscType type) {
        super(settings);
        this.type = type;
    }

    public DiscType type() { return type; }

    /**
     * Called only when no block consumed the click first, so chests/doors/etc. keep working normally.
     * All checks run on the server thread, one click packet at a time, so rapid clicking or packet spam
     * cannot start the ability twice: the cooldown is written in the same call that fires the ability.
     */
    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        if (world.isClient()) return ActionResult.SUCCESS;
        if (!(user instanceof ServerPlayerEntity sp) || !(world instanceof ServerWorld sw)) return ActionResult.PASS;

        MinecraftServer server = sw.getServer();
        int now = server.getTicks();

        int remaining = CooldownManager.remaining(sp.getUuid(), type, now);
        if (remaining > 0) {
            sp.sendMessage(Text.literal(String.format("%s on cooldown: %.1fs", type.displayName().getString(), remaining / 20.0))
                    .formatted(Formatting.RED), true);
            return ActionResult.FAIL;
        }

        if (!Abilities.activate(type, sp, sw, server)) return ActionResult.FAIL;

        int ticks = type.cooldownSeconds(DiscConfig.INSTANCE) * 20;
        CooldownManager.start(sp.getUuid(), type, now, ticks);
        if (ticks > 0) sp.getItemCooldownManager().set(sp.getStackInHand(hand), ticks); // vanilla overlay
        return ActionResult.SUCCESS;
    }
}

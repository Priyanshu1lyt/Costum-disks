package com.abilitydiscs;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.UUID;

public class AbilityDiscsMod implements ModInitializer {
    public static final String MOD_ID = "abilitydiscs";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        DiscConfig.load();
        ModEntities.register();
        ModItems.register();
        PayloadTypeRegistry.playS2C().register(SyncPayload.ID, SyncPayload.CODEC);
        DiscCommands.register();

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            int now = server.getTicks();
            Scheduler.tick(now);
            ThunderManager.tick(server);
            CageManager.tick(now);
            if (now % 6000 == 0) {
                CooldownManager.prune(now);
                ThrownDiscEntity.prune();
            }
        });

        // restore leftovers from a crash first, and put the world back on a clean stop
        ServerLifecycleEvents.SERVER_STARTED.register(CageManager::recover);
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            ThrownDiscEntity.returnAll(); // discs in flight go back to their owners before players are saved
            CageManager.restoreAll(server);
            ThunderManager.clear();
            Scheduler.clear();
            CooldownManager.clear();
        });

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
                ServerPlayNetworking.send(handler.getPlayer(), SyncPayload.fromConfig()));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            UUID id = handler.getPlayer().getUuid();
            ThrownDiscEntity.returnFor(handler.getPlayer());
            ThunderManager.cancel(id);
            CooldownManager.onDisconnect(id, server.getTicks());
        });
    }
}

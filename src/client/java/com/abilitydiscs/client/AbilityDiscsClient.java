package com.abilitydiscs.client;

import com.abilitydiscs.AbilityDiscsMod;
import com.abilitydiscs.ModEntities;
import com.abilitydiscs.SyncPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;

public class AbilityDiscsClient implements ClientModInitializer {
    private static KeyBinding openMenu;

    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(ModEntities.THROWN_DISC, ThrownDiscRenderer::new);

        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of(AbilityDiscsMod.MOD_ID, "main"));
        openMenu = KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key.abilitydiscs.open_menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_J, category));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openMenu.wasPressed()) {
                if (client.player != null && client.currentScreen == null) client.setScreen(new DiscsScreen());
            }
        });

        ClientPlayNetworking.registerGlobalReceiver(SyncPayload.ID, (payload, context) ->
                ClientState.cooldowns = new ArrayList<>(payload.cooldowns()));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientState.cooldowns = ClientState.defaults());
    }
}

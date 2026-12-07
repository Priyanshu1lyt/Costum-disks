package com.abilitydiscs;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.command.CommandSource;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.item.ItemStack;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class DiscCommands {
    private static final SuggestionProvider<ServerCommandSource> DISCS = (ctx, b) ->
            CommandSource.suggestMatching(Arrays.stream(DiscType.values()).map(t -> t.id), b);
    private static final SuggestionProvider<ServerCommandSource> DISCS_AND_ALL = (ctx, b) -> {
        List<String> l = new ArrayList<>(Arrays.stream(DiscType.values()).map(t -> t.id).toList());
        l.add("all");
        return CommandSource.suggestMatching(l, b);
    };

    private DiscCommands() {}

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, env) -> build(dispatcher));
    }

    private static void build(CommandDispatcher<ServerCommandSource> d) {
        d.register(CommandManager.literal("discs")
                .requires(CommandManager.requirePermissionLevel(CommandManager.GAMEMASTERS_CHECK))
                .then(CommandManager.literal("give")
                        .then(CommandManager.argument("player", EntityArgumentType.player())
                                .then(CommandManager.argument("disc", StringArgumentType.word()).suggests(DISCS)
                                        .executes(c -> give(c, 1))
                                        .then(CommandManager.argument("amount", IntegerArgumentType.integer(1, 36))
                                                .executes(c -> give(c, IntegerArgumentType.getInteger(c, "amount")))))))
                .then(CommandManager.literal("giveall")
                        .then(CommandManager.argument("player", EntityArgumentType.player())
                                .executes(DiscCommands::giveAll)))
                .then(CommandManager.literal("cooldown")
                        .then(CommandManager.argument("player", EntityArgumentType.player())
                                .then(CommandManager.argument("disc", StringArgumentType.word()).suggests(DISCS_AND_ALL)
                                        .then(CommandManager.literal("reset").executes(DiscCommands::resetCooldown)))))
                .then(CommandManager.literal("reload").executes(DiscCommands::reload)));
    }

    private static int give(CommandContext<ServerCommandSource> c, int amount) throws CommandSyntaxException {
        ServerPlayerEntity target = EntityArgumentType.getPlayer(c, "player");
        String name = StringArgumentType.getString(c, "disc");
        DiscType t = DiscType.parse(name);
        if (t == null) {
            c.getSource().sendError(Text.literal("Unknown disc '" + name + "'. Valid: " + validNames()));
            return 0;
        }
        for (int i = 0; i < amount; i++) giveOne(target, t);
        c.getSource().sendFeedback(() -> Text.literal("Gave " + amount + " x ").append(t.displayName())
                .append(" to " + target.getName().getString()), true);
        return amount;
    }

    private static int giveAll(CommandContext<ServerCommandSource> c) throws CommandSyntaxException {
        ServerPlayerEntity target = EntityArgumentType.getPlayer(c, "player");
        for (DiscType t : DiscType.values()) giveOne(target, t);
        c.getSource().sendFeedback(() -> Text.literal("Gave all " + DiscType.values().length + " discs to "
                + target.getName().getString()), true);
        return DiscType.values().length;
    }

    private static void giveOne(ServerPlayerEntity p, DiscType t) {
        ItemStack st = new ItemStack(ModItems.get(t));
        if (!p.getInventory().insertStack(st)) p.dropItem(st, false);
    }

    private static int resetCooldown(CommandContext<ServerCommandSource> c) throws CommandSyntaxException {
        ServerPlayerEntity target = EntityArgumentType.getPlayer(c, "player");
        String name = StringArgumentType.getString(c, "disc");
        DiscType only = null;
        if (!name.equalsIgnoreCase("all")) {
            only = DiscType.parse(name);
            if (only == null) {
                c.getSource().sendError(Text.literal("Unknown disc '" + name + "'. Valid: " + validNames() + ", all"));
                return 0;
            }
        }
        CooldownManager.reset(target.getUuid(), only);
        for (DiscType t : DiscType.values()) {
            if (only == null || only == t) target.getItemCooldownManager().set(new ItemStack(ModItems.get(t)), 0);
        }
        String what = only == null ? "all discs" : only.id;
        c.getSource().sendFeedback(() -> Text.literal("Reset cooldown (" + what + ") for " + target.getName().getString()), true);
        return 1;
    }

    private static int reload(CommandContext<ServerCommandSource> c) {
        DiscConfig.load();
        SyncPayload payload = SyncPayload.fromConfig();
        for (ServerPlayerEntity p : c.getSource().getServer().getPlayerManager().getPlayerList()) {
            ServerPlayNetworking.send(p, payload);
        }
        c.getSource().sendFeedback(() -> Text.literal("Ability Discs config reloaded."), true);
        return 1;
    }

    private static String validNames() {
        return String.join(", ", Arrays.stream(DiscType.values()).map(t -> t.id).toList());
    }
}

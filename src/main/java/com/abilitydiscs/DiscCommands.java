package com.abilitydiscs;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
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

import java.util.Arrays;
import java.util.Locale;

public final class DiscCommands {
    private static final SuggestionProvider<ServerCommandSource> DISCS = (ctx, b) ->
            CommandSource.suggestMatching(Arrays.stream(DiscType.values()).map(t -> t.id), b);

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
                .then(CommandManager.literal("damage")
                        .executes(DiscCommands::showDamage)
                        .then(CommandManager.argument("amount", FloatArgumentType.floatArg(0.0f, 40.0f))
                                .executes(DiscCommands::setDamage)))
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

    private static String fmt(float v) { return String.format(Locale.ROOT, "%.1f", v); }

    private static int showDamage(CommandContext<ServerCommandSource> c) {
        float dmg = DiscConfig.INSTANCE.throwDamage;
        c.getSource().sendFeedback(() -> Text.literal("Disc throw damage: " + fmt(dmg) + " (" + fmt(dmg / 2f) + " hearts)"), false);
        return (int) dmg;
    }

    private static int setDamage(CommandContext<ServerCommandSource> c) {
        float amount = FloatArgumentType.getFloat(c, "amount");
        DiscConfig.INSTANCE.throwDamage = amount;
        DiscConfig.save();
        syncAll(c);
        c.getSource().sendFeedback(() -> Text.literal("Disc throw damage set to " + fmt(amount) + " (" + fmt(amount / 2f) + " hearts)"), true);
        return (int) amount;
    }

    private static int reload(CommandContext<ServerCommandSource> c) {
        DiscConfig.load();
        syncAll(c);
        c.getSource().sendFeedback(() -> Text.literal("Ability Discs config reloaded."), true);
        return 1;
    }

    private static void syncAll(CommandContext<ServerCommandSource> c) {
        SyncPayload payload = SyncPayload.fromConfig();
        for (ServerPlayerEntity p : c.getSource().getServer().getPlayerManager().getPlayerList()) {
            ServerPlayNetworking.send(p, payload);
        }
    }

    private static String validNames() {
        return String.join(", ", Arrays.stream(DiscType.values()).map(t -> t.id).toList());
    }
}

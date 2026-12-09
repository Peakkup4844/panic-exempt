package com.figurapanicexempt.server;

import com.figurapanicexempt.network.ExemptNetwork;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.commands.arguments.UuidArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.GameProfileCache;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * /figuraexempt add &lt;players&gt;       keep these players' Figura avatars working during Panic Mode
 * /figuraexempt add uuid &lt;uuid&gt;
 * /figuraexempt remove &lt;players&gt;
 * /figuraexempt remove uuid &lt;uuid&gt;  for entries whose name is unknown
 * /figuraexempt list
 * /figuraexempt clear
 * All need permission level 3, like /whitelist and /ban (operators have level 4 by default), so command
 * blocks and datapack functions cannot change the list.
 */
public final class ExemptCommand {
    private static final DynamicCommandExceptionType NOTHING_ADDED =
            new DynamicCommandExceptionType(reason -> Component.literal("Nothing added: " + reason));
    private static final DynamicCommandExceptionType NOT_ON_LIST =
            new DynamicCommandExceptionType(names -> Component.literal("Not on the Figura panic exempt list: " + names));
    private static final SimpleCommandExceptionType ALREADY_EMPTY =
            new SimpleCommandExceptionType(Component.literal("The Figura panic exempt list is already empty"));

    private record Target(UUID id, String name) {}

    private ExemptCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("figuraexempt")
                .requires(source -> source.hasPermission(Commands.LEVEL_ADMINS))
                .then(Commands.literal("add")
                        .then(Commands.literal("uuid")
                                .then(Commands.argument("uuid", UuidArgument.uuid())
                                        .executes(ctx -> add(ctx, uuidTarget(ctx)))))
                        .then(Commands.argument("targets", GameProfileArgument.gameProfile())
                                .executes(ctx -> add(ctx, profileTargets(ctx)))))
                .then(Commands.literal("remove")
                        .then(Commands.literal("uuid")
                                .then(Commands.argument("uuid", UuidArgument.uuid())
                                        .executes(ctx -> remove(ctx, uuidTarget(ctx)))))
                        .then(Commands.argument("targets", GameProfileArgument.gameProfile())
                                .executes(ctx -> remove(ctx, profileTargets(ctx)))))
                .then(Commands.literal("list")
                        .executes(ExemptCommand::list))
                .then(Commands.literal("clear")
                        .executes(ExemptCommand::clear)));
    }

    private static List<Target> profileTargets(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        List<Target> targets = new ArrayList<>();
        for (GameProfile profile : GameProfileArgument.getGameProfiles(ctx, "targets"))
            targets.add(new Target(profile.getId(), profile.getName()));
        return targets;
    }

    private static List<Target> uuidTarget(CommandContext<CommandSourceStack> ctx) {
        UUID id = UuidArgument.getUuid(ctx, "uuid");
        return List.of(new Target(id, nameOf(ctx.getSource().getServer(), id)));
    }

    private static int add(CommandContext<CommandSourceStack> ctx, List<Target> targets) throws CommandSyntaxException {
        MinecraftServer server = ctx.getSource().getServer();
        ExemptSavedData data = ExemptSavedData.get(server);

        List<String> added = new ArrayList<>();
        List<String> present = new ArrayList<>();
        boolean full = false;
        for (Target target : targets) {
            switch (data.add(target.id())) {
                case ADDED -> added.add(target.name());
                case ALREADY_PRESENT -> present.add(target.name());
                case FULL -> full = true;
            }
        }

        List<String> skipped = new ArrayList<>();
        if (!present.isEmpty())
            skipped.add("already on the list: " + String.join(", ", present));
        if (full)
            skipped.add("the list is full (" + ExemptSavedData.MAX_SIZE + " players)");
        if (added.isEmpty())
            throw NOTHING_ADDED.create(String.join("; ", skipped));

        ExemptNetwork.sendToAll(server, data.ids());
        String message = "Added " + String.join(", ", added) + " to the Figura panic exempt list"
                + (skipped.isEmpty() ? "" : " (" + String.join("; ", skipped) + ")");
        ctx.getSource().sendSuccess(() -> Component.literal(message), true);
        return added.size();
    }

    private static int remove(CommandContext<CommandSourceStack> ctx, List<Target> targets) throws CommandSyntaxException {
        MinecraftServer server = ctx.getSource().getServer();
        ExemptSavedData data = ExemptSavedData.get(server);

        List<String> removed = new ArrayList<>();
        List<String> absent = new ArrayList<>();
        for (Target target : targets)
            (data.remove(target.id()) ? removed : absent).add(target.name());
        if (removed.isEmpty())
            throw NOT_ON_LIST.create(String.join(", ", absent));

        ExemptNetwork.sendToAll(server, data.ids());
        String message = "Removed " + String.join(", ", removed) + " from the Figura panic exempt list"
                + (absent.isEmpty() ? "" : " (not on the list: " + String.join(", ", absent) + ")");
        ctx.getSource().sendSuccess(() -> Component.literal(message), true);
        return removed.size();
    }

    private static int list(CommandContext<CommandSourceStack> ctx) {
        MinecraftServer server = ctx.getSource().getServer();
        Set<UUID> ids = ExemptSavedData.get(server).ids();
        if (ids.isEmpty()) {
            ctx.getSource().sendSuccess(() -> Component.literal("The Figura panic exempt list is empty"), false);
            return 0;
        }

        List<String> names = new ArrayList<>(ids.size());
        for (UUID id : ids)
            names.add(nameOf(server, id));
        String message = "Figura panic exempt list (" + names.size() + "): " + String.join(", ", names);
        ctx.getSource().sendSuccess(() -> Component.literal(message), false);
        return names.size();
    }

    private static int clear(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        MinecraftServer server = ctx.getSource().getServer();
        ExemptSavedData data = ExemptSavedData.get(server);
        int count = data.clear();
        if (count == 0)
            throw ALREADY_EMPTY.create();

        ExemptNetwork.sendToAll(server, data.ids());
        ctx.getSource().sendSuccess(() -> Component.literal(
                "Cleared the Figura panic exempt list (" + count + (count == 1 ? " player)" : " players)")), true);
        return count;
    }

    // The player's name if the server knows it (online now, or seen before), otherwise the UUID.
    private static String nameOf(MinecraftServer server, UUID id) {
        ServerPlayer online = server.getPlayerList().getPlayer(id);
        if (online != null)
            return online.getGameProfile().getName();
        GameProfileCache cache = server.getProfileCache();
        return cache == null ? id.toString() : cache.get(id).map(GameProfile::getName).orElse(id.toString());
    }
}

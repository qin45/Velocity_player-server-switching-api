package com.serverswitch.fabric.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.serverswitch.fabric.api.ServerSwitchAPI;
import net.minecraft.command.CommandSource;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

/**
 * Implements the {@code /switchplayer <player> <server>} admin command.
 * <p>
 * Requires OP permission level 3. Sends a request to the Velocity proxy to
 * switch the specified player to the target backend server.
 */
public final class SwitchCommand {

    private SwitchCommand() {
        // Utility class — no instantiation
    }

    /**
     * Registers the {@code /switchplayer} command with the command dispatcher.
     *
     * @param dispatcher the Brigadier command dispatcher
     */
    public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(literal("switchplayer")
                .requires(source -> source.hasPermissionLevel(3))
                .then(argument("player", EntityArgumentType.player())
                        .then(argument("server", StringArgumentType.string())
                                .suggests((ctx, builder) -> {
                                    // Provide common server name suggestions
                                    builder.suggest("lobby");
                                    builder.suggest("survival");
                                    builder.suggest("creative");
                                    builder.suggest("minigames");
                                    return builder.buildFuture();
                                })
                                .executes(SwitchCommand::execute)
                        )
                )
        );
    }

    /**
     * Executes the command: reads the player and server arguments, then calls
     * {@link ServerSwitchAPI#switchPlayer(ServerPlayerEntity, String)}.
     */
    private static int execute(CommandContext<ServerCommandSource> context) {
        ServerCommandSource source = context.getSource();

        try {
            ServerPlayerEntity targetPlayer = EntityArgumentType.getPlayer(context, "player");
            String targetServer = StringArgumentType.getString(context, "server");

            if (targetPlayer == null) {
                source.sendError(Text.literal("Player not found"));
                return 0;
            }

            ServerSwitchAPI.switchPlayer(targetPlayer, targetServer);

            source.sendFeedback(
                    () -> Text.literal("§aSwitching player '")
                            .append(Text.literal(targetPlayer.getName().getString()))
                            .append(Text.literal("' to server '"))
                            .append(Text.literal(targetServer))
                            .append(Text.literal("'...")),
                    true  // broadcast to ops
            );
            return 1;

        } catch (Exception e) {
            source.sendError(Text.literal("§cError: " + e.getMessage()));
            return 0;
        }
    }
}

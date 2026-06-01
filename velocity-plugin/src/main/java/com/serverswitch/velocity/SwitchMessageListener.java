package com.serverswitch.velocity;

import com.google.common.io.ByteArrayDataInput;
import com.google.common.io.ByteStreams;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.PluginMessageEvent;
import com.velocitypowered.api.event.player.PlayerChooseInitialServerEvent;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.proxy.ServerConnection;
import com.velocitypowered.api.proxy.messages.ChannelMessageSink;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import org.slf4j.Logger;

import java.util.Optional;
import java.util.UUID;

/**
 * Listens for plugin messages from backend servers on the {@code serverswitch:main} channel.
 * <p>
 * When a valid {@code SWITCH_PLAYER} action is received, the target player is connected
 * to the requested server.
 */
public class SwitchMessageListener {

    private static final String ACTION_SWITCH_PLAYER = "SWITCH_PLAYER";

    private final ProxyServer proxy;
    private final Logger logger;

    public SwitchMessageListener(ProxyServer proxy, Logger logger) {
        this.proxy = proxy;
        this.logger = logger;
    }

    /**
     * Handles incoming plugin messages from backend servers.
     * <p>
     * Expected message format (UTF-8 strings):
     * <ol>
     *     <li>Action: {@code SWITCH_PLAYER}</li>
     *     <li>Player UUID (string representation)</li>
     *     <li>Target server name</li>
     * </ol>
     */
    @Subscribe
    public void onPluginMessage(PluginMessageEvent event) {
        // Only handle messages from backend servers, not from player clients
        if (!(event.getSource() instanceof ServerConnection source)) {
            return;
        }

        // Verify the channel matches our registered channel
        if (!event.getIdentifier().equals(ServerSwitchPlugin.CHANNEL)) {
            return;
        }

        // Prevent the message from being forwarded to the client
        event.setResult(PluginMessageEvent.ForwardResult.handled());

        ByteArrayDataInput in = ByteStreams.newDataInput(event.getData());

        try {
            String action = in.readUTF();

            if (ACTION_SWITCH_PLAYER.equals(action)) {
                handleSwitchPlayer(in, source);
            } else {
                logger.warn("Unknown action '{}' from server '{}'",
                        action, source.getServerInfo().getName());
            }
        } catch (Exception e) {
            logger.error("Failed to process plugin message from server '{}': {}",
                    source.getServerInfo().getName(), e.getMessage());
        }
    }

    /**
     * Processes a {@code SWITCH_PLAYER} action: reads the player UUID and target server,
     * then initiates a connection request.
     */
    private void handleSwitchPlayer(ByteArrayDataInput in, ServerConnection source) {
        String playerUuidStr = in.readUTF();
        String targetServerName = in.readUTF();

        UUID playerUuid;
        try {
            playerUuid = UUID.fromString(playerUuidStr);
        } catch (IllegalArgumentException e) {
            logger.warn("Invalid player UUID '{}' from server '{}'",
                    playerUuidStr, source.getServerInfo().getName());
            return;
        }

        // Resolve player on the proxy
        Optional<Player> playerOpt = proxy.getPlayer(playerUuid);
        if (playerOpt.isEmpty()) {
            logger.warn("Player with UUID '{}' is not connected to the proxy (requested by server '{}')",
                    playerUuidStr, source.getServerInfo().getName());
            return;
        }

        // Resolve target server
        Optional<RegisteredServer> serverOpt = proxy.getServer(targetServerName);
        if (serverOpt.isEmpty()) {
            logger.warn("Target server '{}' not found (requested by server '{}')",
                    targetServerName, source.getServerInfo().getName());
            return;
        }

        Player player = playerOpt.get();
        RegisteredServer targetServer = serverOpt.get();

        // Check if player is already on the target server
        Optional<ServerConnection> currentServer = player.getCurrentServer();
        if (currentServer.isPresent()
                && currentServer.get().getServerInfo().getName().equals(targetServerName)) {
            logger.info("Player '{}' is already on server '{}' — skipping switch",
                    player.getUsername(), targetServerName);
            return;
        }

        // Initiate the server switch
        player.createConnectionRequest(targetServer).fireAndForget();
        logger.info("Switched player '{}' ({}) to server '{}' (requested by '{}')",
                player.getUsername(), playerUuidStr, targetServerName,
                source.getServerInfo().getName());
    }
}

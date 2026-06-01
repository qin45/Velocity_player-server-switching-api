package com.serverswitch.fabric.api;

import com.serverswitch.fabric.ServerSwitchMod;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.UUID;

/**
 * Public API for requesting player server switches through the Velocity proxy.
 * <p>
 * Other mods can call {@link #switchPlayer(ServerPlayerEntity, String)} or
 * {@link #switchPlayer(UUID, String, MinecraftServer)} to request that a player
 * be connected to a different backend server. The request is sent to the Velocity
 * proxy via the {@code serverswitch:main} plugin message channel.
 * <p>
 * <b>Usage example:</b>
 * <pre>{@code
 * // Switch a player to the "lobby" server
 * ServerSwitchAPI.switchPlayer(player, "lobby");
 * }</pre>
 */
public final class ServerSwitchAPI {

    private static final Logger LOGGER = LoggerFactory.getLogger("ServerSwitchAPI");

    private static final String ACTION_SWITCH_PLAYER = "SWITCH_PLAYER";

    private ServerSwitchAPI() {
    }

    /**
     * Requests the Velocity proxy to switch the given player to the target server.
     *
     * @param player       the player to switch
     * @param targetServer the name of the target server (as configured in Velocity)
     */
    public static void switchPlayer(ServerPlayerEntity player, String targetServer) {
        if (player == null || targetServer == null || targetServer.isBlank()) {
            LOGGER.warn("switchPlayer called with invalid parameters");
            return;
        }
        sendSwitchMessage(player.getUuid(), targetServer, player);
    }

    /**
     * Requests the Velocity proxy to switch a player (identified by UUID) to
     * the target server.
     *
     * @param playerUuid   the UUID of the player to switch
     * @param targetServer the target server name
     * @param server       the Minecraft server instance
     */
    public static void switchPlayer(UUID playerUuid, String targetServer, MinecraftServer server) {
        if (playerUuid == null || targetServer == null || targetServer.isBlank() || server == null) {
            LOGGER.warn("switchPlayer called with invalid parameters");
            return;
        }
        ServerPlayerEntity player = server.getPlayerManager().getPlayer(playerUuid);
        if (player == null) {
            LOGGER.warn("Player with UUID '{}' is not online on this server", playerUuid);
            return;
        }
        sendSwitchMessage(playerUuid, targetServer, player);
    }

    private static void sendSwitchMessage(UUID playerUuid, String targetServer,
                                           ServerPlayerEntity player) {
        if (player.getServer() == null || player.networkHandler == null) {
            LOGGER.warn("Cannot send switch message for player '{}': no network connection",
                    player.getName().getString());
            return;
        }

        try {
            // Use standard Java DataOutput format so Velocity's ByteStreams.newDataInput().readUTF()
            // can read it correctly (2-byte length prefix + Modified UTF-8).
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            DataOutputStream dos = new DataOutputStream(baos);
            dos.writeUTF(ACTION_SWITCH_PLAYER);
            dos.writeUTF(playerUuid.toString());
            dos.writeUTF(targetServer);
            dos.close();

            PacketByteBuf buf = new PacketByteBuf(Unpooled.copiedBuffer(baos.toByteArray()));
            ServerSwitchPayload payload = new ServerSwitchPayload(buf);
            ServerPlayNetworking.send(player, payload);

            LOGGER.info("Sent switch request for player '{}' ({}) to server '{}'",
                    player.getName().getString(), playerUuid, targetServer);
        } catch (IOException e) {
            LOGGER.error("Failed to build switch message for player '{}'",
                    player.getName().getString(), e);
        }
    }

    /**
     * Custom payload for the {@code serverswitch:main} channel.
     * The raw bytes are written into the buffer and sent as a plugin message
     * which Velocity intercepts on the proxy side.
     */
    public record ServerSwitchPayload(PacketByteBuf buf) implements CustomPayload {

        public static final CustomPayload.Id<ServerSwitchPayload> ID =
                new CustomPayload.Id<>(ServerSwitchMod.CHANNEL);

        public static final PacketCodec<ByteBuf, ServerSwitchPayload> CODEC =
                PacketCodec.of(
                        (payload, buf) -> buf.writeBytes(payload.buf()),
                        buf -> new ServerSwitchPayload(new PacketByteBuf(buf.readBytes(buf.readableBytes())))
                );

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }
}

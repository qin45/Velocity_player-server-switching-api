package com.serverswitch.fabric;

import com.serverswitch.fabric.api.ServerSwitchAPI;
import com.serverswitch.fabric.command.SwitchCommand;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Main entry point for the ServerSwitch Fabric mod.
 * <p>
 * This mod runs on Minecraft backend servers connected to a Velocity proxy.
 * It provides:
 * <ul>
 *   <li>{@link com.serverswitch.fabric.api.ServerSwitchAPI} — an API for other mods
 *       to request player server switches</li>
 *   <li>{@code /switchplayer} — an admin command for manual server switching</li>
 * </ul>
 * Communication with the Velocity proxy uses the plugin message channel
 * {@code serverswitch:main}.
 */
public class ServerSwitchMod implements ModInitializer {

    public static final String MOD_ID = "serverswitch";
    public static final Identifier CHANNEL = Identifier.of(MOD_ID, "main");

    private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        // Register the custom payload type for server-to-proxy communication
        // (playS2C because the message flows server → proxy → client,
        //  but Velocity intercepts it before reaching the client)
        PayloadTypeRegistry.playS2C().register(
                ServerSwitchAPI.ServerSwitchPayload.ID,
                ServerSwitchAPI.ServerSwitchPayload.CODEC
        );

        // Register the admin command
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            SwitchCommand.register(dispatcher);
        });

        LOGGER.info("ServerSwitch mod initialized — channel: {}", CHANNEL);
    }
}

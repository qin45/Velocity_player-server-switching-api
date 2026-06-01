package com.serverswitch.velocity;

import com.google.inject.Inject;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.plugin.Plugin;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.proxy.messages.MinecraftChannelIdentifier;
import org.slf4j.Logger;

/**
 * Main plugin class for ServerSwitch Velocity plugin.
 * <p>
 * Registers a plugin message channel to listen for cross-server switch requests
 * from backend Minecraft servers (Fabric mod).
 */
@Plugin(
        id = "serverswitch",
        name = "ServerSwitch",
        version = "1.0.0",
        url = "https://github.com/example/serverswitch",
        description = "Cross-server player switching via plugin messaging",
        authors = {"Developer"}
)
public class ServerSwitchPlugin {

    /** The plugin message channel used for server-to-proxy communication. */
    public static final MinecraftChannelIdentifier CHANNEL =
            MinecraftChannelIdentifier.from("serverswitch:main");

    private final ProxyServer proxy;
    private final Logger logger;

    @Inject
    public ServerSwitchPlugin(ProxyServer proxy, Logger logger) {
        this.proxy = proxy;
        this.logger = logger;
    }

    /**
     * Called when the proxy initializes. Registers the plugin message channel
     * so that backend server messages on this channel are intercepted.
     */
    @Subscribe
    public void onProxyInit(ProxyInitializeEvent event) {
        proxy.getChannelRegistrar().register(CHANNEL);
        proxy.getEventManager().register(this, new SwitchMessageListener(proxy, logger));
        logger.info("ServerSwitch plugin initialized — listening on channel: {}",
                CHANNEL.getId());
    }
}

package dev.gotcraft.gotCraftBungeeSync.bungee;

import dev.gotcraft.gotCraftBungeeSync.common.RedisManager;
import net.md_5.bungee.api.event.PlayerDisconnectEvent;
import net.md_5.bungee.api.event.PostLoginEvent;
import net.md_5.bungee.api.event.ServerConnectedEvent;
import net.md_5.bungee.api.event.ServerSwitchEvent;
import net.md_5.bungee.api.plugin.Listener;
import net.md_5.bungee.event.EventHandler;

/**
 * Tracks player connections and server switches in BungeeCord
 */
public class BungeePlayerTracker implements Listener {

    private final BungeeGCBPlugin plugin;
    private final RedisManager redisManager;

    public BungeePlayerTracker(BungeeGCBPlugin plugin, RedisManager redisManager) {
        this.plugin = plugin;
        this.redisManager = redisManager;
    }

    @EventHandler
    public void onPostLogin(PostLoginEvent event) {
        // Player connected to the network
        plugin.getLogger().info("Player " + event.getPlayer().getName() + " joined the network");
    }

    @EventHandler
    public void onServerConnected(ServerConnectedEvent event) {
        // Player connected to a backend server
        String serverName = event.getServer().getInfo().getName();

        plugin.getProxy().getScheduler().runAsync(plugin, () -> {
            redisManager.setPlayerServer(event.getPlayer().getUniqueId(), serverName);
            plugin.getLogger().info("Player " + event.getPlayer().getName() + " connected to " + serverName);
        });
    }

    @EventHandler
    public void onServerSwitch(ServerSwitchEvent event) {
        // Player switched servers
        if (event.getPlayer().getServer() != null) {
            String serverName = event.getPlayer().getServer().getInfo().getName();

            plugin.getProxy().getScheduler().runAsync(plugin, () -> {
                redisManager.setPlayerServer(event.getPlayer().getUniqueId(), serverName);
                plugin.getLogger().info("Player " + event.getPlayer().getName() + " switched to " + serverName);
            });
        }
    }

    @EventHandler
    public void onPlayerDisconnect(PlayerDisconnectEvent event) {
        // Player left the network
        plugin.getProxy().getScheduler().runAsync(plugin, () -> {
            redisManager.removePlayer(event.getPlayer().getUniqueId());
            plugin.getLogger().info("Player " + event.getPlayer().getName() + " left the network");
        });
    }
}


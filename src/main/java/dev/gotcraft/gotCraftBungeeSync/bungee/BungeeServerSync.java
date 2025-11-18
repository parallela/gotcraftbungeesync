package dev.gotcraft.gotCraftBungeeSync.bungee;

import dev.gotcraft.gotCraftBungeeSync.common.RedisManager;
import net.md_5.bungee.api.ProxyServer;

import java.util.concurrent.TimeUnit;

/**
 * Syncs BungeeCord proxy information to Redis
 */
public class BungeeServerSync {

    private final BungeeGCBPlugin plugin;
    private final RedisManager redisManager;
    private final int updateInterval;
    private int taskId = -1;

    public BungeeServerSync(BungeeGCBPlugin plugin, RedisManager redisManager, int updateInterval) {
        this.plugin = plugin;
        this.redisManager = redisManager;
        this.updateInterval = updateInterval;
    }

    public void start() {
        // Start periodic sync task
        taskId = plugin.getProxy().getScheduler().schedule(
            plugin,
            this::syncBungeeData,
            1, // Initial delay: 1 second
            updateInterval, // Repeat interval
            TimeUnit.SECONDS
        ).getId();

        plugin.getLogger().info("Started BungeeCord sync task (interval: " + updateInterval + "s)");
    }

    public void stop() {
        if (taskId != -1) {
            plugin.getProxy().getScheduler().cancel(taskId);
        }
    }

    private void syncBungeeData() {
        try {
            // Get current player count
            int online = plugin.getProxy().getOnlineCount();

            // Get max players (this is often unlimited on Bungee, so we use a reasonable default)
            int max = plugin.getProxy().getConfig().getPlayerLimit();
            if (max <= 0) {
                max = 1000; // Default max for display purposes
            }

            String motd = "BungeeCord Proxy";

            // Send to Redis (TPS/MSPT don't apply to BungeeCord)
            redisManager.setServerInfo("bungee", online, max, motd, 20.0, 0.0);

            plugin.getLogger().info("Synced BungeeCord data: " + online + "/" + max + " players online");

        } catch (Exception e) {
            plugin.getLogger().warning("Failed to sync BungeeCord data: " + e.getMessage());
        }
    }
}


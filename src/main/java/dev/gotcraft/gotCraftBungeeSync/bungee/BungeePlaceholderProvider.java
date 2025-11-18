package dev.gotcraft.gotCraftBungeeSync.bungee;

import dev.gotcraft.gotCraftBungeeSync.common.RedisManager;

import java.util.HashMap;
import java.util.Map;

/**
 * Provides placeholder replacement for BungeeCord
 * Can be used by other BungeeCord plugins (e.g., tablist, title manager)
 */
public class BungeePlaceholderProvider {

    private final RedisManager redisManager;
    private final Map<String, String> cache = new HashMap<>();
    private long lastCacheUpdate = 0;
    private static final long CACHE_DURATION = 2000; // 2 seconds

    public BungeePlaceholderProvider(RedisManager redisManager) {
        this.redisManager = redisManager;
    }

    /**
     * Replace placeholders in text
     *
     * Supported placeholders:
     * - {gcb_<server>_online} - Online players on specific server
     * - {gcb_<server>_max} - Max players on specific server
     * - {gcb_<server>_status} - Server status (online/offline)
     * - {gcb_<server>_motd} - Server MOTD
     * - {gcb_network_online} - Total players online network-wide
     */
    public String replacePlaceholders(String text) {
        if (text == null || !text.contains("{gcb_")) {
            return text;
        }

        // Update cache if needed
        updateCache();

        String result = text;
        for (Map.Entry<String, String> entry : cache.entrySet()) {
            result = result.replace(entry.getKey(), entry.getValue());
        }

        return result;
    }

    /**
     * Get a specific placeholder value
     */
    public String getPlaceholder(String placeholder) {
        updateCache();
        return cache.getOrDefault(placeholder, "");
    }

    private void updateCache() {
        long now = System.currentTimeMillis();
        if (now - lastCacheUpdate < CACHE_DURATION) {
            return; // Cache is still valid
        }

        cache.clear();

        // Network online count
        int networkOnline = redisManager.getNetworkPlayerCount();
        cache.put("{gcb_network_online}", String.valueOf(networkOnline));

        // Get all active servers
        for (String serverName : redisManager.getActiveServers()) {
            Map<String, String> serverInfo = redisManager.getServerInfo(serverName);
            boolean isOnline = redisManager.isServerOnline(serverInfo);

            String prefix = "{gcb_" + serverName + "_";

            cache.put(prefix + "online}", isOnline ? serverInfo.getOrDefault("online", "0") : "0");
            cache.put(prefix + "max}", isOnline ? serverInfo.getOrDefault("max", "0") : "0");
            cache.put(prefix + "status}", isOnline ? "online" : "offline");
            cache.put(prefix + "motd}", isOnline ? serverInfo.getOrDefault("motd", "Unknown") : "Offline");

            if (isOnline) {
                String tps = serverInfo.getOrDefault("tps", "20.0");
                try {
                    cache.put(prefix + "tps}", String.format("%.2f", Double.parseDouble(tps)));
                } catch (NumberFormatException e) {
                    cache.put(prefix + "tps}", "20.00");
                }

                String mspt = serverInfo.getOrDefault("mspt", "0.0");
                try {
                    cache.put(prefix + "mspt}", String.format("%.2f", Double.parseDouble(mspt)));
                } catch (NumberFormatException e) {
                    cache.put(prefix + "mspt}", "0.00");
                }
            } else {
                cache.put(prefix + "tps}", "0.00");
                cache.put(prefix + "mspt}", "0.00");
            }
        }

        lastCacheUpdate = now;
    }
}


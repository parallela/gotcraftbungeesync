package dev.gotcraft.gotCraftBungeeSync.paper;

import dev.gotcraft.gotCraftBungeeSync.GotCraftBungeeSync;
import dev.gotcraft.gotCraftBungeeSync.common.RedisManager;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;

import java.util.Map;

/**
 * PlaceholderAPI expansion for GotCraft BungeeSync
 *
 * Supported placeholders:
 * - %gcb_<server>_online% - Online players on specific server
 * - %gcb_<server>_max% - Max players on specific server
 * - %gcb_<server>_status% - Server status (online/offline)
 * - %gcb_<server>_motd% - Server MOTD
 * - %gcb_<server>_tps% - Server TPS
 * - %gcb_<server>_mspt% - Server MSPT
 * - %gcb_network_online% - Total players online network-wide
 */
public class GCBPlaceholderExpansion extends PlaceholderExpansion {

    private final GotCraftBungeeSync plugin;
    private final RedisManager redisManager;

    public GCBPlaceholderExpansion(GotCraftBungeeSync plugin, RedisManager redisManager) {
        this.plugin = plugin;
        this.redisManager = redisManager;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "gcb";
    }

    @Override
    public @NotNull String getAuthor() {
        return "GotCraft";
    }

    @Override
    public @NotNull String getVersion() {
        return "1.0.0";
    }

    @Override
    public boolean persist() {
        return true; // Expansion should persist across /papi reload
    }

    @Override
    public String onRequest(OfflinePlayer player, @NotNull String params) {
        // %gcb_network_online%
        if (params.equalsIgnoreCase("network_online")) {
            return String.valueOf(redisManager.getNetworkPlayerCount());
        }

        // Parse server-specific placeholders
        // Format: <server>_<type>
        String[] parts = params.split("_", 2);
        if (parts.length != 2) {
            return null;
        }

        String serverName = parts[0].toLowerCase();
        String type = parts[1].toLowerCase();

        Map<String, String> serverInfo = redisManager.getServerInfo(serverName);

        // Check if server is online
        boolean isOnline = redisManager.isServerOnline(serverInfo);

        switch (type) {
            case "online":
                if (!isOnline) return "0";
                return serverInfo.getOrDefault("online", "0");

            case "max":
                if (!isOnline) return "0";
                return serverInfo.getOrDefault("max", "0");

            case "status":
                return isOnline ? "online" : "offline";

            case "motd":
                if (!isOnline) return "Offline";
                return serverInfo.getOrDefault("motd", "Unknown");

            case "tps":
                if (!isOnline) return "0.0";
                String tps = serverInfo.getOrDefault("tps", "20.0");
                try {
                    return String.format("%.2f", Double.parseDouble(tps));
                } catch (NumberFormatException e) {
                    return "20.00";
                }

            case "mspt":
                if (!isOnline) return "0.0";
                String mspt = serverInfo.getOrDefault("mspt", "0.0");
                try {
                    return String.format("%.2f", Double.parseDouble(mspt));
                } catch (NumberFormatException e) {
                    return "0.00";
                }

            default:
                return null;
        }
    }
}


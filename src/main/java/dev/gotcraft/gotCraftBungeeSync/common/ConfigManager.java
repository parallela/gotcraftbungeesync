package dev.gotcraft.gotCraftBungeeSync.common;

import java.io.*;
import java.util.HashMap;
import java.util.Map;

/**
 * Simple configuration manager for YAML-like config files
 */
public class ConfigManager {
    private final Map<String, Object> config = new HashMap<>();
    private final File configFile;

    public ConfigManager(File dataFolder, String fileName) {
        if (!dataFolder.exists()) {
            dataFolder.mkdirs();
        }

        this.configFile = new File(dataFolder, fileName);
    }

    public void loadDefaults() {
        config.put("redis.host", "127.0.0.1");
        config.put("redis.port", 6379);
        config.put("redis.password", "");
        config.put("redis.keyPrefix", "gcb");
        config.put("intervals.update", 3);
        config.put("intervals.expire", 15);
        config.put("serverName", "server");
    }

    public void load() {
        loadDefaults();

        if (!configFile.exists()) {
            save();
            return;
        }

        try (BufferedReader reader = new BufferedReader(new FileReader(configFile))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;

                String[] parts = line.split(":", 2);
                if (parts.length == 2) {
                    String key = parts[0].trim();
                    String value = parts[1].trim();

                    // Try to parse as number
                    try {
                        if (value.contains(".")) {
                            config.put(key, Double.parseDouble(value));
                        } else {
                            config.put(key, Integer.parseInt(value));
                        }
                    } catch (NumberFormatException e) {
                        // Store as string
                        config.put(key, value);
                    }
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void save() {
        try (PrintWriter writer = new PrintWriter(new FileWriter(configFile))) {
            writer.println("# GotCraft BungeeSync Configuration");
            writer.println();
            writer.println("# Redis Configuration");
            writer.println("redis.host: " + getString("redis.host"));
            writer.println("redis.port: " + getInt("redis.port"));
            writer.println("redis.password: " + getString("redis.password"));
            writer.println("redis.keyPrefix: " + getString("redis.keyPrefix"));
            writer.println();
            writer.println("# Update Intervals (in seconds)");
            writer.println("intervals.update: " + getInt("intervals.update"));
            writer.println("intervals.expire: " + getInt("intervals.expire"));
            writer.println();
            writer.println("# Server Name (used as identifier in Redis)");
            writer.println("serverName: " + getString("serverName"));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public String getString(String key) {
        Object value = config.get(key);
        return value != null ? value.toString() : "";
    }

    public int getInt(String key) {
        Object value = config.get(key);
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        try {
            return Integer.parseInt(value.toString());
        } catch (Exception e) {
            return 0;
        }
    }

    public double getDouble(String key) {
        Object value = config.get(key);
        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }
        try {
            return Double.parseDouble(value.toString());
        } catch (Exception e) {
            return 0.0;
        }
    }
}

